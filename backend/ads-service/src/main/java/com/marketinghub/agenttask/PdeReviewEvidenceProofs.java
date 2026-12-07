package com.marketinghub.agenttask;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.marketinghub.catalogovivo.v1.service.CatalogoVivoService;
import com.marketinghub.product.valuedelivery.v1.service.ProductValueContract;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Confere cada entrega e reúne somente as provas da mesma devolução de Têmis. */
@Component
@RequiredArgsConstructor
@Slf4j
public class PdeReviewEvidenceProofs implements AgentTaskCompletionHook {
  public static final String PROCESS = "pde-review-evidence-v1";
  static final String REVIEW = "commercialIntegrityReview";
  static final String TECH = "collectControls";
  static final String VISUAL = "psiqueAdherent";
  private final AgentTaskRepository tasks;
  private final ObjectMapper json;

  /** Reconhece o subprocesso pelo contrato publicado. */
  @Override
  public boolean supports(AgentTask task) {
    return task.getProcessDefinition() != null
        && PROCESS.equals(task.getProcessDefinition().getProcessCode());
  }

  /** Identifica o recibo do build executado para o kit antes de reservar o coletor. */
  String controlReceiptSha256() {
    return CatalogoVivoService.sha256(controlBytes());
  }

  /** Reconhece controles já inspecionados quando somente a data de uma execução local mudou. */
  boolean sameTestedControls(JsonNode prior) {
    return read(controlBytes()).path("sourceFingerprint").equals(prior.path("sourceFingerprint"));
  }

  /** Lê os bytes versionados sem depender de arquivo externo ao artefato publicado. */
  private String controlBytes() {
    try {
      return new org.springframework.core.io.ClassPathResource(
              "agent-behavior-files/landing-generator-agent-worker/src/main/resources/proofs/private-kit/v1/controls.json")
          .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    } catch (java.io.IOException ex) {
      log.error("Recibo de homologação dos controles do kit indisponível", ex);
      throw new IllegalStateException(
          "O build precisa conter a homologação dos controles privados.", ex);
    }
  }

  /**
   * Usa a rota da atividade publicada, preservando históricos e processos sem chamada condicional.
   */
  Optional<JsonNode> declaredRoute(AgentTask review) {
    if (review.getProcessDefinition() == null || !REVIEW.equals(review.getProcessActivityId()))
      return Optional.empty();
    for (var node : read(review.getProcessDefinition().getDiagramJson()).path("nodes")) {
      var route = node.path("reviewEvidenceRoute");
      if (REVIEW.equals(node.path("id").asText())
          && "EVIDENCE_SUPPLEMENT".equals(route.path("trigger").asText())
          && PROCESS.equals(route.path("subprocessCode").asText())
          && route.path("subprocessVersion").asInt() == 1
          && REVIEW.equals(route.path("returnTo").asText())) return Optional.of(route);
    }
    return Optional.empty();
  }

  /** Identifica a pendência para impedir revisão manual com apenas parte das provas. */
  public boolean pending(long reviewId, String rawReview, String source) {
    if (!tasks.reviewChildren(reviewId, reference(reviewId)).isEmpty())
      return assemble(reviewId, rawReview, source).isEmpty();
    var result = read(rawReview);
    return "EVIDENCE_SUPPLEMENT".equals(result.path("remediationKind").asText())
        && !result.path("evidenceGaps").isEmpty()
        && tasks.findById(reviewId).filter(t -> declaredRoute(t).isPresent()).isPresent();
  }

