package com.marketinghub.agenttask;

import static com.marketinghub.agenttask.PdeReviewEvidenceProofs.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.businessprocess.automation.v1.service.ProcessRunCorrectionBudget;
import com.marketinghub.catalogovivo.v1.service.CatalogoVivoService;
import com.marketinghub.pde.kit.privateprototype.v1.service.KitReviewEvidence;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import com.marketinghub.repository.jpa.businessprocess.BusinessProcessDefinitionRepository;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Coordena o retorno condicional do BPM, do parecer bloqueado ao complemento e à nova revisão. */
@Component
@RequiredArgsConstructor
public class PdeReviewEvidenceCycle {
  private final AgentTaskRepository tasks;
  private final BusinessProcessDefinitionRepository definitions;
  private final ObjectProvider<AgentTaskService> dispatch;
  private final PdeReviewEvidenceProofs proofs;
  private final KitReviewEvidence kits;
  private final ProcessRunCorrectionBudget budget;
  private final ObjectMapper json;
  private final com.marketinghub.product.service.agentvalidation.PdeOperationalControlEvidence
      operational;
  private final AgentTaskTargetContextProvider targets;

  /**
   * Representa a espera operacional ou a nova entrada disponível apenas para a revisão de origem.
   */
  public record Progress(String status, String message, String owner, String returnHash) {}

