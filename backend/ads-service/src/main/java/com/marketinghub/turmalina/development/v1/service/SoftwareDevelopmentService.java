package com.marketinghub.turmalina.development.v1.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.marketinghub.agenttask.*;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.businessprocess.automation.v1.service.ProcessRunContext;
import com.marketinghub.product.valuedelivery.v1.service.ProductValueContract;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import com.marketinghub.repository.jpa.businessprocess.BusinessProcessDefinitionRepository;
import com.marketinghub.repository.jpa.processautomation.ProcessRunRepository;
import com.marketinghub.repository.jpa.product.ProductRepository;
import com.marketinghub.repository.jpa.turmalina.SoftwareDevelopmentRepository;
import com.marketinghub.turmalina.development.v1.SoftwareDevelopment;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Coordena a construção privada a partir do aceite no Processo 3 e preserva cada entrega no mesmo
 * contexto.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SoftwareDevelopmentService implements AgentTaskCompletionHook {
  public static final String PROCESS = "turmalina-software-development-v1";
  private static final String PARENT = "pde-construction-approval";
  private static final String TYPE = "AI_PWA_CONSULTANT_PRODUCT";
  private static final Set<String> CLOSED = Set.of("CLOSED", "ERROR", "PAUSED", "PAUSING");
  private static final Map<String, String> SCENARIOS =
      Map.of("psiqueAdherent", "ADHERENT", "psiqueRecovery", "RECOVERY", "psiqueSafety", "SAFETY");
  private final SoftwareDevelopmentRepository builds;
  private final ProcessRunRepository runs;
  private final BusinessProcessDefinitionRepository processes;
  private final ProductRepository products;
  private final AgentTaskRepository tasks;
  private final ObjectProvider<
          com.marketinghub.businessprocess.automation.v1.service.ProcessRunService>
      engine;
  private final com.marketinghub.repository.jpa.businessprocess
          .BusinessProcessActivityDefinitionRepository
      definitions;
  private final com.marketinghub.repository.jpa.agenttask.BusinessProcessActivityInstanceRepository
      instances;
  private final ObjectProvider<AgentTaskService> dispatch;
  private final ObjectProvider<ProcessRunContext> contexts;
  private final com.marketinghub.businessprocess.automation.v1.service.ProcessRunCorrectionBudget
      budget;
  private final PrivateSoftwareReleases releases;
  private final ObjectMapper json;

  /**
   * Inicia a construção no mesmo commit do aceite quando a especificação provém de uma execução
   * corrente.
   */
  public void accepted(AgentTask task, JsonNode spec, JsonNode baseline) {
    long productId = baseline.path("productId").asLong();
    if (!TYPE.equals(baseline.path("productTypeCode").asText()) || productId <= 0) return;
    var candidates =
        runs.findByProductIdAndProcessDefinitionIdAndSourceReference(
            productId, task.getProcessDefinition().getId(), task.getSourceReference());
    if (candidates.size() == 1
        && applicable(candidates.getFirst())
        && !CLOSED.contains(candidates.getFirst().getStatus())
        && !"COMPLETED".equals(candidates.getFirst().getStatus()))
      open(candidates.getFirst(), task, spec, "PROTOTYPE", null, null);
  }

  /** Abre a retomada explícita de especificação anterior, protegendo STOP, ciclo e unicidade. */
  @Transactional
  public View begin(long productId, long runId, Long approvedPrototype) {
    products.findLockedById(productId).orElseThrow();
    ProcessRun run = parent(productId, runId);
    require(
        !Boolean.FALSE.equals(
            products.findById(productId).orElseThrow().getAutomaticExecutionEnabled()),
        "O produto está em STOP.");
    require(
        !CLOSED.contains(run.getStatus())
            && (approvedPrototype != null || !"COMPLETED".equals(run.getStatus())),
        "A execução não está aberta para esta construção.");
    String blocker = contexts.getObject().dispatchBlockReason(run);
    require(blocker == null, blocker);
    AgentTask accepted = specification(run);
    require(accepted != null, "Dédalo aguarda uma especificação aceita nesta execução.");
    JsonNode spec = parse(accepted.getResultJson()).path("valueSpecification");
    JsonNode baseline = parse(accepted.getProductBigIdeaJson()).path("valueDeliveryBaseline");
    ProductValueContract.specification(baseline, spec);
    if (approvedPrototype == null) open(run, accepted, spec, "PROTOTYPE", null, null);
    else {
      var base =
          builds
              .findById(approvedPrototype)
              .orElseThrow(() -> conflict("Protótipo de origem não encontrado."));
      require(
          base.getParentRunId().equals(run.getId())
              && base.getSpecificationTaskId().equals(accepted.getId())
              && "PROTOTYPE".equals(base.getMode())
              && "DELIVERED".equals(base.getStage()),
          "O protótipo precisa pertencer à mesma execução e especificação.");
      if (builds.findByParentRunIdOrderByIdDesc(runId).stream()
          .anyMatch(
              b -> "FINAL".equals(b.getMode()) && base.getId().equals(b.getPrototypeBuildId())))
        return view(productId, runId);
      var approvals = approvals(run, base);
      require(
          approvals.size() == SCENARIOS.size(),
          "A versão final aguarda a aprovação independente de Psique nos três cenários desta compilação.");
      var decision =
          json.createObjectNode()
              .put("decision", "PREPARE_FINAL")
              .put("decidedAt", Instant.now().toString())
              .put("prototypeBuildId", base.getId());
      decision.set("independentReviews", json.valueToTree(approvals));
      decision.set("approvedPrototype", parse(base.getDeliveryJson()));
      var previousSource = sources(productId, runId, base.getId());
      decision.set(
          "prototypeSources",
          previousSource.isArray()
              ? releases.approvedSources(parse(base.getDeliveryJson()))
              : previousSource);
      open(run, accepted, spec, "FINAL", base, decision);
    }
    return view(productId, runId);
  }

  /**
   * Persiste a mesma ordem para callbacks repetidos sem compartilhar entregas entre especificações.
   */
  private SoftwareDevelopment open(
      ProcessRun run,
      AgentTask task,
      JsonNode spec,
      String mode,
      SoftwareDevelopment base,
      JsonNode decision) {
    products.findLockedById(run.getProductId()).orElseThrow();
    var existing =
        builds.findByParentRunIdOrderByIdDesc(run.getId()).stream()
            .filter(
                b -> mode.equals(b.getMode()) && task.getId().equals(b.getSpecificationTaskId()))
            .findFirst();
    if (existing.isPresent()) return existing.get();
    var order = new SoftwareDevelopment();
    order.setParentRunId(run.getId());
    order.setSpecificationTaskId(task.getId());
    order.setSpecificationSha256(ProductValueContract.hash(spec));
    order.setMode(mode);
    order.setPrototypeBuildId(base == null ? null : base.getId());
    order.setDecisionJson(decision == null ? null : decision.toString());
    order.setStage("QUEUED");
    order.setReason("Dédalo recebeu a especificação para construir o software privado.");
    order.setCreatedAt(Instant.now());
    order.setChildRunId(engine.getObject().attachSoftwareChild(run, child().getId(), mode));
    return builds.saveAndFlush(order);
  }

  /**
   * Avança a ordem sob o lock do processo; o executor nunca decide a próxima etapa nem autoriza
   * publicação.
   */
  public String pending(ProcessRun run) {
    var orders = builds.findByParentRunIdOrderByIdDesc(run.getId());
    if (orders.isEmpty()) {
      if (!applicable(run)) return null;
      var spec = specification(run);
      if (spec == null) return null;
      // Execuções anteriores entram somente pelo comando explícito na tela do produto.
      var child = child();
      if (run.getCreatedAt().isBefore(child.getPublishedAt())
          && (spec.getDeliveredAt() == null
              || spec.getDeliveredAt().isBefore(child.getPublishedAt()))) return null;
      orders =
          List.of(
              open(
                  run,
                  spec,
                  parse(spec.getResultJson()).path("valueSpecification"),
                  "PROTOTYPE",
                  null,
                  null));
    }
    var order = orders.getFirst();
    if ("DELIVERED".equals(order.getStage())) return null;
    return order.getReason();
  }

  /** Reconcilia a chamada filha isolada; somente o despachante do processo chama este método. */
  public SoftwareDevelopment advanceChild(ProcessRun run, ProcessRun childRun) {
    var order = builds.findFirstByChildRunIdOrderByIdDesc(childRun.getId()).orElseThrow();
    require(
        order.getParentRunId().equals(run.getId())
            && childRun.getProductId().equals(run.getProductId())
            && Objects.equals(childRun.getSourceReference(), run.getSourceReference())
            && Objects.equals(childRun.getLearningCycleId(), run.getLearningCycleId())
            && Objects.equals(childRun.getChainDefinitionId(), run.getChainDefinitionId()),
        "A chamada do subprocesso divergiu da ordem.");
    if ("DELIVERED".equals(order.getStage())) return order;
    var source = specification(run);
    if (source == null || !source.getId().equals(order.getSpecificationTaskId())) {
      order.setReason("Dédalo aguarda o aceite da especificação vigente desta execução.");
      return order;
    }
    if (order.getDevelopmentTaskId() == null) {
      var receipt = candidate(run, order);
      if (receipt.isEmpty()) {
        var childId = child().getId();
        String blocker =
            budget.forEstimate(
                run,
                () ->
                    tasks
                        .findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
                            childId, run.getSourceReference())
                        .stream()
                        .filter(t -> "implementSoftware".equals(t.getProcessActivityId()))
                        .map(AgentTask::getEstimatedCostUsd)
                        .filter(Objects::nonNull)
                        .max(java.math.BigDecimal::compareTo)
                        .orElse(java.math.BigDecimal.ZERO));
        if (blocker != null) {
          order.setReason(blocker);
          return order;
        }
      } else order.setReusedReceiptSha256(receipt.get().path("receiptSha256").asText());
      var task =
          dispatch
              .getObject()
              .createByHuman(
                  new CreateAgentTaskRequest(
                      "landing-generator",
                      "Processo 3 · desenvolvimento de software",
                      "Desenvolver "
                          + ("FINAL".equals(order.getMode()) ? "versão final" : "protótipo privado")
                          + " · ordem #"
                          + order.getId(),
                      "Implementar e testar a especificação #"
                          + source.getId()
                          + " da execução #"
                          + run.getId()
                          + ". O resultado precisa de código, testes e uma candidata privada que Psique consiga utilizar.",
                      "HIGH",
                      run.getSourceReference(),
                      child().getId(),
                      "implementSoftware",
                      false,
                      null));
      order.setDevelopmentTaskId(task.id());
      order.setStage("DEVELOPING");
      order.setReason("Dédalo está com a tarefa #" + task.id() + " de implementação e testes.");
    }
    if ("AWAITING_RELEASE".equals(order.getStage())
        && (order.getCheckedAt() == null
            || order.getCheckedAt().isBefore(Instant.now().minusSeconds(60)))) {
      order.setCheckedAt(Instant.now());
      var candidate = candidate(run, order);
      if (candidate.isPresent()
          && (order.getReusedReceiptSha256() == null
              || order
                  .getReusedReceiptSha256()
                  .equals(candidate.get().path("receiptSha256").asText()))) {
        ObjectNode proof;
        try {
          var proposal = tasks.findById(order.getDevelopmentTaskId()).orElseThrow();
          if (!"COMPLETED".equals(proposal.getStatus())) return order;
          if (order.getReusedReceiptSha256() == null
              && !matchesSource(parse(proposal.getResultJson()), candidate.get())) {
            order.setReason(
                "A candidata testada precisa incluir as fontes e os testes da tarefa #"
                    + proposal.getId()
                    + ".");
            return order;
          }
          if ("FINAL".equals(order.getMode())
              && !coversFinal(
                  parse(source.getResultJson()).path("valueSpecification"), candidate.get())) {
            order.setReason(
                "A versão final aguarda prova executada de cada critério da especificação, inclusive os itens antes adiados.");
            return order;
          }
          proof = releases.published(candidate.get());
        } catch (org.springframework.web.client.RestClientException | IllegalStateException ex) {
          log.warn(
              "Entrega privada pendente buildId={} runId={} url={}",
              order.getId(),
              run.getId(),
              candidate.get().path("privateUrl"),
              ex);
          order.setReason(
              "Dédalo aguarda a publicação privada da compilação testada e a conferência da sua versão no destino.");
          return order;
        }
        proof.put("developmentId", order.getId());
        proof.put("childRunId", childRun.getId());
        proof.put("parentRunId", run.getId());
        proof.put("chainId", run.getChainDefinitionId());
        proof.put("cycleId", run.getLearningCycleId());
        proof.put("sourceReference", run.getSourceReference());
        proof.put("productId", run.getProductId());
        proof.put("specificationTaskId", source.getId());
        proof.put("developmentTaskId", order.getDevelopmentTaskId());
        order.setDeliveryJson(proof.toString());
        order.setStage("DELIVERED");
        order.setDeliveredAt(Instant.now());
        order.setReason(
            "Dédalo entregou a compilação privada para avaliação independente de Psique.");
        recordDelivery(order, childRun, proof);
        return order;
      }
    }
    if ("DEVELOPING".equals(order.getStage()) && order.getDevelopmentTaskId() != null) {
      tasks
          .findById(order.getDevelopmentTaskId())
          .filter(t -> Set.of("BLOCKED", "FAILED", "CANCELLED").contains(t.getStatus()))
          .ifPresent(
              t ->
                  order.setReason(
                      "A tarefa #"
                          + t.getId()
                          + " de Dédalo precisa de correção. "
                          + (t.getExecutionError() == null
                              ? "Consulte as evidências da tarefa."
                              : AgentTaskResultView.businessReason(t.getExecutionError()))));
    }
    return order;
  }

  /** Grava a ocorrência da entrega privada com a prova que encerrou a chamada de Dédalo. */
  private void recordDelivery(SoftwareDevelopment order, ProcessRun run, ObjectNode proof) {
    var def =
        definitions
            .findByProcessDefinitionIdAndActivityId(run.getProcessDefinitionId(), "privateDelivery")
            .orElseThrow();
    var prior =
        instances.findTopByActivityDefinitionIdAndSourceReferenceOrderByOccurrenceNumberDesc(
            def.getId(), run.getSourceReference());
    var instance = new BusinessProcessActivityInstance();
    var now = Instant.now();
    instance.setActivityDefinition(def);
    instance.setSourceReference(run.getSourceReference());
    instance.setOccurrenceNumber(prior.map(i -> i.getOccurrenceNumber() + 1).orElse(1));
    instance.setStatus("COMPLETED");
    instance.setObjectiveAchieved(true);
    instance.setEnteredAt(order.getCreatedAt());
    instance.setExitedAt(now);
    instance.setCreatedAt(now);
    instance.setUpdatedAt(now);
    instance.setKnownCostUsd(java.math.BigDecimal.ZERO);
    instance.setCostCoverage("COMPLETE");
    instance.setEvidenceQuality("DIRECT");
    instance.setObjectiveEvidenceJson(proof.toString());
    instances.save(instance);
  }

  /** Resolve a receita do mesmo produto e, na versão final, da mesma compilação aprovada. */
  private Optional<ObjectNode> candidate(ProcessRun run, SoftwareDevelopment order) {
    String base =
        parse(order.getDecisionJson()).path("approvedPrototype").path("sourceSha256").asText("");
    return releases.find(
        products.findById(run.getProductId()).orElseThrow().getSlug(),
        order.getSpecificationSha256(),
        order.getMode(),
        base);
  }

  /** Disponibiliza os arquivos da tarefa confirmada para revisão e integração no repositório. */
  @Transactional(readOnly = true)
  public JsonNode sources(long productId, long runId, long buildId) {
    parent(productId, runId);
    var build =
        builds
            .findById(buildId)
            .filter(b -> b.getParentRunId().equals(runId))
            .orElseThrow(() -> conflict("Construção de outra execução."));
    require(build.getDevelopmentTaskId() != null, "Dédalo ainda não entregou fontes.");
    var task = tasks.findById(build.getDevelopmentTaskId()).orElseThrow();
    require(
        "COMPLETED".equals(task.getStatus()), "A tarefa de implementação ainda está em andamento.");
    var source = parse(task.getResultJson());
    if ("SOURCE_PROPOSAL".equals(source.path("kind").asText())) return source;
    return parse(build.getDeliveryJson()).path("sourceFiles");
  }

  /**
   * Entrega ao executor o escopo aceito, as fontes anteriores e a compilação reutilizável quando
   * exata.
   */
  public JsonNode job(AgentTask task) {
    var order =
        builds
            .findByDevelopmentTaskId(task.getId())
            .orElseThrow(
                () -> conflict("A tarefa não possui ordem de desenvolvimento no Processo 3."));
    var run = runs.findById(order.getParentRunId()).orElseThrow();
    var source = tasks.findById(order.getSpecificationTaskId()).orElseThrow();
    var spec = parse(source.getResultJson()).path("valueSpecification");
    require(
        order.getSpecificationSha256().equals(ProductValueContract.hash(spec))
            && run.getSourceReference().equals(task.getSourceReference()),
        "A especificação da ordem divergiu.");
    ObjectNode data =
        json.createObjectNode()
            .put("buildId", order.getId())
            .put("parentRunId", run.getId())
            .put("productId", run.getProductId())
            .put("sourceReference", run.getSourceReference())
            .put("mode", order.getMode())
            .put("specificationSha256", order.getSpecificationSha256());
    data.set("specification", spec);
    data.set("baseline", parse(source.getProductBigIdeaJson()).path("valueDeliveryBaseline"));
    if (order.getPrototypeBuildId() != null) {
      data.set("finalDecision", parse(order.getDecisionJson()));
    }
    if (order.getReusedReceiptSha256() != null) {
      var receipt =
          candidate(run, order)
              .filter(r -> order.getReusedReceiptSha256().equals(r.path("receiptSha256").asText()))
              .orElseThrow(
                  () ->
                      conflict(
                          "A compilação reservada mudou. A recuperação exige o recibo original."));
      data.set("testedRelease", receipt);
    }
    return data;
  }

  /** Reconhece exclusivamente o callback da implementação atribuída a Dédalo. */
  @Override
  public boolean supports(AgentTask task) {
    return task.getProcessDefinition() != null
        && PROCESS.equals(task.getProcessDefinition().getProcessCode())
        && "implementSoftware".equals(task.getProcessActivityId());
  }

  /**
   * Preserva a fonte ou a compilação recuperada sem transformar retorno do autor em aprovação
   * privada.
   */
  @Override
  public CompletionDisposition apply(AgentTask task, CompleteAgentTaskRequest request) {
    JsonNode result = parse(request.resultJson());
    var input = job(task);
    require(
        "landing-generator".equals(task.getAssignedAgent().getAgentKey())
            && "READY".equals(result.path("decision").asText())
            && input.path("buildId").asLong() > 0
            && result.path("buildId").isIntegralNumber()
            && input.path("buildId").asLong() == result.path("buildId").asLong()
            && input.path("specificationSha256").equals(result.path("specificationSha256")),
        "O resultado de Dédalo não pertence à ordem e à especificação aceitas.");
    if ("REUSE_TESTED_RELEASE".equals(result.path("kind").asText())) {
      require(
          input.has("testedRelease")
              && input.at("/testedRelease/receiptSha256").equals(result.path("receiptSha256")),
          "A compilação reutilizada não corresponde ao recibo versionado.");
    } else {
      require(
          !input.has("testedRelease")
              && "SOURCE_PROPOSAL".equals(result.path("kind").asText())
              && sourceFiles(result.path("sourceFiles"))
              && sourceFiles(result.path("testFiles"))
              && distinctPaths(result),
          "Entregue os arquivos de implementação e seus testes para revisão no repositório.");
    }
    var order = builds.findByDevelopmentTaskId(task.getId()).orElseThrow();
    if (!"DELIVERED".equals(order.getStage())) {
      order.setStage("AWAITING_RELEASE");
      order.setReason(
          "Dédalo aguarda a integração da fonte e dos testes da tarefa #"
              + task.getId()
              + " e a confirmação da candidata privada.");
    }
    return CompletionDisposition.COMPLETE;
  }

  /**
   * Exige que cada critério original, inclusive o adiado no protótipo, aponte para um cenário
   * executado da versão final.
   */
  private boolean coversFinal(JsonNode spec, JsonNode release) {
    var tested = new HashSet<String>();
    for (var scenario : release.path("scenarios"))
      if ("PASS".equals(scenario.path("status").asText()) && !scenario.path("observed").isEmpty())
        tested.add(scenario.path("scenario").asText());
    for (var story : spec.path("stories"))
      for (var criterion : story.path("criteria")) {
        boolean found = false;
        for (var row : release.path("coverage"))
          if (story.path("id").equals(row.path("storyId"))
              && criterion.path("id").equals(row.path("criterionId"))
              && tested.contains(row.path("scenario").asText())) {
            found = true;
            break;
          }
        if (!found) return false;
      }
    return !spec.path("stories").isEmpty()
        && release.path("openRequirements").isArray()
        && release.path("openRequirements").isEmpty();
  }

  /** Impede que fonte e teste reivindiquem o mesmo arquivo ao materializar a proposta. */
  private boolean distinctPaths(JsonNode result) {
    var paths = new HashSet<String>();
    for (String group : List.of("sourceFiles", "testFiles"))
      for (var file : result.path(group)) if (!paths.add(file.path("path").asText())) return false;
    return true;
  }

  /** Confere os bytes propostos na tarefa com as fontes versionadas da candidata testada. */
  private boolean matchesSource(JsonNode result, JsonNode candidate) {
    for (String group : List.of("sourceFiles", "testFiles")) {
      if (!sourceFiles(result.path(group))) return false;
      for (var file : result.path(group)) {
        String digest =
            PrivateSoftwareReleases.sha(
                file.path("content").textValue().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if (!java.util.stream.StreamSupport.stream(
                candidate.path("sourceFiles").spliterator(), false)
            .anyMatch(
                item ->
                    file.path("path").equals(item.path("path"))
                        && digest.equals(item.path("sha256").asText()))) return false;
      }
    }
    return true;
  }

  /** Exige arquivos relativos e distintos com conteúdo, sem executar código recebido do agente. */
  private boolean sourceFiles(JsonNode files) {
    if (!files.isArray() || files.isEmpty() || files.size() > 40) return false;
    Set<String> paths = new HashSet<>();
    for (var file : files) {
      String path = file.path("path").asText();
      if (!path.matches("[A-Za-z0-9_-][A-Za-z0-9_./-]{0,199}")
          || Arrays.asList(path.split("/", -1)).stream()
              .anyMatch(p -> p.isEmpty() || p.startsWith("."))
          || !paths.add(path)
          || !file.path("content").isTextual()
          || file.path("content").asText().isBlank()
          || file.path("content").asText().length() > 512000) return false;
    }
    return true;
  }

  /** Disponibiliza somente o artefato vinculado à especificação para as revisões da execução. */
  public Optional<ObjectNode> reviewDelivery(AgentTask source, boolean requireReady) {
    var orders = builds.findBySpecificationTaskIdOrderByIdDesc(source.getId());
    if (orders.isEmpty()) return Optional.empty();
    var order = orders.getFirst();
    if (!"DELIVERED".equals(order.getStage())) {
      if (requireReady) throw new IllegalArgumentException(order.getReason());
      return Optional.of(
          json.createObjectNode().put("stage", order.getStage()).put("reason", order.getReason()));
    }
    return Optional.of((ObjectNode) parse(order.getDeliveryJson()));
  }

  /**
   * Consulta sem efeitos a construção, suas provas, a elegibilidade da decisão e a identidade do
   * subprocesso.
   */
  @Transactional(readOnly = true)
  public View view(long productId, long runId) {
    ProcessRun run =
        runs.findById(runId).filter(r -> r.getProductId().equals(productId)).orElseThrow();
    if (!applicable(run)) return new View(false, null, List.of(), null, false);
    var source = specification(run);
    var orders = builds.findByParentRunIdOrderByIdDesc(runId);
    var current =
        orders.stream()
            .filter(o -> source != null && o.getSpecificationTaskId().equals(source.getId()))
            .findFirst()
            .orElse(null);
    boolean canFinal =
        !CLOSED.contains(run.getStatus())
            && !Boolean.FALSE.equals(
                products.findById(productId).orElseThrow().getAutomaticExecutionEnabled())
            && current != null
            && "PROTOTYPE".equals(current.getMode())
            && "DELIVERED".equals(current.getStage())
            && approvals(run, current).size() == SCENARIOS.size();
    return new View(
        true,
        child().getId(),
        orders.stream()
            .map(
                o ->
                    new Item(
                        o.getId(),
                        o.getChildRunId(),
                        o.getMode(),
                        o.getStage(),
                        o.getReason(),
                        o.getSpecificationTaskId(),
                        o.getDevelopmentTaskId(),
                        o.getPrototypeBuildId(),
                        parse(o.getDeliveryJson())))
            .toList(),
        source == null ? null : source.getId(),
        canFinal);
  }

  /**
   * Exige as três decisões mais recentes de Psique referentes a este artefato, no mesmo contexto.
   */
  private Map<String, Long> approvals(ProcessRun run, SoftwareDevelopment base) {
    Map<String, Long> result = new TreeMap<>();
    var proof = parse(base.getDeliveryJson());
    String reference = reference(proof);
    for (var task : history(run)) {
      String activity = task.getProcessActivityId();
      if (activity == null || !SCENARIOS.containsKey(activity)) continue;
      result.remove(activity);
      var review = parse(task.getResultJson());
      if ("COMPLETED".equals(task.getStatus())
          && "customer-agent".equals(task.getAssignedAgent().getAgentKey())
          && "MODEL".equals(task.getExecutionMode())
          && "PDE_PSIQUE_AGENT_SCENARIO_V1".equals(review.path("contractVersion").asText())
          && "APPROVED".equals(review.path("decision").asText())
          && SCENARIOS.get(activity).equals(review.path("scenarioCode").asText())
          && proof.path("productId").asLong() == review.path("productId").asLong()
          && proof.path("sourceReference").equals(review.path("sourceReference"))
          && proof.path("prototypeVersion").equals(review.path("prototypeVersion"))
          && review.path("evidence").isArray()
          && java.util.stream.StreamSupport.stream(review.path("evidence").spliterator(), false)
              .anyMatch(v -> v.isTextual() && reference.equals(v.asText())))
        result.put(activity, task.getId());
    }
    return result;
  }

  /**
   * Identifica a entrega imutável da execução, inclusive quando o nome público da candidata é
   * estável.
   */
  public static String reference(JsonNode proof) {
    return "VALUE_DELIVERY:"
        + proof.path("specificationSha256").asText()
        + ":"
        + ProductValueContract.hash(proof);
  }

  /** Confere processo, tipo cadastrado e produto da execução. */
  private ProcessRun parent(long productId, long runId) {
    var run = runs.findById(runId).orElseThrow(() -> conflict("Execução não encontrada."));
    require(
        run.getProductId().equals(productId) && applicable(run),
        "A execução não pertence ao Processo 3 deste produto Turmalina.");
    return run;
  }

  /** Aplica o desenvolvimento somente ao Processo 3 compatível e ao tipo cadastrado. */
  private boolean applicable(ProcessRun run) {
    var process = processes.findById(run.getProcessDefinitionId()).orElseThrow();
    if (!PARENT.equals(process.getProcessCode())
        || !ProductValueContract.VERSION.equals(
            parse(process.getDiagramJson()).path("productValueDeliveryContract").asText()))
      return false;
    var type = products.findById(run.getProductId()).orElseThrow().getProductTypeDefinition();
    return type != null && TYPE.equals(type.getCode());
  }

  /** Obtém a definição exata do subprocesso publicado. */
  private com.marketinghub.businessprocess.BusinessProcessDefinition child() {
    return processes
        .findByProcessCodeAndVersionNumber(PROCESS, 1)
        .filter(p -> "PUBLISHED".equals(p.getStatus()))
        .orElseThrow(() -> conflict("Subprocesso de desenvolvimento indisponível."));
  }

  /** Seleciona a última especificação, inclusive se a tentativa mais recente bloqueou. */
  private AgentTask specification(ProcessRun run) {
    return history(run).stream()
        .filter(t -> "journey".equals(t.getProcessActivityId()))
        .reduce((a, b) -> b)
        .filter(
            t ->
                "COMPLETED".equals(t.getStatus())
                    && parse(t.getProductBigIdeaJson())
                            .at("/valueDeliveryBaseline/productId")
                            .asLong()
                        == run.getProductId()
                    && run.getSourceReference()
                        .equals(
                            parse(t.getProductBigIdeaJson())
                                .at("/valueDeliveryBaseline/sourceReference")
                                .asText()))
        .orElse(null);
  }

  /** Restringe as fontes às tarefas do processo fixado e da mesma referência. */
  private List<AgentTask> history(ProcessRun run) {
    return tasks.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
        run.getProcessDefinitionId(), run.getSourceReference());
  }

  /** Lê dados persistidos sem fabricar campos ausentes. */
  private JsonNode parse(String raw) {
    if (raw == null || raw.isBlank()) return json.createObjectNode();
    try {
      return json.readTree(raw);
    } catch (java.io.IOException ex) {
      log.error("JSON de desenvolvimento de software inválido", ex);
      throw new IllegalArgumentException("Registro de desenvolvimento inválido.", ex);
    }
  }

  /** Converte violação de escopo ou decisão ausente em motivo funcional. */
  private static void require(boolean condition, String reason) {
    if (!condition) throw conflict(reason);
  }

  /** Produz resposta de conflito para o comando administrativo. */
  private static ResponseStatusException conflict(String reason) {
    return new ResponseStatusException(HttpStatus.CONFLICT, reason);
  }

  /** Projeta as iterações da mesma execução e seus comandos disponíveis. */
  public record View(
      boolean applicable,
      Long subprocessId,
      List<Item> builds,
      Long specificationTaskId,
      boolean canPrepareFinal) {}

  /** Entrega o vínculo entre ordem, trabalho de Dédalo e prova privada consumida por Psique. */
  public record Item(
      long id,
      long childRunId,
      String mode,
      String stage,
      String reason,
      long specificationTaskId,
      Long developmentTaskId,
      Long prototypeBuildId,
      JsonNode proof) {}
}