  /** Impede que um comando manual enfileire Têmis com o complemento parcial da mesma candidata. */
  boolean waitingForPriorProof(
      Long processId, String source, AgentTaskTargetContextProvider targets) {
    var previous =
        tasks
            .findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
                processId, source, REVIEW, Long.MAX_VALUE);
    if (previous.isEmpty()
        || !"BLOCKED".equals(previous.get().getStatus())
        || declaredRoute(previous.get()).isEmpty()) return false;
    var review = previous.get();
    return targets
            .resolve(source, "pde-construction-approval")
            .filter(
                target ->
                    Objects.equals(
                        target.experienceVersion(),
                        read(review.getResultJson()).path("prototypeVersion").asText()))
            .isPresent()
        && pending(review.getId(), review.getResultJson(), source);
  }

  /** Confere a referência ao conjunto entregue antes de aceitar o parecer independente. */
  void validateReview(AgentTask task) {
    var prior = previous(task);
    if (prior.isEmpty()) return;
    var bundle =
        assemble(prior.get().getId(), prior.get().getResultJson(), task.getSourceReference());
    if (bundle.isEmpty()
        && pending(prior.get().getId(), prior.get().getResultJson(), task.getSourceReference()))
      throw new AgentTaskResultRejectedException(
          new IllegalArgumentException(
              "A revisão aguarda provas da tarefa #" + prior.get().getId() + "."));
    bundle.ifPresent(
        proof -> {
          if ("APPROVED".equals(read(task.getResultJson()).path("decision").asText())
              && java.util.stream.StreamSupport.stream(proof.path("receipts").spliterator(), false)
                  .anyMatch(
                      r -> List.of("ADJUST", "BLOCKED").contains(r.path("decision").asText())))
            throw new AgentTaskResultRejectedException(
                new IllegalArgumentException(
                    "Há deficiência observada na candidata; a correção exige nova avaliação."));
          var key = "PDE_REVIEW_EVIDENCE:" + proof.path("reportSha256").asText();
          if (!java.util.stream.StreamSupport.stream(
                  read(task.getResultJson()).path("evidence").spliterator(), false)
              .anyMatch(v -> key.equals(v.asText())))
            throw new AgentTaskResultRejectedException(
                new IllegalArgumentException(
                    "Têmis precisa citar o complemento da revisão #"
                        + proof.path("reviewId").asLong()
                        + "."));
        });
  }

  /** Valida saída, executor e prova antes de aceitar o callback; a decisão final é de Têmis. */
  @Override
  public CompletionDisposition apply(AgentTask task, CompleteAgentTaskRequest request) {
    try {
      receipt(task);
      return CompletionDisposition.COMPLETE;
    } catch (IllegalArgumentException ex) {
      log.warn(
          "Complemento recusado taskId={} reference={}",
          task.getId(),
          task.getSourceReference(),
          ex);
      throw new AgentTaskResultRejectedException(ex);
    }
  }

  /** Encontra a revisão anterior exata para apresentar o conjunto ao novo parecerista. */
  public Optional<ObjectNode> before(AgentTask next) {
    return previous(next)
        .flatMap(t -> assemble(t.getId(), t.getResultJson(), t.getSourceReference()));
  }

  /** Seleciona o bloqueio imediatamente anterior à tarefa da mesma revisão. */
  private Optional<AgentTask> previous(AgentTask next) {
    if (next.getProcessDefinition() == null
        || !REVIEW.equals(next.getProcessActivityId())
        || !"pde-construction-approval".equals(next.getProcessDefinition().getProcessCode()))
      return Optional.empty();
    return tasks
        .findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
            next.getProcessDefinition().getId(), next.getSourceReference(), REVIEW, next.getId())
        .filter(t -> "BLOCKED".equals(t.getStatus()));
  }

  /** Só libera nova revisão quando todas as partes do plano congelado foram entregues uma vez. */
  public Optional<ObjectNode> assemble(long reviewId, String rawReview, String reference) {
    if (rawReview == null) return Optional.empty();
    var children = tasks.reviewChildren(reviewId, reference(reviewId));
    if (children.isEmpty()) return Optional.empty();
    var review = read(rawReview);
    var receipts = json.createArrayNode();
    var covered = new TreeSet<String>();
    JsonNode required = null;
    JsonNode identity = null;
    String parentHash = CatalogoVivoService.sha256(rawReview);
    for (var task : children) {
      if ("CANCELLED".equals(task.getStatus())) continue;
      if (!supports(task) || !delivered(task)) return Optional.empty();
      var work = read(task.getReviewEvidenceInputJson());
      if (!parentHash.equals(work.path("reviewSha256").asText())
          || reviewId != work.path("reviewId").asLong()
          || !reference.equals(work.path("sourceReference").asText())
          || review.path("productId").asLong(-1) != work.path("productId").asLong()
          || !review.path("prototypeVersion").equals(work.path("prototypeVersion"))
          || (required != null && !required.equals(work.path("requiredScopes")))
          || !covered.add(work.path("scope").asText())) return Optional.empty();
      var context = json.createObjectNode();
      for (String id : List.of("runId", "cycleId", "parentProcessId", "technicalTaskId")) {
        if (work.path(id).asLong() <= 0) return Optional.empty();
        context.set(id, work.path(id));
      }
      if (identity != null && !context.equals(identity)) return Optional.empty();
      identity = context;
      required = work.path("requiredScopes");
      try {
        receipts.add(receipt(task));
      } catch (IllegalArgumentException ex) {
        log.warn(
            "Prova de revisão inconsistente taskId={} reviewId={}", task.getId(), reviewId, ex);
        return Optional.empty();
      }
    }
    if (required == null || required.isEmpty() || required.size() != covered.size())
      return Optional.empty();
    for (var scope : required) if (!covered.contains(scope.asText())) return Optional.empty();
    var result =
        json.createObjectNode()
            .put("contractVersion", "PDE_REVIEW_EVIDENCE_RETURN_V1")
            .put("reviewId", reviewId)
            .put("reviewSha256", parentHash)
            .put("sourceReference", reference)
            .put("productId", review.path("productId").asLong())
            .put("prototypeVersion", review.path("prototypeVersion").asText())
            .put("independentReviewRequired", true)
            .put("commercialEvidenceClaimed", false);
    result.set("execution", identity);
    result.set("receipts", receipts);
    result.put("reportSha256", ProductValueContract.hash(result));
    return Optional.of(result);
  }

  /** Distingue avaliação negativa documentada de falha técnica ou ausência de entrega. */
  boolean delivered(AgentTask task) {
    if ("COMPLETED".equals(task.getStatus())) return true;
    if (!"BLOCKED".equals(task.getStatus())
        || !"FUNCTIONAL_ADJUSTMENT".equals(task.getBlockerCategory())
        || !VISUAL.equals(task.getProcessActivityId())) return false;
    try {
      receipt(task);
      return true;
    } catch (IllegalArgumentException ex) {
      log.warn("Avaliação negativa sem evidência completa taskId={}", task.getId(), ex);
      return false;
    }
  }

  /**
   * Conserva o resultado literal e a identificação das imagens conferidas, sem incluir prompts ou
   * dados privados.
   */
  private ObjectNode receipt(AgentTask task) {
    var input = read(task.getReviewEvidenceInputJson());
    var result = read(task.getResultJson());
    var evidence = read(task.getEvidenceJson());
    boolean technical = TECH.equals(task.getProcessActivityId());
    require(
        task.getRequestedByAgent() != null
            && "meta-ad-approver".equals(task.getRequestedByAgent().getAgentKey())
            && (technical ? "landing-generator" : "customer-agent")
                .equals(task.getAssignedAgent().getAgentKey())
            && Objects.equals(task.getReviewEvidenceParentId(), input.path("reviewId").asLong())
            && input.path("sourceReference").asText().equals(task.getSourceReference())
            && !input.path("gaps").isEmpty()
            && input.path("reviewSha256").asText().matches("[a-f0-9]{64}")
            && result.path("productId").asLong(-1) == input.path("productId").asLong()
            && result.path("sourceReference").equals(input.path("sourceReference"))
            && result.path("prototypeVersion").equals(input.path("prototypeVersion")),
        "Identidade da prova incompatível com a tarefa.");
    var item =
        json.createObjectNode()
            .put("taskId", task.getId())
            .put("scope", input.path("scope").asText())
            .put("owner", task.getAssignedAgent().getAgentKey())
            .put("resultSha256", CatalogoVivoService.sha256(task.getResultJson()));
    item.set("criteria", input.path("gaps"));
    item.set("decision", result.path("decision"));
    if (technical) {
      require(
          "DETERMINISTIC".equals(task.getExecutionMode())
              && "PDE_TESTED_CONTROLS_V1".equals(result.path("contractVersion").asText())
              && "OBSERVED".equals(result.path("decision").asText())
              && result.path("reviewSha256").equals(input.path("reviewSha256")),
          "A coleta deve identificar a revisão e o controle observado.");
      if (input.has("controlReceiptSha256")) {
        require(
            input
                    .path("controlReceiptSha256")
                    .asText()
                    .equals(CatalogoVivoService.sha256(task.getEvidenceJson()))
                && input.path("technicalObservations").size() == 9
                && result.path("technicalObservations").equals(input.path("technicalObservations"))
                && evidence.path("observations").path("expiredAccessHttp").asInt() == 401
                && evidence.path("observations").path("revokedAccessHttp").asInt() == 401,
            "Faltam resultados executados dos controles ou o vínculo da matriz à implementação.");
        item.set("runtime", result.path("technicalObservations"));
      } else
        require(
            input.path("operationalControlEvidence").isObject()
                && input.path("operationalControlEvidence").equals(evidence)
                && evidence.path("reportSha256").asText().matches("[a-f0-9]{64}"),
            "A prova dos controles deve corresponder ao relatório aceito para esta devolução.");
      item.set("localControls", evidence);
      if (input.hasNonNull("implementationImage"))
        item.set("implementationImage", input.path("implementationImage"));
    } else if (input.has("repeatAcceptedScenario")) {
      var scenario = evidence.path("reviewScenario");
      var observation = scenario.at("/scenarios/0");
      require(
          VISUAL.equals(task.getProcessActivityId())
              && "MODEL".equals(task.getExecutionMode())
              && "PDE_PSIQUE_AGENT_SCENARIO_V1".equals(result.path("contractVersion").asText())
              && List.of("APPROVED", "ADJUST", "BLOCKED").contains(result.path("decision").asText())
              && "ALL".equals(input.path("specialtyCode").asText())
              && "ADHERENT".equals(result.path("scenarioCode").asText())
              && scenario.path("prototypeVersion").equals(input.path("prototypeVersion"))
              && scenario.path("sourceReference").equals(input.path("sourceReference"))
              && scenario.path("productId").asLong(-1) == input.path("productId").asLong()
              && "ADHERENT".equals(observation.path("scenarioCode").asText())
              && !observation.path("screenshotEvidenceIds").isEmpty(),
          "A avaliação precisa de capturas do cenário da mesma candidata.");
      var images = item.putArray("images");
      for (var id : observation.path("screenshotEvidenceIds")) {
        var image =
            task.getVisualEvidence().stream()
                .filter(i -> i.getId() == id.asLong() && i.getSha256().matches("[a-f0-9]{64}"))
                .findFirst();
        require(image.isPresent(), "A captura do cenário pertence a outra tarefa.");
        images.addObject().put("id", id.asLong()).put("sha256", image.get().getSha256());
      }
      item.set("observation", observation);
      item.set("assessment", result);
    } else {
      boolean approved = "APPROVED".equals(result.path("decision").asText());
      var observations = evidence.path("kitVisualReviewScope");
      require(
          VISUAL.equals(task.getProcessActivityId())
              && "MODEL".equals(task.getExecutionMode())
              && "PDE_PSIQUE_AGENT_SCENARIO_V1".equals(result.path("contractVersion").asText())
              && (approved
                  || List.of("ADJUST", "BLOCKED").contains(result.path("decision").asText()))
              && "ADHERENT".equals(result.path("scenarioCode").asText())
              && observations.path("specialtyCode").equals(input.path("specialtyCode"))
              && observations.path("zipSha256").equals(input.path("packageSha256"))
              && input.path("packageSha256").asText().matches("[a-f0-9]{64}")
              && observations.path("prototypeVersion").equals(input.path("prototypeVersion")),
          "A avaliação precisa inspecionar o pacote original da especialidade e da versão.");
      Map<Long, AgentTaskVisualEvidence> images = new HashMap<>();
      task.getVisualEvidence().forEach(i -> images.put(i.getId(), i));
      Set<Long> cited = new HashSet<>();
      observations.path("screenshotEvidenceIds").forEach(i -> cited.add(i.asLong()));
      var inspected = item.putArray("images");
      var roles = new HashSet<String>();
      for (var a : result.at("/visualQuality/assessments")) {
        var image = images.get(a.path("evidenceId").asLong());
        String role = a.path("surfaceRole").asText();
        require(
            image != null
                && capturedRole(image).equals(role)
                && cited.remove(image.getId())
                && roles.add(role)
                && "IPHONE_15_PRO".equals(image.getDeviceProfile())
                && image.getSha256().matches("[a-f0-9]{64}")
                && (!approved
                    || !a.path("placeholderOnly").asBoolean(true)
                        && !a.path("criticalDeficitPresent").asBoolean(true)),
            "Captura móvel ausente, repetida ou sem qualidade comprovada.");
        for (String d :
            List.of("professionalFinish", "specialtyRelevance", "legibility", "perceivedValue")) {
          int score = a.path(d).path("score").asInt(-1);
          require(
              score >= (approved ? 4 : 0)
                  && score <= 5
                  && !a.path(d).path("evidence").asText().isBlank(),
              "Nota ou justificativa insuficiente na dimensão " + d + ".");
        }
        inspected
            .addObject()
            .put("id", image.getId())
            .put("sha256", image.getSha256())
            .set("assessment", a);
      }
      require(
          cited.isEmpty() && roles.equals(Set.of("BRIEFING", "RESULT", "POST", "STORY")),
          "A inspeção exige entrada, post, story e resultado do mesmo pacote.");
      item.set("packageSha256", input.path("packageSha256"));
    }
    return item;
  }

  /** Reconcilia a superfície avaliada com a chave que o navegador enviou junto à captura. */
  private String capturedRole(AgentTaskVisualEvidence image) {
    String key = Objects.toString(image.getEvidenceKey(), "");
    if (key.endsWith("-BRIEFING")) return "BRIEFING";
    if (key.endsWith("-ART")) return "POST";
    if (key.endsWith("-STORY")) return "STORY";
    return key.isBlank() ? "" : "RESULT";
  }

  /** Obtém a origem operacional única da devolução, independente de produto e versão. */
  static String reference(long reviewId) {
    return "pde-review-evidence:" + reviewId;
  }

  /** Lê um contrato persistido, preservando a causa de JSON inválido. */
  JsonNode read(String raw) {
    if (raw == null) return json.nullNode();
    try {
      return json.readTree(raw);
    } catch (java.io.IOException ex) {
      log.error("Contrato de provas PDE inválido", ex);
      throw new IllegalArgumentException("Contrato de provas corrompido.", ex);
    }
  }

  /** Devolve a condição ausente ao executor sem promover um callback incompleto. */
  private static void require(boolean ok, String message) {
    if (!ok) throw new IllegalArgumentException(message);
  }
}