  /** Mantém o processo em drenagem até receber a saída de um complemento já iniciado. */
  public boolean inFlight(ProcessRun run) {
    if (!REVIEW.equals(run.getCurrentActivityId()) || run.getSourceReference() == null)
      return false;
    return tasks
        .findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
            run.getProcessDefinitionId(), run.getSourceReference(), REVIEW, Long.MAX_VALUE)
        .stream()
        .flatMap(review -> tasks.reviewChildren(review.getId(), reference(review.getId())).stream())
        .anyMatch(
            t ->
                proofs.supports(t)
                    && "IN_PROGRESS".equals(t.getStatus())
                    && proofs.read(t.getReviewEvidenceInputJson()).path("runId").asLong(-1)
                        == run.getId());
  }

  /** Executa uma passagem sob o lock do processo; nenhuma leitura de tela inicia trabalho. */
  public Progress advance(ProcessRun run) {
    if (!REVIEW.equals(run.getCurrentActivityId())
        || run.getLearningCycleId() == null
        || (run.getSourceReference() == null
            || !run.getSourceReference().matches("experiment:[1-9][0-9]{0,17}"))) return null;
    var latest =
        tasks
            .findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
                run.getProcessDefinitionId(), run.getSourceReference(), REVIEW, Long.MAX_VALUE);
    if (latest.isEmpty()) return null;
    var review = latest.get();
    var result = proofs.read(review.getResultJson());
    if (!"BLOCKED".equals(review.getStatus())
        || !"meta-ad-approver".equals(review.getAssignedAgent().getAgentKey())
        || !"pde-construction-approval".equals(review.getProcessDefinition().getProcessCode())
        || !"PDE_TEMIS_AGENT_VALIDATION_V1".equals(result.path("contractVersion").asText())
        || !"BLOCKED".equals(result.path("decision").asText())
        || !"EVIDENCE_SUPPLEMENT".equals(result.path("remediationKind").asText())
        || result.path("productId").asLong(-1) != run.getProductId()
        || !run.getSourceReference().equals(result.path("sourceReference").asText())
        || result.path("prototypeVersion").asText().isBlank()) return null;
    var route = proofs.declaredRoute(review);
    if (route.isEmpty()) return null;
    var history =
        tasks.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            run.getProcessDefinitionId(), run.getSourceReference());
    var technical =
        history.stream()
            .filter(t -> "technicalHomologation".equals(t.getProcessActivityId()))
            .max(Comparator.comparing(AgentTask::getId));
    if (technical.isEmpty()
        || technical.get().getId() >= review.getId()
        || !"COMPLETED".equals(technical.get().getStatus())) return null;
    var matrix = proofs.read(technical.get().getResultJson());
    if (!matrix.path("prototypeVersion").equals(result.path("prototypeVersion"))) return null;
    if (!result.path("evidenceGaps").isArray()) {
      result = dispatch.getObject().legacyEvidenceReport(review, result, technical.get(), history);
      if (result == null) return null;
    } else if (!"MISSING_EVIDENCE".equals(review.getBlockerCategory())) return null;
    Map<String, List<JsonNode>> groups = new LinkedHashMap<>();
    for (var gap : result.path("evidenceGaps")) {
      String check = gap.path("check").asText();
      String scope =
          switch (check) {
            case "technicalHarnessPassed" -> TECH;
            case "strategyFidelity" -> VISUAL + "/" + gap.path("specialtyCode").asText();
            default -> null;
          };
      if (scope == null
          || result.path("agentValidationChecks").path(check).asBoolean(true)
          || gap.path("criterion").asText().isBlank()
          || gap.path("acceptanceCriterion").asText().isBlank()) return null;
      if ("strategyFidelity".equals(check)
          && "ALL".equals(gap.path("specialtyCode").asText())
          && "PDE_PRIVATE_KIT_FIXTURES_V1".equals(matrix.path("fixtureContract").asText())) {
        var profiles =
            com.marketinghub.pde.kit.privateprototype.v1.service.KitSpecialties.profiles(
                matrix.path("profileCode").asText());
        if (!profiles.isEmpty()) {
          for (var profile : profiles) {
            var specific = (ObjectNode) gap.deepCopy();
            specific.put("specialtyCode", profile.code());
            groups
                .computeIfAbsent(VISUAL + "/" + profile.code(), ignored -> new ArrayList<>())
                .add(specific);
          }
          continue;
        }
      }
      groups.computeIfAbsent(scope, ignored -> new ArrayList<>()).add(gap);
    }
    if (groups.isEmpty()) return null;
    var source = reference(review.getId());
    var children = tasks.reviewChildren(review.getId(), source);
    var child =
        definitions
            .findByProcessCodeAndVersionNumber(
                PROCESS, route.get().path("subprocessVersion").asInt())
            .filter(p -> "PUBLISHED".equals(p.getStatus()))
            .orElseThrow();
    var current = targets.resolve(run.getSourceReference(), "pde-construction-approval");
    if (current.isEmpty()
        || !Objects.equals(current.get().productId(), run.getProductId())
        || !Objects.equals(
            current.get().experienceVersion(), result.path("prototypeVersion").asText())
        || current.get().pdeContext() == null
        || current.get().pdeContext().at("/lineage/learningCycleId").asLong(-1)
            != run.getLearningCycleId()) return null;
    var frozen = proofs.read(review.getEvidenceJson()).at("/taskTarget/pdeContext");
    var prior = frozen.path("reviewEvidenceSupplement");
    for (var group : groups.entrySet()) {
      String scope = group.getKey();
      boolean controls = TECH.equals(scope);
      String agent = controls ? "landing-generator" : "customer-agent",
          owner = controls ? "Dédalo" : "Psique";
      var same =
          children.stream()
              .filter(
                  t ->
                      proofs.supports(t)
                          && !"CANCELLED".equals(t.getStatus())
                          && scope.equals(
                              proofs.read(t.getReviewEvidenceInputJson()).path("scope").asText()))
              .toList();
      if (same.size() > 1)
        return new Progress(
            "BLOCKED",
            "Há mais de uma tarefa ativa para a prova "
                + scope
                + " da revisão #"
                + review.getId()
                + ".",
            owner,
            null);
      if (!same.isEmpty()) {
        var t = same.getFirst();
        if (proofs.delivered(t)) continue;
        if ("PENDING".equals(t.getStatus())) {
          var refreshed = (ObjectNode) proofs.read(t.getReviewEvidenceInputJson());
          String before = refreshed.toString();
          completeInputs(refreshed, run, matrix, current.get().productSlug(), controls, review);
          if (!before.equals(refreshed.toString())) {
            t.setReviewEvidenceInputJson(refreshed.toString());
            tasks.save(t);
          }
        }
        String detail =
            "Tarefa #"
                + t.getId()
                + " · "
                + group.getValue().getFirst().path("criterion").asText()
                + ". ";
        if ("BLOCKED".equals(t.getStatus())
            || ("PENDING".equals(t.getStatus()) && t.getBlockerAction() != null))
          return new Progress(
              "BLOCKED",
              detail + Objects.toString(t.getBlockerAction(), t.getExecutionError()),
              owner,
              null);
        return new Progress(
            "WAITING_ACTIVITY",
            detail
                + ("PENDING".equals(t.getStatus())
                    ? "Aguardando recebimento por "
                    : "Em execução por ")
                + owner
                + ".",
            owner,
            null);
      }
      String activity = controls ? TECH : VISUAL;
      var spec =
          json.createObjectNode()
              .put("contractVersion", "PDE_REVIEW_EVIDENCE_WORK_V1")
              .put("scope", scope)
              .put("reviewId", review.getId())
              .put("reviewSha256", CatalogoVivoService.sha256(review.getResultJson()))
              .put("sourceReference", run.getSourceReference())
              .put("productId", run.getProductId())
              .put("runId", run.getId())
              .put("cycleId", run.getLearningCycleId())
              .put("parentProcessId", run.getProcessDefinitionId())
              .put("technicalTaskId", technical.get().getId())
              .put("prototypeVersion", result.path("prototypeVersion").asText());
      priorReceipt(prior, scope, group.getValue())
          .ifPresent(
              receipt -> {
                spec.put("previousProofTaskId", receipt.path("taskId").asLong());
                if (receipt.has("packageSha256"))
                  spec.set("previousPackageSha256", receipt.path("packageSha256"));
                if (receipt.has("localControls"))
                  spec.set("previousControlProof", receipt.path("localControls"));
              });
      var implementation = current.get().pdeContext().at("/privatePrototypeAcceptance/image");
      if (implementation.isTextual()) spec.set("implementationImage", implementation);
      spec.set("gaps", json.valueToTree(group.getValue()));
      spec.set("requiredScopes", json.valueToTree(groups.keySet()));
      if (!controls) {
        BigDecimal estimate =
            history.stream()
                .filter(t -> Objects.equals(t.getProcessActivityId(), VISUAL))
                .map(AgentTask::getEstimatedCostUsd)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        spec.put("estimatedCostUsd", estimate);
        String reason = budget.forEstimate(run, () -> estimate);
        if (reason != null)
          return new Progress(
              "WAITING_INPUT",
              reason
                  + " Próxima prova de Psique: "
                  + group.getValue().getFirst().path("criterion").asText()
                  + ".",
              "Responsável financeiro",
              null);
        String specialty = group.getValue().getFirst().path("specialtyCode").asText();
        spec.put("specialtyCode", specialty);
      }
      completeInputs(spec, run, matrix, current.get().productSlug(), controls, review);
      var service = dispatch.getObject();
      var legacy =
          children.stream()
              .filter(
                  t ->
                      t.isExceptional()
                          && t.getProcessDefinition() == null
                          && "PENDING".equals(t.getStatus())
                          && t.getReceivedAt() == null
                          && t.getRequestedByAgent() != null
                          && Objects.equals(
                              t.getRequestedByAgent().getId(), review.getAssignedAgent().getId())
                          && agent.equals(t.getAssignedAgent().getAgentKey()))
              .findFirst();
      String label = owner + " · " + group.getValue().getFirst().path("criterion").asText();
      AgentTask work;
      if (legacy.isPresent()) {
        work = legacy.get();
        work.setSourceReference(run.getSourceReference());
        service.bindProcess(work.getId(), new BindAgentTaskProcessRequest(child.getId(), activity));
      } else {
        var created =
            service.createByAgent(
                new CreateAgentTaskByAgentRequest(
                    "meta-ad-approver",
                    agent,
                    "Complementar revisão #"
                        + review.getId()
                        + " · "
                        + group.getValue().getFirst().path("specialtyCode").asText(),
                    label
                        + " · "
                        + group.getValue().getFirst().path("acceptanceCriterion").asText(),
                    "NORMAL",
                    run.getSourceReference(),
                    child.getId(),
                    activity,
                    false,
                    null));
        work = tasks.findById(created.id()).orElseThrow();
      }
      work.setReviewEvidenceParentId(review.getId());
      work.setReviewEvidenceInputJson(spec.toString());
      tasks.save(work);
      return new Progress(
          "WAITING_ACTIVITY",
          label + " · tarefa #" + work.getId() + " disponível para o executor.",
          owner,
          null);
    }
    var returned =
        proofs.assemble(review.getId(), review.getResultJson(), run.getSourceReference());
    return returned
        .map(
            r ->
                new Progress(
                    "RUNNING",
                    "Provas entregues à revisão independente de Têmis.",
                    "Têmis",
                    r.path("reportSha256").asText()))
        .orElseGet(
            () ->
                new Progress(
                    "BLOCKED",
                    "As provas entregues não cobrem o plano da revisão #"
                        + review.getId()
                        + ". Confira as tarefas vinculadas.",
                    "Têmis",
                    null));
  }

  /**
   * Preenche apenas a entrada ausente, permitindo que uma prova publicada depois libere a mesma
   * tarefa.
   */
  private void completeInputs(
      ObjectNode spec,
      ProcessRun run,
      JsonNode matrix,
      String productSlug,
      boolean controls,
      AgentTask review) {
    if (controls && !spec.has("controlReceiptSha256") && !spec.has("operationalControlEvidence")) {
      var catalog =
          operational
              .resolve(productSlug, spec.path("prototypeVersion").asText())
              .filter(
                  report ->
                      report.at("/reviewReevaluation/blockedTaskId").asLong(-1) == review.getId()
                          && report
                              .at("/reviewReevaluation/blockedResultSha256")
                              .equals(spec.path("reviewSha256"))
                          && report
                              .at("/reviewReevaluation/sourceReference")
                              .equals(spec.path("sourceReference")));
      if (catalog.isPresent() && !catalog.get().equals(spec.path("previousControlProof"))) {
        spec.set("operationalControlEvidence", catalog.get());
      } else if ("PDE_PRIVATE_KIT_FIXTURES_V1".equals(matrix.path("fixtureContract").asText())
          && (!spec.has("previousControlProof")
              || !proofs.sameTestedControls(spec.path("previousControlProof")))) {
        var observed = kits.terminals(run, matrix);
        if (!observed.isEmpty()) {
          spec.set("technicalObservations", observed);
          spec.put("controlReceiptSha256", proofs.controlReceiptSha256());
        }
      }
    } else if (!controls && !spec.has("packageSha256")) {
      if ("PDE_PRIVATE_KIT_FIXTURES_V1".equals(matrix.path("fixtureContract").asText()))
        kits.original(
                run, spec.path("prototypeVersion").asText(), spec.path("specialtyCode").asText())
            .filter(
                original ->
                    !original.path("packageSha256").equals(spec.path("previousPackageSha256")))
            .ifPresent(spec::setAll);
      else if (!spec.has("previousProofTaskId")
          && "ALL".equals(spec.path("specialtyCode").asText())
          && "APPROVED".equals(matrix.path("decision").asText())
          && !matrix.path("scenarios").isEmpty()) spec.put("repeatAcceptedScenario", "ADHERENT");
    }
  }

  /**
   * Reconhece a repetição de escopo e critério já inspecionados para evitar inferência sem entrada
   * nova.
   */
  private Optional<JsonNode> priorReceipt(JsonNode previous, String scope, List<JsonNode> gaps) {
    for (var receipt : previous.path("receipts")) {
      if (!scope.equals(receipt.path("scope").asText())) continue;
      var recorded = new java.util.HashSet<String>();
      for (var gap : receipt.path("criteria")) recorded.add(criterionIdentity(gap));
      if (gaps.stream().allMatch(gap -> recorded.contains(criterionIdentity(gap))))
        return Optional.of(receipt);
    }
    return Optional.empty();
  }

  /** Identifica o critério funcional sem criar uma cobrança para mera reformulação do motivo. */
  private String criterionIdentity(JsonNode gap) {
    return (gap.path("check").asText()
            + "/"
            + gap.path("specialtyCode").asText()
            + "/"
            + gap.path("criterion").asText())
        .trim()
        .toLowerCase(Locale.ROOT);
  }
}
