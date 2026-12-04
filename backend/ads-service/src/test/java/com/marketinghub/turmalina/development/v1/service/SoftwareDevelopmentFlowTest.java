package com.marketinghub.turmalina.development.v1.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.marketinghub.agent.Agent;
import com.marketinghub.agenttask.*;
import com.marketinghub.businessprocess.*;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.businessprocess.automation.v1.service.*;
import com.marketinghub.product.Product;
import com.marketinghub.product.valuedelivery.v1.service.*;
import com.marketinghub.producttype.ProductTypeDefinition;
import com.marketinghub.repository.jpa.agenttask.*;
import com.marketinghub.repository.jpa.businessprocess.*;
import com.marketinghub.repository.jpa.processautomation.ProcessRunRepository;
import com.marketinghub.repository.jpa.product.ProductRepository;
import com.marketinghub.repository.jpa.turmalina.SoftwareDevelopmentRepository;
import com.marketinghub.turmalina.development.v1.SoftwareDevelopment;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Exercita a passagem especificação, construção, entrega privada e decisão independente no mesmo
 * processo.
 */
class SoftwareDevelopmentFlowTest {
  private final ObjectMapper json = new ObjectMapper();
  private final SoftwareDevelopmentRepository builds = mock(SoftwareDevelopmentRepository.class);
  private final ProcessRunRepository runs = mock(ProcessRunRepository.class);
  private final BusinessProcessDefinitionRepository definitions =
      mock(BusinessProcessDefinitionRepository.class);
  private final ProductRepository products = mock(ProductRepository.class);
  private final AgentTaskRepository tasks = mock(AgentTaskRepository.class);
  private final AgentTaskService queue = mock(AgentTaskService.class);
  private final PrivateSoftwareReleases releases = mock(PrivateSoftwareReleases.class);
  private final ProcessRunCorrectionBudget budget = mock(ProcessRunCorrectionBudget.class);
  private final ProcessRunContext context = mock(ProcessRunContext.class);
  private final ProcessRunService engine = mock(ProcessRunService.class);
  private final BusinessProcessActivityDefinitionRepository activities =
      mock(BusinessProcessActivityDefinitionRepository.class);
  private final BusinessProcessActivityInstanceRepository instances =
      mock(BusinessProcessActivityInstanceRepository.class);
  private final SoftwareDevelopmentService service =
      new SoftwareDevelopmentService(
          builds,
          runs,
          definitions,
          products,
          tasks,
          provider(engine),
          activities,
          instances,
          provider(queue),
          provider(context),
          budget,
          releases,
          json);
  private final List<SoftwareDevelopment> orders = new ArrayList<>();
  private final List<AgentTask> history = new ArrayList<>();
  private final Map<Long, AgentTask> all = new HashMap<>();
  private final ProcessRun parent = new ProcessRun(), child = new ProcessRun();
  private final BusinessProcessDefinition p3 = new BusinessProcessDefinition(),
      sub = new BusinessProcessDefinition();
  private final Product product = new Product();
  private AgentTask journey;
  private ObjectNode baseline, spec, receipt;

  /** Injeta a dependência tardia usada pelo mesmo callback transacional em produção. */
  @SuppressWarnings("unchecked")
  private static <T> ObjectProvider<T> provider(T value) {
    ObjectProvider<T> p = mock(ObjectProvider.class);
    when(p.getObject()).thenReturn(value);
    return p;
  }

  /** Constrói um registro de agente ligado ao processo e à referência da execução. */
  private AgentTask task(
      long id, String activity, BusinessProcessDefinition process, String agent) {
    var t = new AgentTask();
    t.setId(id);
    t.setProcessDefinition(process);
    t.setSourceReference(parent.getSourceReference());
    t.setProcessActivityId(activity);
    t.setStatus("COMPLETED");
    var a = new Agent();
    a.setAgentKey(agent);
    t.setAssignedAgent(a);
    all.put(id, t);
    return t;
  }

