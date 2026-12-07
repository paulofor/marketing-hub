package com.marketinghub.agenttask;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.marketinghub.agent.Agent;
import com.marketinghub.businessprocess.BusinessProcessDefinition;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.businessprocess.automation.v1.service.ProcessRunCorrectionBudget;
import com.marketinghub.pde.kit.privateprototype.v1.service.KitReviewEvidence;
import com.marketinghub.product.service.agentvalidation.PdeOperationalControlEvidence;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import com.marketinghub.repository.jpa.businessprocess.BusinessProcessDefinitionRepository;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;

/**
 * Responsabilidade: exercitar a entrega serial de provas, o replay e a nova revisão independente no
 * BPM.
 */
class PdeReviewEvidenceCycleTest {
  private final ObjectMapper json = new ObjectMapper();

  /**
   * Atravessa a reconciliação para Capella e outra identidade, da delegação sem fila à devolução
   * aceita.
   */
  @ParameterizedTest
  @CsvSource({
    "104,7,20,113,940,capella-beleza-v4,barber-v3",
    "8104,8007,8020,8113,8940,outra-candidata-v2,hair-v3"
  })
  void deliversOnlyMissingProofAndReturnsToIndependentReview(
      long runId,
      long product,
      long cycle,
      long experiment,
      long reviewId,
      String version,
      String specialty)
      throws Exception {
    String source = "experiment:" + experiment;
    var tasks = mock(AgentTaskRepository.class);
    var definitions = mock(BusinessProcessDefinitionRepository.class);
    var service = mock(AgentTaskService.class);
    @SuppressWarnings("unchecked")
    ObjectProvider<AgentTaskService> dispatch = mock(ObjectProvider.class);
    when(dispatch.getObject()).thenReturn(service);
    var proofs = new PdeReviewEvidenceProofs(tasks, json);
    var kits = mock(KitReviewEvidence.class);
    var budget = mock(ProcessRunCorrectionBudget.class);
    var targets = mock(AgentTaskTargetContextProvider.class);
    var target = mock(AgentTaskTargetResponse.class);
    var scope = json.createObjectNode();
    scope.putObject("lineage").put("learningCycleId", cycle);
    when(target.productId()).thenReturn(product);
    when(target.productSlug()).thenReturn("produto-" + product);
    when(target.experienceVersion()).thenReturn(version);
    when(target.pdeContext()).thenReturn(scope);
    when(targets.resolve(source, "pde-construction-approval")).thenReturn(Optional.of(target));
    var engine =
        new PdeReviewEvidenceCycle(
            tasks,
            definitions,
            dispatch,
            proofs,
            kits,
            budget,
            json,
            mock(PdeOperationalControlEvidence.class),
            targets);
    var parent = new BusinessProcessDefinition();
    parent.setId(runId + 23);
    parent.setProcessCode("pde-construction-approval");
    var diagram = json.createObjectNode();
    diagram
        .putArray("nodes")
        .addObject()
        .put("id", "commercialIntegrityReview")
        .putObject("reviewEvidenceRoute")
        .put("trigger", "EVIDENCE_SUPPLEMENT")
        .put("subprocessCode", PdeReviewEvidenceProofs.PROCESS)
        .put("subprocessVersion", 1)
        .put("returnTo", "commercialIntegrityReview");
    parent.setDiagramJson(diagram.toString());
    var child = new BusinessProcessDefinition();
    child.setId(runId + 100);
    child.setProcessCode(PdeReviewEvidenceProofs.PROCESS);
    child.setStatus("PUBLISHED");
    when(definitions.findByProcessCodeAndVersionNumber(PdeReviewEvidenceProofs.PROCESS, 1))
        .thenReturn(Optional.of(child));
    var run = new ProcessRun();
    run.setId(runId);
    run.setProductId(product);
    run.setLearningCycleId(cycle);
    run.setProcessDefinitionId(parent.getId());
    run.setSourceReference(source);
    run.setCurrentActivityId("commercialIntegrityReview");
    var reviewer = agent(6, "meta-ad-approver");
    var review = task(reviewId, "BLOCKED", reviewer, source);
    review.setProcessDefinition(parent);
    review.setProcessActivityId("commercialIntegrityReview");
    review.setBlockerCategory("MISSING_EVIDENCE");
    var result =
        identity(product, version, source)
            .put("contractVersion", "PDE_TEMIS_AGENT_VALIDATION_V1")
            .put("decision", "BLOCKED")
            .put("remediationKind", "EVIDENCE_SUPPLEMENT");
    result
        .putObject("agentValidationChecks")
        .put("technicalHarnessPassed", false)
        .put("strategyFidelity", false);
    var gaps = result.putArray("evidenceGaps");
    gaps.addObject()
        .put("check", "technicalHarnessPassed")
        .put("specialtyCode", "ALL")
        .put("criterion", "Controles")
        .put("acceptanceCriterion", "Demonstrar limites e recuperação");
    gaps.addObject()
        .put("check", "strategyFidelity")
        .put("specialtyCode", specialty)
        .put("criterion", "Qualidade")
        .put("acceptanceCriterion", "Inspecionar originais e capturas");
    var specialties =
        List.of(
            specialty,
            "makeup-v3",
            "brows-v3",
            "aesthetics-v3",
            "barber-v3".equals(specialty) ? "hair-v3" : "barber-v3");
    for (String code : specialties.subList(1, specialties.size()))
      gaps.addObject()
          .put("check", "strategyFidelity")
          .put("specialtyCode", code)
          .put("criterion", "Qualidade de " + code)
          .put("acceptanceCriterion", "Inspecionar o pacote de " + code);
    String raw = result.toString();
    review.setResultJson(raw);
    var tech = task(reviewId - 4, "COMPLETED", agent(7, "landing-generator"), source);
    tech.setProcessActivityId("technicalHomologation");
    var matrix =
        identity(product, version, source)
            .put("fixtureContract", "PDE_PRIVATE_KIT_FIXTURES_V1")
            .put("decision", "APPROVED");
    tech.setResultJson(matrix.toString());
    var techWork =
        task(
            reviewId + 1,
            "PENDING",
            tech.getAssignedAgent(),
            PdeReviewEvidenceProofs.reference(reviewId));
    var visualWork =
        task(reviewId + 2, "PENDING", agent(2, "customer-agent"), techWork.getSourceReference());
    for (var work : List.of(techWork, visualWork)) {
      work.setRequestedByAgent(reviewer);
      work.setExceptional(true);
    }
    var linked = new ArrayList<>(List.of(techWork, visualWork));
    when(tasks.reviewChildren(reviewId, PdeReviewEvidenceProofs.reference(reviewId)))
        .thenReturn(linked);
    when(tasks.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            parent.getId(), source))
        .thenReturn(List.of(tech, review));
    when(tasks
            .findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
                eq(parent.getId()), eq(source), eq("commercialIntegrityReview"), anyLong()))
        .thenReturn(Optional.of(review));
    doAnswer(
            call -> {
              long id = call.getArgument(0);
              BindAgentTaskProcessRequest binding = call.getArgument(1);
              var accepted = linked.stream().filter(t -> t.getId() == id).findFirst().orElseThrow();
              accepted.setProcessDefinition(child);
              accepted.setProcessActivityId(binding.processActivityId());
              accepted.setExceptional(false);
              return null;
            })
        .when(service)
        .bindProcess(anyLong(), any());
    var states = json.createArrayNode();
    for (int i = 0; i < 9; i++) states.addObject().put("sessionId", "fixture-" + i);
    when(kits.terminals(eq(run), any())).thenReturn(states);
    var original = json.createObjectNode().put("packageSha256", "d".repeat(64));
    original.putObject("fixtureInput").put("specialtyCode", specialty);
    when(kits.original(run, version, specialty)).thenReturn(Optional.of(original));
    for (String code : specialties.subList(1, specialties.size())) {
      var other = original.deepCopy();
      other.put(
          "packageSha256",
          com.marketinghub.catalogovivo.v1.service.CatalogoVivoService.sha256(code));
      when(kits.original(run, version, code)).thenReturn(Optional.of(other));
    }
    when(service.createByAgent(any()))
        .thenAnswer(
            invocation -> {
              CreateAgentTaskByAgentRequest order = invocation.getArgument(0);
              assertThat(order.assignedAgentKey()).isEqualTo("customer-agent");
              assertThat(order.sourceReference()).isEqualTo(source);
              assertThat(order.processDefinitionId()).isEqualTo(child.getId());
              var work =
                  task(
                      reviewId + linked.size() + 1,
                      "PENDING",
                      visualWork.getAssignedAgent(),
                      source);
              work.setProcessDefinition(child);
              work.setProcessActivityId(order.processActivityId());
              work.setRequestedByAgent(reviewer);
              linked.add(work);
              var response = mock(AgentTaskResponse.class);
              when(response.id()).thenReturn(work.getId());
              when(tasks.findById(work.getId())).thenReturn(Optional.of(work));
              return response;
            });
    assertThat(engine.advance(run).owner()).isEqualTo("Dédalo");
    assertThat(engine.advance(run).status()).isEqualTo("WAITING_ACTIVITY");
    assertThat(visualWork.getProcessDefinition()).isNull();
    assertThat(engine.inFlight(run)).isFalse();
    techWork.setStatus("IN_PROGRESS");
    assertThat(engine.inFlight(run)).isTrue();
    techWork.setStatus("PENDING");
    assertThat(proofs.assemble(reviewId, raw, source)).isEmpty();
    var techInput = json.readTree(techWork.getReviewEvidenceInputJson());
    var technical =
        identity(product, version, source)
            .put("contractVersion", "PDE_TESTED_CONTROLS_V1")
            .put("decision", "OBSERVED");
    technical.set("reviewSha256", techInput.path("reviewSha256"));
    technical.set("technicalObservations", states);
    techWork.setResultJson(technical.toString());
    techWork.setExecutionMode("DETERMINISTIC");
    techWork.setEvidenceJson("{}");
    assertThatThrownBy(() -> proofs.apply(techWork, null))
        .isInstanceOf(AgentTaskResultRejectedException.class);
    techWork.setEvidenceJson(
        new ClassPathResource(
                "agent-behavior-files/landing-generator-agent-worker/src/main/resources/proofs/private-kit/v1/controls.json")
            .getContentAsString(StandardCharsets.UTF_8));
    assertThat(proofs.apply(techWork, null))
        .isEqualTo(AgentTaskCompletionHook.CompletionDisposition.COMPLETE);
    techWork.setStatus("COMPLETED");
    assertThat(engine.advance(run).owner()).isEqualTo("Psique");
    assertThat(engine.advance(run).returnHash()).isNull();
    assertThat(proofs.pending(reviewId, raw, source)).isTrue();
    var visual = visualDelivery(visualWork, product, version, source, specialty);
    assertThat(proofs.apply(visualWork, null))
        .isEqualTo(AgentTaskCompletionHook.CompletionDisposition.COMPLETE);
    visualWork.setStatus("COMPLETED");
    assertThat(proofs.assemble(reviewId, raw + " ", source)).isEmpty();
    assertThat(proofs.assemble(reviewId, raw, source + "0")).isEmpty();
    for (String code : specialties.subList(1, specialties.size())) {
      assertThat(engine.advance(run).owner()).isEqualTo("Psique");
      var work = linked.getLast();
      assertThat(json.readTree(work.getReviewEvidenceInputJson()).path("specialtyCode").asText())
          .isEqualTo(code);
      assertThat(engine.advance(run).returnHash()).isNull();
      assertThat(linked.getLast()).isSameAs(work);
      visualDelivery(work, product, version, source, code);
      proofs.apply(work, null);
      work.setStatus("COMPLETED");
    }
    var returned = engine.advance(run);
    assertThat(returned.owner()).isEqualTo("Têmis");
    assertThat(returned.returnHash())
        .matches("[a-f0-9]{64}")
        .isEqualTo(engine.advance(run).returnHash());
    var next = task(reviewId + 9, "IN_PROGRESS", reviewer, source);
    next.setProcessDefinition(parent);
    next.setProcessActivityId("commercialIntegrityReview");
    var bundle = proofs.before(next).orElseThrow();
    assertThat(bundle.path("receipts")).hasSize(1 + specialties.size());
    next.setResultJson("{\"decision\":\"APPROVED\",\"evidence\":[]}");
    assertThatThrownBy(() -> proofs.validateReview(next))
        .isInstanceOf(AgentTaskResultRejectedException.class);
    next.setResultJson(
        "{\"decision\":\"APPROVED\",\"evidence\":[\"PDE_REVIEW_EVIDENCE:"
            + returned.returnHash()
            + "\"]}");
    proofs.validateReview(next);
    verify(service, times(2)).bindProcess(anyLong(), any());
    verify(service, times(specialties.size() - 1)).createByAgent(any());
    assertThat(review.getStatus()).isEqualTo("BLOCKED");
    assertThat(review.getResultJson()).isEqualTo(raw);
    visual.put("decision", "ADJUST");
    visualWork.setResultJson(visual.toString());
    visualWork.setStatus("BLOCKED");
    visualWork.setBlockerCategory("FUNCTIONAL_ADJUSTMENT");
    assertThat(engine.advance(run).owner()).isEqualTo("Têmis");
    assertThatThrownBy(() -> proofs.validateReview(next))
        .isInstanceOf(AgentTaskResultRejectedException.class);
    visualWork.setBlockerCategory("TECHNICAL_FAILURE");
    visualWork.setBlockerAction("Recuperar a captura original.");
    assertThat(engine.advance(run).message()).contains("Recuperar a captura original");
    assertThat(proofs.before(next)).isEmpty();
    var newer = task(reviewId + 8, "COMPLETED", reviewer, source);
    when(tasks
            .findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
                parent.getId(), source, "commercialIntegrityReview", Long.MAX_VALUE))
        .thenReturn(Optional.of(newer));
    assertThat(engine.advance(run)).isNull();
  }

  /** Reproduz o contrato de capturas persistidas com identificadores privados da atividade. */
  private ObjectNode visualDelivery(
      AgentTask task, long product, String version, String source, String specialty)
      throws Exception {
    var result =
        identity(product, version, source)
            .put("contractVersion", "PDE_PSIQUE_AGENT_SCENARIO_V1")
            .put("decision", "APPROVED")
            .put("scenarioCode", "ADHERENT");
    var assessments = result.putObject("visualQuality").putArray("assessments");
    var evidence = json.createObjectNode();
    var scope =
        evidence
            .putObject("kitVisualReviewScope")
            .put("specialtyCode", specialty)
            .put("prototypeVersion", version)
            .put(
                "zipSha256",
                json.readTree(task.getReviewEvidenceInputJson()).path("packageSha256").asText());
    var ids = scope.putArray("screenshotEvidenceIds");
    for (String role : List.of("BRIEFING", "RESULT", "POST", "STORY")) {
      long id = task.getId() * 10 + ids.size();
      ids.add(id);
      var image = new AgentTaskVisualEvidence();
      image.setId(id);
      image.setEvidenceKey(
          "ADHERENT-IPHONE_15_PRO"
              + switch (role) {
                case "POST" -> "-ART";
                case "RESULT" -> "";
                default -> "-" + role;
              });
      image.setDeviceProfile("IPHONE_15_PRO");
      image.setSha256("a".repeat(64));
      task.getVisualEvidence().add(image);
      var a =
          assessments
              .addObject()
              .put("evidenceId", id)
              .put("surfaceRole", role)
              .put("placeholderOnly", false)
              .put("criticalDeficitPresent", false);
      for (String dimension :
          List.of("professionalFinish", "specialtyRelevance", "legibility", "perceivedValue"))
        a.putObject(dimension)
            .put("score", 4)
            .put("evidence", "Leitura verificada na superfície " + role);
    }
    task.setResultJson(result.toString());
    task.setExecutionMode("MODEL");
    task.setEvidenceJson(evidence.toString());
    return result;
  }

  /** Cria a identidade funcional usada nos callbacks da candidata. */
  private ObjectNode identity(long product, String version, String source) {
    return json.createObjectNode()
        .put("productId", product)
        .put("prototypeVersion", version)
        .put("sourceReference", source);
  }

  /** Cria um responsável separado do revisor independente. */
  private Agent agent(long id, String key) {
    var a = new Agent();
    a.setId(id);
    a.setAgentKey(key);
    return a;
  }

  /** Cria uma tentativa com a identidade e o estado preservados. */
  private AgentTask task(long id, String status, Agent agent, String reference) {
    var t = new AgentTask();
    t.setId(id);
    t.setStatus(status);
    t.setAssignedAgent(agent);
    t.setSourceReference(reference);
    return t;
  }
}
