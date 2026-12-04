package com.marketinghub.agenttask;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketinghub.agent.Agent;
import com.marketinghub.businessprocess.BusinessProcessActivityDefinition;
import com.marketinghub.businessprocess.BusinessProcessDefinition;
import com.marketinghub.businessprocessresource.BusinessProcessExecutionResource;
import com.marketinghub.codextelemetry.CodexAgentExecutionTelemetryService;
import com.marketinghub.openai.service.OpenAiPricingService;
import com.marketinghub.repository.jpa.agent.AgentRepository;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import com.marketinghub.repository.jpa.agenttask.BusinessProcessActivityInstanceRepository;
import com.marketinghub.repository.jpa.businessprocess.BusinessProcessActivityDefinitionRepository;
import com.marketinghub.repository.jpa.businessprocess.BusinessProcessDefinitionRepository;
import com.marketinghub.repository.jpa.businessprocessresource.BusinessProcessExecutionResourceRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

/** Responsabilidade: comprovar autoria, segregação e ciclo de vida das tarefas dos agentes. */
class AgentTaskServiceTest {

  /** Recupera a passagem da #940 e conserva duas tarefas mesmo ao repetir o comando. */
  @Test
  void preservedKitReviewRoutesEvidenceTwiceWithoutRewritingOrDuplicating() throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var service = service(repository, agents, Clock.systemUTC());
    var temis = agent(9L, "meta-ad-approver", "Têmis");
    var psique = agent(8L, "customer-agent", "Psique");
    var dedalo = agent(7L, "landing-generator", "Dédalo");
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(temis));
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    var definition = process("PUBLISHED", "Têmis");
    definition.setId(127L);
    definition.setProcessCode("pde-construction-approval");
    String reference = "experiment:113";
    String version = "capella-beleza-v4";
    var review = processTask(940L, temis, definition, "commercialIntegrityReview", "BLOCKED");
    var technical = processTask(936L, psique, definition, "technicalHomologation", "COMPLETED");
    var visual = processTask(937L, psique, definition, "psiqueAdherent", "COMPLETED");
    for (var task : List.of(review, technical, visual)) task.setSourceReference(reference);
    review.setBlockerCategory("TECHNICAL_FAILURE");
    review.setExecutionError("Resposta de Têmis reprovada pelo contrato funcional.");
    var mapper = new ObjectMapper();
    var outcome =
        mapper
            .createObjectNode()
            .put("contractVersion", "PDE_TEMIS_AGENT_VALIDATION_V1")
            .put("decision", "BLOCKED")
            .put("remediationKind", "EVIDENCE_SUPPLEMENT")
            .put("prototypeVersion", version)
            .put("sourceReference", reference)
            .put("productId", 7)
            .put("humanEvidenceClaimed", false)
            .put("commercialEvidenceClaimed", false);
    var checks = outcome.putObject("agentValidationChecks");
    for (String check :
        List.of(
            "sameProductAndVersion",
            "criteriaPredeclared",
            "threeScenarioReviewsApproved",
            "syntheticEvidenceLabeled",
            "internalTrafficSegregated",
            "privacyPreserved",
            "paymentDisabled",
            "publicationDisabled",
            "campaignDisabled",
            "zeroMediaSpend",
            "noHumanOrCommercialClaim")) checks.put(check, true);
    checks.put("technicalHarnessPassed", false).put("strategyFidelity", false);
    String rawReview = outcome.toString();
    review.setResultJson(rawReview);
    technical.setResultJson(
        mapper
            .createObjectNode()
            .put("fixtureContract", "PDE_PRIVATE_KIT_FIXTURES_V1")
            .put("profileCode", "beauty-v3")
            .put("prototypeVersion", version)
            .put("sourceReference", reference)
            .put("productId", 7)
            .toString());
    visual.setResultJson(
        """
        {"decision":"APPROVED","prototypeVersion":"capella-beleza-v4","scenarioCode":"ADHERENT",
         "visualQuality":{"assessments":[{"evidenceId":1521}]}}
        """);
    visual.setExecutionPrompt(
        """
        Contexto {"agentScenarioExecution":{"sourceReference":"experiment:113",
         "prototypeVersion":"capella-beleza-v4","scenarios":[{"scenarioCode":"ADHERENT",
         "screenshotEvidenceIds":[1521],"visualReferences":{"profileCode":"nails-v3"}}]},
         "restante":"congelado"}
        """);
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            127L, reference))
        .thenReturn(List.of(technical, visual, review));
    when(repository.findLockedById(940L)).thenReturn(Optional.of(review));
    var delegated = new java.util.ArrayList<AgentTask>();
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("pde-review-evidence:940"))
        .thenAnswer(invocation -> List.copyOf(delegated));
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(950L + delegated.size());
              delegated.add(task);
              return task;
            });
    var first = service.routePreservedPdeReviewEvidence(127L, 7L, reference);
    assertThat(first)
        .hasValueSatisfying(
            action ->
                assertThat(action)
                    .contains("Dédalo · tarefa #950", "Psique · tarefa #951", "hair-v3")
                    .doesNotContain("nails-v3"));
    assertThat(service.routePreservedPdeReviewEvidence(127L, 7L, reference)).isEqualTo(first);
    assertThat(delegated).hasSize(2).allMatch(task -> "PENDING".equals(task.getStatus()));
    when(repository.findBySourceReferenceAndStatusInOrderByUpdatedAtDescIdDesc(
            "pde-review-evidence:940", List.of("IN_PROGRESS", "BLOCKED", "PENDING")))
        .thenReturn(List.copyOf(delegated));
    assertThat(service.activeTasks(" pde-review-evidence:940 "))
        .extracting(AgentTaskResponse::id)
        .containsExactly(950L, 951L);
    verify(repository, never()).findByStatusInOrderByUpdatedAtDescIdDesc(any());
    assertThat(review.getResultJson()).isEqualTo(rawReview);
    assertThat(review.getStatus()).isEqualTo("BLOCKED");
    assertThat(technical.getStatus()).isEqualTo("COMPLETED");
    assertThat(service.routePreservedPdeReviewEvidence(127L, 9L, reference)).isEmpty();
  }

  /** Entrega artefatos históricos para ajuste sem promovê-los a resultados aceitos do destino. */
  @ParameterizedTest
  @ValueSource(strings = {"deliverables", "prototypeCorrection"})
  void handsOffPartialContinuityAsHistoricalContext(String activity) throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    var lookup =
        mock(
            com.marketinghub.businessprocess.automation.v1.service.continuity
                .ProcessVersionContinuityLookup.class);
    ReflectionTestUtils.setField(service, "versionContinuity", lookup);
    var owner = agent(7L, "landing-generator", "Dédalo");
    var origin = process("RETIRED", "Dédalo");
    origin.setId(601L);
    var target = process("PUBLISHED", "Dédalo");
    target.setId(701L);
    origin.setProcessCode("pde-construction-approval");
    target.setProcessCode("pde-construction-approval");
    var original = processTask(9001L, owner, origin, "journey", "COMPLETED");
    original.setResultJson("{\"artifact\":\"preservar-codigo\"}");
    var compatible = processTask(9100L, owner, origin, "access", "COMPLETED");
    compatible.setSourceReference("experiment:801");
    var rejected = processTask(9150L, owner, origin, "integrity", "BLOCKED");
    rejected.setSourceReference("experiment:801");
    var next = processTask(9200L, owner, target, activity, "PENDING");
    original.setSourceReference("experiment:801");
    next.setSourceReference("experiment:801");
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            601L, "experiment:801"))
        .thenReturn(List.of(original, compatible));
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("experiment:801"))
        .thenReturn(List.of(original, compatible, rejected, next));
    when(repository.findAllById(any())).thenReturn(List.of(compatible));
    when(lookup.reusedTasks("experiment:801", 701L)).thenReturn(java.util.Set.of(9100L));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            701L, "experiment:801"))
        .thenReturn(List.of(next));
    when(lookup.revalidationContext("experiment:801", 701L))
        .thenReturn(
            new ObjectMapper()
                .readTree(
                    "{\"binding\":{\"sourceProcessId\":601},\"revalidation\":[{\"activityId\":\"journey\"}]}"));
    String raw = ReflectionTestUtils.invokeMethod(service, "processContext", next);
    var context = new ObjectMapper().readTree(raw);
    assertThat(context.path("completedActivities")).hasSize(1);
    assertThat(context.path("completedActivities").get(0).path("taskId").asLong()).isEqualTo(9100L);
    assertThat(
            context
                .path("historicalContinuityArtifacts")
                .get(0)
                .path("result")
                .path("artifact")
                .asText())
        .isEqualTo("preservar-codigo");
    assertThat(original.getStatus()).isEqualTo("COMPLETED");
    if ("prototypeCorrection".equals(activity)) {
      assertThat(context.path("blockedActivities")).hasSize(1);
      assertThat(context.path("blockedActivities").get(0).path("taskId").asLong()).isEqualTo(9150L);
    }
    verify(repository, never()).save(any());
  }

  /** Recompõe duas identidades sem duplicar custos, origem, requisição ou aprovação. */
  @ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(longs = {767L, 1767L})
  void recomposesPrivateCreativeWithPreservedPlanAndZeroInference(long sourceId) throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var iris = agent(9L, "communication-director", "Íris");
    var process = process("PUBLISHED", "Íris");
    process.setProcessCode("creative-production-approval");
    var source = processTask(sourceId, iris, process, "nonAudiovisual", "COMPLETED");
    source.setSourceReference("experiment:" + sourceId);
    source.setResultJson(
        "{\"executionStatus\":\"COMPLETED\",\"functionalOutput\":{\"staticAssets\":[{}],\"renderedAssets\":[{\"privateValidation\":true}]}}");
    source.setEvidenceJson("{\"taskId\":" + sourceId + ",\"rawModelResponse\":\"preservada\"}");
    source.setEstimatedCostUsd(new BigDecimal("0.482244"));
    var queued = processTask(sourceId + 1, iris, process, "nonAudiovisual", "PENDING");
    queued.setSourceReference(source.getSourceReference());
    when(repository.findLockedById(sourceId)).thenReturn(Optional.of(source));
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(source.getSourceReference()))
        .thenReturn(List.of(source));
    when(repository.findById(queued.getId())).thenReturn(Optional.of(queued));
    when(repository.save(queued)).thenReturn(queued);
    var service =
        org.mockito.Mockito.spy(
            service(repository, mock(AgentRepository.class), Clock.systemUTC()));
    var created = mock(AgentTaskResponse.class);
    when(created.id()).thenReturn(queued.getId());
    org.mockito.Mockito.doReturn(created).when(service).createByHuman(any());
    var request = new RecomposeCreativeRequest("Operador", "Preservar a quebra editorial ignorada");
    var response = service.recomposeCreative(sourceId, request);
    assertThat(response.id()).isEqualTo(queued.getId());
    assertThat(queued.getResultJson()).isEqualTo(source.getResultJson());
    assertThat(queued.getEvidenceJson())
        .contains("sourceTaskId", "preservada", "creativeRecomposition");
    assertThat(new ObjectMapper().readTree(queued.getEvidenceJson()).path("taskId").asLong())
        .isEqualTo(queued.getId());
    assertThat(new ObjectMapper().readTree(source.getEvidenceJson()).path("taskId").asLong())
        .isEqualTo(sourceId);
    assertThat(queued.getExecutionError()).startsWith("AUTO_RETRY_ONCE|");
    assertThat(queued.getExecutionMode()).isEqualTo("DETERMINISTIC");
    assertThat(queued.getEstimatedCostUsd()).isZero();
    assertThat(source.getEstimatedCostUsd()).isEqualByComparingTo("0.482244");
    assertThat(source.getStatus()).isEqualTo("COMPLETED");
    assertThat(queued.getGateStatus()).isNull();
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(source.getSourceReference()))
        .thenReturn(List.of(source, queued));
    assertThat(service.recomposeCreative(sourceId, request).id()).isEqualTo(queued.getId());
    verify(service).createByHuman(any());
    queued.setStatus("IN_PROGRESS");
    when(repository.findLockedById(queued.getId())).thenReturn(Optional.of(queued));
    service.completeClaimedProcessTask(
        "communication-director",
        queued.getId(),
        new CompleteAgentTaskRequest(queued.getResultJson(), queued.getEvidenceJson()));
    assertThat(queued.getStatus()).isEqualTo("COMPLETED");
    assertThat(queued.getEstimatedCostUsd()).isZero();
    queued.setEvidenceJson("{}");
    assertThatThrownBy(() -> service.recomposeCreative(sourceId, request))
        .hasMessageContaining("mais recente");
    source.setResultJson(source.getResultJson().replace("true", "false"));
    assertThatThrownBy(() -> service.recomposeCreative(sourceId, request))
        .hasMessageContaining("privadas");
    source.setStatus("IN_PROGRESS");
    assertThatThrownBy(() -> service.recomposeCreative(sourceId, request))
        .hasMessageContaining("Origem");
  }

  /** Preserva o retorno tardio sem reabrir tarefa cancelada nem duplicar seu consumo. */
  @ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "743,105,false,false",
    "1743,905,false,true",
    "1744,906,true,true"
  })
  void acknowledgesCancelledFailureWithoutReopening(
      long taskId, long experimentId, boolean model, boolean usageReported) {
    var repository = mock(AgentTaskRepository.class);
    var task =
        processTask(
            taskId,
            agent(2L, "customer-agent", "Psique"),
            process("PUBLISHED", "Psique"),
            "customer",
            "CANCELLED");
    task.setSourceReference("experiment:" + experimentId);
    when(repository.findLockedById(taskId)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    var request =
        new FailAgentTaskRequest(
            "Tarefa cancelada durante preparação",
            model ? "{\"decision\":\"ADJUST\"}" : null,
            "{\"experimentId\":" + experimentId + "}",
            model
                ? List.of(new AgentTaskModelUsageRequest("gpt-test", "FLEX", 500L, 100L, 80L))
                : usageReported ? List.of() : null,
            model ? modelExecutionAudit() : null,
            null);

    service.failClaimedProcessTask("customer-agent", taskId, request);
    service.failClaimedProcessTask("customer-agent", taskId, request);

    assertThat(task.getStatus()).isEqualTo("CANCELLED");
    assertThat(task.getDeliveredAt()).isNull();
    assertThat(task.getResultJson()).isEqualTo(request.resultJson());
    assertThat(task.getEvidenceJson()).isEqualTo(request.evidenceJson());
    assertThat(task.getExecutionError()).isEqualTo(request.error());
    assertThat(task.getExecutionMode()).isEqualTo(model ? "MODEL" : "NOT_STARTED");
    assertThat(task.getInputTokens())
        .isEqualTo(model ? Long.valueOf(500L) : usageReported ? Long.valueOf(0L) : null);
    assertThat(task.getBlockerCategory()).isNull();
    verify(repository).save(task);
    assertThatThrownBy(
            () ->
                service.failClaimedProcessTask(
                    "customer-agent",
                    taskId,
                    new FailAgentTaskRequest("Outro retorno", null, "{}")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("cancelada");
    assertThatThrownBy(() -> service.failClaimedProcessTask("outro-agente", taskId, request))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("outro agente");
  }

  /**
   * A finalidade complementar não permite atividade paga, referência livre ou tarefa excepcional.
   */
  @ParameterizedTest
  @ValueSource(strings = {"activity", "reference", "exception"})
  void rejectsSupplementalCaptureOutsideDeterministicBinding(String failure) {
    var tasks = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    when(agents.findByAgentKey("customer-agent"))
        .thenReturn(Optional.of(agent(2L, "customer-agent", "Psique")));
    var service = service(tasks, agents, Clock.systemUTC());
    var request =
        new CreateAgentTaskRequest(
            "customer-agent",
            "Fixture",
            "Captura",
            "Contrato isolado",
            "NORMAL",
            "reference".equals(failure)
                ? "product:7@video-proof-v1"
                : "experiment:90105@video-proof-v1",
            117L,
            "activity".equals(failure) ? "psiqueAdherent" : "technicalHomologation",
            "exception".equals(failure),
            null);
    assertThatThrownBy(() -> service.createByHuman(request))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("complementar");
    verify(tasks, never()).save(any());
  }

  /**
   * Entrega a curadoria real do cadastro no contrato consumido pelo executor e preserva o destino
   * BPM.
   */
  @Test
  void deliversRegisteredResearchReferencesThroughClaimedTaskContract() throws Exception {
    AgentTaskRepository tasks = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    dedalo
        .getInputs()
        .add(
            com.marketinghub.agent.AgentInput.builder()
                .name("RI1-AAB0EC98AB06")
                .type("HARNESS_RESEARCH_CARD")
                .description("Testar o primeiro resultado útil.")
                .build());
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    var task = processTask(9001L, dedalo, process("PUBLISHED", "Dédalo"), "html", "IN_PROGRESS");
    when(tasks.findById(9001L)).thenReturn(Optional.of(task));
    var service = service(tasks, agents, Clock.systemUTC());
    var research =
        new com.marketinghub.researchintelligence.v1.service.ResearchIntelligenceService(
            mock(
                com.marketinghub.repository.jpa.researchintelligence
                    .ResearchIntelligenceCardVersionRepository.class),
            agents);
    org.springframework.test.util.ReflectionTestUtils.setField(
        research, "clock", Clock.fixed(Instant.parse("2026-09-10T12:00:00Z"), ZoneOffset.UTC));
    org.springframework.test.util.ReflectionTestUtils.setField(
        service, "researchIntelligenceService", research);
    var response = service.claimedProcessTask("landing-generator", 9001L);
    assertThat(response.taskId()).isEqualTo(9001L);
    assertThat(response.sourceReference()).isEqualTo(task.getSourceReference());
    assertThat(response.researchIntelligence().routes().getFirst().cards())
        .extracting("cardId")
        .containsExactly("RI1-AAB0EC98AB06");
    String serialized = new ObjectMapper().findAndRegisterModules().writeValueAsString(response);
    assertThat(serialized)
        .contains("researchIntelligence", "sourceSha256", "Testar o primeiro resultado útil.");
  }

  /** Não entrega ao worker uma tarefa antiga quando o fluxo comercial já avançou para decisão. */
  @Test
  void doesNotClaimOperationOutsideCurrentSalesFlow() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent hermes = agent(17L, "growth-operator", "Hermes");
    var process = process("PUBLISHED", "Hermes");
    process.setProcessCode("operacao-otimizacao-experimento");
    AgentTask task = processTask(357L, hermes, process, "html", "PENDING");
    task.setSourceReference("experiment:91");
    when(agents.findByAgentKey("growth-operator")).thenReturn(Optional.of(hermes));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "growth-operator", "WORK", "PENDING"))
        .thenReturn(List.of(task));
    var service = service(repository, agents, Clock.systemUTC());
    var flow =
        mock(
            com.marketinghub.businessprocesschain.learningcycle.v1.service.SalesFlowResolver.class);
    when(flow.executionBlocker(process, "experiment:91"))
        .thenReturn("Retomar decisão na atividade 6.4.");
    org.springframework.test.util.ReflectionTestUtils.setField(service, "salesFlowResolver", flow);
    assertThat(service.claimEligibleProcessTask("growth-operator")).isEmpty();
    verify(flow).executionBlocker(process, "experiment:91");
    verify(repository, never()).save(any());
  }

  /** Impede que uma referência legada de plano contorne a segregação exigida pelo ciclo vigente. */
  @Test
  void doesNotClaimLegacyPlanOutsideCurrentSalesFlow() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent hermes = agent(17L, "growth-operator", "Hermes");
    var process = process("PUBLISHED", "Hermes");
    process.setProcessCode("operacao-otimizacao-experimento");
    String source = "commercial-plan:3@v1";
    AgentTask task = processTask(358L, hermes, process, "html", "PENDING");
    task.setSourceReference(source);
    when(agents.findByAgentKey("growth-operator")).thenReturn(Optional.of(hermes));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "growth-operator", "WORK", "PENDING"))
        .thenReturn(List.of(task));
    var service = service(repository, agents, Clock.systemUTC());
    var flow =
        mock(
            com.marketinghub.businessprocesschain.learningcycle.v1.service.SalesFlowResolver.class);
    var target = mock(AgentTaskTargetContextProvider.class);
    when(target.resolve(source, process.getProcessCode()))
        .thenReturn(
            Optional.of(
                new AgentTaskTargetResponse(
                    source, 91L, 4L, null, null, null, null, null, null, null, null, null)));
    when(flow.executionBlocker(4L, process, source))
        .thenReturn("Use a referência do experimento do ciclo.");
    org.springframework.test.util.ReflectionTestUtils.setField(service, "salesFlowResolver", flow);
    org.springframework.test.util.ReflectionTestUtils.setField(
        service, "taskTargetContextProvider", target);
    assertThat(service.claimEligibleProcessTask("growth-operator")).isEmpty();
    verify(flow).executionBlocker(4L, process, source);
    verify(repository, never()).save(any());
  }

  /** Reutiliza a atividade oficial existente quando a tela repete o mesmo comando. */
  @Test
  void reusesExistingHumanTaskForTheSameExecution() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    AgentTask existing =
        processTask(601L, dedalo, process("PUBLISHED", "Dédalo"), "html", "PENDING");
    existing.setSourceReference("experiment:88");
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("experiment:88"))
        .thenReturn(List.of(existing));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    AgentTaskResponse result =
        service.createByHumanIfAbsent(regularActivityRequest("Montar landing"));

    assertThat(result.id()).isEqualTo(601L);
    assertThat(result.status()).isEqualTo("PENDING");
    verify(repository, never()).save(any());
  }

  /** Distingue etapas do mesmo agente e da mesma convergência ao aplicar idempotência. */
  @Test
  void reusesOnlyTheMatchingOperationalActivity() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    Agent iris = agent(12L, "communication-director", "Íris");
    BusinessProcessDefinition landingProcess = process("PUBLISHED", "Íris");
    AgentTask select = processTask(701L, iris, landingProcess, "select", "PENDING");
    AgentTask html = processTask(704L, iris, landingProcess, "html", "PENDING");
    select.setSourceReference("commercial-plan:4@v3:convergence:14");
    html.setSourceReference("commercial-plan:4@v3:convergence:14");
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(
            "commercial-plan:4@v3:convergence:14"))
        .thenReturn(List.of(select, html));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    AgentTaskResponse result =
        service.createOperationalDelegationIfAbsent(
            new CreateAgentTaskByAgentRequest(
                "meta-ad-approver",
                "communication-director",
                "Materializar correção",
                "Aplicar somente a correção aprovada.",
                "HIGH",
                "commercial-plan:4@v3:convergence:14",
                9L,
                "html",
                false,
                null));

    assertThat(result.id()).isEqualTo(704L);
    assertThat(result.processActivityId()).isEqualTo("html");
    verify(repository, never()).save(any());
  }

  /** Preserva a tarefa do ciclo quando uma versão nova renomeia sua atividade equivalente. */
  @Test
  void reusesCompatibleActivityFromPreviousProcessVersion() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    Agent argos = agent(8L, "market-radar", "Argos");
    BusinessProcessDefinition previous = process("RETIRED", "Argos");
    previous.setId(48L);
    previous.setProcessCode("pde-opportunity-discovery");
    AgentTask existing = processTask(901L, argos, previous, "evidence", "PENDING");
    existing.setSourceReference("product-discovery-cycle:37");
    BusinessProcessDefinition current = process("PUBLISHED", "Argos");
    current.setId(49L);
    current.setProcessCode("pde-opportunity-discovery");
    current.setDiagramJson(
        "{\"nodes\":[{\"id\":\"inspiration\",\"type\":\"TASK\","
            + "\"label\":\"Qualificar fontes\",\"owner\":\"Argos\"}],\"edges\":[]}");
    when(agents.findByAgentKey("market-radar")).thenReturn(Optional.of(argos));
    when(processes.findById(49L)).thenReturn(Optional.of(current));
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("product-discovery-cycle:37"))
        .thenReturn(List.of(existing));
    AgentTaskService service =
        new AgentTaskService(repository, agents, processes, new ObjectMapper(), Clock.systemUTC());

    AgentTaskResponse result =
        service.createByHumanIfAbsentAcrossProcessVersions(
            new CreateAgentTaskRequest(
                "market-radar",
                "Marketing Hub",
                "Pesquisar oportunidade PDE #37",
                "Qualificar fontes.",
                "HIGH",
                "product-discovery-cycle:37",
                49L,
                "inspiration",
                false,
                null),
            List.of("inspiration", "evidence"));

    assertThat(result.id()).isEqualTo(901L);
    assertThat(result.processDefinitionId()).isEqualTo(48L);
    assertThat(result.processActivityId()).isEqualTo("evidence");
    verify(repository, never()).save(any());
  }

  /** Cria a primeira tarefa na versão atual quando o ciclo ainda não possui correlação. */
  @Test
  void createsTaskInCurrentVersionWhenProcessHistoryIsEmpty() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    Agent argos = agent(8L, "market-radar", "Argos");
    BusinessProcessDefinition current = process("PUBLISHED", "Argos");
    current.setId(49L);
    current.setProcessCode("pde-opportunity-discovery");
    current.setDiagramJson(
        "{\"nodes\":[{\"id\":\"inspiration\",\"type\":\"TASK\","
            + "\"label\":\"Qualificar fontes\",\"owner\":\"Argos\"}],\"edges\":[]}");
    when(agents.findByAgentKey("market-radar")).thenReturn(Optional.of(argos));
    when(processes.findById(49L)).thenReturn(Optional.of(current));
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("product-discovery-cycle:43"))
        .thenReturn(List.of());
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(902L);
              return task;
            });
    AgentTaskService service =
        new AgentTaskService(repository, agents, processes, new ObjectMapper(), Clock.systemUTC());

    AgentTaskResponse result =
        service.createByHumanIfAbsentAcrossProcessVersions(
            new CreateAgentTaskRequest(
                "market-radar",
                "Marketing Hub",
                "Pesquisar oportunidade PDE #43",
                "Qualificar fontes.",
                "HIGH",
                "product-discovery-cycle:43",
                49L,
                "inspiration",
                false,
                null),
            List.of("inspiration", "evidence"));

    assertThat(result.id()).isEqualTo(902L);
    assertThat(result.processDefinitionId()).isEqualTo(49L);
    assertThat(result.processActivityId()).isEqualTo("inspiration");
    verify(repository).save(any(AgentTask.class));
  }

  /**
   * Preserva bloqueio ou cancelamento e só repete uma conclusão quando o gate exige revalidação.
   */
  @ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"BLOCKED", "CANCELLED", "COMPLETED"})
  void retriesBlockedHumanReviewAndRefreshesPendingContext(String previousStatus) {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\",\"label\":\"Montar HTML\","
            + "\"owner\":\"Psique\"},{\"id\":\"customer\",\"type\":\"TASK\","
            + "\"label\":\"Avaliar percepção\",\"owner\":\"Psique\"}]}");
    AgentTask blocked = processTask(601L, psique, process, "customer", previousStatus);
    blocked.setSourceReference("commercial-plan:4@v3:journey");
    AtomicReference<AgentTask> saved = new AtomicReference<>();
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("commercial-plan:4@v3:journey"))
        .thenReturn(List.of(blocked));
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              if (task.getId() == null) task.setId(602L);
              saved.set(task);
              return task;
            });
    AgentTaskService service =
        new AgentTaskService(repository, agents, processes, new ObjectMapper(), Clock.systemUTC());
    CreateAgentTaskRequest request =
        new CreateAgentTaskRequest(
            "customer-agent",
            "Operador",
            "Retomar avaliação",
            "Snapshot canônico atualizado.",
            "HIGH",
            "commercial-plan:4@v3:journey",
            9L,
            "customer",
            false,
            null);

    if ("COMPLETED".equals(previousStatus)) {
      assertThat(service.retryBlockedByHumanOrRefreshPending(request).id()).isEqualTo(601L);
    }
    AgentTaskResponse retry =
        "COMPLETED".equals(previousStatus)
            ? service.retryBlockedByHumanOrRefreshPending(request, true)
            : service.retryBlockedByHumanOrRefreshPending(request);
    assertThat(blocked.getStatus()).isEqualTo(previousStatus);

    assertThat(retry.id()).isEqualTo(602L);
    assertThat(retry.status()).isEqualTo("PENDING");
    assertThat(saved.get().getDescription()).isEqualTo("Snapshot canônico atualizado.");

    AgentTask pending = saved.get();
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("commercial-plan:4@v3:journey"))
        .thenReturn(List.of(blocked, pending));
    request =
        new CreateAgentTaskRequest(
            "customer-agent",
            "Operador",
            "Retomar avaliação",
            "Snapshot canônico mais recente.",
            "HIGH",
            "commercial-plan:4@v3:journey",
            9L,
            "customer",
            false,
            null);

    AgentTaskResponse reused = service.retryBlockedByHumanOrRefreshPending(request);

    assertThat(reused.id()).isEqualTo(602L);
    assertThat(saved.get().getDescription()).isEqualTo("Snapshot canônico mais recente.");
    assertThat(service.retryBlockedByHumanOrRefreshPending(request, true).id()).isEqualTo(602L);
    pending.setStatus("IN_PROGRESS");
    assertThat(service.retryBlockedByHumanOrRefreshPending(request, true).id()).isEqualTo(602L);
  }

  /** Preserva a ocorrência terminal e abre outra numerada sem misturar tentativas nem objetivos. */
  @ParameterizedTest
  @ValueSource(strings = {"COMPLETED", "CANCELLED"})
  void persistsActivityInstanceAndGroupsItsAttempts(String terminalStatus) {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    BusinessProcessActivityInstanceRepository instances =
        mock(BusinessProcessActivityInstanceRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    BusinessProcessActivityDefinitionRepository activities =
        mock(BusinessProcessActivityDefinitionRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition process = process("PUBLISHED", "Dédalo");
    BusinessProcessActivityDefinition activity = new BusinessProcessActivityDefinition();
    activity.setId(401L);
    activity.setProcessDefinition(process);
    activity.setActivityId("html");
    activity.setName("Montar HTML");
    activity.setObjective("Entregar HTML funcional e responsivo.");
    AtomicReference<AgentTask> savedTask = new AtomicReference<>();
    AtomicReference<BusinessProcessActivityInstance> savedInstance = new AtomicReference<>();
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    when(activities.findByProcessDefinitionIdAndActivityId(9L, "html"))
        .thenReturn(Optional.of(activity));
    when(instances.findTopByActivityDefinitionIdAndSourceReferenceOrderByOccurrenceNumberDesc(
            401L, "experiment:88"))
        .thenReturn(Optional.empty());
    when(instances.save(any(BusinessProcessActivityInstance.class)))
        .thenAnswer(
            invocation -> {
              BusinessProcessActivityInstance value = invocation.getArgument(0);
              if (value.getId() == null) value.setId(501L);
              savedInstance.set(value);
              return value;
            });
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask value = invocation.getArgument(0);
              if (value.getId() == null) value.setId(601L);
              savedTask.set(value);
              return value;
            });
    when(repository.findById(601L)).thenAnswer(ignored -> Optional.ofNullable(savedTask.get()));
    when(repository.findByActivityInstanceIdOrderByCreatedAtAscIdAsc(501L))
        .thenAnswer(ignored -> savedTask.get() == null ? List.of() : List.of(savedTask.get()));
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("experiment:88"))
        .thenAnswer(ignored -> savedTask.get() == null ? List.of() : List.of(savedTask.get()));
    Instant now = Instant.parse("2026-08-25T18:00:00Z");
    AgentTaskService service =
        new AgentTaskService(
            repository,
            instances,
            agents,
            processes,
            activities,
            null,
            new ObjectMapper(),
            null,
            Clock.fixed(now, ZoneOffset.UTC));
    AgentTaskResponse created =
        service.createByHuman(
            new CreateAgentTaskRequest(
                "landing-generator",
                "Operador",
                "Montar landing",
                "Entregar HTML responsivo.",
                "HIGH",
                "experiment:88",
                9L,
                "html",
                false,
                null));
    service.updateStatus(created.id(), new UpdateAgentTaskStatusRequest("IN_PROGRESS"));
    service.updateStatus(created.id(), new UpdateAgentTaskStatusRequest(terminalStatus));

    BusinessProcessActivityInstance instance = savedInstance.get();
    assertThat(savedTask.get().getActivityInstance()).isSameAs(instance);
    assertThat(savedTask.get().getReceivedAt()).isEqualTo(now);
    assertThat(instance.getStatus()).isEqualTo(terminalStatus);
    assertThat(instance.isObjectiveAchieved()).isEqualTo("COMPLETED".equals(terminalStatus));
    assertThat(instance.getEnteredAt()).isEqualTo(now);
    assertThat(instance.getExitedAt()).isEqualTo(now);
    ProcessInstanceResponse processInstance = service.processInstances("experiment:88").getFirst();
    assertThat(processInstance.activities()).hasSize(1);
    assertThat(processInstance.activities().getFirst().activityName()).isEqualTo("Montar HTML");
    assertThat(processInstance.activities().getFirst().objective())
        .isEqualTo("Entregar HTML funcional e responsivo.");
    assertThat(processInstance.activities().getFirst().tasks()).hasSize(1);
    assertThat(processInstance.activities().getFirst().tasks().getFirst().attemptNumber()).isOne();

    when(instances.findTopByActivityDefinitionIdAndSourceReferenceOrderByOccurrenceNumberDesc(
            401L, "experiment:88"))
        .thenReturn(Optional.of(instance));
    when(instances.save(any(BusinessProcessActivityInstance.class)))
        .thenAnswer(
            invocation -> {
              BusinessProcessActivityInstance value = invocation.getArgument(0);
              if (value.getId() == null) value.setId(502L);
              savedInstance.set(value);
              return value;
            });
    AgentTask original = savedTask.get();
    service.createByHuman(
        new CreateAgentTaskRequest(
            "landing-generator",
            "Operador",
            "Nova ocorrência",
            "Entregar HTML responsivo.",
            "HIGH",
            "experiment:88",
            9L,
            "html",
            false,
            null));
    assertThat(savedInstance.get().getId()).isEqualTo(502L);
    assertThat(savedInstance.get().getOccurrenceNumber()).isEqualTo(2);
    assertThat(savedInstance.get().getSourceReference()).isEqualTo("experiment:88");
    assertThat(savedInstance.get().getStatus()).isEqualTo("PENDING");
    assertThat(savedInstance.get().isObjectiveAchieved()).isFalse();
    assertThat(instance.getStatus()).isEqualTo(terminalStatus);
    assertThat(original.getActivityInstance()).isSameAs(instance);
    assertThat(savedTask.get().getActivityInstance()).isNotSameAs(instance);
  }

  /** Conclui a ocorrência conjunta somente depois dos pareceres de Psique e Têmis. */
  @Test
  void completesCoauthoredActivityOnlyAfterEveryAgentFinishes() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    BusinessProcessActivityInstanceRepository instances =
        mock(BusinessProcessActivityInstanceRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    BusinessProcessActivityDefinitionRepository activities =
        mock(BusinessProcessActivityDefinitionRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    Agent themis = agent(6L, "meta-ad-approver", "Têmis");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique e Têmis");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\",\"label\":\"Validar PDE\","
            + "\"owner\":\"Psique e Têmis\",\"responsibleAgentKeys\":[\"customer-agent\","
            + "\"meta-ad-approver\"]}]}");
    BusinessProcessActivityDefinition activity = new BusinessProcessActivityDefinition();
    activity.setId(401L);
    activity.setProcessDefinition(process);
    activity.setActivityId("html");
    activity.setName("Validar PDE");
    activity.setObjective("Comprovar fatos, controle e valor.");
    List<AgentTask> savedTasks = new ArrayList<>();
    AtomicReference<BusinessProcessActivityInstance> savedInstance = new AtomicReference<>();
    AtomicLong taskSequence = new AtomicLong(600L);
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(themis));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    when(activities.findByProcessDefinitionIdAndActivityId(9L, "html"))
        .thenReturn(Optional.of(activity));
    when(instances.findTopByActivityDefinitionIdAndSourceReferenceOrderByOccurrenceNumberDesc(
            401L, "experiment:90"))
        .thenAnswer(ignored -> Optional.ofNullable(savedInstance.get()));
    when(instances.save(any(BusinessProcessActivityInstance.class)))
        .thenAnswer(
            invocation -> {
              BusinessProcessActivityInstance value = invocation.getArgument(0);
              if (value.getId() == null) value.setId(501L);
              savedInstance.set(value);
              return value;
            });
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              if (task.getId() == null) {
                task.setId(taskSequence.incrementAndGet());
                savedTasks.add(task);
              }
              return task;
            });
    when(repository.findById(any(Long.class)))
        .thenAnswer(
            invocation ->
                savedTasks.stream()
                    .filter(task -> task.getId().equals(invocation.getArgument(0)))
                    .findFirst());
    when(repository.findByActivityInstanceIdOrderByCreatedAtAscIdAsc(501L))
        .thenAnswer(ignored -> List.copyOf(savedTasks));
    Instant now = Instant.parse("2026-08-27T22:00:00Z");
    AgentTaskService service =
        new AgentTaskService(
            repository,
            instances,
            agents,
            processes,
            activities,
            null,
            new ObjectMapper(),
            null,
            Clock.fixed(now, ZoneOffset.UTC));

    AgentTaskResponse psiqueTask = service.createByHuman(coauthorRequest("customer-agent"));
    AgentTaskResponse themisTask = service.createByHuman(coauthorRequest("meta-ad-approver"));
    service.updateStatus(psiqueTask.id(), new UpdateAgentTaskStatusRequest("IN_PROGRESS"));
    service.updateStatus(psiqueTask.id(), new UpdateAgentTaskStatusRequest("COMPLETED"));

    assertThat(savedInstance.get().getStatus()).isEqualTo("PENDING");
    assertThat(savedInstance.get().isObjectiveAchieved()).isFalse();

    service.updateStatus(themisTask.id(), new UpdateAgentTaskStatusRequest("IN_PROGRESS"));
    service.updateStatus(themisTask.id(), new UpdateAgentTaskStatusRequest("COMPLETED"));

    assertThat(savedInstance.get().getStatus()).isEqualTo("COMPLETED");
    assertThat(savedInstance.get().isObjectiveAchieved()).isTrue();
    assertThat(savedTasks)
        .extracting(task -> task.getAssignedAgent().getAgentKey())
        .containsExactly("customer-agent", "meta-ad-approver");
  }

  /** Substitui o bloqueio pela correção mais recente e preserva um ciclo já encerrado. */
  @Test
  void resolvesRetryAndOpensAnotherOccurrenceAfterCompletion() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    BusinessProcessActivityInstanceRepository instances =
        mock(BusinessProcessActivityInstanceRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    BusinessProcessActivityDefinitionRepository activities =
        mock(BusinessProcessActivityDefinitionRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition process = process("PUBLISHED", "Dédalo");
    BusinessProcessActivityDefinition activity = new BusinessProcessActivityDefinition();
    activity.setId(401L);
    activity.setProcessDefinition(process);
    activity.setActivityId("html");
    activity.setName("Montar HTML");
    List<AgentTask> savedTasks = new ArrayList<>();
    List<BusinessProcessActivityInstance> savedInstances = new ArrayList<>();
    AtomicLong taskSequence = new AtomicLong(600L);
    AtomicLong instanceSequence = new AtomicLong(500L);
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    when(activities.findByProcessDefinitionIdAndActivityId(9L, "html"))
        .thenReturn(Optional.of(activity));
    when(instances.findTopByActivityDefinitionIdAndSourceReferenceOrderByOccurrenceNumberDesc(
            401L, "experiment:88"))
        .thenAnswer(
            ignored ->
                savedInstances.isEmpty()
                    ? Optional.empty()
                    : Optional.of(savedInstances.getLast()));
    when(instances.save(any(BusinessProcessActivityInstance.class)))
        .thenAnswer(
            invocation -> {
              BusinessProcessActivityInstance value = invocation.getArgument(0);
              if (value.getId() == null) {
                value.setId(instanceSequence.incrementAndGet());
                savedInstances.add(value);
              }
              return value;
            });
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask value = invocation.getArgument(0);
              if (value.getId() == null) {
                value.setId(taskSequence.incrementAndGet());
                savedTasks.add(value);
              }
              return value;
            });
    when(repository.findById(any(Long.class)))
        .thenAnswer(
            invocation ->
                savedTasks.stream()
                    .filter(task -> task.getId().equals(invocation.getArgument(0)))
                    .findFirst());
    when(repository.findByActivityInstanceIdOrderByCreatedAtAscIdAsc(any(Long.class)))
        .thenAnswer(
            invocation ->
                savedTasks.stream()
                    .filter(
                        task ->
                            task.getActivityInstance().getId().equals(invocation.getArgument(0)))
                    .toList());
    AgentTaskService service =
        new AgentTaskService(
            repository,
            instances,
            agents,
            processes,
            activities,
            null,
            new ObjectMapper(),
            null,
            Clock.fixed(Instant.parse("2026-08-25T18:00:00Z"), ZoneOffset.UTC));

    AgentTaskResponse first = service.createByHuman(regularActivityRequest("Primeira tentativa"));
    service.updateStatus(first.id(), new UpdateAgentTaskStatusRequest("IN_PROGRESS"));
    service.updateStatus(first.id(), new UpdateAgentTaskStatusRequest("BLOCKED"));
    AgentTaskResponse retry = service.createByHuman(regularActivityRequest("Correção"));
    service.updateStatus(retry.id(), new UpdateAgentTaskStatusRequest("IN_PROGRESS"));
    service.updateStatus(retry.id(), new UpdateAgentTaskStatusRequest("COMPLETED"));

    assertThat(savedInstances).hasSize(1);
    assertThat(savedInstances.getFirst().getStatus()).isEqualTo("COMPLETED");
    assertThat(savedInstances.getFirst().isObjectiveAchieved()).isTrue();
    service.createByHuman(regularActivityRequest("Novo ciclo"));
    assertThat(savedInstances).hasSize(2);
    assertThat(savedInstances.getFirst().getStatus()).isEqualTo("COMPLETED");
    assertThat(savedInstances.getLast().getOccurrenceNumber()).isEqualTo(2);
    assertThat(savedTasks.getLast().getActivityInstance()).isSameAs(savedInstances.getLast());
  }

  /** Encerra tarefas reabríveis quando a entidade comercial não pode mais avançar. */
  @Test
  void cancelsActiveTasksForTerminalExperiment() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask pending = new AgentTask();
    pending.setId(188L);
    pending.setStatus("PENDING");
    pending.setCreatedAt(Instant.parse("2026-08-22T22:33:54Z"));
    pending.setUpdatedAt(pending.getCreatedAt());
    AgentTask completed = new AgentTask();
    completed.setId(187L);
    completed.setStatus("COMPLETED");
    completed.setCreatedAt(Instant.parse("2026-08-22T22:24:33Z"));
    completed.setUpdatedAt(completed.getCreatedAt());
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("experiment:88"))
        .thenReturn(List.of(completed, pending));
    Clock clock = Clock.fixed(Instant.parse("2026-08-23T01:45:00Z"), ZoneOffset.UTC);
    AgentTaskService service =
        new AgentTaskService(
            repository,
            mock(AgentRepository.class),
            mock(BusinessProcessDefinitionRepository.class),
            new ObjectMapper(),
            clock);

    int cancelled =
        service.cancelActiveTasksBySourceReference(
            "experiment:88", "Trava financeira encerrada sem resultado primário.");

    assertThat(cancelled).isEqualTo(1);
    assertThat(pending.getStatus()).isEqualTo("CANCELLED");
    assertThat(pending.getExecutionError())
        .isEqualTo("Trava financeira encerrada sem resultado primário.");
    assertThat(pending.getUpdatedAt()).isEqualTo(Instant.parse("2026-08-23T01:45:00Z"));
    assertThat(completed.getStatus()).isEqualTo("COMPLETED");
    verify(repository).saveAll(List.of(pending));
  }

  /** Vincula a nova tarefa humana a uma atividade publicada do responsável correto. */
  @Test
  void createsHumanTaskBoundToPublishedActivity() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition process = process("PUBLISHED", "Dédalo");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(71L);
              return task;
            });
    AgentTaskService service =
        new AgentTaskService(repository, agents, processes, new ObjectMapper(), Clock.systemUTC());

    var bigIdeas = mock(com.marketinghub.product.bigidea.v1.service.BigIdeaTaskContext.class);
    ReflectionTestUtils.setField(service, "bigIdeaContext", bigIdeas);
    org.mockito.Mockito.doAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              assertThat(task.getId()).isNull();
              task.setProductBigIdeaJson("{\"status\":\"DEFINED\",\"revision\":1}");
              return null;
            })
        .when(bigIdeas)
        .pin(any());

    AgentTaskResponse response =
        service.createByHuman(
            new CreateAgentTaskRequest(
                "landing-generator",
                "Operador",
                "Montar landing",
                "Entregar HTML responsivo.",
                "HIGH",
                "experiment:88",
                9L,
                "html",
                false,
                null));

    verify(bigIdeas).pin(any(AgentTask.class));
    assertThat(response.processDefinitionId()).isEqualTo(9L);
    assertThat(response.processActivityName()).isEqualTo("Montar HTML");
    assertThat(response.exceptional()).isFalse();
  }

  /** Permite continuar somente a versão aposentada que foi congelada na execução independente. */
  @Test
  void resumesOnlyThePinnedIndependentProcessVersion() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    var independent =
        mock(
            com.marketinghub.repository.jpa.businessprocess
                .IndependentBusinessProcessExecutionRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition original = process("RETIRED", "Dédalo");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(processes.findById(9L)).thenReturn(Optional.of(original));
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(902L);
              return task;
            });
    AgentTaskService service =
        new AgentTaskService(repository, agents, processes, new ObjectMapper(), Clock.systemUTC());
    org.springframework.test.util.ReflectionTestUtils.setField(
        service, "independentExecutions", independent);
    var request =
        new CreateAgentTaskRequest(
            "landing-generator",
            "Operador",
            "Retomar atividade",
            "Aplicar correção preservando a execução.",
            "HIGH",
            "independent-test:305",
            9L,
            "html",
            false,
            null);
    assertThatThrownBy(() -> service.createByHuman(request))
        .hasMessageContaining("versão publicada");
    when(independent.existsBySourceReferenceAndProcessDefinitionId("independent-test:305", 9L))
        .thenReturn(true);
    assertThat(service.createByHuman(request).processDefinitionId()).isEqualTo(9L);
    original.setStatus("DRAFT");
    assertThatThrownBy(() -> service.createByHuman(request))
        .hasMessageContaining("versão publicada");
  }

  /** Vincula Hermes à atividade cujo responsável usa seu nome funcional no BPM publicado. */
  @Test
  void createsHumanTaskBoundByAgentFunctionalName() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    Agent hermes = agent(1L, "growth-operator", "Hermes");
    hermes.setName("Operador de Crescimento");
    BusinessProcessDefinition process = process("PUBLISHED", "Operador de Crescimento");
    when(agents.findByAgentKey("growth-operator")).thenReturn(Optional.of(hermes));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(72L);
              return task;
            });
    AgentTaskService service =
        new AgentTaskService(repository, agents, processes, new ObjectMapper(), Clock.systemUTC());

    AgentTaskResponse response =
        service.createByHuman(
            new CreateAgentTaskRequest(
                "growth-operator",
                "Usuário do Marketing Hub",
                "Verificar integridade dos eventos",
                "Confirmar visita, checkout, venda e entrega sem duplicidade.",
                "HIGH",
                "experiment:88",
                9L,
                "html",
                false,
                null));

    assertThat(response.assignedAgentKey()).isEqualTo("growth-operator");
    assertThat(response.sourceReference()).isEqualTo("experiment:88");
    assertThat(response.processActivityName()).isEqualTo("Montar HTML");
  }

  /** Aceita somente as identidades técnicas declaradas para uma atividade de coautoria. */
  @Test
  void validatesEveryDeclaredCoauthorByAgentKey() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    Agent themis = agent(6L, "meta-ad-approver", "Têmis");
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique e Têmis");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\",\"label\":\"Validar PDE\","
            + "\"owner\":\"Revisão conjunta\",\"responsibleAgentKeys\":[\"customer-agent\","
            + "\"meta-ad-approver\"]}]}");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(themis));
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    AtomicLong sequence = new AtomicLong(80L);
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(sequence.incrementAndGet());
              return task;
            });
    AgentTaskService service =
        new AgentTaskService(repository, agents, processes, new ObjectMapper(), Clock.systemUTC());

    AgentTaskResponse psiqueTask = service.createByHuman(coauthorRequest("customer-agent"));
    AgentTaskResponse themisTask = service.createByHuman(coauthorRequest("meta-ad-approver"));

    assertThat(psiqueTask.assignedAgentKey()).isEqualTo("customer-agent");
    assertThat(themisTask.assignedAgentKey()).isEqualTo("meta-ad-approver");
    assertThatThrownBy(() -> service.createByHuman(coauthorRequest("landing-generator")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("outro responsável");
  }

  /** Importa um parecer real já concluído com evidência e consumo no vínculo BPM publicado. */
  @Test
  void recordsImportedCompletedReview() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"customer\",\"type\":\"TASK\",\"label\":\"Avaliar percepção\",\"owner\":\"Psique\"}]}");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    AtomicReference<AgentTask> saved = new AtomicReference<>();
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(72L);
              saved.set(task);
              return task;
            });
    when(repository.findById(72L)).thenAnswer(ignored -> Optional.ofNullable(saved.get()));
    Instant now = Instant.parse("2026-08-25T12:00:00Z");
    AgentTaskService service =
        new AgentTaskService(
            repository,
            agents,
            processes,
            new ObjectMapper(),
            null,
            Clock.fixed(now, ZoneOffset.UTC));

    AgentTaskResponse response =
        service.recordImportedCompletedTask(
            new ImportedCompletedAgentTask(
                "customer-agent",
                "Operador humano",
                "Parecer importado",
                "Preserva o parecer local.",
                "commercial-plan:4@v3",
                9L,
                "customer",
                "{\"decision\":\"APPROVED\"}",
                "{\"creativePackageId\":\"abc\"}",
                List.of(new AgentTaskModelUsageRequest("gpt-5.6-sol", "STANDARD", 100L, 20L, 10L)),
                new AgentTaskExecutionAuditRequest(
                    "MODEL",
                    "gpt-5.6-sol",
                    "high",
                    "Núcleo de Psique.\n\nAvalie o pacote importado.",
                    "Núcleo de Psique.",
                    "Avalie o pacote importado.",
                    List.of())));

    assertThat(response.status()).isEqualTo("COMPLETED");
    assertThat(response.resultJson()).contains("APPROVED");
    assertThat(response.evidenceJson()).contains("creativePackageId");
    assertThat(response.inputTokens()).isEqualTo(100L);
    assertThat(response.receivedAt()).isEqualTo(now);
    assertThat(response.deliveredAt()).isEqualTo(now);
  }

  /** Vincula uma tarefa excepcional pendente sem perder sua identidade e seu histórico. */
  @Test
  void bindsPendingExceptionalTaskToPublishedActivity() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition process = process("PUBLISHED", "Dédalo");
    AgentTask task = new AgentTask();
    task.setId(40L);
    task.setAssignedAgent(dedalo);
    task.setRequestedByType("HUMAN");
    task.setRequestedByName("Operador de Crescimento");
    task.setTitle("Cadastrar exemplos reais");
    task.setDescription("Cadastrar referências auditáveis.");
    task.setPriority("HIGH");
    task.setStatus("PENDING");
    task.setTaskKind("WORK");
    task.setExceptional(true);
    task.setExceptionReason("Processo ainda não possuía a atividade.");
    task.setCreatedAt(Instant.parse("2026-08-15T21:30:22Z"));
    task.setUpdatedAt(task.getCreatedAt());
    when(repository.findById(40L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(40L)).thenReturn(Optional.of(task));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    when(repository.save(task)).thenReturn(task);
    AgentTaskService service =
        new AgentTaskService(
            repository,
            mock(AgentRepository.class),
            processes,
            new ObjectMapper(),
            Clock.fixed(Instant.parse("2026-08-15T21:40:00Z"), ZoneOffset.UTC));

    AgentTaskResponse response =
        service.bindProcess(40L, new BindAgentTaskProcessRequest(9L, "html"));

    assertThat(response.id()).isEqualTo(40L);
    assertThat(response.processDefinitionId()).isEqualTo(9L);
    assertThat(response.processActivityName()).isEqualTo("Montar HTML");
    assertThat(response.exceptional()).isFalse();
    assertThat(response.exceptionReason()).isNull();
  }

  /** Impede migrar tarefa que um executor já recebeu. */
  @Test
  void rejectsBindingAfterTaskWasReceived() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task = new AgentTask();
    task.setId(40L);
    task.setExceptional(true);
    task.setStatus("IN_PROGRESS");
    task.setReceivedAt(Instant.parse("2026-08-15T21:35:00Z"));
    when(repository.findById(40L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(40L)).thenReturn(Optional.of(task));

    assertThatThrownBy(
            () ->
                service(repository, mock(AgentRepository.class), Clock.systemUTC())
                    .bindProcess(40L, new BindAgentTaskProcessRequest(9L, "html")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("pendente e ainda não recebida");
    verify(repository, never()).save(any());
  }

  /** Bloqueia tarefa sem processo quando ela não foi declarada como exceção. */
  @Test
  void rejectsHumanTaskWithoutProcess() {
    AgentRepository agents = mock(AgentRepository.class);
    when(agents.findByAgentKey("landing-generator"))
        .thenReturn(Optional.of(agent(7L, "landing-generator", "Dédalo")));
    AgentTaskService service = service(mock(AgentTaskRepository.class), agents, Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.createByHuman(
                    new CreateAgentTaskRequest(
                        "landing-generator",
                        "Operador",
                        "Montar landing",
                        "Entregar HTML.",
                        "HIGH",
                        null,
                        null,
                        null,
                        false,
                        null)))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("Selecione um processo publicado");
  }

  /** Exige causa auditável para trabalho excepcional fora do catálogo. */
  @Test
  void rejectsExceptionalTaskWithoutReason() {
    AgentRepository agents = mock(AgentRepository.class);
    when(agents.findByAgentKey("landing-generator"))
        .thenReturn(Optional.of(agent(7L, "landing-generator", "Dédalo")));
    AgentTaskService service = service(mock(AgentTaskRepository.class), agents, Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.createByHuman(
                    new CreateAgentTaskRequest(
                        "landing-generator",
                        "Operador",
                        "Incidente",
                        "Corrigir incidente.",
                        "URGENT",
                        null,
                        null,
                        null,
                        true,
                        " ")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("exige justificativa");
  }

  /** Registra delegação entre agentes preservando as duas identidades. */
  @Test
  void createsTaskDelegatedByAnotherAgent() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent requester = agent(1L, "financial-agent", "Plutus");
    Agent assignee = agent(8L, "videomaker", "Apolo");
    when(agents.findByAgentKey("financial-agent")).thenReturn(Optional.of(requester));
    when(agents.findByAgentKey("videomaker")).thenReturn(Optional.of(assignee));
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(41L);
              return task;
            });
    Instant now = Instant.parse("2026-08-11T15:00:00Z");
    AgentTaskService service = service(repository, agents, Clock.fixed(now, ZoneOffset.UTC));

    AgentTaskResponse response =
        service.createByAgent(
            new CreateAgentTaskByAgentRequest(
                "financial-agent",
                "videomaker",
                "Produzir vídeo",
                "Produzir dentro do orçamento aprovado.",
                "HIGH",
                "musa-v7"));

    assertThat(response.assignedAgentNickname()).isEqualTo("Apolo");
    assertThat(response.requestedByName()).isEqualTo("Plutus");
    assertThat(response.requestedByType()).isEqualTo("AGENT");
    assertThat(response.exceptional()).isTrue();
    assertThat(response.exceptionReason()).contains("sem atividade BPM");
    assertThat(response.status()).isEqualTo("PENDING");
    assertThat(response.createdAt()).isEqualTo(now);
    assertThat(response.receivedAt()).isNull();
    assertThat(response.deliveredAt()).isNull();
  }

  /** Conclui delegação operacional somente depois de copiar sua auditoria técnica integral. */
  @Test
  void completesOperationalDelegationWithExecutionAudit() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task = new AgentTask();
    task.setId(51L);
    task.setAssignedAgent(agent(7L, "landing-generator", "Dédalo"));
    task.setRequestedByType("AGENT");
    task.setRequestedByName("Backend");
    task.setTitle("Gerar landing");
    task.setDescription("Materializar a candidata aprovada.");
    task.setPriority("HIGH");
    task.setStatus("IN_PROGRESS");
    task.setTaskKind("WORK");
    task.setCreatedAt(Instant.parse("2026-08-29T01:00:00Z"));
    task.setUpdatedAt(task.getCreatedAt());
    when(repository.findTopByAssignedAgentAgentKeyAndSourceReferenceOrderByUpdatedAtDescIdDesc(
            "landing-generator", "landing-cycle:41"))
        .thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);

    service(repository, mock(AgentRepository.class), Clock.systemUTC())
        .finishOperationalDelegation(
            "landing-generator",
            "landing-cycle:41",
            true,
            new AgentTaskExecutionAuditRequest(
                "MODEL",
                "gpt-5.6-sol",
                "high",
                "Núcleo de Dédalo.\n\nExecute o ciclo 41.",
                "Núcleo de Dédalo.",
                "Execute o ciclo 41.",
                List.of()),
            List.of(new AgentTaskModelUsageRequest("gpt-5.6-sol", "STANDARD", 100L, 20L, 30L)),
            null);

    assertThat(task.getStatus()).isEqualTo("COMPLETED");
    assertThat(task.getExecutionMode()).isEqualTo("MODEL");
    assertThat(task.getExecutionReasoningEffort()).isEqualTo("high");
    assertThat(task.getExecutionPrompt()).isEqualTo("Núcleo de Dédalo.\n\nExecute o ciclo 41.");
    assertThat(task.getExecutionAgentPrompt()).isEqualTo("Núcleo de Dédalo.");
    assertThat(task.getExecutionActivityPrompt()).isEqualTo("Execute o ciclo 41.");
    assertThat(task.getInputTokens()).isEqualTo(100L);
    assertThat(task.getDeliveredAt()).isNotNull();
  }

  /** Registra a entrega no instante da primeira conclusão da tarefa. */
  @Test
  void recordsResultDeliveryWhenTaskCompletes() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task = new AgentTask();
    task.setId(52L);
    task.setAssignedAgent(agent(8L, "videomaker", "Apolo"));
    task.setRequestedByType("HUMAN");
    task.setRequestedByName("Operador");
    task.setTitle("Entregar storyboard");
    task.setDescription("Entregar resultado auditável.");
    task.setPriority("HIGH");
    task.setStatus("IN_PROGRESS");
    task.setTaskKind("WORK");
    Instant receivedAt = Instant.parse("2026-08-15T10:00:00Z");
    Instant deliveredAt = Instant.parse("2026-08-15T10:30:00Z");
    task.setReceivedAt(receivedAt);
    task.setCreatedAt(receivedAt);
    task.setUpdatedAt(receivedAt);
    when(repository.findById(52L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(52L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    AgentTaskService service =
        service(repository, mock(AgentRepository.class), Clock.fixed(deliveredAt, ZoneOffset.UTC));

    AgentTaskResponse response =
        service.updateStatus(52L, new UpdateAgentTaskStatusRequest("COMPLETED"));

    assertThat(response.receivedAt()).isEqualTo(receivedAt);
    assertThat(response.deliveredAt()).isEqualTo(deliveredAt);
  }

  /** Registra gate pendente na mesa sem conceder aprovação ao solicitante. */
  @Test
  void createsPendingGateForAnyRegisteredAgent() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent requester = agent(7L, "landing-generator", "Dédalo");
    Agent assignee = agent(6L, "meta-ad-approver", "Têmis");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(requester));
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(assignee));
    when(repository.save(any(AgentTask.class)))
        .thenAnswer(
            invocation -> {
              AgentTask task = invocation.getArgument(0);
              task.setId(42L);
              return task;
            });
    when(repository.findById(42L))
        .thenAnswer(
            invocation -> {
              AgentTask task = new AgentTask();
              task.setId(42L);
              task.setAssignedAgent(assignee);
              task.setRequestedByAgent(requester);
              task.setRequestedByType("AGENT");
              task.setRequestedByName("Dédalo");
              task.setTitle("Revisar landing");
              task.setDescription("Validar evidências independentes.");
              task.setPriority("HIGH");
              task.setStatus("PENDING");
              task.setTaskKind("WORK");
              task.setCreatedAt(Instant.now());
              task.setUpdatedAt(task.getCreatedAt());
              return Optional.of(task);
            });
    AgentTaskService service = service(repository, agents, Clock.systemUTC());

    AgentTaskResponse gate =
        service.createGateByAgent(
            new CreateAgentTaskByAgentRequest(
                "landing-generator",
                "meta-ad-approver",
                "Revisar landing",
                "Validar evidências independentes.",
                "HIGH",
                "experiment:88"),
            "LANDING_QUALITY_APPROVAL");

    assertThat(gate.taskKind()).isEqualTo("GATE_DECISION");
    assertThat(gate.gateCode()).isEqualTo("LANDING_QUALITY_APPROVAL");
    assertThat(gate.gateStatus()).isEqualTo("PENDING");
  }

  /** Retorna somente a caixa do destinatário consultado. */
  @Test
  void listsSegregatedInbox() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent assignee = agent(7L, "landing-generator", "Dédalo");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(assignee));
    when(repository.findByAssignedAgentAgentKeyOrderByCreatedAtDescIdDesc("landing-generator"))
        .thenReturn(List.of());
    AgentTaskService service = service(repository, agents, Clock.systemUTC());

    assertThat(service.inbox("landing-generator")).isEmpty();
  }

  /** Reúne em uma fila central somente tarefas que ainda exigem atuação. */
  @Test
  void listsActiveTasksAcrossAgents() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    Agent assignee = agent(8L, "videomaker", "Apolo");
    AgentTask task = new AgentTask();
    task.setId(91L);
    task.setAssignedAgent(assignee);
    task.setRequestedByType("HUMAN");
    task.setRequestedByName("Operador");
    task.setTitle("Finalizar vídeo MUSA");
    task.setDescription("Concluir montagem e QA.");
    task.setPriority("URGENT");
    task.setStatus("IN_PROGRESS");
    task.setTaskKind("WORK");
    task.setCreatedAt(Instant.parse("2026-08-12T10:00:00Z"));
    task.setUpdatedAt(task.getCreatedAt());
    when(repository.findByStatusInOrderByUpdatedAtDescIdDesc(
            List.of("IN_PROGRESS", "BLOCKED", "PENDING")))
        .thenReturn(List.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThat(service.activeTasks())
        .singleElement()
        .satisfies(
            result -> {
              assertThat(result.assignedAgentNickname()).isEqualTo("Apolo");
              assertThat(result.status()).isEqualTo("IN_PROGRESS");
            });
  }

  /** Reconstrói falha com intenção, contexto, evidência, saída e limite de autoridade. */
  @Test
  void exposesGovernedFailureAuditWithoutTechnicalLogs() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    Agent assignee = agent(1L, "growth-operator", "Hermes");
    assignee.setAuthorityPolicy("Somente leitura; gasto e publicação exigem aprovação humana.");
    AgentTask task = processTask(92L, assignee, process("PUBLISHED", "Hermes"), "html", "BLOCKED");
    task.setDescription("Confirmar a integridade do funil antes de otimizar.");
    task.setSourceReference("experiment:88");
    task.setGateDecisionReason("Evento de checkout ausente.");
    task.setEvidenceJson("{\"accessMode\":\"READ_ONLY\",\"toolUsage\":[\"consultar_funil\"]}");
    task.setResultJson("{\"decision\":\"BLOCKED\"}");
    task.setBlockerCategory("MISSING_EVIDENCE");
    task.setBlockerAction("Corrigir a integração do evento de checkout e reiniciar a tarefa.");
    AgentTaskAuditLink helpLink = new AgentTaskAuditLink();
    helpLink.setTask(task);
    helpLink.setLinkType("BLOCKER_HELP");
    helpLink.setLabel("Abrir histórico do produto");
    helpLink.setUrl("/products/88/activity-history");
    helpLink.setDisplayOrder(0);
    helpLink.setCreatedAt(Instant.parse("2026-08-12T10:00:00Z"));
    task.getAuditLinks().add(helpLink);
    when(repository.findByStatusInOrderByUpdatedAtDescIdDesc(
            List.of("IN_PROGRESS", "BLOCKED", "PENDING")))
        .thenReturn(List.of(task));

    AgentTaskFailureAuditResponse audit =
        service(repository, mock(AgentRepository.class), Clock.systemUTC())
            .activeTasks()
            .getFirst()
            .failureAudit();

    assertThat(audit.readiness()).isEqualTo("COMPLETE");
    assertThat(audit.intendedWork()).contains("integridade do funil");
    assertThat(audit.sourceReference()).isEqualTo("experiment:88");
    assertThat(audit.processCode()).isEqualTo("landing-page-generation");
    assertThat(audit.accessedEvidenceJson()).contains("consultar_funil");
    assertThat(audit.producedOutputJson()).contains("BLOCKED");
    assertThat(audit.authorityPolicy()).contains("aprovação humana");
    assertThat(audit.missingEvidence()).isEmpty();
  }

  /** Marca como parcial um bloqueio legado que não preservou causa nem acessos. */
  @Test
  void exposesMissingEvidenceInLegacyFailureAudit() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task = new AgentTask();
    task.setId(93L);
    task.setAssignedAgent(agent(3L, "financial-agent", "Plutus"));
    task.setRequestedByType("HUMAN");
    task.setRequestedByName("Operador");
    task.setTitle("Avaliar orçamento");
    task.setDescription("Confirmar o teto financeiro.");
    task.setPriority("HIGH");
    task.setStatus("BLOCKED");
    task.setTaskKind("WORK");
    task.setCreatedAt(Instant.parse("2026-08-12T10:00:00Z"));
    task.setUpdatedAt(task.getCreatedAt());
    when(repository.findByStatusInOrderByUpdatedAtDescIdDesc(
            List.of("IN_PROGRESS", "BLOCKED", "PENDING")))
        .thenReturn(List.of(task));

    AgentTaskFailureAuditResponse audit =
        service(repository, mock(AgentRepository.class), Clock.systemUTC())
            .activeTasks()
            .getFirst()
            .failureAudit();

    assertThat(audit.readiness()).isEqualTo("PARTIAL");
    assertThat(audit.missingEvidence())
        .containsExactly(
            "referência da entidade",
            "processo e atividade",
            "limite de autoridade",
            "causa da falha ou bloqueio",
            "orientação acionável com link",
            "evidências acessadas");
  }

  /** Não declara prontidão quando a evidência histórica não pode ser interpretada como JSON. */
  @Test
  void rejectsInvalidJsonAsCompleteFailureEvidence() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    Agent assignee = agent(3L, "financial-agent", "Plutus");
    assignee.setAuthorityPolicy("Somente leitura e parecer financeiro.");
    AgentTask task =
        processTask(94L, assignee, process("PUBLISHED", "Plutus"), "budget", "BLOCKED");
    task.setExecutionError("Catálogo indisponível.");
    task.setEvidenceJson("não é json");
    when(repository.findByStatusInOrderByUpdatedAtDescIdDesc(
            List.of("IN_PROGRESS", "BLOCKED", "PENDING")))
        .thenReturn(List.of(task));

    AgentTaskFailureAuditResponse audit =
        service(repository, mock(AgentRepository.class), Clock.systemUTC())
            .activeTasks()
            .getFirst()
            .failureAudit();

    assertThat(audit.readiness()).isEqualTo("PARTIAL");
    assertThat(audit.missingEvidence())
        .containsExactly("orientação acionável com link", "evidências em JSON válido");
  }

  /** Impede concluir uma tarefa que ainda não foi iniciada. */
  @Test
  void rejectsInvalidStatusJump() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task = new AgentTask();
    task.setId(5L);
    task.setStatus("PENDING");
    when(repository.findById(5L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(5L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () -> service.updateStatus(5L, new UpdateAgentTaskStatusRequest("COMPLETED")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("Transição de status inválida");
  }

  /** Impede que o status operacional substitua a decisão formal de um gate. */
  @Test
  void requiresGateDecisionFromAssignedAgent() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    Agent plutus = agent(4L, "financial-agent", "Plutus");
    AgentTask task = new AgentTask();
    task.setId(51L);
    task.setAssignedAgent(plutus);
    task.setTaskKind("GATE_DECISION");
    task.setGateCode("VIDEO_BUDGET_APPROVAL");
    task.setGateStatus("PENDING");
    task.setStatus("IN_PROGRESS");
    task.setCreatedAt(Instant.parse("2026-08-11T15:00:00Z"));
    task.setUpdatedAt(task.getCreatedAt());
    when(repository.findById(51L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(51L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () -> service.updateStatus(51L, new UpdateAgentTaskStatusRequest("COMPLETED")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("contrato de decisão");
    assertThatThrownBy(
            () ->
                service.decideGate(
                    51L, new DecideAgentGateRequest("videomaker", "APPROVED", "Dentro do teto.")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("Somente o agente responsável");

    AgentTaskResponse approved =
        service.decideGate(
            51L, new DecideAgentGateRequest("financial-agent", "APPROVED", "Dentro do teto."));
    assertThat(approved.gateStatus()).isEqualTo("APPROVED");
    assertThat(approved.status()).isEqualTo("COMPLETED");
    assertThat(approved.gateDecisionReason()).isEqualTo("Dentro do teto.");
    assertThatThrownBy(
            () -> service.updateStatus(51L, new UpdateAgentTaskStatusRequest("IN_PROGRESS")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("não pode ser reaberto");
  }

  /**
   * Audita o modelo de um gate pendente e reutiliza a mesma resposta sem somar custo duas vezes.
   */
  @Test
  void recordsPendingGateModelResultIdempotently() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    Agent plutus = agent(4L, "financial-agent", "Plutus");
    AgentTask task = new AgentTask();
    task.setId(52L);
    task.setAssignedAgent(plutus);
    task.setTaskKind("GATE_DECISION");
    task.setGateCode("VIDEO_PROVIDER_COST_BENEFIT_APPROVAL");
    task.setGateStatus("PENDING");
    task.setStatus("PENDING");
    task.setCreatedAt(Instant.parse("2026-09-03T15:00:00Z"));
    task.setUpdatedAt(task.getCreatedAt());
    when(repository.findById(52L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(52L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    AgentTaskExecutionAuditRequest audit =
        new AgentTaskExecutionAuditRequest(
            "MODEL", "gpt-5.6-sol", "high", "regra\n\ncontexto", "regra", "contexto", List.of());
    String raw = "{\"decision\":\"APPROVED\"}";

    service.recordPendingGateModelResult("financial-agent", 52L, raw, audit, List.of());
    service.recordPendingGateModelResult("financial-agent", 52L, raw, audit, List.of());

    assertThat(task.getExecutionMode()).isEqualTo("MODEL");
    assertThat(task.getExecutionPrompt()).isEqualTo("regra\n\ncontexto");
    assertThat(task.getResultJson()).isEqualTo(raw);
    assertThat(service.pendingGateModelResult("financial-agent", 52L)).isEqualTo(raw);
    verify(repository).save(task);
  }

  /** Reserva somente a primeira atividade do processo e registra o recebimento real. */
  @Test
  void claimsFirstEligibleProcessTask() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition process = process("PUBLISHED", "Dédalo");
    AgentTask task = processTask(30L, dedalo, process, "html", "PENDING");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "PENDING"))
        .thenReturn(List.of(task));
    when(repository.save(task)).thenReturn(task);
    Instant received = Instant.parse("2026-08-15T12:00:00Z");
    AgentTaskService service =
        new AgentTaskService(
            repository,
            agents,
            mock(BusinessProcessDefinitionRepository.class),
            new ObjectMapper(),
            Clock.fixed(received, ZoneOffset.UTC));

    AgentTaskPendingResponse pending =
        service.claimEligibleProcessTask("landing-generator").orElseThrow();

    assertThat(pending.taskId()).isEqualTo(30L);
    assertThat(pending.receivedAt()).isEqualTo(received);
    assertThat(task.getStatus()).isEqualTo("IN_PROGRESS");
  }

  /** Mantém a tarefa na fila e persiste a orientação sem iniciar o executor ou o modelo. */
  @Test
  void waitsForClaimPreparationBeforeReservingTask() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    AgentTask task =
        processTask(579L, dedalo, process("PUBLISHED", "Dédalo"), "prototypeCorrection", "PENDING");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "PENDING"))
        .thenReturn(List.of(task));
    when(repository.save(task)).thenReturn(task);
    AgentTaskClaimPreparationHook hook = mock(AgentTaskClaimPreparationHook.class);
    when(hook.supports(task)).thenReturn(true);
    when(hook.prepare(task))
        .thenReturn(
            AgentTaskClaimPreparationHook.Preparation.waiting(
                "MISSING_EVIDENCE", "Publique uma nova versão privada."));
    AgentTaskService service = service(repository, agents, Clock.systemUTC());
    ReflectionTestUtils.setField(service, "claimPreparationHooks", List.of(hook));

    assertThat(service.claimEligibleProcessTask("landing-generator")).isEmpty();

    assertThat(task.getStatus()).isEqualTo("PENDING");
    assertThat(task.getReceivedAt()).isNull();
    assertThat(task.getBlockerCategory()).isEqualTo("MISSING_EVIDENCE");
    assertThat(task.getBlockerAction()).isEqualTo("Publique uma nova versão privada.");
    assertThat(task.getAuditLinks()).anyMatch(link -> "BLOCKER_HELP".equals(link.getLinkType()));
    verify(repository).save(task);
  }

  /**
   * A candidata antiga de um produto não derruba a fila HTTP nem impede outra ocorrência válida.
   */
  @Test
  void skipsInvalidOpalaCandidateWithoutBlockingAnotherProduct() throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var dedalo = agent(7L, "landing-generator", "Dédalo");
    var process = process("PUBLISHED", "Dédalo");
    process.setProcessCode(
        com.marketinghub.opala.commercial.v1.service.OpalaCommercialContext.CODE);
    var waiting = processTask(795L, dedalo, process, "entry", "PENDING");
    waiting.setSourceReference("experiment:106");
    var valid = processTask(1795L, dedalo, process, "entry", "PENDING");
    valid.setSourceReference("experiment:710");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findPendingForClaim(
            "landing-generator", "opala-commercial-preparation-v1", "entry"))
        .thenReturn(List.of(waiting, valid));
    when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    var context = mock(com.marketinghub.opala.commercial.v1.service.OpalaCommercialContext.class);
    for (var task : List.of(waiting, valid)) {
      long productId = task == waiting ? 4L : 44L;
      long experimentId = task == waiting ? 106L : 710L;
      var cycle = new com.marketinghub.businessprocesschain.learningcycle.v1.LearningSalesCycle();
      cycle.setProductId(productId);
      cycle.setProductVersion("current-version");
      var experiment =
          com.marketinghub.experiment.Experiment.builder()
              .id(experimentId)
              .product(com.marketinghub.product.Product.builder().id(productId).build())
              .unitPrice(new java.math.BigDecimal("67"))
              .build();
      var scope =
          new com.marketinghub.opala.commercial.v1.service.OpalaCommercialContext.Scope(
              cycle, experiment);
      var contract =
          new ObjectMapper()
              .readTree(
                  """
          {"experienceVersion":"%s",
           "commercialBinding":{"experimentId":%d,"priceBrl":67,"billingModel":"ONE_TIME"},
           "commercialCheckout":{"provider":"LOCAL_TEST","checkoutUrl":"https://checkout.sandbox.local/offer","offerReference":"fixture","priceBrl":67,"currency":"BRL","billingModel":"ONE_TIME"},
           "commercialAccess":{"experienceVersion":"current-version","accessDays":90,"renewal":false,"activationTrigger":"PAYMENT_APPROVED","scope":"SYNTHETIC_PAID_DELIVERY"}}
          """
                      .formatted(
                          task == waiting ? "previous-version" : "current-version", experimentId));
      when(context.scope(task.getSourceReference())).thenReturn(scope);
      when(context.candidate(scope))
          .thenReturn(
              new com.marketinghub.opala.commercial.v1.service.OpalaCommercialContext.Candidate(
                  List.of(), "https://pde.sandbox.local", "VERSION_SLOT", contract));
    }
    var preparation =
        new com.marketinghub.opala.commercial.v1.service.OpalaCommercialClaimPreparation(
            context,
            new com.marketinghub.opala.commercial.v1.service.OpalaCommercialVersionContract(
                new com.marketinghub.pde.service.PdeCommercialCheckoutContractResolver(
                    new ObjectMapper())));
    var service = service(repository, agents, Clock.systemUTC());
    ReflectionTestUtils.setField(service, "claimPreparationHooks", List.of(preparation));
    var mvc =
        org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(
                new InternalAgentTaskExecutionController(
                    service, mock(AgentTaskVisualEvidenceService.class)))
            .build();

    mvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                    "/api/internal/agent-tasks/landing-generator/stage-executions/pending/receipt")
                .param("processCode", "opala-commercial-preparation-v1")
                .param("activityId", "entry")
                .param("claimId", "00000000-0000-0000-0000-000000007100"))
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                    "$[0].taskId")
                .value(1795));

    assertThat(waiting.getStatus()).isEqualTo("PENDING");
    assertThat(waiting.getReceivedAt()).isNull();
    assertThat(waiting.getEstimatedCostUsd()).isNull();
    assertThat(waiting.getBlockerCategory()).isEqualTo("MISSING_EVIDENCE");
    assertThat(waiting.getBlockerAction()).contains("versão vigente");
    assertThat(valid.getStatus()).isEqualTo("IN_PROGRESS");
    verify(repository).save(waiting);
    verify(repository).save(valid);
  }

  /** Limpa a espera técnica e reserva a tarefa assim que a preparação comprova o runtime. */
  @Test
  void claimsTaskAfterPreparationBecomesReady() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    AgentTask task =
        processTask(580L, dedalo, process("PUBLISHED", "Dédalo"), "prototypeCorrection", "PENDING");
    task.setBlockerCategory("MISSING_EVIDENCE");
    task.setBlockerAction("Publique uma nova versão privada.");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "PENDING"))
        .thenReturn(List.of(task));
    when(repository.save(task)).thenReturn(task);
    AgentTaskClaimPreparationHook hook = mock(AgentTaskClaimPreparationHook.class);
    when(hook.supports(task)).thenReturn(true);
    when(hook.prepare(task))
        .thenReturn(AgentTaskClaimPreparationHook.Preparation.ready("Runtime comprovado."));
    AgentTaskService service = service(repository, agents, Clock.systemUTC());
    ReflectionTestUtils.setField(service, "claimPreparationHooks", List.of(hook));

    AgentTaskPendingResponse response =
        service.claimEligibleProcessTask("landing-generator").orElseThrow();

    assertThat(response.taskId()).isEqualTo(580L);
    assertThat(task.getStatus()).isEqualTo("IN_PROGRESS");
    assertThat(task.getBlockerCategory()).isNull();
    assertThat(task.getBlockerAction()).isNull();
  }

  /** Entrega ao executor a identidade comercial resolvida pelo backend para a tarefa reservada. */
  @Test
  void includesTypedCommercialTargetInPendingContract() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    AgentTask task = processTask(254L, psique, process, "html", "PENDING");
    task.setSourceReference("experiment:89");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(task));
    when(repository.save(task)).thenReturn(task);
    AgentTaskTargetResponse expectedTarget =
        new AgentTaskTargetResponse(
            "experiment:89",
            89L,
            9L,
            "kit-whatsapp-pronto",
            "Kit WhatsApp Pronto",
            "Rigel",
            "kit-whatsapp-pronto-pde-v2",
            null,
            null,
            null,
            "https://checkout.example/rigel",
            new BigDecimal("349.00"));
    AgentTaskService service =
        new AgentTaskService(
            repository,
            null,
            agents,
            mock(BusinessProcessDefinitionRepository.class),
            null,
            null,
            new ObjectMapper(),
            null,
            Clock.systemUTC(),
            MarketStrategicContextProvider.empty(),
            sourceReference -> Optional.of(expectedTarget));

    AgentTaskPendingResponse pending =
        service.claimEligibleProcessTask("customer-agent").orElseThrow();

    assertThat(pending.taskTarget()).isEqualTo(expectedTarget);
  }

  /** Reserva idempotentemente a tarefa exata correlacionada por um ciclo técnico do backend. */
  @Test
  void claimsExactLinkedProcessTask() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent argos = agent(8L, "market-radar", "Argos");
    AgentTask task =
        processTask(37L, argos, process("PUBLISHED", "Argos e Dédalo"), "inspiration", "PENDING");
    when(agents.findByAgentKey("market-radar")).thenReturn(Optional.of(argos));
    when(repository.findById(37L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(37L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    Instant received = Instant.parse("2026-08-28T01:00:00Z");
    AgentTaskService service = service(repository, agents, Clock.fixed(received, ZoneOffset.UTC));

    AgentTaskPendingResponse first = service.claimLinkedProcessTask("market-radar", 37L);
    AgentTaskPendingResponse repeated = service.claimLinkedProcessTask("market-radar", 37L);

    assertThat(first.taskId()).isEqualTo(37L);
    assertThat(repeated.taskId()).isEqualTo(37L);
    assertThat(task.getStatus()).isEqualTo("IN_PROGRESS");
    assertThat(task.getReceivedAt()).isEqualTo(received);
    verify(repository).save(task);
  }

  /** Registra o primeiro recebimento comprovável ao retomar uma tarefa retroativa em andamento. */
  @Test
  void restoresReceiptForBackfilledInProgressTask() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent argos = agent(8L, "market-radar", "Argos");
    AgentTask task =
        processTask(
            37L, argos, process("PUBLISHED", "Argos e Dédalo"), "inspiration", "IN_PROGRESS");
    task.setReceivedAt(null);
    when(agents.findByAgentKey("market-radar")).thenReturn(Optional.of(argos));
    when(repository.findById(37L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(37L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    Instant resumed = Instant.parse("2026-08-28T01:10:00Z");

    AgentTaskPendingResponse pending =
        service(repository, agents, Clock.fixed(resumed, ZoneOffset.UTC))
            .claimLinkedProcessTask("market-radar", 37L);

    assertThat(pending.receivedAt()).isEqualTo(resumed);
    assertThat(task.getReceivedAt()).isEqualTo(resumed);
    verify(repository).save(task);
  }

  /** Registra fallback determinístico como custo não aplicável sem inventar uso de modelo. */
  @Test
  void recordsDeterministicExecutionAuditWithoutModelTokens() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    Agent argos = agent(8L, "market-radar", "Argos");
    AgentTask task =
        processTask(
            37L, argos, process("PUBLISHED", "Argos e Dédalo"), "inspiration", "IN_PROGRESS");
    when(repository.findById(37L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(37L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    Instant audited = Instant.parse("2026-08-28T01:05:00Z");
    AgentTaskService service =
        service(repository, mock(AgentRepository.class), Clock.fixed(audited, ZoneOffset.UTC));

    service.recordClaimedProcessTaskExecutionAudit(
        "market-radar",
        37L,
        "deterministic-fallback-v1",
        null,
        "{\"source\":\"persisted-context\"}",
        null,
        "{\"source\":\"persisted-context\"}",
        null,
        null,
        null,
        false);

    assertThat(task.getInputTokens()).isZero();
    assertThat(task.getCachedInputTokens()).isZero();
    assertThat(task.getOutputTokens()).isZero();
    assertThat(task.getEstimatedCostUsd()).isEqualByComparingTo("0.00000000");
    assertThat(task.getCostEstimationStatus()).isEqualTo("NOT_APPLICABLE");
    assertThat(task.getExecutionModelCode()).isEqualTo("deterministic-fallback-v1");
    assertThat(task.getModelUsageUpdatedAt()).isEqualTo(audited);
  }

  /** Rejeita auditoria parcial para não persistir consumo impossível de interpretar. */
  @Test
  void rejectsIncompleteLinkedExecutionTokenAudit() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            37L,
            agent(8L, "market-radar", "Argos"),
            process("PUBLISHED", "Argos e Dédalo"),
            "inspiration",
            "IN_PROGRESS");
    when(repository.findById(37L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(37L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.recordClaimedProcessTaskExecutionAudit(
                    "market-radar",
                    37L,
                    "gpt-5.6-sol",
                    null,
                    "Núcleo de Argos.\n\nPrompt real.",
                    "Núcleo de Argos.",
                    "Prompt real.",
                    100L,
                    null,
                    10L,
                    true))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("todos os contadores");
    verify(repository, never()).save(any());
  }

  /** Não reoferece uma lease recente de Dédalo enquanto o executor original pode estar ativo. */
  @Test
  void doesNotResumeClaimedProcessTaskFromPendingQueue() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    Instant now = Instant.parse("2026-09-30T01:00:00Z");
    AgentTask claimed =
        processTask(30L, dedalo, process("PUBLISHED", "Dédalo"), "html", "IN_PROGRESS");
    claimed.setReceivedAt(now.minusSeconds(30));
    claimed.setUpdatedAt(now.minusSeconds(30));
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(claimed));

    assertThat(
            service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
                .claimEligibleProcessTask("landing-generator"))
        .isEmpty();
    verify(repository, never()).save(any());
  }

  /** Retoma uma única vez a lease legada de Dédalo que não registrou saída nem consumo. */
  @Test
  void recoversStaleDedaloLeaseWithoutTelemetryBeforeNewWork() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    Instant now = Instant.parse("2026-09-30T01:10:00Z");
    AgentTask orphan =
        processTask(534L, dedalo, process("PUBLISHED", "Dédalo"), "journey", "IN_PROGRESS");
    orphan.setReceivedAt(now.minusSeconds(300));
    orphan.setUpdatedAt(now.minusSeconds(300));
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(orphan));
    when(repository.save(orphan)).thenReturn(orphan);

    AgentTaskPendingResponse recovered =
        service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
            .claimEligibleProcessTask("landing-generator")
            .orElseThrow();

    assertThat(recovered.taskId()).isEqualTo(534L);
    assertThat(orphan.getStatus()).isEqualTo("IN_PROGRESS");
    assertThat(orphan.getExecutionError()).startsWith("DEDALO_LEASE_RECOVERY_ONCE|");
    verify(repository).save(orphan);
  }

  /** Preserva a lease de Dédalo enquanto a telemetria ainda comprova processo ativo. */
  @Test
  void doesNotRecoverDedaloLeaseWithRecentHeartbeat() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    AgentTask active =
        processTask(534L, dedalo, process("PUBLISHED", "Dédalo"), "journey", "IN_PROGRESS");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(active));
    CodexAgentExecutionTelemetryService telemetry = mock(CodexAgentExecutionTelemetryService.class);
    when(telemetry.get("DEDALO_BPM", 534L))
        .thenReturn(
            new CodexAgentExecutionTelemetryService.Response(
                "DEDALO_BPM",
                534L,
                "RUNNING",
                71L,
                true,
                0L,
                0L,
                null,
                null,
                "HEARTBEAT",
                Instant.parse("2026-09-30T01:09:55Z"),
                Instant.parse("2026-09-30T01:09:00Z"),
                null,
                false));
    AgentTaskService service = service(repository, agents, Clock.systemUTC());
    ReflectionTestUtils.setField(service, "codexTelemetry", telemetry);

    assertThat(service.claimEligibleProcessTask("landing-generator")).isEmpty();
    verify(repository, never()).save(any());
  }

  /** Bloqueia uma lease interrompida que já produziu saída para não duplicar cobrança. */
  @Test
  void blocksStaleDedaloLeaseWhenTelemetryObservedOutput() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    Instant now = Instant.parse("2026-09-30T01:20:00Z");
    AgentTask interrupted =
        processTask(534L, dedalo, process("PUBLISHED", "Dédalo"), "journey", "IN_PROGRESS");
    interrupted.setExecutionMode("MODEL");
    interrupted.setExecutionModelCode("gpt-test");
    interrupted.setExecutionReasoningEffort("max");
    interrupted.setExecutionAgentPrompt("Núcleo de Dédalo.");
    interrupted.setExecutionActivityPrompt("Construir a jornada.");
    interrupted.setExecutionPrompt("Núcleo de Dédalo.\n\nConstruir a jornada.");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(interrupted));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "PENDING"))
        .thenReturn(List.of());
    when(repository.save(interrupted)).thenReturn(interrupted);
    CodexAgentExecutionTelemetryService telemetry = mock(CodexAgentExecutionTelemetryService.class);
    when(telemetry.get("DEDALO_BPM", 534L))
        .thenReturn(
            new CodexAgentExecutionTelemetryService.Response(
                "DEDALO_BPM",
                534L,
                "RUNNING",
                71L,
                false,
                4L,
                2048L,
                120L,
                30L,
                "OUTPUT",
                now.minusSeconds(300),
                now.minusSeconds(600),
                null,
                true));
    AgentTaskService service = service(repository, agents, Clock.fixed(now, ZoneOffset.UTC));
    ReflectionTestUtils.setField(service, "codexTelemetry", telemetry);

    assertThat(service.claimEligibleProcessTask("landing-generator")).isEmpty();

    assertThat(interrupted.getStatus()).isEqualTo("BLOCKED");
    assertThat(interrupted.getExecutionError())
        .startsWith("DEDALO_LEASE_RECOVERY_EXHAUSTED|")
        .contains("cobrança duplicada");
    assertThat(interrupted.getBlockerCategory()).isEqualTo("TECHNICAL_FAILURE");
    verify(repository).save(interrupted);
  }

  /** Bloqueia a inferência auditada quando o heartbeat se perde e o custo fica incerto. */
  @Test
  void blocksStaleDedaloLeaseWithoutSufficientTelemetry() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    Instant now = Instant.parse("2026-09-30T01:25:00Z");
    AgentTask interrupted =
        processTask(534L, dedalo, process("PUBLISHED", "Dédalo"), "journey", "IN_PROGRESS");
    interrupted.setUpdatedAt(now.minusSeconds(300));
    interrupted.setExecutionMode("MODEL");
    interrupted.setExecutionModelCode("gpt-test");
    interrupted.setExecutionReasoningEffort("max");
    interrupted.setExecutionAgentPrompt("Núcleo de Dédalo.");
    interrupted.setExecutionActivityPrompt("Construir a jornada.");
    interrupted.setExecutionPrompt("Núcleo de Dédalo.\n\nConstruir a jornada.");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(interrupted));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "PENDING"))
        .thenReturn(List.of());
    when(repository.save(interrupted)).thenReturn(interrupted);

    assertThat(
            service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
                .claimEligibleProcessTask("landing-generator"))
        .isEmpty();

    assertThat(interrupted.getStatus()).isEqualTo("BLOCKED");
    assertThat(interrupted.getExecutionError())
        .startsWith("DEDALO_LEASE_RECOVERY_EXHAUSTED|")
        .contains("telemetria se perdeu");
    verify(repository).save(interrupted);
  }

  /** Encerra a segunda interrupção de Dédalo após a única retomada automática. */
  @Test
  void blocksDedaloLeaseAfterSingleRecoveryExpires() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    Instant now = Instant.parse("2026-09-30T01:30:00Z");
    AgentTask exhausted =
        processTask(534L, dedalo, process("PUBLISHED", "Dédalo"), "journey", "IN_PROGRESS");
    exhausted.setReceivedAt(now.minusSeconds(600));
    exhausted.setUpdatedAt(now.minusSeconds(300));
    exhausted.setExecutionError("DEDALO_LEASE_RECOVERY_ONCE|Primeira retomada interrompida.");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(exhausted));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "PENDING"))
        .thenReturn(List.of());
    when(repository.save(exhausted)).thenReturn(exhausted);

    assertThat(
            service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
                .claimEligibleProcessTask("landing-generator"))
        .isEmpty();

    assertThat(exhausted.getStatus()).isEqualTo("BLOCKED");
    assertThat(exhausted.getExecutionError())
        .startsWith("DEDALO_LEASE_RECOVERY_EXHAUSTED|")
        .contains("cobrança duplicada");
    assertThat(exhausted.getExecutionMode()).isEqualTo("NOT_STARTED");
    verify(repository).save(exhausted);
  }

  /** Impede que uma imagem antiga de Têmis reserve trabalho durante a troca coordenada. */
  @Test
  void requiresVersionedContractForTemisBpmQueue() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent temis = agent(6L, "meta-ad-approver", "Têmis");
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(temis));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask(
                    "meta-ad-approver",
                    "pde-construction-approval",
                    "commercialIntegrityReview",
                    null))
        .isEmpty();

    verify(repository, never())
        .findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "IN_PROGRESS");
    verify(repository, never()).save(any());
  }

  /** Retoma uma única vez a lease legada de Têmis sem saída, auditoria ou consumo. */
  @Test
  void recoversStaleLegacyTemisLeaseWithVersionedContract() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent temis = agent(6L, "meta-ad-approver", "Têmis");
    Instant now = Instant.parse("2026-09-30T22:15:00Z");
    BusinessProcessDefinition process = process("PUBLISHED", "Têmis");
    process.setProcessCode("pde-construction-approval");
    AgentTask orphan =
        processTask(587L, temis, process, "commercialIntegrityReview", "IN_PROGRESS");
    orphan.setReceivedAt(now.minusSeconds(600));
    orphan.setUpdatedAt(now.minusSeconds(600));
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(temis));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(orphan));
    when(repository.save(orphan)).thenReturn(orphan);

    AgentTaskPendingResponse recovered =
        service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
            .claimEligibleProcessTask(
                "meta-ad-approver",
                "pde-construction-approval",
                "commercialIntegrityReview",
                null,
                "TEMIS_BPM_LEASE_V1")
            .orElseThrow();

    assertThat(recovered.taskId()).isEqualTo(587L);
    assertThat(orphan.getStatus()).isEqualTo("IN_PROGRESS");
    assertThat(orphan.getExecutionError()).startsWith("TEMIS_LEASE_RECOVERY_ONCE|");
    verify(repository).save(orphan);
  }

  /** Preserva a lease de Têmis enquanto o heartbeat comprova que o modelo segue ativo. */
  @Test
  void doesNotRecoverTemisLeaseWithRecentHeartbeat() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent temis = agent(6L, "meta-ad-approver", "Têmis");
    Instant now = Instant.parse("2026-09-30T22:20:00Z");
    BusinessProcessDefinition process = process("PUBLISHED", "Têmis");
    process.setProcessCode("pde-construction-approval");
    AgentTask active =
        processTask(587L, temis, process, "commercialIntegrityReview", "IN_PROGRESS");
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(temis));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(active));
    CodexAgentExecutionTelemetryService telemetry = mock(CodexAgentExecutionTelemetryService.class);
    when(telemetry.get("TEMIS_BPM", 587L))
        .thenReturn(
            new CodexAgentExecutionTelemetryService.Response(
                "TEMIS_BPM",
                587L,
                "RUNNING",
                81L,
                true,
                0L,
                0L,
                null,
                null,
                "HEARTBEAT",
                now.minusSeconds(5),
                now.minusSeconds(60),
                null,
                false));
    AgentTaskService service = service(repository, agents, Clock.fixed(now, ZoneOffset.UTC));
    ReflectionTestUtils.setField(service, "codexTelemetry", telemetry);

    assertThat(
            service.claimEligibleProcessTask(
                "meta-ad-approver",
                "pde-construction-approval",
                "commercialIntegrityReview",
                null,
                "TEMIS_BPM_LEASE_V1"))
        .isEmpty();

    verify(repository, never()).save(any());
  }

  /** Bloqueia a repetição quando a telemetria de Têmis já observou saída do modelo. */
  @Test
  void blocksStaleTemisLeaseWhenTelemetryObservedOutput() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent temis = agent(6L, "meta-ad-approver", "Têmis");
    Instant now = Instant.parse("2026-09-30T22:25:00Z");
    BusinessProcessDefinition process = process("PUBLISHED", "Têmis");
    process.setProcessCode("pde-construction-approval");
    AgentTask interrupted =
        processTask(587L, temis, process, "commercialIntegrityReview", "IN_PROGRESS");
    interrupted.setExecutionMode("MODEL");
    interrupted.setExecutionModelCode("gpt-test");
    interrupted.setExecutionReasoningEffort("high");
    interrupted.setExecutionAgentPrompt("Núcleo de Têmis.");
    interrupted.setExecutionActivityPrompt("Revisar a integridade comercial.");
    interrupted.setExecutionPrompt("Núcleo de Têmis.\n\nRevisar a integridade comercial.");
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(temis));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(interrupted));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "PENDING"))
        .thenReturn(List.of());
    when(repository.save(interrupted)).thenReturn(interrupted);
    CodexAgentExecutionTelemetryService telemetry = mock(CodexAgentExecutionTelemetryService.class);
    when(telemetry.get("TEMIS_BPM", 587L))
        .thenReturn(
            new CodexAgentExecutionTelemetryService.Response(
                "TEMIS_BPM",
                587L,
                "RUNNING",
                81L,
                false,
                3L,
                1024L,
                100L,
                20L,
                "OUTPUT",
                now.minusSeconds(300),
                now.minusSeconds(600),
                null,
                true));
    AgentTaskService service = service(repository, agents, Clock.fixed(now, ZoneOffset.UTC));
    ReflectionTestUtils.setField(service, "codexTelemetry", telemetry);

    assertThat(
            service.claimEligibleProcessTask(
                "meta-ad-approver",
                "pde-construction-approval",
                "commercialIntegrityReview",
                null,
                "TEMIS_BPM_LEASE_V1"))
        .isEmpty();

    assertThat(interrupted.getStatus()).isEqualTo("BLOCKED");
    assertThat(interrupted.getExecutionError())
        .startsWith("TEMIS_LEASE_RECOVERY_EXHAUSTED|")
        .contains("cobrança duplicada");
    verify(repository).save(interrupted);
  }

  /** Encerra a segunda interrupção depois da única retomada automática de Têmis. */
  @Test
  void blocksTemisLeaseAfterSingleRecoveryExpires() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent temis = agent(6L, "meta-ad-approver", "Têmis");
    Instant now = Instant.parse("2026-09-30T22:30:00Z");
    BusinessProcessDefinition process = process("PUBLISHED", "Têmis");
    process.setProcessCode("pde-construction-approval");
    AgentTask exhausted =
        processTask(587L, temis, process, "commercialIntegrityReview", "IN_PROGRESS");
    exhausted.setReceivedAt(now.minusSeconds(600));
    exhausted.setUpdatedAt(now.minusSeconds(300));
    exhausted.setExecutionError("TEMIS_LEASE_RECOVERY_ONCE|Primeira retomada interrompida.");
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(temis));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(exhausted));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "PENDING"))
        .thenReturn(List.of());
    when(repository.save(exhausted)).thenReturn(exhausted);

    assertThat(
            service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
                .claimEligibleProcessTask(
                    "meta-ad-approver",
                    "pde-construction-approval",
                    "commercialIntegrityReview",
                    null,
                    "TEMIS_BPM_LEASE_V1"))
        .isEmpty();

    assertThat(exhausted.getStatus()).isEqualTo("BLOCKED");
    assertThat(exhausted.getExecutionError())
        .startsWith("TEMIS_LEASE_RECOVERY_EXHAUSTED|")
        .contains("cobrança duplicada");
    assertThat(exhausted.getExecutionMode()).isEqualTo("NOT_STARTED");
    verify(repository).save(exhausted);
  }

  /** Reexpõe decisões preservadas, inclusive ajustes, sem executar o modelo novamente. */
  @ParameterizedTest
  @ValueSource(strings = {"APPROVED", "ADJUST", "BLOCKED"})
  void replaysOrphanedClaimedCallbackBeforeNewWork(String decision) {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(8L, "customer-agent", "Psique");
    AgentTask orphan =
        processTask(
            447L, psique, process("PUBLISHED", "Psique"), "humanExperienceReview", "IN_PROGRESS");
    orphan.setExecutionError("AUTO_RETRY_ONCE|500 Internal Server Error");
    orphan.setResultJson("{\"decision\":\"" + decision + "\"}");
    orphan.setEvidenceJson("{\"opalaScope\":{}}");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findReplayableClaimedCallbackCandidates("customer-agent"))
        .thenReturn(List.of(orphan));

    if (!"APPROVED".equals(decision))
      assertThat(
              service(repository, agents, Clock.systemUTC())
                  .claimEligibleProcessTask("customer-agent"))
          .isEmpty();

    AgentTaskPendingResponse replay =
        service(repository, agents, Clock.systemUTC())
            .claimEligibleProcessTask(
                "customer-agent", null, null, null, "PSIQUE_CALLBACK_DECISIONS_V2")
            .orElseThrow();

    assertThat(replay.taskId()).isEqualTo(447L);
    assertThat(replay.retryResultJson()).isEqualTo(orphan.getResultJson());
    assertThat(replay.retryEvidenceJson()).isEqualTo(orphan.getEvidenceJson());
    verify(repository, never()).save(any());
  }

  /** Retomar uma falha técnica com parecer preservado agenda callback, nunca nova inferência. */
  @ParameterizedTest
  @ValueSource(longs = {739, 910739})
  void resumesStoredAdjustmentWithoutRepeatingInference(long id) {
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var psique = agent(8L, "customer-agent", "Psique");
    var task = processTask(id, psique, process("PUBLISHED", "Psique"), "customer", "BLOCKED");
    task.setExecutionError(
        "java.lang.IllegalArgumentException: Momento auditivo ausente ou repetido.");
    task.setResultJson("{\"decision\":\"ADJUST\"}");
    task.setEvidenceJson("{\"proof\":true}");
    task.setEstimatedCostUsd(new java.math.BigDecimal("0.2347328"));
    when(repository.findById(id)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, agents, Clock.systemUTC());
    service.updateStatus(id, new UpdateAgentTaskStatusRequest("IN_PROGRESS"));
    assertThat(task.getExecutionError()).startsWith("AUTO_RETRY_ONCE|");
    assertThat(task.getEstimatedCostUsd()).isEqualByComparingTo("0.2347328");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findReplayableClaimedCallbackCandidates("customer-agent"))
        .thenReturn(List.of(task));
    var replay =
        service
            .claimEligibleProcessTask(
                "customer-agent", null, null, null, "PSIQUE_CALLBACK_DECISIONS_V2")
            .orElseThrow();
    assertThat(replay.retryResultJson()).isEqualTo(task.getResultJson());
    assertThat(replay.retryEvidenceJson()).isEqualTo(task.getEvidenceJson());
  }

  /** Recupera uma única reserva sem processo, saída ou consumo após o reinício da Psique. */
  @Test
  void recoversStaleCustomerAgentLeaseWithoutTelemetryBeforeNewWork() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(8L, "customer-agent", "Psique");
    Instant now = Instant.parse("2026-09-18T02:00:00Z");
    AgentTask orphan =
        processTask(
            448L, psique, process("PUBLISHED", "Psique"), "humanExperienceReview", "IN_PROGRESS");
    orphan.setReceivedAt(now.minusSeconds(300));
    orphan.setUpdatedAt(now.minusSeconds(300));
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(orphan));
    when(repository.save(orphan)).thenReturn(orphan);

    AgentTaskPendingResponse recovered =
        service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
            .claimEligibleProcessTask("customer-agent")
            .orElseThrow();

    assertThat(recovered.taskId()).isEqualTo(448L);
    assertThat(orphan.getStatus()).isEqualTo("IN_PROGRESS");
    assertThat(orphan.getExecutionError()).startsWith("ORPHANED_LEASE_RECOVERY_ONCE|");
    verify(repository).save(orphan);
  }

  /** Preserva uma análise de Psique cujo heartbeat ainda comprova processo ativo. */
  @Test
  void doesNotRecoverCustomerAgentLeaseWithRecentHeartbeat() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(8L, "customer-agent", "Psique");
    AgentTask active =
        processTask(
            448L, psique, process("PUBLISHED", "Psique"), "humanExperienceReview", "IN_PROGRESS");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(active));
    CodexAgentExecutionTelemetryService telemetry = mock(CodexAgentExecutionTelemetryService.class);
    when(telemetry.get("CUSTOMER_AGENT", 448L))
        .thenReturn(
            new CodexAgentExecutionTelemetryService.Response(
                "CUSTOMER_AGENT",
                448L,
                "RUNNING",
                99L,
                true,
                0L,
                0L,
                null,
                null,
                "HEARTBEAT",
                Instant.parse("2026-09-18T01:59:45Z"),
                Instant.parse("2026-09-18T01:59:00Z"),
                null,
                false));
    AgentTaskService service = service(repository, agents, Clock.systemUTC());
    ReflectionTestUtils.setField(service, "codexTelemetry", telemetry);

    assertThat(service.claimEligibleProcessTask("customer-agent")).isEmpty();
    verify(repository, never()).save(any());
  }

  /** Encerra a segunda interrupção de Psique em vez de deixar a tarefa invisível para sempre. */
  @Test
  void blocksCustomerAgentLeaseAfterTheSingleAutomaticRecoveryExpires() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(8L, "customer-agent", "Psique");
    Instant now = Instant.parse("2026-09-18T03:00:00Z");
    AgentTask exhausted =
        processTask(
            448L, psique, process("PUBLISHED", "Psique"), "humanExperienceReview", "IN_PROGRESS");
    exhausted.setReceivedAt(now.minusSeconds(600));
    exhausted.setUpdatedAt(now.minusSeconds(300));
    exhausted.setExecutionError("ORPHANED_LEASE_RECOVERY_ONCE|A reserva perdeu o primeiro worker.");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(exhausted));
    when(repository.save(exhausted)).thenReturn(exhausted);

    assertThat(
            service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
                .claimEligibleProcessTask("customer-agent"))
        .isEmpty();

    assertThat(exhausted.getStatus()).isEqualTo("BLOCKED");
    assertThat(exhausted.getExecutionError())
        .startsWith("ORPHANED_LEASE_RECOVERY_EXHAUSTED|")
        .contains("cobrança duplicada");
    assertThat(exhausted.getBlockerCategory()).isEqualTo("TECHNICAL_FAILURE");
    assertThat(exhausted.getBlockerAction()).contains("Corrija a causa registrada");
    assertThat(exhausted.getExecutionMode()).isEqualTo("NOT_STARTED");
    verify(repository).save(exhausted);
  }

  /** Reentrega uma vez a lease determinística de Apolo somente ao worker versionado. */
  @Test
  void recoversStaleApolloLeaseWithMinimalTargetOnlyContract() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessExecutionResourceRepository resources =
        mock(BusinessProcessExecutionResourceRepository.class);
    Agent apollo = agent(18L, "videomaker", "Apolo");
    Instant now = Instant.parse("2026-09-25T19:00:00Z");
    BusinessProcessDefinition process = process("PUBLISHED", "Apolo");
    process.setProcessCode("creative-production-approval");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"audiovisual\",\"type\":\"TASK\","
            + "\"owner\":\"Apolo\",\"executionResourceCode\":\"video-management-service\"}],"
            + "\"flows\":[]}");
    AgentTask orphan = processTask(504L, apollo, process, "audiovisual", "IN_PROGRESS");
    orphan.setReceivedAt(now.minusSeconds(600));
    orphan.setUpdatedAt(now.minusSeconds(300));
    when(agents.findByAgentKey("videomaker")).thenReturn(Optional.of(apollo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "videomaker", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(orphan));
    when(repository.save(orphan)).thenReturn(orphan);
    when(resources.findByResourceCodeAndActiveTrue("video-management-service"))
        .thenReturn(Optional.of(videoManagementResource()));
    AgentTaskService service =
        new AgentTaskService(
            repository,
            agents,
            mock(BusinessProcessDefinitionRepository.class),
            resources,
            new ObjectMapper(),
            null,
            Clock.fixed(now, ZoneOffset.UTC));
    var projector = mock(ApolloAudiovisualTaskTargetProjector.class);
    var projectedTarget =
        new AgentTaskTargetResponse(
            "experiment:93",
            93L,
            10L,
            "mira",
            "Mira",
            "Mira",
            "mira-private-v3",
            null,
            null,
            null,
            null,
            new BigDecimal("49.00"),
            new ObjectMapper()
                .createObjectNode()
                .set(
                    "communicationMaterialization",
                    new ObjectMapper().createObjectNode().put("audiovisualRequired", true)));
    when(projector.project(eq(orphan), org.mockito.ArgumentMatchers.isNull()))
        .thenReturn(projectedTarget);
    ReflectionTestUtils.setField(service, "apolloAudiovisualTaskTargetProjector", projector);

    AgentTaskPendingResponse recovered =
        service
            .claimEligibleProcessTask(
                "videomaker",
                "creative-production-approval",
                "audiovisual",
                "video-management-service",
                AgentTaskService.APOLLO_AUDIOVISUAL_WORKER_CONTRACT)
            .orElseThrow();

    assertThat(recovered.taskId()).isEqualTo(504L);
    assertThat(recovered.processContextJson()).isNull();
    assertThat(
            recovered
                .taskTarget()
                .pdeContext()
                .path("communicationMaterialization")
                .path("audiovisualRequired")
                .asBoolean())
        .isTrue();
    assertThat(recovered.researchIntelligence()).isNull();
    assertThat(recovered.catalogPrompt()).isNull();
    assertThat(orphan.getExecutionError())
        .startsWith("DETERMINISTIC_RESOURCE_LEASE_RECOVERY_ONCE|");
    assertThat(orphan.getStatus()).isEqualTo("IN_PROGRESS");
    verify(repository).save(orphan);
    verify(projector).project(orphan, null);
  }

  /**
   * Recupera a mesma identidade antes do modelo e impede repetição após confirmação da auditoria.
   */
  @ParameterizedTest
  @ValueSource(longs = {835L, 930835L})
  void recoversUnreceivedAtenaClaimOnceAndProtectsAuditedWork(long id) throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var atena = agent(4L, "experiment-strategist", "Atena");
    var definition = process("PUBLISHED", "Atena");
    definition.setProcessCode("pde-commercial-plan-offer");
    var task = processTask(id, atena, definition, "marketStrategy", "IN_PROGRESS");
    task.setSourceReference("experiment:" + id);
    Instant now = Instant.parse("2026-10-27T15:00:00Z");
    task.setUpdatedAt(now.minusSeconds(600));
    when(agents.findByAgentKey("experiment-strategist")).thenReturn(Optional.of(atena));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "experiment-strategist", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, agents, Clock.fixed(now, ZoneOffset.UTC));
    var mvc =
        org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(
                new InternalAgentTaskExecutionController(
                    service, mock(AgentTaskVisualEvidenceService.class)))
            .build();
    mvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                    "/api/internal/agent-tasks/experiment-strategist/stage-executions/pending")
                .param("processCode", "pde-commercial-plan-offer")
                .param("activityId", "marketStrategy")
                .param("workerContract", AtenaBpmWorkerContract.VERSION))
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
        .andExpect(
            org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                    "$[0].taskId")
                .value(id));
    assertThat(task.getSourceReference()).isEqualTo("experiment:" + id);
    assertThat(task.getExecutionError()).startsWith(AtenaUnreceivedLease.RECOVERED);
    assertThat(task.getEstimatedCostUsd()).isNull();
    assertThat(
            service.claimEligibleProcessTask(
                "experiment-strategist",
                "pde-commercial-plan-offer",
                "marketStrategy",
                null,
                AtenaBpmWorkerContract.VERSION))
        .isEmpty();
    task.setExecutionPrompt("Entrada confirmada antes de iniciar o modelo");
    task.setUpdatedAt(now.minusSeconds(600));
    assertThat(
            service.claimEligibleProcessTask(
                "experiment-strategist",
                "pde-commercial-plan-offer",
                "marketStrategy",
                null,
                AtenaBpmWorkerContract.VERSION))
        .isEmpty();
    assertThat(task.getStatus()).isEqualTo("IN_PROGRESS");
    task.setExecutionPrompt(null);
    assertThat(
            service.claimEligibleProcessTask(
                "experiment-strategist",
                "pde-commercial-plan-offer",
                "marketStrategy",
                null,
                AtenaBpmWorkerContract.VERSION))
        .isEmpty();
    assertThat(task.getStatus()).isEqualTo("BLOCKED");
    assertThat(task.getExecutionError()).startsWith("ATENA_UNRECEIVED_LEASE_EXHAUSTED|");
  }

  /** Não reserva trabalho para uma imagem antiga que não declarou o handshake seguro. */
  @Test
  void doesNotClaimAtenaTaskWithoutVersionedWorkerContract() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    when(agents.findByAgentKey("experiment-strategist"))
        .thenReturn(Optional.of(agent(4L, "experiment-strategist", "Atena")));
    var service = service(repository, agents, Clock.systemUTC());
    assertThat(
            service.claimEligibleProcessTask(
                "experiment-strategist", "pde-commercial-plan-offer", "marketStrategy", null, null))
        .isEmpty();
    verifyNoInteractions(repository);
    assertThat(
            service.claimEligibleProcessTask(
                "experiment-strategist",
                "pde-commercial-plan-offer",
                "marketStrategy",
                null,
                AtenaBpmWorkerContract.VERSION))
        .isEmpty();
    verify(repository)
        .findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "experiment-strategist", "WORK", "PENDING");
  }

  /** Não reserva trabalho para uma imagem antiga que não declarou o handshake seguro. */
  @Test
  void doesNotClaimApolloTaskWithoutVersionedWorkerContract() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent apollo = agent(18L, "videomaker", "Apolo");
    AgentTask pending =
        processTask(504L, apollo, process("PUBLISHED", "Apolo"), "audiovisual", "PENDING");
    when(agents.findByAgentKey("videomaker")).thenReturn(Optional.of(apollo));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask(
                    "videomaker",
                    "creative-production-approval",
                    "audiovisual",
                    "video-management-service"))
        .isEmpty();

    verify(repository, never())
        .findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "videomaker", "WORK", "IN_PROGRESS");
    verify(repository, never())
        .findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "videomaker", "WORK", "PENDING");
    assertThat(pending.getExecutionError()).isNull();
  }

  /** Bloqueia a segunda interrupção determinística em vez de iniciar uma terceira repetição. */
  @Test
  void blocksApolloLeaseAfterSingleSafeRecoveryExpires() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent apollo = agent(18L, "videomaker", "Apolo");
    Instant now = Instant.parse("2026-09-25T20:00:00Z");
    BusinessProcessDefinition process = process("PUBLISHED", "Apolo");
    process.setProcessCode("creative-production-approval");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"audiovisual\",\"type\":\"TASK\","
            + "\"owner\":\"Apolo\",\"executionResourceCode\":\"video-management-service\"}],"
            + "\"flows\":[]}");
    AgentTask exhausted = processTask(504L, apollo, process, "audiovisual", "IN_PROGRESS");
    exhausted.setReceivedAt(now.minusSeconds(900));
    exhausted.setUpdatedAt(now.minusSeconds(300));
    exhausted.setExecutionError(
        "DETERMINISTIC_RESOURCE_LEASE_RECOVERY_ONCE|Primeira retomada interrompida.");
    when(agents.findByAgentKey("videomaker")).thenReturn(Optional.of(apollo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "videomaker", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(exhausted));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "videomaker", "WORK", "PENDING"))
        .thenReturn(List.of());
    when(repository.save(exhausted)).thenReturn(exhausted);

    assertThat(
            service(repository, agents, Clock.fixed(now, ZoneOffset.UTC))
                .claimEligibleProcessTask(
                    "videomaker",
                    "creative-production-approval",
                    "audiovisual",
                    "video-management-service",
                    AgentTaskService.APOLLO_AUDIOVISUAL_WORKER_CONTRACT))
        .isEmpty();

    assertThat(exhausted.getStatus()).isEqualTo("BLOCKED");
    assertThat(exhausted.getExecutionError())
        .startsWith("DETERMINISTIC_RESOURCE_LEASE_RECOVERY_EXHAUSTED|")
        .contains("nenhum modelo ou provider");
    assertThat(exhausted.getBlockerCategory()).isEqualTo("TECHNICAL_FAILURE");
    assertThat(exhausted.getExecutionMode()).isEqualTo("NOT_STARTED");
    verify(repository).save(exhausted);
  }

  /** Mantém protegida a segunda tentativa enquanto o heartbeat ainda comprova atividade. */
  @Test
  void preservesRecoveredCustomerAgentLeaseWhileItsHeartbeatIsRecent() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(8L, "customer-agent", "Psique");
    AgentTask active =
        processTask(
            448L, psique, process("PUBLISHED", "Psique"), "humanExperienceReview", "IN_PROGRESS");
    active.setExecutionError("ORPHANED_LEASE_RECOVERY_ONCE|Primeira retomada em andamento.");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of(active));
    CodexAgentExecutionTelemetryService telemetry = mock(CodexAgentExecutionTelemetryService.class);
    when(telemetry.get("CUSTOMER_AGENT", 448L))
        .thenReturn(
            new CodexAgentExecutionTelemetryService.Response(
                "CUSTOMER_AGENT",
                448L,
                "RUNNING",
                100L,
                true,
                5L,
                2048L,
                null,
                null,
                "OUTPUT",
                Instant.parse("2026-09-18T02:59:55Z"),
                Instant.parse("2026-09-18T02:55:00Z"),
                null,
                false));
    AgentTaskService service = service(repository, agents, Clock.systemUTC());
    ReflectionTestUtils.setField(service, "codexTelemetry", telemetry);

    assertThat(service.claimEligibleProcessTask("customer-agent")).isEmpty();
    assertThat(active.getStatus()).isEqualTo("IN_PROGRESS");
    verify(repository, never()).save(any());
  }

  /** Retoma uma vez o trabalho bloqueado quando o callback falhou por indisponibilidade HTTP. */
  @Test
  void retriesTransientCallbackFailureOnlyOnce() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    AgentTask blocked = processTask(30L, dedalo, process("PUBLISHED", "Dédalo"), "html", "BLOCKED");
    blocked.setExecutionError("500 : Internal Server Error");
    blocked.setResultJson("{\"decision\":\"APPROVED\"}");
    blocked.setEvidenceJson("{\"proof\":true}");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findRetryableCallbackCandidates("landing-generator"))
        .thenReturn(List.of(blocked));
    when(repository.save(blocked)).thenReturn(blocked);

    AgentTaskPendingResponse recovered =
        service(repository, agents, Clock.systemUTC())
            .claimEligibleProcessTask("landing-generator")
            .orElseThrow();

    assertThat(recovered.taskId()).isEqualTo(30L);
    assertThat(blocked.getStatus()).isEqualTo("IN_PROGRESS");
    assertThat(blocked.getExecutionError()).startsWith("AUTO_RETRY_ONCE|");
    assertThat(recovered.retryResultJson()).isEqualTo(blocked.getResultJson());
    assertThat(recovered.retryEvidenceJson()).isEqualTo(blocked.getEvidenceJson());
  }

  /** Retoma a materialização de Íris sem repetir a inferência cuja saída já foi preservada. */
  @ParameterizedTest
  @ValueSource(longs = {762, 910762})
  void manuallyReplaysReadyRenderOnlyWithCompatibleWorker(long id) {
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var iris = agent(9L, "communication-director", "Íris");
    var definition = process("PUBLISHED", "Íris");
    definition.setProcessCode("creative-production-approval");
    var task = processTask(id, iris, definition, "nonAudiovisual", "BLOCKED");
    task.setExecutionError("A correção repetiu a imagem reprovada.");
    task.setResultJson(
        "{\"executionStatus\":\"READY_FOR_RENDER\",\"sourceReference\":\"experiment:" + id + "\"}");
    task.setEvidenceJson("{\"modelResponded\":true}");
    task.setEstimatedCostUsd(new BigDecimal("0.442742"));
    when(repository.findById(id)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    when(agents.findByAgentKey("communication-director")).thenReturn(Optional.of(iris));
    when(repository.findReplayableClaimedCallbackCandidates("communication-director"))
        .thenReturn(List.of(task));
    var service = service(repository, agents, Clock.systemUTC());

    service.updateStatus(id, new UpdateAgentTaskStatusRequest("IN_PROGRESS"));

    assertThat(task.getExecutionError()).startsWith("AUTO_RETRY_ONCE|");
    assertThat(
            service.claimEligibleProcessTask(
                "communication-director", "creative-production-approval", "nonAudiovisual"))
        .isEmpty();
    var replay =
        service
            .claimEligibleProcessTask(
                "communication-director",
                "creative-production-approval",
                "nonAudiovisual",
                null,
                "IRIS_RENDER_PLAN_V1")
            .orElseThrow();
    assertThat(replay.taskId()).isEqualTo(id);
    assertThat(replay.retryResultJson()).isEqualTo(task.getResultJson());
    assertThat(replay.retryEvidenceJson()).isEqualTo(task.getEvidenceJson());
    assertThat(task.getEstimatedCostUsd()).isEqualByComparingTo("0.442742");
  }

  /** Recupera o callback legado de uma peça já materializada sem renovar a inferência. */
  @Test
  void retriesFrozenVisualMaterializationWithoutNewInference() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent iris = agent(12L, "communication-director", "Íris");
    BusinessProcessDefinition process = process("PUBLISHED", "Íris");
    process.setProcessCode("creative-production-approval");
    AgentTask blocked = processTask(503L, iris, process, "nonAudiovisual", "BLOCKED");
    blocked.setExecutionError(
        "409 Conflict: A tarefa não possui uma URL visual congelada e auditável.");
    blocked.setResultJson(
        "{\"executionStatus\":\"COMPLETED\",\"sourceReference\":\"commercial-plan:2@v4\",\"functionalOutput\":{\"staticAssets\":[{}]}}");
    blocked.setEvidenceJson("{\"modelResponded\":true}");
    when(agents.findByAgentKey("communication-director")).thenReturn(Optional.of(iris));
    when(repository.findRetryableCallbackCandidates("communication-director"))
        .thenReturn(List.of(blocked));
    when(repository.save(blocked)).thenReturn(blocked);

    AgentTaskPendingResponse recovered =
        service(repository, agents, Clock.systemUTC())
            .claimEligibleProcessTask(
                "communication-director", "creative-production-approval", "nonAudiovisual")
            .orElseThrow();

    assertThat(recovered.taskId()).isEqualTo(503L);
    assertThat(blocked.getStatus()).isEqualTo("IN_PROGRESS");
    assertThat(blocked.getExecutionError()).startsWith("AUTO_RETRY_ONCE|");
    assertThat(recovered.retryResultJson()).isEqualTo(blocked.getResultJson());
    assertThat(recovered.retryEvidenceJson()).isEqualTo(blocked.getEvidenceJson());
  }

  /** Recupera a especificação real em origens diferentes, preservando custo e parecer bruto. */
  @ParameterizedTest
  @ValueSource(strings = {"experiment:102", "experiment:91093"})
  void delegatesPreservedNamespaceFailureWithoutAnotherInference(String reference)
      throws Exception {
    var json = new ObjectMapper();
    var fixture = renderRecoveryFixture(json);
    var input =
        (com.fasterxml.jackson.databind.node.ObjectNode)
            fixture.path("communicationInput").deepCopy();
    var result = (com.fasterxml.jackson.databind.node.ObjectNode) fixture.path("result").deepCopy();
    input.put("sourceReference", reference);
    ((com.fasterxml.jackson.databind.node.ObjectNode) input.path("privateCreativePreparation"))
        .put("sourceReference", reference);
    result.put("sourceReference", reference);
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var iris = agent(12L, "communication-director", "Íris");
    var process = process("PUBLISHED", "Íris");
    process.setProcessCode("creative-production-approval");
    var task = processTask(910636L, iris, process, "nonAudiovisual", "BLOCKED");
    task.setSourceReference(reference);
    task.setExecutionError("Íris bloqueou a materialização por dependência técnica.");
    task.setEstimatedCostUsd(new BigDecimal("0.5309912"));
    task.setResultJson(result.toString());
    var audit = json.createObjectNode().put("modelResponded", true);
    audit.set("communicationInputReference", input);
    task.setEvidenceJson(audit.toString());
    when(agents.findByAgentKey("communication-director")).thenReturn(Optional.of(iris));
    when(repository.findRetryableCallbackCandidates("communication-director"))
        .thenReturn(List.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, agents, Clock.systemUTC());
    CommunicationMaterializationContextProvider provider =
        source -> Optional.of(json.convertValue(input, Map.class));
    ReflectionTestUtils.setField(service, "communicationMaterializationContextProvider", provider);

    assertThat(
            service.claimEligibleProcessTask(
                "communication-director", "creative-production-approval", "nonAudiovisual"))
        .isEmpty();
    assertThat(task.getStatus()).isEqualTo("BLOCKED");
    verify(repository, never()).save(any());

    var pending =
        service
            .claimEligibleProcessTask(
                "communication-director",
                "creative-production-approval",
                "nonAudiovisual",
                null,
                AgentTaskService.IRIS_RENDER_WORKER_CONTRACT)
            .orElseThrow();

    assertThat(task.getStatus()).isEqualTo("IN_PROGRESS");
    assertThat(task.getExecutionError()).startsWith("AUTO_RETRY_ONCE|");
    assertThat(task.getResultJson()).isEqualTo(result.toString());
    assertThat(task.getEvidenceJson()).isEqualTo(audit.toString());
    assertThat(task.getEstimatedCostUsd()).isEqualByComparingTo("0.5309912");
    assertThat(json.readTree(pending.retryResultJson()).path("executionStatus").asText())
        .isEqualTo("READY_FOR_RENDER");
    assertThat(json.readTree(pending.retryResultJson()).path("evidenceGaps")).isEmpty();
    var replayAudit = json.readTree(pending.retryEvidenceJson());
    assertThat(replayAudit.path("rawModelResponse").asText()).isEqualTo(result.toString());
    assertThat(replayAudit.path("communicationInputReference")).isEqualTo(input);
    assertThat(replayAudit.path("delegatedRenderingRecovery").path("modelInvoked").asBoolean())
        .isFalse();
    assertThat(
            replayAudit.path("delegatedRenderingRecovery").path("incrementalModelCostUsd").asInt())
        .isZero();

    task.setStatus("BLOCKED");
    task.setExecutionError("AUTO_RETRY_MATERIALIZATION_ONCE|503 Storage unavailable");
    assertThat(
            service.claimEligibleProcessTask(
                "communication-director",
                "creative-production-approval",
                "nonAudiovisual",
                null,
                AgentTaskService.IRIS_RENDER_WORKER_CONTRACT))
        .isEmpty();
  }

  /** Recupera só uma vez a recusa do leitor legado, preservando fonte, auditoria e custo pago. */
  @Test
  void recoversFrozenCycleUploadWithoutNewInferenceAndRefusesRepeatedFailure() throws Exception {
    var json = new ObjectMapper();
    var input = FrozenCreativeVisualAuthorizationTest.fixture(json);
    var result =
        (com.fasterxml.jackson.databind.node.ObjectNode) renderRecoveryFixture(json).path("result");
    String raw = result.toString();
    result.put("executionStatus", "READY_FOR_RENDER").putArray("evidenceGaps");
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var iris = agent(12L, "communication-director", "Íris");
    var process = process("PUBLISHED", "Íris");
    process.setProcessCode("creative-production-approval");
    var task = processTask(910636L, iris, process, "nonAudiovisual", "BLOCKED");
    task.setSourceReference("experiment:102");
    task.setEstimatedCostUsd(new BigDecimal("0.5309912"));
    task.setExecutionError(
        "AUTO_RETRY_MATERIALIZATION_ONCE|409 Conflict: A autorização visual congelada da tarefa não corresponde à prova aprovada.");
    task.setResultJson(result.toString());
    var audit = json.createObjectNode().put("rawModelResponse", raw);
    audit.set("communicationInputReference", input);
    audit
        .putObject("delegatedRenderingRecovery")
        .put("contractVersion", "IRIS_DELEGATED_RENDER_RECOVERY_V1")
        .put("originalTaskId", task.getId())
        .put("modelInvoked", false)
        .put("incrementalModelCostUsd", 0);
    task.setEvidenceJson(audit.toString());
    when(agents.findByAgentKey("communication-director")).thenReturn(Optional.of(iris));
    when(repository.findRetryableCallbackCandidates("communication-director"))
        .thenReturn(List.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, agents, Clock.systemUTC());
    java.util.Map<String, Object> current = json.convertValue(input, Map.class);
    current.put("gateInstanceId", Long.valueOf(input.path("gateInstanceId").asLong()));
    CommunicationMaterializationContextProvider provider = ref -> Optional.of(current);
    ReflectionTestUtils.setField(service, "communicationMaterializationContextProvider", provider);
    assertThat(
            service.claimEligibleProcessTask(
                "communication-director", "creative-production-approval", "nonAudiovisual"))
        .isEmpty();
    current.put("inputReadiness", "BLOCKED");
    assertThat(
            service.claimEligibleProcessTask(
                "communication-director",
                "creative-production-approval",
                "nonAudiovisual",
                null,
                AgentTaskService.IRIS_RENDER_WORKER_CONTRACT))
        .isEmpty();
    current.put("inputReadiness", "READY");
    var pending =
        service
            .claimEligibleProcessTask(
                "communication-director",
                "creative-production-approval",
                "nonAudiovisual",
                null,
                AgentTaskService.IRIS_RENDER_WORKER_CONTRACT)
            .orElseThrow();
    var persisted = json.readTree(pending.retryEvidenceJson());
    assertThat(persisted.path("rawModelResponse").asText()).isEqualTo(raw);
    assertThat(persisted.path("communicationInputReference")).isEqualTo(input);
    assertThat(persisted.path("frozenCycleVisualAuthorityRecovery").path("attempt").asInt())
        .isEqualTo(1);
    assertThat(
            persisted.path("frozenCycleVisualAuthorityRecovery").path("modelInvoked").asBoolean())
        .isFalse();
    assertThat(
            persisted
                .path("frozenCycleVisualAuthorityRecovery")
                .path("incrementalModelCostUsd")
                .asInt(-1))
        .isZero();
    assertThat(pending.retryResultJson()).isEqualTo(result.toString());
    assertThat(task.getEstimatedCostUsd()).isEqualByComparingTo("0.5309912");
    task.setStatus("BLOCKED");
    task.setExecutionError(
        "AUTO_RETRY_MATERIALIZATION_ONCE|409 Conflict: A autorização visual congelada da tarefa não corresponde à prova aprovada.");
    assertThat(
            service.claimEligibleProcessTask(
                "communication-director",
                "creative-production-approval",
                "nonAudiovisual",
                null,
                AgentTaskService.IRIS_RENDER_WORKER_CONTRACT))
        .isEmpty();
  }

  /** Lê a prova arquivada comum ao backend e ao executor, sem chamadas ao ambiente publicado. */
  private com.fasterxml.jackson.databind.JsonNode renderRecoveryFixture(ObjectMapper json)
      throws Exception {
    for (var directory = java.nio.file.Path.of("").toAbsolutePath();
        directory != null;
        directory = directory.getParent()) {
      var fixture =
          directory.resolve("infra/testing/mira-creative-recovery/namespace-render-plan.json");
      if (java.nio.file.Files.exists(fixture)) return json.readTree(fixture.toFile());
    }
    throw new IllegalStateException("Fixture de renderização privada ausente.");
  }

  /** Não repete inferência quando a falha antiga de callback não preservou o parecer. */
  @Test
  void doesNotRetryCallbackWithoutPreservedPayload() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    AgentTask blocked = processTask(30L, dedalo, process("PUBLISHED", "Dédalo"), "html", "BLOCKED");
    blocked.setExecutionError(
        "Dédalo produziu a candidata, mas o backend não conseguiu aplicá-la: "
            + "HTML integral alterou o destino protegido do checkout");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findRetryableCallbackCandidates("landing-generator"))
        .thenReturn(List.of(blocked));
    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("landing-generator", "landing-page-generation", "html"))
        .isEmpty();
    assertThat(blocked.getStatus()).isEqualTo("BLOCKED");
    verify(repository, never()).save(any());
  }

  /** Não entrega callback a executor que ainda não declarou replay sem modelo. */
  @Test
  void doesNotRetryPreservedCallbackForUnsupportedAgent() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent atena = agent(5L, "experiment-strategist", "Atena");
    AgentTask blocked =
        processTask(31L, atena, process("PUBLISHED", "Atena"), "marketStrategy", "BLOCKED");
    blocked.setExecutionError("500 : Internal Server Error");
    blocked.setResultJson("{\"decision\":\"APPROVE\"}");
    blocked.setEvidenceJson("{\"proof\":true}");
    when(agents.findByAgentKey("experiment-strategist")).thenReturn(Optional.of(atena));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("experiment-strategist"))
        .isEmpty();
    verify(repository, never()).findRetryableCallbackCandidates("experiment-strategist");
    verify(repository, never()).save(any());
  }

  /** Mantém parecer bloqueante de Psique fora do replay legado que aceita apenas aprovações. */
  @Test
  void doesNotRetryUnsupportedCustomerBlockDecision() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(8L, "customer-agent", "Psique");
    AgentTask blocked =
        processTask(
            32L, psique, process("PUBLISHED", "Psique"), "humanExperienceReview", "BLOCKED");
    blocked.setExecutionError("500 : Internal Server Error");
    blocked.setResultJson("{\"decision\":\"BLOCKED\"}");
    blocked.setEvidenceJson("{\"proof\":true}");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findRetryableCallbackCandidates("customer-agent")).thenReturn(List.of(blocked));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("customer-agent"))
        .isEmpty();
    verify(repository, never()).save(any());
  }

  /** A filtragem SQL não permite repetir a recuperação nem aceitar erro funcional. */
  @ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {
        "AUTO_RETRY_ONCE|500 : Internal Server Error",
        "AUTO_RETRY_CALLBACK_ONCE|Internal Server Error",
        "AUTO_RETRY_MATERIALIZATION_ONCE|A tarefa não possui uma URL visual congelada e auditável.",
        "internal server error",
        "Protótipo precisa de correção funcional."
      })
  void preservesRetryLimitAndExactErrorValidationForCandidates(String error) {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    AgentTask blocked = processTask(30L, dedalo, process("PUBLISHED", "Dédalo"), "html", "BLOCKED");
    blocked.setExecutionError(error);
    blocked.setResultJson("{\"decision\":\"APPROVED\"}");
    blocked.setEvidenceJson("{\"proof\":true}");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findRetryableCallbackCandidates("landing-generator"))
        .thenReturn(List.of(blocked));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("landing-generator"))
        .isEmpty();
    verify(repository, never()).save(any());
  }

  /** Mantém a atividade seguinte bloqueada enquanto sua predecessora não foi entregue. */
  @Test
  void blocksNextProcessTaskUntilPredecessorCompletes() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\"},{\"id\":\"customer\",\"type\":\"TASK\"}],"
            + "\"edges\":[{\"source\":\"html\",\"target\":\"customer\"}]}");
    AgentTask customer = processTask(31L, psique, process, "customer", "PENDING");
    AgentTask html =
        processTask(30L, agent(7L, "landing-generator", "Dédalo"), process, "html", "IN_PROGRESS");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(customer));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(html, customer));
    AgentTaskService service = service(repository, agents, Clock.systemUTC());

    assertThat(service.claimEligibleProcessTask("customer-agent")).isEmpty();

    html.setStatus("COMPLETED");
    assertThat(service.claimEligibleProcessTask("customer-agent")).isPresent();
  }

  /** Exige que todos os responsáveis da mesma atividade entreguem antes de liberar a sucessora. */
  @Test
  void blocksSuccessorUntilEveryCoOwnerCompletesSharedActivity() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent plutus = agent(3L, "financial-agent", "Plutus");
    BusinessProcessDefinition process = process("PUBLISHED", "Plutus");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"review\",\"type\":\"TASK\"},{\"id\":\"economics\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"review\",\"to\":\"economics\"}]}");
    AgentTask psiqueReview =
        processTask(40L, agent(2L, "customer-agent", "Psique"), process, "review", "COMPLETED");
    AgentTask temisReview =
        processTask(41L, agent(6L, "meta-ad-approver", "Têmis"), process, "review", "PENDING");
    AgentTask economics = processTask(42L, plutus, process, "economics", "PENDING");
    when(agents.findByAgentKey("financial-agent")).thenReturn(Optional.of(plutus));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "financial-agent", "WORK", "PENDING"))
        .thenReturn(List.of(economics));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(psiqueReview, temisReview, economics));
    AgentTaskService service = service(repository, agents, Clock.systemUTC());

    assertThat(service.claimEligibleProcessTask("financial-agent")).isEmpty();

    temisReview.setStatus("COMPLETED");
    assertThat(service.claimEligibleProcessTask("financial-agent")).isPresent();
  }

  /**
   * Considera a correção mais recente sem deixar uma tentativa antiga bloquear o fluxo para sempre.
   */
  @Test
  void allowsSuccessorWhenLatestAttemptFromEveryCoOwnerCompletes() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    Agent temis = agent(6L, "meta-ad-approver", "Têmis");
    Agent plutus = agent(3L, "financial-agent", "Plutus");
    BusinessProcessDefinition process = process("PUBLISHED", "Plutus");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"review\",\"type\":\"TASK\"},{\"id\":\"economics\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"review\",\"to\":\"economics\"}]}");
    AgentTask failedReview = processTask(40L, psique, process, "review", "BLOCKED");
    AgentTask correctedReview = processTask(41L, psique, process, "review", "COMPLETED");
    AgentTask coOwnerReview = processTask(42L, temis, process, "review", "COMPLETED");
    AgentTask economics = processTask(43L, plutus, process, "economics", "PENDING");
    when(agents.findByAgentKey("financial-agent")).thenReturn(Optional.of(plutus));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "financial-agent", "WORK", "PENDING"))
        .thenReturn(List.of(economics));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(failedReview, correctedReview, coOwnerReview, economics));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("financial-agent"))
        .isPresent();
  }

  /** Respeita o formato flows/from/to usado pelas definições publicadas no editor BPM. */
  @Test
  void blocksSuccessorUsingPublishedFlowSchema() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\"},{\"id\":\"gate\",\"type\":\"GATEWAY\"},{\"id\":\"customer\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"html\",\"to\":\"gate\"},{\"from\":\"gate\",\"to\":\"customer\"}]}");
    AgentTask customer = processTask(31L, psique, process, "customer", "PENDING");
    AgentTask html =
        processTask(30L, agent(7L, "landing-generator", "Dédalo"), process, "html", "IN_PROGRESS");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(customer));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(html, customer));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("customer-agent"))
        .isEmpty();
  }

  /** Ignora atividades automáticas sem tarefa própria ao ordenar as tarefas dos agentes. */
  @Test
  void traversesAutomaticActivityBetweenAgentTasks() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\"},{\"id\":\"technical\",\"type\":\"TASK\"},{\"id\":\"gate\",\"type\":\"GATEWAY\"},{\"id\":\"customer\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"html\",\"to\":\"technical\"},{\"from\":\"technical\",\"to\":\"gate\"},{\"from\":\"gate\",\"to\":\"customer\"}]}");
    AgentTask html =
        processTask(30L, agent(7L, "landing-generator", "Dédalo"), process, "html", "COMPLETED");
    AgentTask customer = processTask(31L, psique, process, "customer", "PENDING");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(customer));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(html, customer));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("customer-agent"))
        .isPresent();
  }

  /** Ignora sucessoras alcançáveis somente pelo laço de retrabalho ao liberar Psique. */
  @Test
  void ignoresDownstreamTasksInsideReworkLoop() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"start\",\"type\":\"START\"},{\"id\":\"html\",\"type\":\"TASK\"},{\"id\":\"technical\",\"type\":\"TASK\"},{\"id\":\"technicalGate\",\"type\":\"GATEWAY\"},{\"id\":\"customer\",\"type\":\"TASK\"},{\"id\":\"customerGate\",\"type\":\"GATEWAY\"},{\"id\":\"commercial\",\"type\":\"TASK\"},{\"id\":\"commercialGate\",\"type\":\"GATEWAY\"},{\"id\":\"adjust\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"start\",\"to\":\"html\"},{\"from\":\"html\",\"to\":\"technical\"},{\"from\":\"technical\",\"to\":\"technicalGate\"},{\"from\":\"technicalGate\",\"to\":\"customer\"},{\"from\":\"customer\",\"to\":\"customerGate\"},{\"from\":\"customerGate\",\"to\":\"commercial\"},{\"from\":\"commercial\",\"to\":\"commercialGate\"},{\"from\":\"commercialGate\",\"to\":\"adjust\"},{\"from\":\"adjust\",\"to\":\"technical\"}]}");
    AgentTask html =
        processTask(30L, agent(7L, "landing-generator", "Dédalo"), process, "html", "COMPLETED");
    AgentTask customer = processTask(31L, psique, process, "customer", "PENDING");
    AgentTask commercial =
        processTask(32L, agent(6L, "meta-ad-approver", "Têmis"), process, "commercial", "PENDING");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(customer));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(html, customer, commercial));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("customer-agent"))
        .isPresent();
  }

  /** Trata setas REWORK como orientação visual, sem criar predecessoras circulares no executor. */
  @Test
  void ignoresExplicitReworkEdgesWhenClaimingCorrection() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition process = process("PUBLISHED", "Dédalo");
    process.setDiagramJson(
        """
        {"nodes":[
          {"id":"start","type":"START"},
          {"id":"technicalHomologation","type":"TASK"},
          {"id":"prototypeCorrection","type":"TASK"}],
         "flows":[
          {"from":"start","to":"technicalHomologation"},
          {"from":"technicalHomologation","to":"prototypeCorrection","kind":"REWORK"},
          {"from":"prototypeCorrection","to":"technicalHomologation","kind":"REWORK"}]}
        """);
    AgentTask correction = processTask(51L, dedalo, process, "prototypeCorrection", "PENDING");
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "PENDING"))
        .thenReturn(List.of(correction));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(correction));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask(
                    "landing-generator", "landing-page-generation", "prototypeCorrection"))
        .isPresent();
  }

  /** Expõe atividade liberada, bloqueio por predecessora e tarefa legada substituída. */
  @Test
  void buildsProcessInstanceOperationalView() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    BusinessProcessDefinition process = process("PUBLISHED", "Dédalo");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\"},{\"id\":\"customer\",\"type\":\"TASK\"}],"
            + "\"edges\":[{\"source\":\"html\",\"target\":\"customer\"}]}");
    AgentTask html =
        processTask(30L, agent(7L, "landing-generator", "Dédalo"), process, "html", "PENDING");
    AgentTask customer =
        processTask(31L, agent(2L, "customer-agent", "Psique"), process, "customer", "PENDING");
    AgentTask legacy =
        processTask(27L, agent(7L, "landing-generator", "Dédalo"), process, "legacy", "PENDING");
    legacy.setProcessDefinition(null);
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc("commercial-plan:2@v4"))
        .thenReturn(List.of(legacy, html, customer));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(html, customer));

    ProcessInstanceResponse instance =
        service(repository, mock(AgentRepository.class), Clock.systemUTC())
            .processInstances("commercial-plan:2@v4")
            .get(0);

    assertThat(instance.tasks())
        .extracting(ProcessInstanceTaskResponse::operationalState)
        .containsExactly("RELEASED", "WAITING_PREDECESSOR");
    assertThat(instance.supersededLegacyTasks())
        .extracting(ProcessInstanceTaskResponse::taskId)
        .containsExactly(27L);
  }

  /** Persiste saída e evidência e remove o bloqueio superado ao concluir a atividade reservada. */
  @Test
  void completesClaimedTaskWithAuditableResult() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            30L,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "html",
            "IN_PROGRESS");
    task.setBlockerCategory("TECHNICAL_FAILURE");
    task.setBlockerAction("Reenviar o callback preservado.");
    AgentTaskAuditLink blockerLink = new AgentTaskAuditLink();
    blockerLink.setTask(task);
    blockerLink.setLinkType("BLOCKER_HELP");
    blockerLink.setLabel("Abrir tarefa");
    blockerLink.setUrl("/agent-tasks");
    blockerLink.setDisplayOrder(0);
    blockerLink.setCreatedAt(Instant.parse("2026-08-15T12:00:00Z"));
    task.getAuditLinks().add(blockerLink);
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    Instant delivered = Instant.parse("2026-08-15T13:00:00Z");
    AgentTaskService service =
        service(repository, mock(AgentRepository.class), Clock.fixed(delivered, ZoneOffset.UTC));

    service.completeClaimedProcessTask(
        "landing-generator",
        30L,
        new CompleteAgentTaskRequest(
            "{\"decision\":\"READY\"}", "{\"htmlVersion\":2}", null, modelExecutionAudit()));

    assertThat(task.getStatus()).isEqualTo("COMPLETED");
    assertThat(task.getDeliveredAt()).isEqualTo(delivered);
    assertThat(task.getResultJson()).contains("READY");
    assertThat(task.getEvidenceJson()).contains("htmlVersion");
    assertThat(task.getBlockerCategory()).isNull();
    assertThat(task.getBlockerAction()).isNull();
    assertThat(task.getAuditLinks()).noneMatch(link -> "BLOCKER_HELP".equals(link.getLinkType()));
  }

  /** Aceita somente a resposta original após indisponibilidade, sem duplicar custo ou conclusão. */
  @ParameterizedTest
  @ValueSource(longs = {858L, 1858L})
  void restoresOriginalDedaloCallbackAfterLostLease(long id) {
    var repository = mock(AgentTaskRepository.class);
    var task = interruptedDedaloTask(id);
    when(repository.findLockedById(id)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    var request =
        new CompleteAgentTaskRequest(
            "{\"decision\":\"APPROVE\"}",
            "{\"original\":true}",
            List.of(new AgentTaskModelUsageRequest("gpt-test", "STANDARD", 100L, 20L, 10L)),
            modelExecutionAudit());
    service.completeClaimedProcessTask("landing-generator", id, request);
    service.completeClaimedProcessTask("landing-generator", id, request);
    assertThat(task.getStatus()).isEqualTo("COMPLETED");
    assertThat(task.getInputTokens()).isEqualTo(100L);
    assertThat(task.getResultJson()).isEqualTo(request.resultJson());
    assertThat(task.getExecutionError()).isNull();
    verify(repository).save(task);
    verify(repository)
        .existsNewerAttemptForCallback(
            task.getSourceReference(),
            task.getProcessDefinition().getProcessCode(),
            task.getProcessActivityId(),
            id);
  }

  /**
   * Recusa retorno que substitua outra tentativa, auditoria, autoria, bloqueio funcional ou
   * consumo.
   */
  @ParameterizedTest
  @ValueSource(strings = {"newer", "audit", "owner", "functional", "cost", "cancelled", "evidence"})
  void rejectsUnrelatedLateDedaloCallbacks(String cause) {
    var repository = mock(AgentTaskRepository.class);
    var task = interruptedDedaloTask(858L);
    when(repository.findLockedById(858L)).thenReturn(Optional.of(task));
    when(repository.existsNewerAttemptForCallback(any(), any(), any(), any()))
        .thenReturn("newer".equals(cause));
    if ("audit".equals(cause)) task.setExecutionPrompt("Outro prompt");
    if ("owner".equals(cause)) task.setAssignedAgent(agent(3L, "customer-agent", "Psique"));
    if ("functional".equals(cause))
      task.setExecutionError("Revisão funcional rejeitou o protótipo");
    if ("cost".equals(cause)) task.setInputTokens(100L);
    if ("cancelled".equals(cause)) task.setStatus("CANCELLED");
    if ("evidence".equals(cause)) task.setEvidenceJson("{\"alreadyReceived\":true}");
    var service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    var request =
        new CompleteAgentTaskRequest(
            "{\"decision\":\"APPROVE\"}", "{\"original\":true}", null, modelExecutionAudit());
    assertThatThrownBy(() -> service.completeClaimedProcessTask("landing-generator", 858L, request))
        .isInstanceOf(ResponseStatusException.class);
    verify(repository, never()).save(any());
  }

  /** Preserva custo de tentativa antiga sem aprová-la nem substituir a tarefa posterior. */
  @Test
  void recordsOriginalInterruptedDedaloUsageWithoutApprovingOldAttempt() {
    var repository = mock(AgentTaskRepository.class);
    var task = interruptedDedaloTask(852L);
    when(repository.findLockedById(852L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    var request =
        new FailAgentTaskRequest(
            "Modelo interrompido antes da resposta final",
            null,
            "{\"recoveredUsage\":true}",
            List.of(new AgentTaskModelUsageRequest("gpt-test", "STANDARD", 100L, 20L, 10L)),
            modelExecutionAudit(),
            null);
    service.failClaimedProcessTask("landing-generator", 852L, request);
    service.failClaimedProcessTask("landing-generator", 852L, request);
    assertThat(task.getStatus()).isEqualTo("BLOCKED");
    assertThat(task.getDeliveredAt()).isNull();
    assertThat(task.getInputTokens()).isEqualTo(100L);
    verify(repository).save(task);
    verify(repository, never()).existsNewerAttemptForCallback(any(), any(), any(), any());
  }

  /** Reproduz a lease perdida com auditoria anterior imutável e nenhuma resposta persistida. */
  private AgentTask interruptedDedaloTask(long id) {
    var task =
        processTask(
            id,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "productArchitecture",
            "BLOCKED");
    task.setSourceReference("experiment:" + id);
    task.setExecutionError("DEDALO_LEASE_RECOVERY_EXHAUSTED|Saída observada, retorno não recebido");
    var audit = modelExecutionAudit();
    task.setExecutionMode(audit.executionMode());
    task.setExecutionModelCode(audit.modelCode());
    task.setExecutionReasoningEffort(audit.reasoningEffort());
    task.setExecutionPrompt(audit.promptSent());
    task.setExecutionAgentPrompt(audit.agentPromptPart());
    task.setExecutionActivityPrompt(audit.activityPromptPart());
    return task;
  }

  /** Recupera resposta já validada pelo executor sem gerar tarefa, token ou cobrança adicional. */
  @ParameterizedTest
  @ValueSource(longs = {886L, 99886L})
  void reappliesValidatedOriginalAtenaResultWithoutNewUsage(long id) {
    var repository = mock(AgentTaskRepository.class);
    var task =
        processTask(
            id,
            agent(4L, "experiment-strategist", "Atena"),
            process("PUBLISHED", "Atena"),
            "marketStrategy",
            "BLOCKED");
    var audit = modelExecutionAudit();
    task.setExecutionMode(audit.executionMode());
    task.setExecutionModelCode(audit.modelCode());
    task.setExecutionReasoningEffort(audit.reasoningEffort());
    task.setExecutionPrompt(audit.promptSent());
    task.setExecutionAgentPrompt(audit.agentPromptPart());
    task.setExecutionActivityPrompt(audit.activityPromptPart());
    task.setResultJson("{\"decision\":\"APPROVE\"}");
    task.setEvidenceJson("{\"originalTaskId\":" + id + "}");
    task.setExecutionError("Validador recusou exclusão explícita de comparação");
    task.setEstimatedCostUsd(new BigDecimal("3.087526"));
    task.setInputTokens(100L);
    task.setOutputTokens(20L);
    when(repository.findById(id)).thenReturn(Optional.of(task));
    when(repository.findLockedById(id)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    var request = new CompleteAgentTaskRequest(task.getResultJson(), task.getEvidenceJson());

    service.updateStatus(id, new UpdateAgentTaskStatusRequest("IN_PROGRESS"));
    service.completeClaimedProcessTask("experiment-strategist", id, request);
    service.completeClaimedProcessTask("experiment-strategist", id, request);

    assertThat(task.getStatus()).isEqualTo("COMPLETED");
    assertThat(task.getResultJson()).isEqualTo(request.resultJson());
    assertThat(task.getEvidenceJson()).isEqualTo(request.evidenceJson());
    assertThat(task.getExecutionPrompt()).isEqualTo(audit.promptSent());
    assertThat(task.getInputTokens()).isEqualTo(100L);
    assertThat(task.getOutputTokens()).isEqualTo(20L);
    assertThat(task.getEstimatedCostUsd()).isEqualByComparingTo("3.087526");
    assertThat(task.getExecutionError()).isNull();
    verify(repository, org.mockito.Mockito.times(2)).save(task);
  }

  /** Confirma resposta perdida após commit sem repetir efeitos, tokens ou avanço no BPM. */
  @Test
  void acknowledgesTerminalReplayWithoutDuplicatingUsageOrHooks() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            358L,
            agent(4L, "experiment-strategist", "Atena"),
            process("PUBLISHED", "Atena"),
            "marketStrategy",
            "IN_PROGRESS");
    when(repository.findById(358L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(358L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    var hook = mock(AgentTaskCompletionHook.class);
    when(hook.supports(task)).thenReturn(true);
    when(hook.apply(any(), any()))
        .thenReturn(AgentTaskCompletionHook.CompletionDisposition.COMPLETE);
    org.springframework.test.util.ReflectionTestUtils.setField(
        service, "completionHooks", List.of(hook));
    var request =
        new CompleteAgentTaskRequest(
            "{\"decision\":\"APPROVE\"}",
            "{\"experimentId\":92}",
            List.of(new AgentTaskModelUsageRequest("gpt-test", "STANDARD", 100L, 20L, 10L)),
            modelExecutionAudit());

    service.completeClaimedProcessTask("experiment-strategist", 358L, request);
    Instant delivered = task.getDeliveredAt();
    service.completeClaimedProcessTask("experiment-strategist", 358L, request);

    assertThat(task.getInputTokens()).isEqualTo(100L);
    assertThat(task.getOutputTokens()).isEqualTo(10L);
    assertThat(task.getDeliveredAt()).isEqualTo(delivered);
    verify(repository).save(task);
    verify(hook).apply(task, request);
    assertThatThrownBy(() -> service.completeClaimedProcessTask("landing-generator", 358L, request))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("outro agente");
    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "experiment-strategist",
                    358L,
                    new CompleteAgentTaskRequest(
                        "{\"decision\":\"ADJUST\"}",
                        request.evidenceJson(),
                        request.modelUsages(),
                        request.executionAudit())))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("não está reservada");
  }

  /** Limpa o bloqueio residual ao receber o callback exato de uma tarefa já concluída. */
  @Test
  void clearsStaleBlockerOnExactCompletedCallbackReplay() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            493L,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "productArchitecture",
            "COMPLETED");
    task.setResultJson("{\"decision\":\"APPROVE\"}");
    task.setEvidenceJson("{\"productId\":11}");
    task.setBlockerCategory("TECHNICAL_FAILURE");
    task.setBlockerAction("Reenviar o callback preservado.");
    AgentTaskAuditLink blockerLink = new AgentTaskAuditLink();
    blockerLink.setTask(task);
    blockerLink.setLinkType("BLOCKER_HELP");
    blockerLink.setLabel("Abrir tarefa");
    blockerLink.setUrl("/agent-tasks");
    blockerLink.setDisplayOrder(0);
    blockerLink.setCreatedAt(Instant.parse("2026-09-25T01:30:00Z"));
    task.getAuditLinks().add(blockerLink);
    when(repository.findLockedById(493L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    Instant replayedAt = Instant.parse("2026-09-25T09:45:00Z");
    AgentTaskService service =
        service(repository, mock(AgentRepository.class), Clock.fixed(replayedAt, ZoneOffset.UTC));

    service.completeClaimedProcessTask(
        "landing-generator",
        493L,
        new CompleteAgentTaskRequest(task.getResultJson(), task.getEvidenceJson(), null, null));

    assertThat(task.getStatus()).isEqualTo("COMPLETED");
    assertThat(task.getUpdatedAt()).isEqualTo(replayedAt);
    assertThat(task.getBlockerCategory()).isNull();
    assertThat(task.getBlockerAction()).isNull();
    assertThat(task.getAuditLinks()).noneMatch(link -> "BLOCKER_HELP".equals(link.getLinkType()));
    verify(repository).save(task);
  }

  /** Preserva bloqueio funcional e permite confirmar seu callback idêntico após reinício. */
  @Test
  void acknowledgesBlockedReplayWithoutOverwritingTheReason() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            359L,
            agent(4L, "experiment-strategist", "Atena"),
            process("PUBLISHED", "Atena"),
            "marketStrategy",
            "IN_PROGRESS");
    when(repository.findById(359L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(359L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    var service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    var request =
        new FailAgentTaskRequest(
            "Falta evidência rastreável",
            "{\"decision\":\"ADJUST\"}",
            "{\"experimentId\":92}",
            null,
            modelExecutionAudit(),
            new AgentTaskBlockerGuidanceRequest(
                "MISSING_EVIDENCE",
                "Revisar evidência do mesmo ciclo",
                List.of(new AgentTaskHelpLinkRequest("Abrir tarefa", "/agent-tasks"))));

    service.failClaimedProcessTask("experiment-strategist", 359L, request);
    service.failClaimedProcessTask("experiment-strategist", 359L, request);

    assertThat(task.getStatus()).isEqualTo("BLOCKED");
    assertThat(task.getExecutionError()).isEqualTo(request.error());
    verify(repository).save(task);
    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "experiment-strategist",
                    359L,
                    new CompleteAgentTaskRequest(
                        request.resultJson(),
                        request.evidenceJson(),
                        null,
                        request.executionAudit())))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("não está reservada");
  }

  /** Preserva a chamada final para tornar a execução reproduzível pela auditoria BPM. */
  @Test
  void preservesExecutionModelReasoningAndPrompt() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            30L,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "html",
            "IN_PROGRESS");
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    service.completeClaimedProcessTask(
        "landing-generator",
        30L,
        new CompleteAgentTaskRequest(
            "{\"decision\":\"READY\"}",
            "{\"htmlVersion\":2}",
            null,
            new AgentTaskExecutionAuditRequest(
                "MODEL",
                "gpt-5.6-sol",
                "high",
                "Núcleo de Dédalo.\n\nPrompt final enviado ao modelo.",
                "Núcleo de Dédalo.",
                "Prompt final enviado ao modelo.",
                List.of())));

    assertThat(task.getExecutionModelCode()).isEqualTo("gpt-5.6-sol");
    assertThat(task.getExecutionReasoningEffort()).isEqualTo("high");
    assertThat(task.getExecutionPrompt())
        .isEqualTo("Núcleo de Dédalo.\n\nPrompt final enviado ao modelo.");
    assertThat(task.getExecutionAgentPrompt()).isEqualTo("Núcleo de Dédalo.");
    assertThat(task.getExecutionActivityPrompt()).isEqualTo("Prompt final enviado ao modelo.");
  }

  /**
   * Rejeita chamada de modelo sem as duas partes explícitas para impedir divisão inferida na tela.
   */
  @Test
  void rejectsModelCompletionWithoutExplicitPromptParts() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            30L,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "html",
            "IN_PROGRESS");
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "landing-generator",
                    30L,
                    new CompleteAgentTaskRequest(
                        "{}",
                        "{}",
                        null,
                        new AgentTaskExecutionAuditRequest(
                            "MODEL",
                            "gpt-5.6-sol",
                            "high",
                            "Núcleo de Dédalo.\n\nConstrua a landing.",
                            null,
                            "Construa a landing.",
                            List.of()))))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("parte do agente");
    verify(repository, never()).save(any());
  }

  /** Rejeita partes invertidas para comprovar que o prompt integral corresponde ao enviado. */
  @Test
  void rejectsPromptPartsOutsideDeclaredOrder() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            30L,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "html",
            "IN_PROGRESS");
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "landing-generator",
                    30L,
                    new CompleteAgentTaskRequest(
                        "{}",
                        "{}",
                        null,
                        new AgentTaskExecutionAuditRequest(
                            "MODEL",
                            "gpt-5.6-sol",
                            "high",
                            "Construa a landing.\n\nNúcleo de Dédalo.",
                            "Núcleo de Dédalo.",
                            "Construa a landing.",
                            List.of()))))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("nesta ordem");
    verify(repository, never()).save(any());
  }

  /** Aceita duas interações auditadas quando cada fase preserva agente antes da atividade. */
  @Test
  void acceptsPromptPartsAcrossOrderedModelPhases() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            30L,
            agent(8L, "market-radar", "Argos"),
            process("PUBLISHED", "Argos"),
            "marketEvidence",
            "IN_PROGRESS");
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());
    String fullPrompt =
        "--- PLANEJAMENTO ---\nNúcleo do plano.\n\nPlaneje a pesquisa.\n\n"
            + "--- SÍNTESE FACTUAL ---\nNúcleo da síntese.\n\nSintetize as evidências.";
    String agentPrompt =
        "--- PLANEJAMENTO ---\nNúcleo do plano.\n\n"
            + "--- SÍNTESE FACTUAL ---\nNúcleo da síntese.";
    String activityPrompt =
        "--- PLANEJAMENTO ---\nPlaneje a pesquisa.\n\n"
            + "--- SÍNTESE FACTUAL ---\nSintetize as evidências.";

    service.completeClaimedProcessTask(
        "market-radar",
        30L,
        new CompleteAgentTaskRequest(
            "{}",
            "{}",
            null,
            new AgentTaskExecutionAuditRequest(
                "MODEL",
                "gpt-5.6-sol",
                "high",
                fullPrompt,
                agentPrompt,
                activityPrompt,
                List.of())));

    assertThat(task.getExecutionPrompt()).isEqualTo(fullPrompt);
    assertThat(task.getExecutionAgentPrompt()).isEqualTo(agentPrompt);
    assertThat(task.getExecutionActivityPrompt()).isEqualTo(activityPrompt);
    assertThat(task.getStatus()).isEqualTo("COMPLETED");
  }

  /** Rejeita dossiê multifase quando uma atividade antecede o núcleo de sua própria interação. */
  @Test
  void rejectsPromptPartsInsideAnInvertedModelPhase() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            30L,
            agent(8L, "market-radar", "Argos"),
            process("PUBLISHED", "Argos"),
            "marketEvidence",
            "IN_PROGRESS");
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "market-radar",
                    30L,
                    new CompleteAgentTaskRequest(
                        "{}",
                        "{}",
                        null,
                        new AgentTaskExecutionAuditRequest(
                            "MODEL",
                            "gpt-5.6-sol",
                            "high",
                            "--- PLANEJAMENTO ---\nPlaneje.\n\nNúcleo.",
                            "--- PLANEJAMENTO ---\nNúcleo.",
                            "--- PLANEJAMENTO ---\nPlaneje.",
                            List.of()))))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("nesta ordem");
    verify(repository, never()).save(any());
  }

  /** Não declara custo inaplicável quando o modelo foi chamado sem telemetria de tokens. */
  @Test
  void keepsModelCostNotReportedWhenUsageIsUnavailable() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            30L,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "html",
            "IN_PROGRESS");
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    service.completeClaimedProcessTask(
        "landing-generator",
        30L,
        new CompleteAgentTaskRequest(
            "{\"decision\":\"READY\"}", "{\"htmlVersion\":2}", List.of(), modelExecutionAudit()));

    assertThat(task.getExecutionMode()).isEqualTo("MODEL");
    assertThat(task.getInputTokens()).isNull();
    assertThat(task.getEstimatedCostUsd()).isNull();
    assertThat(task.getCostEstimationStatus()).isEqualTo("NOT_REPORTED");
  }

  /** Impede concluir uma chamada de modelo cuja configuração e entrada não foram preservadas. */
  @Test
  void rejectsModelCompletionWithoutIntegralExecutionAudit() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            30L,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "html",
            "IN_PROGRESS");
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "landing-generator",
                    30L,
                    new CompleteAgentTaskRequest("{\"decision\":\"READY\"}", "{}")))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("modo de execução auditável");
    verify(repository, never()).save(any());
  }

  /** Persiste tokens e acumula o custo calculado pelo backend em tentativas da mesma tarefa. */
  @Test
  void accumulatesModelUsageAndBackendEstimatedCost() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    OpenAiPricingService pricing = mock(OpenAiPricingService.class);
    AgentTask task =
        processTask(
            30L,
            agent(7L, "landing-generator", "Dédalo"),
            process("PUBLISHED", "Dédalo"),
            "html",
            "IN_PROGRESS");
    task.setInputTokens(100L);
    task.setCachedInputTokens(20L);
    task.setOutputTokens(30L);
    task.setEstimatedCostUsd(new BigDecimal("0.01000000"));
    task.setCostEstimationStatus("ESTIMATED");
    when(repository.findById(30L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(30L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    when(pricing.estimateTaskCost("gpt-test", "FLEX", 900L, 400L, 200L))
        .thenReturn(Optional.of(new BigDecimal("0.02000000")));
    Instant delivered = Instant.parse("2026-08-20T13:00:00Z");
    AgentTaskService service =
        new AgentTaskService(
            repository,
            mock(AgentRepository.class),
            mock(BusinessProcessDefinitionRepository.class),
            new ObjectMapper(),
            pricing,
            Clock.fixed(delivered, ZoneOffset.UTC));

    service.completeClaimedProcessTask(
        "landing-generator",
        30L,
        new CompleteAgentTaskRequest(
            "{\"decision\":\"READY\"}",
            "{\"htmlVersion\":2}",
            List.of(new AgentTaskModelUsageRequest("gpt-test", "FLEX", 900L, 400L, 200L)),
            modelExecutionAudit()));

    assertThat(task.getInputTokens()).isEqualTo(1_000L);
    assertThat(task.getCachedInputTokens()).isEqualTo(420L);
    assertThat(task.getOutputTokens()).isEqualTo(230L);
    assertThat(task.getEstimatedCostUsd()).isEqualByComparingTo("0.03000000");
    assertThat(task.getCostEstimationStatus()).isEqualTo("ESTIMATED");
    assertThat(task.getModelUsageUpdatedAt()).isEqualTo(delivered);
  }

  /** Preserva os tokens e sinaliza preço ausente quando o catálogo não conhece o modelo. */
  @Test
  void preservesTokensWhenPricingIsUnavailable() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    OpenAiPricingService pricing = mock(OpenAiPricingService.class);
    AgentTask task =
        processTask(
            31L,
            agent(2L, "customer-agent", "Psique"),
            process("PUBLISHED", "Psique"),
            "customer",
            "IN_PROGRESS");
    when(repository.findById(31L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(31L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);
    when(pricing.estimateTaskCost("unknown", "FLEX", 500L, 100L, 80L)).thenReturn(Optional.empty());
    AgentTaskService service =
        new AgentTaskService(
            repository,
            mock(AgentRepository.class),
            mock(BusinessProcessDefinitionRepository.class),
            new ObjectMapper(),
            pricing,
            Clock.systemUTC());

    service.failClaimedProcessTask(
        "customer-agent",
        31L,
        new FailAgentTaskRequest(
            "Ajuste necessário",
            "{\"decision\":\"ADJUST\"}",
            "{\"reviewer\":\"Psique\"}",
            List.of(new AgentTaskModelUsageRequest("unknown", "FLEX", 500L, 100L, 80L)),
            modelExecutionAudit(),
            null));

    assertThat(task.getInputTokens()).isEqualTo(500L);
    assertThat(task.getCachedInputTokens()).isEqualTo(100L);
    assertThat(task.getOutputTokens()).isEqualTo(80L);
    assertThat(task.getEstimatedCostUsd()).isNull();
    assertThat(task.getCostEstimationStatus()).isEqualTo("PRICING_UNAVAILABLE");
  }

  /** Rejeita cache maior que a entrada total antes de persistir um custo impossível. */
  @Test
  void rejectsCachedTokensGreaterThanInput() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            31L,
            agent(2L, "customer-agent", "Psique"),
            process("PUBLISHED", "Psique"),
            "customer",
            "IN_PROGRESS");
    when(repository.findById(31L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(31L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "customer-agent",
                    31L,
                    new CompleteAgentTaskRequest(
                        "{}",
                        "{}",
                        List.of(
                            new AgentTaskModelUsageRequest("gpt-test", "FLEX", 100L, 101L, 20L)))))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("Consumo de modelo inválido");
    verify(repository, never()).save(any());
  }

  /** Rejeita tier sem política de preço mesmo quando o serviço é chamado fora do controller. */
  @Test
  void rejectsUnsupportedServiceTier() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            31L,
            agent(2L, "customer-agent", "Psique"),
            process("PUBLISHED", "Psique"),
            "customer",
            "IN_PROGRESS");
    when(repository.findById(31L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(31L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "customer-agent",
                    31L,
                    new CompleteAgentTaskRequest(
                        "{}",
                        "{}",
                        List.of(
                            new AgentTaskModelUsageRequest(
                                "gpt-test", "UNMETERED", 100L, 0L, 20L)))))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("Consumo de modelo inválido");
    verify(repository, never()).save(any());
  }

  /** Preserva o parecer funcional quando o agente bloqueia a atividade por qualidade. */
  @Test
  void blocksClaimedTaskWithAuditableReview() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            31L,
            agent(2L, "customer-agent", "Psique"),
            process("PUBLISHED", "Psique"),
            "customer",
            "IN_PROGRESS");
    when(repository.findById(31L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(31L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);

    service(repository, mock(AgentRepository.class), Clock.systemUTC())
        .failClaimedProcessTask(
            "customer-agent",
            31L,
            new FailAgentTaskRequest(
                "Clareza insuficiente",
                "{\"decision\":\"ADJUST\"}",
                "{\"reviewer\":\"Psique\"}",
                null,
                new AgentTaskExecutionAuditRequest(
                    "MODEL",
                    "gpt-test",
                    "high",
                    "Núcleo de Psique.\n\nRevise a jornada humana.",
                    "Núcleo de Psique.",
                    "Revise a jornada humana.",
                    List.of(
                        new AgentTaskAccessedUrlRequest(
                            "https://rigel.example.com/jornada",
                            "Jornada Rigel",
                            "PLAYWRIGHT",
                            Instant.parse("2026-08-28T16:15:00Z")))),
                new AgentTaskBlockerGuidanceRequest(
                    "FUNCTIONAL_ADJUSTMENT",
                    "Corrigir a clareza da etapa de entrega e reiniciar a revisão.",
                    List.of(
                        new AgentTaskHelpLinkRequest("Abrir experimento", "/experiments/88")))));

    assertThat(task.getStatus()).isEqualTo("BLOCKED");
    assertThat(task.getResultJson()).contains("ADJUST");
    assertThat(task.getEvidenceJson()).contains("Psique");
    assertThat(task.getBlockerAction()).contains("Corrigir a clareza");
    assertThat(AgentTaskAuditView.accessedUrls(task))
        .singleElement()
        .satisfies(
            link -> {
              assertThat(link.url()).isEqualTo("https://rigel.example.com/jornada");
              assertThat(link.accessMethod()).isEqualTo("PLAYWRIGHT");
            });
    assertThat(AgentTaskAuditView.blockerGuidance(task).helpLinks())
        .extracting(AgentTaskAuditLinkResponse::url)
        .containsExactly("/experiments/88");
  }

  /** Persiste falha do executor sem convertê-la em ajuste funcional do produto. */
  @Test
  void blocksClaimedTaskWithExecutorFailureCategory() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            581L,
            agent(2L, "customer-agent", "Psique"),
            process("PUBLISHED", "Psique"),
            "technicalHomologation",
            "IN_PROGRESS");
    when(repository.findById(581L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(581L)).thenReturn(Optional.of(task));
    when(repository.save(task)).thenReturn(task);

    service(repository, mock(AgentRepository.class), Clock.systemUTC())
        .failClaimedProcessTask(
            "customer-agent",
            581L,
            new FailAgentTaskRequest(
                "O catálogo do harness não reconheceu a versão suportada.",
                null,
                "{\"evidenceType\":\"PDE_AGENT_TECHNICAL_HOMOLOGATION_FAILURE_V1\"}",
                null,
                new AgentTaskExecutionAuditRequest(
                    "DETERMINISTIC",
                    "pde-agent-validation-harness-v1",
                    "NOT_APPLICABLE",
                    "{}",
                    null,
                    "{}",
                    List.of()),
                new AgentTaskBlockerGuidanceRequest(
                    "EXECUTOR_FAILURE",
                    "Corrija o executor e repita a mesma homologação.",
                    List.of(new AgentTaskHelpLinkRequest("Abrir tarefas", "/agent-tasks")))));

    assertThat(task.getStatus()).isEqualTo("BLOCKED");
    assertThat(task.getBlockerCategory()).isEqualTo("EXECUTOR_FAILURE");
    assertThat(task.getBlockerAction()).contains("mesma homologação");
    assertThat(task.getExecutionMode()).isEqualTo("DETERMINISTIC");
  }

  /** Rejeita URL com credencial para impedir que a auditoria exponha segredo na tela. */
  @Test
  void rejectsAccessedUrlWithSensitiveQueryParameter() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            31L,
            agent(2L, "customer-agent", "Psique"),
            process("PUBLISHED", "Psique"),
            "customer",
            "IN_PROGRESS");
    when(repository.findById(31L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(31L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.completeClaimedProcessTask(
                    "customer-agent",
                    31L,
                    new CompleteAgentTaskRequest(
                        "{}",
                        "{}",
                        null,
                        new AgentTaskExecutionAuditRequest(
                            "MODEL",
                            "gpt-test",
                            "high",
                            "Núcleo de Psique.\n\nRevise a jornada.",
                            "Núcleo de Psique.",
                            "Revise a jornada.",
                            List.of(
                                new AgentTaskAccessedUrlRequest(
                                    "https://example.com/review?api_key=secret",
                                    "Fonte",
                                    "HTTP",
                                    null))))))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("URL de auditoria insegura");
    verify(repository, never()).save(any());
  }

  /** Rejeita segredo em link interno para não contornar a proteção dos links externos. */
  @Test
  void rejectsInternalHelpLinkWithSensitiveFragment() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentTask task =
        processTask(
            31L,
            agent(2L, "customer-agent", "Psique"),
            process("PUBLISHED", "Psique"),
            "customer",
            "IN_PROGRESS");
    when(repository.findById(31L)).thenReturn(Optional.of(task));
    when(repository.findLockedById(31L)).thenReturn(Optional.of(task));
    AgentTaskService service = service(repository, mock(AgentRepository.class), Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.failClaimedProcessTask(
                    "customer-agent",
                    31L,
                    new FailAgentTaskRequest(
                        "Ajuste necessário",
                        "{\"decision\":\"ADJUST\"}",
                        "{}",
                        null,
                        modelExecutionAudit(),
                        new AgentTaskBlockerGuidanceRequest(
                            "FUNCTIONAL_ADJUSTMENT",
                            "Corrigir e reiniciar.",
                            List.of(
                                new AgentTaskHelpLinkRequest(
                                    "Abrir tarefa", "/agent-tasks#access_token=secret"))))))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("URL de auditoria insegura");
    verify(repository, never()).save(any());
  }

  /** Entrega a Psique as evidências concluídas de Dédalo sem depender de logs técnicos. */
  @Test
  void exposesCompletedPredecessorEvidenceInPendingContext() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\"},{\"id\":\"customer\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"html\",\"to\":\"customer\"}]}");
    AgentTask html =
        processTask(30L, agent(7L, "landing-generator", "Dédalo"), process, "html", "COMPLETED");
    html.setResultJson("{\"approvalRecommendation\":\"APPROVE_FOR_PUBLICATION\"}");
    html.setEvidenceJson("{\"desktopScreenshot\":\"draft://desktop.png\"}");
    AgentTask customer = processTask(31L, psique, process, "customer", "PENDING");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(customer));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(html, customer));

    AgentTaskPendingResponse pending =
        service(repository, agents, Clock.systemUTC())
            .claimEligibleProcessTask("customer-agent")
            .orElseThrow();

    assertThat(pending.processContextJson()).contains("APPROVE_FOR_PUBLICATION", "desktop.png");
  }

  /**
   * Reproduz o repasse contraditório de Alcyone e Capella sem chamar modelos ou alterar auditoria.
   */
  @ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "97,764,766,meta-ad-approver,Têmis",
    "105,741,744,customer-agent,Psique"
  })
  void handsOffOnlyCurrentOutcomeAfterIndependentReview(
      long experiment, long rejectedId, long acceptedId, String reviewerKey, String reviewerName)
      throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var iris = agent(9L, "communication-director", "Íris");
    var psique = agent(2L, reviewerKey, reviewerName);
    var process = process("PUBLISHED", "Íris");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"nonAudiovisual\",\"type\":\"TASK\"}],\"flows\":[]}");
    var rejected = processTask(rejectedId, psique, process, "customer", "BLOCKED");
    rejected.setResultJson(
        "{\"decision\":\"ADJUST\",\"requiredChanges\":[\"Corrigir legibilidade\"]}");
    rejected.setEvidenceJson("{\"sha256\":\"artefato-anterior\"}");
    rejected.setEstimatedCostUsd(new BigDecimal("0.68"));
    var accepted = processTask(acceptedId, psique, process, "customer", "COMPLETED");
    accepted.setResultJson("{\"decision\":\"APPROVE\"}");
    accepted.setEvidenceJson("{\"sha256\":\"artefato-corrigido\"}");
    var next = processTask(acceptedId + 1, iris, process, "nonAudiovisual", "PENDING");
    var history = List.of(rejected, accepted, next);
    history.forEach(task -> task.setSourceReference("experiment:" + experiment));
    when(agents.findByAgentKey("communication-director")).thenReturn(Optional.of(iris));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "communication-director", "WORK", "PENDING"))
        .thenReturn(List.of(next));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            process.getId(), next.getSourceReference()))
        .thenReturn(history);

    var controller =
        new InternalAgentTaskExecutionController(
            service(repository, agents, Clock.systemUTC()),
            mock(AgentTaskVisualEvidenceService.class));
    var mvc =
        org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(controller)
            .build();
    var response =
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                    "/api/internal/agent-tasks/communication-director/stage-executions/pending"))
            .andExpect(
                org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    var mapper = new ObjectMapper();
    var pending = mapper.readTree(response).get(0);
    var context = mapper.readTree(pending.path("processContextJson").asText());

    assertThat(context.path("blockedActivities")).isEmpty();
    assertThat(context.path("completedActivities")).hasSize(1);
    assertThat(context.path("completedActivities").get(0).path("taskId").asLong())
        .isEqualTo(acceptedId);
    assertThat(context.path("completedActivities").get(0).path("evidence").path("sha256").asText())
        .isEqualTo("artefato-corrigido");
    assertThat(context.path("handoffContractVersion").asText())
        .isEqualTo("AGENT_HANDOFF_CONTEXT_V1");
    assertThat(context.path("completedActivities").get(0).path("sourceReference").asText())
        .isEqualTo("experiment:" + experiment);
    assertThat(context.path("completedActivities").get(0).path("processDefinitionId").asLong())
        .isEqualTo(process.getId());
    assertThat(context.path("completedActivities").get(0).path("agentKey").asText())
        .isEqualTo(reviewerKey);
    assertThat(rejected.getStatus()).isEqualTo("BLOCKED");
    assertThat(rejected.getEstimatedCostUsd()).isEqualByComparingTo("0.68");
    assertThat(rejected.getResultJson()).contains("ADJUST");
  }

  /** Uma reprovação nova não pode coexistir com aprovação anterior como orientação vigente. */
  @Test
  void removesSupersededApprovalFromHandoffButKeepsUnresolvedReview() throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var process = process("PUBLISHED", "Íris");
    var psique = agent(2L, "customer-agent", "Psique");
    var oldApproval = processTask(30L, psique, process, "customer", "COMPLETED");
    oldApproval.setResultJson("{\"decision\":\"APPROVE\"}");
    var rejection = processTask(31L, psique, process, "customer", "BLOCKED");
    rejection.setResultJson("{\"decision\":\"ADJUST\"}");
    var retry = processTask(32L, psique, process, "customer", "IN_PROGRESS");
    var next =
        processTask(
            33L, agent(9L, "communication-director", "Íris"), process, "nonAudiovisual", "PENDING");
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            process.getId(), next.getSourceReference()))
        .thenReturn(List.of(oldApproval, rejection, retry, next));
    String raw =
        ReflectionTestUtils.invokeMethod(
            service(repository, mock(AgentRepository.class), Clock.systemUTC()),
            "processContext",
            next);
    var context = new ObjectMapper().readTree(raw);
    assertThat(context.path("completedActivities")).isEmpty();
    assertThat(context.path("blockedActivities")).hasSize(1);
    assertThat(context.path("blockedActivities").get(0).path("taskId").asLong()).isEqualTo(31L);
  }

  /** Preserva a origem técnica ou funcional e a memória do ciclo entre tentativas de correção. */
  @ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "0,FUNCTIONAL_ADJUSTMENT",
    "1,FUNCTIONAL_ADJUSTMENT",
    "2,FUNCTIONAL_ADJUSTMENT",
    "0,TECHNICAL_FAILURE",
    "2,TECHNICAL_FAILURE"
  })
  void exposesPreviousVersionFunctionalRejectionInCorrectionContext(
      int blockedAttempts, String category) throws Exception {
    String source =
        "TECHNICAL_FAILURE".equals(category) ? "experiment:92" : "product:10@agent-validation-v1";
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    BusinessProcessDefinition current = process("PUBLISHED", "Dédalo");
    current.setId(80L);
    current.setProcessCode("pde-construction-approval");
    current.setVersionNumber(8);
    current.setDiagramJson(
        """
        {"nodes":[{"id":"technicalHomologation","type":"TASK"},
          {"id":"prototypeCorrection","type":"TASK"}],
         "flows":[
          {"from":"technicalHomologation","to":"prototypeCorrection","kind":"REWORK"},
          {"from":"prototypeCorrection","to":"technicalHomologation","kind":"REWORK"}]}
        """);
    BusinessProcessDefinition previous = process("RETIRED", "Psique");
    previous.setId(69L);
    previous.setProcessCode("pde-construction-approval");
    previous.setVersionNumber(7);
    AgentTask rejection =
        processTask(
            350L, agent(2L, "customer-agent", "Psique"), previous, "psiqueAdherent", "BLOCKED");
    rejection.setSourceReference(source);
    rejection.setProcessActivityName("Psique · cenário aderente");
    rejection.setBlockerCategory(category);
    if ("TECHNICAL_FAILURE".equals(category))
      rejection.setProcessActivityId("technicalHomologation");
    rejection.setBlockerAction("Manter visível a rotina pronta após concluir.");
    rejection.setExecutionError("A tela final substituiu o valor funcional.");
    rejection.setResultJson(
        "{\"decision\":\"ADJUST\",\"rootCause\":\"A rotina pronta desaparece.\"}");
    rejection.setEvidenceJson("{\"prototypeVersion\":\"mira-private-v1\"}");
    List<AgentTask> history = new ArrayList<>(List.of(rejection));
    for (int attempt = 0; attempt < blockedAttempts; attempt++) {
      AgentTask blocked =
          processTask(351L + attempt, dedalo, current, "prototypeCorrection", "BLOCKED");
      blocked.setSourceReference(source);
      blocked.setBlockerCategory("FUNCTIONAL_ADJUSTMENT");
      blocked.setBlockerAction("Implantar a versão corrigida antes da homologação.");
      blocked.setResultJson("{\"decision\":\"BLOCKED\",\"requiredChanges\":[\"Implantar v2\"]}");
      history.add(blocked);
    }
    AgentTask correction =
        processTask(351L + blockedAttempts, dedalo, current, "prototypeCorrection", "PENDING");
    correction.setSourceReference(source);
    history.add(correction);
    when(agents.findByAgentKey("landing-generator")).thenReturn(Optional.of(dedalo));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "landing-generator", "WORK", "PENDING"))
        .thenReturn(List.of(correction));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            80L, source))
        .thenReturn(List.of(correction));
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(source)).thenReturn(history);

    var service = service(repository, agents, Clock.systemUTC());
    if ("TECHNICAL_FAILURE".equals(category)) {
      var cycleContext =
          mock(
              com.marketinghub.businessprocesschain.learningcycle.v1.service
                  .LearningCycleTaskContext.class);
      when(cycleContext.resolve(eq(source), any()))
          .thenReturn(
              Optional.of(
                  Map.of(
                      "cycleId",
                      2L,
                      "experimentId",
                      92L,
                      "inheritedLearning",
                      Map.of(
                          "sourceExperimentId",
                          91L,
                          "hypothesis",
                          "Melhorar o primeiro resultado útil"))));
      org.springframework.test.util.ReflectionTestUtils.setField(
          service, "learningCycleTaskContext", cycleContext);
    }
    AgentTaskPendingResponse pending =
        service
            .claimEligibleProcessTask(
                "landing-generator", "pde-construction-approval", "prototypeCorrection")
            .orElseThrow();

    var context = new ObjectMapper().readTree(pending.processContextJson());
    assertThat(context.path("validationPolicy").path("mode").asText())
        .isEqualTo("AGENT_VALIDATION");
    assertThat(context.path("validationPolicy").path("humanReadingsRequired").asBoolean(true))
        .isFalse();
    if ("TECHNICAL_FAILURE".equals(category)) {
      assertThat(context.path("learningSalesCycle").path("cycleId").asLong()).isEqualTo(2L);
      assertThat(
              context
                  .path("learningSalesCycle")
                  .path("inheritedLearning")
                  .path("sourceExperimentId")
                  .asLong())
          .isEqualTo(91L);
    }
    assertThat(context.path("blockedActivities")).hasSize(1);
    assertThat(context.path("blockedActivities").path(0).path("taskId").asLong()).isEqualTo(350L);
    assertThat(context.path("blockedActivities").path(0).path("category").asText())
        .isEqualTo(category);
    assertThat(context.path("blockedActivities").path(0).path("recommendedAction").asText())
        .contains("rotina pronta");
    assertThat(context.path("blockedActivities").path(0).path("result").isObject()).isTrue();
    assertThat(context.path("blockedActivities").path(0).path("evidence").isObject()).isTrue();
    assertThat(context.path("correctionAttempts")).hasSize(blockedAttempts);
    if (blockedAttempts > 0) {
      assertThat(context.path("correctionAttempts").path(0).path("taskId").asLong())
          .isEqualTo(351L);
      assertThat(context.path("correctionAttempts").path(0).path("result").isObject()).isTrue();
    }
  }

  /** Entrega a Psique as leituras humanas estruturadas sem serializar JSON dentro de JSON. */
  @Test
  void exposesCompletedHumanReadingInPendingContext() throws Exception {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    BusinessProcessActivityInstanceRepository instances =
        mock(BusinessProcessActivityInstanceRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setProcessCode("pde-construction-approval");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"privateReading2\",\"type\":\"TASK\"},"
            + "{\"id\":\"humanExperienceReview\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"privateReading2\",\"to\":\"humanExperienceReview\"}]}");
    AgentTask review = processTask(31L, psique, process, "humanExperienceReview", "PENDING");
    BusinessProcessActivityDefinition readingDefinition = new BusinessProcessActivityDefinition();
    readingDefinition.setActivityId("privateReading2");
    readingDefinition.setName("Segunda leitura privada");
    readingDefinition.setOwnerName("Operador humano");
    BusinessProcessActivityInstance reading = new BusinessProcessActivityInstance();
    reading.setId(81L);
    reading.setActivityDefinition(readingDefinition);
    reading.setSourceReference("commercial-plan:2@v4");
    reading.setOccurrenceNumber(1);
    reading.setStatus("COMPLETED");
    reading.setObjectiveAchieved(true);
    reading.setObjectiveEvidenceJson(
        "{\"structuredEvidence\":{\"participantReference\":\"PV-A1B2C3D4E5F6\","
            + "\"criteriaPassed\":true}}");
    reading.setExitedAt(Instant.parse("2026-09-02T10:00:00Z"));
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(review));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(review));
    when(instances
            .findAllByActivityDefinitionProcessDefinitionIdAndSourceReferenceOrderByActivityDefinitionIdAscOccurrenceNumberAsc(
                9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(reading));
    AgentTaskService service =
        new AgentTaskService(
            repository,
            instances,
            agents,
            mock(BusinessProcessDefinitionRepository.class),
            null,
            null,
            new ObjectMapper(),
            null,
            Clock.systemUTC());

    AgentTaskPendingResponse pending =
        service.claimEligibleProcessTask("customer-agent").orElseThrow();

    var context = new ObjectMapper().readTree(pending.processContextJson());
    assertThat(context.path("completedHumanActivities")).hasSize(1);
    assertThat(
            context
                .path("completedHumanActivities")
                .path(0)
                .path("objectiveEvidence")
                .path("structuredEvidence")
                .path("participantReference")
                .asText())
        .isEqualTo("PV-A1B2C3D4E5F6");
    assertThat(
            context.path("completedHumanActivities").path(0).path("objectiveEvidence").isObject())
        .isTrue();
  }

  /** Impede que o worker atravesse uma decisão humana bloqueada no diagrama. */
  @Test
  void blocksAgentTaskBehindBlockedHumanActivity() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    BusinessProcessActivityInstanceRepository instances =
        mock(BusinessProcessActivityInstanceRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"privateReading2\",\"type\":\"TASK\"},"
            + "{\"id\":\"humanExperienceReview\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"privateReading2\",\"to\":\"humanExperienceReview\"}]}");
    AgentTask review = processTask(31L, psique, process, "humanExperienceReview", "PENDING");
    BusinessProcessActivityDefinition readingDefinition = new BusinessProcessActivityDefinition();
    readingDefinition.setActivityId("privateReading2");
    readingDefinition.setOwnerName("Operador humano");
    BusinessProcessActivityInstance blocked = new BusinessProcessActivityInstance();
    blocked.setId(81L);
    blocked.setActivityDefinition(readingDefinition);
    blocked.setOccurrenceNumber(1);
    blocked.setStatus("BLOCKED");
    blocked.setObjectiveAchieved(false);
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(review));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(review));
    when(instances
            .findAllByActivityDefinitionProcessDefinitionIdAndSourceReferenceOrderByActivityDefinitionIdAscOccurrenceNumberAsc(
                9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(blocked));
    AgentTaskService service =
        new AgentTaskService(
            repository,
            instances,
            agents,
            mock(BusinessProcessDefinitionRepository.class),
            null,
            null,
            new ObjectMapper(),
            null,
            Clock.systemUTC());

    assertThat(service.claimEligibleProcessTask("customer-agent")).isEmpty();
    verify(repository, never()).save(any());
  }

  /** Injeta a mesma estratégia de Atena nas tarefas de comunicação e operação do plano. */
  @Test
  void exposesMarketStrategicContractInPendingContext() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent hermes = agent(3L, "growth-operator", "Hermes");
    BusinessProcessDefinition process = process("PUBLISHED", "Hermes");
    process.setProcessCode("pde-communication-sales-journey");
    process.setDiagramJson("{\"nodes\":[{\"id\":\"contract\",\"type\":\"TASK\"}],\"flows\":[]}");
    AgentTask task = processTask(34L, hermes, process, "contract", "PENDING");
    when(agents.findByAgentKey("growth-operator")).thenReturn(Optional.of(hermes));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "growth-operator", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "growth-operator", "WORK", "PENDING"))
        .thenReturn(List.of(task));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(task));
    MarketStrategicContextProvider provider =
        sourceReference ->
            Optional.of(
                Map.of(
                    "availability",
                    "AVAILABLE",
                    "contractVersion",
                    "MARKET_STRATEGY_V2",
                    "contentHash",
                    "a".repeat(64)));
    AgentTaskService service =
        new AgentTaskService(
            repository,
            null,
            agents,
            mock(BusinessProcessDefinitionRepository.class),
            null,
            null,
            new ObjectMapper(),
            null,
            Clock.systemUTC(),
            provider);

    AgentTaskPendingResponse pending =
        service
            .claimEligibleProcessTask(
                "growth-operator", "pde-communication-sales-journey", "contract")
            .orElseThrow();

    assertThat(pending.processContextJson())
        .contains("marketStrategicContract", "MARKET_STRATEGY_V2", "contentHash");
  }

  /** Envia somente a correção mais recente do mesmo responsável e atividade ao próximo agente. */
  @Test
  void compactsSupersededCompletedAttemptsFromPendingContext() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent dedalo = agent(7L, "landing-generator", "Dédalo");
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\"},{\"id\":\"customer\",\"type\":\"TASK\"}],"
            + "\"flows\":[{\"from\":\"html\",\"to\":\"customer\"}]}");
    AgentTask oldHtml = processTask(30L, dedalo, process, "html", "COMPLETED");
    oldHtml.setResultJson("{\"version\":\"superseded\"}");
    AgentTask currentHtml = processTask(32L, dedalo, process, "html", "COMPLETED");
    currentHtml.setResultJson("{\"version\":\"current\"}");
    AgentTask customer = processTask(33L, psique, process, "customer", "PENDING");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(customer));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(oldHtml, currentHtml, customer));

    AgentTaskPendingResponse pending =
        service(repository, agents, Clock.systemUTC())
            .claimEligibleProcessTask("customer-agent")
            .orElseThrow();

    assertThat(pending.processContextJson()).contains("current").doesNotContain("superseded");
  }

  /** Não deixa o consumidor de landing reservar uma tarefa de outro processo de Psique. */
  @Test
  void filtersPendingTaskByExecutorContract() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    AgentTask unrelated =
        processTask(40L, psique, process("PUBLISHED", "Psique"), "research", "PENDING");
    unrelated.getProcessDefinition().setProcessCode("product-research");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "customer-agent", "WORK", "PENDING"))
        .thenReturn(List.of(unrelated));

    assertThat(
            service(repository, agents, Clock.systemUTC())
                .claimEligibleProcessTask("customer-agent", "landing-page-generation", "customer"))
        .isEmpty();
    verify(repository, never()).save(any());
  }

  /** Impede o executor comum de reservar atividade que exige um container especializado. */
  @Test
  void routesSpecializedActivityOnlyToMatchingExecutionResource() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessExecutionResourceRepository resources =
        mock(BusinessProcessExecutionResourceRepository.class);
    Agent temis = agent(6L, "meta-ad-approver", "Têmis");
    BusinessProcessDefinition process = process("PUBLISHED", "Têmis");
    process.setProcessCode("pde-construction-approval");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"deliverables\",\"type\":\"TASK\","
            + "\"label\":\"Produzir entregáveis premium\",\"owner\":\"Têmis\","
            + "\"executionResourceCode\":\"themis-image-studio\"}],\"flows\":[]}");
    AgentTask task = processTask(88L, temis, process, "deliverables", "PENDING");
    when(agents.findByAgentKey("meta-ad-approver")).thenReturn(Optional.of(temis));
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "IN_PROGRESS"))
        .thenReturn(List.of());
    when(repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            "meta-ad-approver", "WORK", "PENDING"))
        .thenReturn(List.of(task));
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            9L, "commercial-plan:2@v4"))
        .thenReturn(List.of(task));
    when(repository.save(task)).thenReturn(task);
    when(resources.findByResourceCodeAndActiveTrue("themis-image-studio"))
        .thenReturn(Optional.of(studio()));
    AgentTaskService service =
        new AgentTaskService(
            repository,
            agents,
            mock(BusinessProcessDefinitionRepository.class),
            resources,
            new ObjectMapper(),
            null,
            Clock.systemUTC());

    assertThat(
            service.claimEligibleProcessTask(
                "meta-ad-approver", "pde-construction-approval", "deliverables"))
        .isEmpty();

    AgentTaskPendingResponse pending =
        service
            .claimEligibleProcessTask(
                "meta-ad-approver",
                "pde-construction-approval",
                "deliverables",
                "themis-image-studio")
            .orElseThrow();

    assertThat(pending.executionResource()).isNotNull();
    assertThat(pending.executionResource().resourceCode()).isEqualTo("themis-image-studio");
    assertThat(pending.executionResource().executorReference()).isEqualTo("themis-image-studio");
    assertThat(task.getStatus()).isEqualTo("IN_PROGRESS");
  }

  /** Bloqueia vínculo quando o recurso especializado pertence a outro agente. */
  @Test
  void rejectsActivityResourceAssignedToAnotherAgent() {
    AgentTaskRepository repository = mock(AgentTaskRepository.class);
    AgentRepository agents = mock(AgentRepository.class);
    BusinessProcessDefinitionRepository processes = mock(BusinessProcessDefinitionRepository.class);
    BusinessProcessExecutionResourceRepository resources =
        mock(BusinessProcessExecutionResourceRepository.class);
    Agent psique = agent(2L, "customer-agent", "Psique");
    BusinessProcessDefinition process = process("PUBLISHED", "Psique");
    process.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\",\"label\":\"Avaliar\","
            + "\"owner\":\"Psique\",\"executionResourceCode\":\"themis-image-studio\"}],"
            + "\"flows\":[]}");
    when(agents.findByAgentKey("customer-agent")).thenReturn(Optional.of(psique));
    when(processes.findById(9L)).thenReturn(Optional.of(process));
    when(resources.findByResourceCodeAndActiveTrue("themis-image-studio"))
        .thenReturn(Optional.of(studio()));
    AgentTaskService service =
        new AgentTaskService(
            repository, agents, processes, resources, new ObjectMapper(), null, Clock.systemUTC());

    assertThatThrownBy(
            () ->
                service.createByHuman(
                    new CreateAgentTaskRequest(
                        "customer-agent",
                        "Operador",
                        "Avaliar",
                        "Avaliar entrega.",
                        "HIGH",
                        "experiment:88",
                        9L,
                        "html",
                        false,
                        null)))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("outro agente");
    verify(repository, never()).save(any());
  }

  /** Cria um agente mínimo para os cenários do serviço. */
  private Agent agent(Long id, String key, String nickname) {
    Agent value = new Agent();
    value.setId(id);
    value.setAgentKey(key);
    value.setNickname(nickname);
    value.setName(nickname);
    return value;
  }

  /** Cria a solicitação regular reutilizada nos cenários de tentativa e nova ocorrência. */
  private CreateAgentTaskRequest regularActivityRequest(String title) {
    return new CreateAgentTaskRequest(
        "landing-generator",
        "Operador",
        title,
        "Entregar HTML responsivo.",
        "HIGH",
        "experiment:88",
        9L,
        "html",
        false,
        null);
  }

  /** Cria a solicitação usada para validar um dos coautores técnicos da atividade. */
  private CreateAgentTaskRequest coauthorRequest(String agentKey) {
    return new CreateAgentTaskRequest(
        agentKey,
        "Operador",
        "Validar PDE",
        "Comprovar fatos, controle e valor.",
        "HIGH",
        "experiment:90",
        9L,
        "html",
        false,
        null);
  }

  /** Cria uma auditoria integral de modelo reutilizada nos callbacks de teste. */
  private AgentTaskExecutionAuditRequest modelExecutionAudit() {
    return new AgentTaskExecutionAuditRequest(
        "MODEL",
        "gpt-test",
        "high",
        "Núcleo do agente.\n\nAtividade da tarefa.",
        "Núcleo do agente.",
        "Atividade da tarefa.",
        List.of());
  }

  /** Monta o Estúdio de Têmis com instruções entregues ao executor. */
  private BusinessProcessExecutionResource studio() {
    BusinessProcessExecutionResource resource = new BusinessProcessExecutionResource();
    resource.setResourceCode("themis-image-studio");
    resource.setName("Estúdio de Imagens de Têmis");
    resource.setResourceType("CONTAINER");
    resource.setResponsibleAgentKey("meta-ad-approver");
    resource.setExecutorReference("themis-image-studio");
    resource.setUsageInstructions("Consumir o endpoint pending do backend.");
    resource.setActive(true);
    return resource;
  }

  /** Monta o recurso especializado de Apolo usado pelo contrato audiovisual mínimo. */
  private BusinessProcessExecutionResource videoManagementResource() {
    BusinessProcessExecutionResource resource = new BusinessProcessExecutionResource();
    resource.setResourceCode("video-management-service");
    resource.setName("Estúdio de Vídeo de Apolo");
    resource.setResourceType("CONTAINER");
    resource.setResponsibleAgentKey("videomaker");
    resource.setExecutorReference("video-management-service");
    resource.setUsageInstructions("Consumir a fila audiovisual pelo handshake versionado.");
    resource.setActive(true);
    return resource;
  }

  /** Cria uma definição mínima com atividade atribuída para validar o vínculo. */
  private BusinessProcessDefinition process(String status, String owner) {
    BusinessProcessDefinition value = new BusinessProcessDefinition();
    value.setId(9L);
    value.setProcessCode("landing-page-generation");
    value.setVersionNumber(1);
    value.setStatus(status);
    value.setDiagramJson(
        "{\"nodes\":[{\"id\":\"html\",\"type\":\"TASK\",\"label\":\"Montar HTML\",\"owner\":\""
            + owner
            + "\"}],\"edges\":[]}");
    return value;
  }

  /** Cria uma tarefa vinculada a uma execução comercial para validar a sequência. */
  private AgentTask processTask(
      Long id, Agent agent, BusinessProcessDefinition process, String activityId, String status) {
    AgentTask value = new AgentTask();
    value.setId(id);
    value.setAssignedAgent(agent);
    value.setRequestedByType("HUMAN");
    value.setRequestedByName("Operador");
    value.setTitle("Executar atividade");
    value.setDescription("Entregar resultado auditável.");
    value.setPriority("HIGH");
    value.setStatus(status);
    value.setTaskKind("WORK");
    value.setProcessDefinition(process);
    value.setProcessActivityId(activityId);
    value.setProcessActivityName(activityId);
    value.setSourceReference("commercial-plan:2@v4");
    value.setCreatedAt(Instant.parse("2026-08-15T04:12:00Z"));
    value.setUpdatedAt(value.getCreatedAt());
    return value;
  }

  /** A fila de Íris recebe a mesma estratégia privada V3 do gate, inclusive ausência explícita. */
  @ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void deliversPrivateIrisStrategyInsteadOfTheLegacyPlan(boolean ready) throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var iris = agent(9L, "communication-director", "Íris");
    var process = process("PUBLISHED", "Íris");
    process.setProcessCode("pde-communication-sales-journey");
    var task = processTask(910400L, iris, process, "communicationContract", "IN_PROGRESS");
    task.setSourceReference("experiment:91092");
    when(repository.findById(910400L)).thenReturn(Optional.of(task));
    var communication = mock(CommunicationMaterializationContextProvider.class);
    var contract = new java.util.LinkedHashMap<String, Object>();
    contract.put("mode", "LEARNING_CYCLE_PRIVATE");
    contract.put("availability", ready ? "AVAILABLE" : "MISSING");
    if (ready)
      contract.put(
          "marketStrategicContract",
          Map.of(
              "availability",
              "AVAILABLE",
              "contractVersion",
              "MARKET_STRATEGY_V3",
              "contentHash",
              "a".repeat(64)));
    when(communication.resolve("experiment:91092")).thenReturn(Optional.of(contract));
    var service = service(repository, agents, Clock.systemUTC());
    org.springframework.test.util.ReflectionTestUtils.setField(
        service, "communicationMaterializationContextProvider", communication);
    var pending = service.claimedProcessTask("communication-director", 910400L);
    var context = new ObjectMapper().readTree(pending.processContextJson());
    assertThat(context.path("marketStrategicContract").path("availability").asText())
        .isEqualTo(ready ? "AVAILABLE" : "MISSING");
    if (ready)
      assertThat(context.path("marketStrategicContract").path("contractVersion").asText())
          .isEqualTo("MARKET_STRATEGY_V3");
    assertThat(context.path("communicationMaterializationContext").path("mode").asText())
        .isEqualTo("LEARNING_CYCLE_PRIVATE");
    verify(repository, never()).save(any());
  }

  /** Entrega à Íris a V3 do experimento inicial em vez do envelope V2 legado ausente. */
  @Test
  void deliversInitialPrivateExperimentStrategyToIris() throws Exception {
    var repository = mock(AgentTaskRepository.class);
    var agents = mock(AgentRepository.class);
    var iris = agent(9L, "communication-director", "Íris");
    var process = process("PUBLISHED", "Íris");
    process.setProcessCode("pde-communication-sales-journey");
    var task = processTask(910401L, iris, process, "communicationContract", "IN_PROGRESS");
    task.setSourceReference("experiment:93");
    when(repository.findById(910401L)).thenReturn(Optional.of(task));
    var communication = mock(CommunicationMaterializationContextProvider.class);
    var strategy =
        Map.<String, Object>of(
            "availability",
            "AVAILABLE",
            "contractVersion",
            "MARKET_STRATEGY_V3",
            "contentHash",
            "b".repeat(64));
    when(communication.resolve("experiment:93"))
        .thenReturn(
            Optional.of(
                Map.of(
                    "mode",
                    "INITIAL_EXPERIMENT_PRIVATE",
                    "availability",
                    "AVAILABLE",
                    "inputReadiness",
                    "READY",
                    "marketStrategicContract",
                    strategy)));
    var service = service(repository, agents, Clock.systemUTC());
    org.springframework.test.util.ReflectionTestUtils.setField(
        service, "communicationMaterializationContextProvider", communication);

    var pending = service.claimedProcessTask("communication-director", 910401L);
    var context = new ObjectMapper().readTree(pending.processContextJson());

    assertThat(context.path("marketStrategicContract").path("contractVersion").asText())
        .isEqualTo("MARKET_STRATEGY_V3");
    assertThat(context.path("marketStrategicContract").path("contentHash").asText())
        .isEqualTo("b".repeat(64));
    assertThat(context.path("communicationMaterializationContext").path("mode").asText())
        .isEqualTo("INITIAL_EXPERIMENT_PRIVATE");
    verify(repository, never()).save(any());
  }

  /** Monta o serviço com as dependências do vínculo BPM para testes isolados. */
  private AgentTaskService service(
      AgentTaskRepository repository, AgentRepository agents, Clock clock) {
    return new AgentTaskService(
        repository,
        agents,
        mock(BusinessProcessDefinitionRepository.class),
        new ObjectMapper(),
        clock);
  }
}