  /**
   * Usa repositórios isolados e o serviço real preservando IDs, callbacks, artefatos e decisões.
   */
  private void setup(long productId) throws Exception {
    p3.setId(127L);
    p3.setProcessCode("pde-construction-approval");
    p3.setDiagramJson(
        "{\"productValueDeliveryContract\":\"" + ProductValueContract.VERSION + "\"}");
    sub.setId(310L);
    sub.setProcessCode(SoftwareDevelopmentService.PROCESS);
    sub.setStatus("PUBLISHED");
    sub.setPublishedAt(Instant.now());
    when(definitions.findById(127L)).thenReturn(Optional.of(p3));
    when(definitions.findByProcessCodeAndVersionNumber(SoftwareDevelopmentService.PROCESS, 1))
        .thenReturn(Optional.of(sub));
    var type = new ProductTypeDefinition();
    type.setCode("AI_PWA_CONSULTANT_PRODUCT");
    product.setProductTypeDefinition(type);
    product.setSlug("teste-" + productId);
    product.setAutomaticExecutionEnabled(true);
    when(products.findById(productId)).thenReturn(Optional.of(product));
    when(products.findLockedById(productId)).thenReturn(Optional.of(product));
    long runId = productId == 4 ? 103 : 3103;
    for (var run : List.of(parent, child)) {
      run.setProductId(productId);
      run.setChainDefinitionId(27L);
      run.setLearningCycleId(22L);
      run.setSourceReference("experiment:" + (productId == 4 ? 115 : 3115));
      run.setStatus("WAITING_INPUT");
      run.setCreatedAt(Instant.now().minusSeconds(600));
    }
    parent.setId(runId);
    parent.setProcessDefinitionId(127L);
    child.setId(runId + 1000);
    child.setProcessDefinitionId(310L);
    child.setParentRunId(runId);
    when(runs.findById(runId)).thenReturn(Optional.of(parent));
    when(runs.findByProductIdAndProcessDefinitionIdAndSourceReference(
            productId, 127L, parent.getSourceReference()))
        .thenReturn(List.of(parent));
    when(engine.attachSoftwareChild(eq(parent), eq(310L), anyString())).thenReturn(child.getId());
    when(builds.findByParentRunIdOrderByIdDesc(runId))
        .thenAnswer(i -> List.copyOf(orders.reversed()));
    when(builds.findFirstByChildRunIdOrderByIdDesc(child.getId()))
        .thenAnswer(i -> orders.reversed().stream().findFirst());
    when(builds.findById(anyLong()))
        .thenAnswer(
            i -> orders.stream().filter(b -> b.getId().equals(i.getArgument(0))).findFirst());
    when(builds.findByDevelopmentTaskId(anyLong()))
        .thenAnswer(
            i ->
                orders.stream()
                    .filter(b -> Objects.equals(b.getDevelopmentTaskId(), i.getArgument(0)))
                    .findFirst());
    when(builds.findBySpecificationTaskIdOrderByIdDesc(anyLong()))
        .thenAnswer(
            i ->
                orders.reversed().stream()
                    .filter(b -> b.getSpecificationTaskId().equals(i.getArgument(0)))
                    .toList());
    when(builds.saveAndFlush(any()))
        .thenAnswer(
            i -> {
              SoftwareDevelopment b = i.getArgument(0);
              b.setId(100L + orders.size());
              orders.add(b);
              return b;
            });
    when(tasks.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            127L, parent.getSourceReference()))
        .thenReturn(history);
    when(tasks.findById(anyLong()))
        .thenAnswer(i -> Optional.ofNullable(all.get((Long) i.getArgument(0))));
    var activity = new BusinessProcessActivityDefinition();
    activity.setId(500L);
    when(activities.findByProcessDefinitionIdAndActivityId(310L, "privateDelivery"))
        .thenReturn(Optional.of(activity));
    when(queue.createByHuman(any()))
        .thenAnswer(
            i -> {
              CreateAgentTaskRequest r = i.getArgument(0);
              assertThat(r.assignedAgentKey()).isEqualTo("landing-generator");
              assertThat(r.processActivityId()).isEqualTo("implementSoftware");
              var t = task(2000L + all.size(), r.processActivityId(), sub, r.assignedAgentKey());
              t.setStatus("PENDING");
              var response = mock(AgentTaskResponse.class);
              when(response.id()).thenReturn(t.getId());
              return response;
            });
    journey = task(924L, "journey", p3, "landing-generator");
    history.add(journey);
    baseline =
        json.createObjectNode()
            .put("applicable", true)
            .put("productTypeCode", "AI_PWA_CONSULTANT_PRODUCT")
            .put("productId", productId)
            .put("sourceReference", parent.getSourceReference())
            .put("blueprintVersion", "v1");
    baseline.putObject("requirements").put("promise", "Retomar uma escolha salva");
    baseline.putObject("bigIdea").put("id", 1);
    spec =
        json.createObjectNode()
            .put("contractVersion", ProductValueContract.VERSION)
            .put("scope", "PROTOTYPE_SLICE")
            .put("baselineSha256", ProductValueContract.hash(baseline));
    var story =
        spec.putArray("stories")
            .addObject()
            .put("id", "J01")
            .put("action", "BUILD")
            .put("customerOutcome", "Retomar a escolha")
            .put("implementationNotes", "Salvar e reabrir pelo acesso da cliente");
    story.putArray("sourceRefs").add("promise");
    var states = story.putObject("screenStates");
    for (String state : List.of("entry", "result", "resume", "empty", "error"))
      states.put(state, "Tela " + state);
    story
        .putArray("criteria")
        .addObject()
        .put("id", "C01")
        .put("given", "Escolha salva")
        .put("when", "Reabrir")
        .put("then", "Mostrar a escolha")
        .put("testMethod", "Navegador");
    if (productId == 4 && System.getenv("TURMALINA_PILOT_FIXTURE") != null) {
      var fixture =
          json.readTree(java.nio.file.Path.of(System.getenv("TURMALINA_PILOT_FIXTURE")).toFile());
      baseline = (ObjectNode) fixture.path("baseline");
      spec = (ObjectNode) fixture.path("spec");
      assertThat(ProductValueContract.hash(spec))
          .isEqualTo("88b3ca8009fd8ab34a0ef59343c733284477a2d4291ad1c4f3cc46e0c1198323");
    }
    journey.setProductBigIdeaJson(
        json.createObjectNode().set("valueDeliveryBaseline", baseline).toString());
    journey.setResultJson(
        json.createObjectNode()
            .put("decision", "READY")
            .set("valueSpecification", spec)
            .toString());
    receipt =
        json.createObjectNode()
            .put("mode", "PROTOTYPE")
            .put("sourceSha256", "a".repeat(64))
            .put("receiptSha256", "b".repeat(64))
            .put("productSlug", product.getSlug())
            .put("specificationSha256", ProductValueContract.hash(spec))
            .put("prototypeVersion", "v1")
            .put("privateUrl", "https://fixture.test/privado")
            .put("deployedCommit", "c".repeat(40));
    receipt.putArray("sourceFiles").addObject().put("path", "prototype/App.tsx");
    if (productId == 4 && System.getenv("TURMALINA_PILOT_FIXTURE") != null) {
      var fixture =
          json.readTree(java.nio.file.Path.of(System.getenv("TURMALINA_PILOT_FIXTURE")).toFile());
      var tech = fixture.path("technical");
      product.setSlug(tech.path("productSlug").asText());
      receipt =
          new PrivateSoftwareReleases(json, new org.springframework.core.io.DefaultResourceLoader())
              .find(product.getSlug(), ProductValueContract.hash(spec), "PROTOTYPE", "")
              .orElseThrow()
              .put("deployedCommit", "c".repeat(40));
    }
    when(releases.find(product.getSlug(), ProductValueContract.hash(spec), "PROTOTYPE", ""))
        .thenReturn(Optional.of(receipt));
    when(releases.published(receipt)).thenAnswer(i -> receipt.deepCopy());
  }

  /**
   * Comprova reutilização, retomada do pai e preparação final somente a partir da compilação
   * avaliada.
   */
  @ParameterizedTest
  @ValueSource(longs = {4, 907})
  void developsAndHandsOffSameCandidateUntilAnExplicitFinalDecision(long productId)
      throws Exception {
    setup(productId);
    assertThat(service.pending(parent)).isNull(); // Execução histórica aguarda adesão explícita.
    if (productId == 4) service.begin(productId, parent.getId(), null);
    else service.accepted(journey, spec, baseline);
    service.accepted(journey, spec, baseline);
    assertThat(orders).hasSize(1);
    var order = service.advanceChild(parent, child);
    service.advanceChild(parent, child);
    verify(queue).createByHuman(any());
    verifyNoInteractions(budget);
    var work = all.get(order.getDevelopmentTaskId());
    var job = service.job(work);
    assertThat(job.path("testedRelease")).isEqualTo(receipt);
    var callback =
        json.createObjectNode()
            .put("decision", "READY")
            .put("kind", "REUSE_TESTED_RELEASE")
            .put("buildId", order.getId())
            .put("specificationSha256", ProductValueContract.hash(spec))
            .put("receiptSha256", "alterado");
    assertThatThrownBy(
            () -> service.apply(work, new CompleteAgentTaskRequest(callback.toString(), null)))
        .hasMessageContaining("recibo");
    callback.put("receiptSha256", receipt.path("receiptSha256").asText());
    work.setResultJson(callback.toString());
    service.apply(work, new CompleteAgentTaskRequest(work.getResultJson(), null));
    work.setStatus("COMPLETED");
    when(releases.published(receipt))
        .thenThrow(new IllegalStateException("versão anterior"))
        .thenAnswer(i -> receipt.deepCopy());
    service.advanceChild(parent, child);
    assertThat(order.getStage()).isEqualTo("AWAITING_RELEASE");
    assertThatThrownBy(() -> service.reviewDelivery(journey, true))
        .hasMessageContaining("publicação privada");
    order.setCheckedAt(Instant.EPOCH);
    service.advanceChild(parent, child);
    assertThat(service.pending(parent)).isNull();
    var proof = service.reviewDelivery(journey, true).orElseThrow();
    assertThat(proof.path("parentRunId").asLong()).isEqualTo(parent.getId());
    verify(instances).save(any());
    assertThat(proof.path("childRunId").asLong()).isEqualTo(child.getId());
    var tech = task(931, "technicalHomologation", p3, "customer-agent");
    var verified =
        receipt
            .deepCopy()
            .put("contractVersion", "PDE_AGENT_TECHNICAL_HOMOLOGATION_V1")
            .put("mode", "TECHNICAL")
            .put("decision", "APPROVED")
            .put("productId", productId)
            .put("sourceReference", parent.getSourceReference())
            .put("publicUrl", receipt.path("privateUrl").asText());
    tech.setResultJson(verified.toString());
    history.add(tech);
    var value =
        new ProductValueDeliveryService(
            products,
            tasks,
            mock(
                com.marketinghub.product.service.agentvalidation.PdeOperationalControlEvidence
                    .class),
            json);
    ReflectionTestUtils.setField(value, "development", service);
    value.verify(p3, parent.getSourceReference(), false);
    assertThatThrownBy(() -> value.verify(p3, parent.getSourceReference(), true))
        .hasMessageContaining("prova");
    assertThatThrownBy(() -> service.begin(productId, parent.getId(), order.getId()))
        .hasMessageContaining("independente");
    var reference = SoftwareDevelopmentService.reference(proof);
    for (var entry :
        Map.of("psiqueAdherent", "ADHERENT", "psiqueRecovery", "RECOVERY", "psiqueSafety", "SAFETY")
            .entrySet()) {
      var reviewer = task(3000L + history.size(), entry.getKey(), p3, "customer-agent");
      reviewer.setExecutionMode("MODEL");
      var review =
          json.createObjectNode()
              .put("contractVersion", "PDE_PSIQUE_AGENT_SCENARIO_V1")
              .put("decision", "APPROVED")
              .put("productId", productId)
              .put("scenarioCode", entry.getValue())
              .put("prototypeVersion", proof.path("prototypeVersion").asText())
              .put("sourceReference", parent.getSourceReference());
      review.putArray("evidence").add(reference);
      reviewer.setResultJson(review.toString());
      reviewer.setProductBigIdeaJson(journey.getProductBigIdeaJson());
      history.add(reviewer);
      assertThat(value.context(reviewer, null).path("reviewReference").asText())
          .isEqualTo(reference);
    }
    assertThat(service.view(productId, parent.getId()).canPrepareFinal()).isTrue();
    assertThat(orders).hasSize(1);
    var sources = json.createArrayNode();
    sources.addObject().put("path", "prototype/App.tsx").put("content", "export const app = true;");
    when(releases.approvedSources(any())).thenReturn(sources);
    service.begin(productId, parent.getId(), order.getId());
    service.begin(productId, parent.getId(), order.getId());
    assertThat(orders).hasSize(2);
    var follow = service.advanceChild(parent, child);
    assertThat(follow.getMode()).isEqualTo("FINAL");
    var next = service.job(all.get(follow.getDevelopmentTaskId()));
    assertThat(next.at("/finalDecision/approvedPrototype/deployedCommit").asText())
        .isEqualTo(proof.path("deployedCommit").asText());
    assertThat(next.at("/finalDecision/independentReviews").size()).isEqualTo(3);
    assertThat(follow.getPrototypeBuildId()).isEqualTo(order.getId());
    assertThat(order.getStage()).isEqualTo("DELIVERED");
    verify(budget).forEstimate(eq(parent), any());
    var author = all.get(follow.getDevelopmentTaskId());
    var proposal =
        json.createObjectNode()
            .put("decision", "READY")
            .put("kind", "SOURCE_PROPOSAL")
            .put("buildId", follow.getId())
            .put("specificationSha256", follow.getSpecificationSha256());
    for (String group : List.of("sourceFiles", "testFiles"))
      proposal
          .putArray(group)
          .addObject()
          .put("path", group + "/app.js")
          .put("content", "fixture " + group);
    service.apply(author, new CompleteAgentTaskRequest(proposal.toString(), null));
    author.setResultJson(proposal.toString());
    author.setStatus("COMPLETED");
    var finalRelease =
        receipt
            .deepCopy()
            .put("mode", "FINAL")
            .put("prototypeSourceSha256", proof.path("sourceSha256").asText());
    finalRelease.putArray("openRequirements");
    finalRelease
        .putArray("scenarios")
        .addObject()
        .put("scenario", "FINAL_USE")
        .put("status", "PASS")
        .putObject("observed")
        .put("persisted", true);
    var files = finalRelease.putArray("sourceFiles");
    for (String group : List.of("sourceFiles", "testFiles"))
      files
          .addObject()
          .put("path", group + "/app.js")
          .put(
              "sha256",
              PrivateSoftwareReleases.sha(
                  ("fixture " + group).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    when(releases.find(
            product.getSlug(),
            ProductValueContract.hash(spec),
            "FINAL",
            proof.path("sourceSha256").asText()))
        .thenReturn(Optional.of(finalRelease));
    service.advanceChild(parent, child);
    assertThat(follow.getStage()).isEqualTo("AWAITING_RELEASE");
    assertThat(follow.getReason()).contains("cada critério");
    var coverage = finalRelease.putArray("coverage");
    for (var story : spec.path("stories"))
      for (var criterion : story.path("criteria"))
        coverage
            .addObject()
            .put("storyId", story.path("id").asText())
            .put("criterionId", criterion.path("id").asText())
            .put("scenario", "FINAL_USE");
    when(releases.published(finalRelease)).thenAnswer(i -> finalRelease.deepCopy());
    follow.setCheckedAt(Instant.EPOCH);
    service.advanceChild(parent, child);
    assertThat(follow.getStage()).isEqualTo("DELIVERED");
    assertThat(order.getDeliveryJson()).isEqualTo(proof.toString());
  }

  /**
   * Sem receita de reutilização o teto e STOP impedem nova inferência ou migração de outro produto.
   */
  @Test
  void preservesFinancialAndProductBoundaries() throws Exception {
    setup(907);
    when(releases.find(any(), any(), any(), any())).thenReturn(Optional.empty());
    when(budget.forEstimate(eq(parent), any())).thenReturn("Falta teto de preparação.");
    service.accepted(journey, spec, baseline);
    assertThat(service.advanceChild(parent, child).getReason()).contains("teto");
    verifyNoInteractions(queue);
    product.setAutomaticExecutionEnabled(false);
    assertThatThrownBy(() -> service.begin(907, parent.getId(), null)).hasMessageContaining("STOP");
    product.getProductTypeDefinition().setCode("OTHER");
    assertThat(service.view(907, parent.getId()).applicable()).isFalse();
  }

  /**
   * Reserva pelo motor nativo e acompanha o filho até devolver a candidata à execução de origem.
   */
  @Test
  void reconcilesNativeChildWithItsParentAndStageEvidence() throws Exception {
    setup(4);
    var events =
        mock(com.marketinghub.repository.jpa.processautomation.ProcessRunEventRepository.class);
    var real =
        new ProcessRunService(
            runs,
            events,
            products,
            context,
            mock(ProcessRunNavigation.class),
            mock(ProcessRunSubprocesses.class),
            mock(ProcessRunGuidance.class),
            mock(
                com.marketinghub.businessprocess.execution.service
                    .BusinessProcessActivityExecutionService.class),
            json,
            mock(org.springframework.transaction.PlatformTransactionManager.class),
            mock(ProcessRunOwnerPortrait.class));
    ReflectionTestUtils.setField(service, "engine", provider(real));
    ReflectionTestUtils.setField(real, "softwareDevelopment", service);
    when(context.command(parent))
        .thenReturn(
            new com.marketinghub.businessprocess.automation.v1.service.commands.ProcessRunCommand(
                27L, 22L, "experiment:115"));
    when(context.process(310L)).thenReturn(sub);
    when(context.process(127L)).thenReturn(p3);
    when(runs.activeRoots(4L)).thenReturn(List.of(parent));
    when(runs.saveAndFlush(any()))
        .thenAnswer(
            inv -> {
              ProcessRun created = inv.getArgument(0);
              created.setId(1103L);
              when(runs.findById(1103L)).thenReturn(Optional.of(created));
              return created;
            });
    when(runs.identity(1103L))
        .thenReturn(
            Optional.of(
                new com.marketinghub.businessprocess.automation.v1.service.status
                    .ProcessRunIdentity(4L, 310L)));
    assertThat(service.begin(4, 103, null).builds().getFirst().childRunId()).isEqualTo(1103L);
    assertThat(parent.getChildRunId()).isEqualTo(1103L);
    assertThat(real.reconcile(1103L).status()).isEqualTo("WAITING_ACTIVITY");
    var build = orders.getFirst();
    var work = all.get(build.getDevelopmentTaskId());
    var result =
        json.createObjectNode()
            .put("decision", "READY")
            .put("kind", "REUSE_TESTED_RELEASE")
            .put("buildId", build.getId())
            .put("specificationSha256", build.getSpecificationSha256())
            .put("receiptSha256", receipt.path("receiptSha256").asText());
    service.apply(work, new CompleteAgentTaskRequest(result.toString(), null));
    work.setStatus("COMPLETED");
    work.setResultJson(result.toString());
    assertThat(real.reconcile(1103L).status()).isEqualTo("COMPLETED");
    assertThat(parent.getChildRunId()).isNull();
    verify(instances).save(any());
  }
}
