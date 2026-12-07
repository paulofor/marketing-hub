package com.marketinghub.agenttask;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import com.marketinghub.researchintelligence.v1.service.ResearchIntelligenceService;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Responsabilidade: coordenar a caixa de entrada e o ciclo de vida das tarefas dos agentes. */
@Service
public class AgentTaskService {

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.product.executionprofile.v1.service.ExecutionProfileContext
      executionProfileContext;

  @Autowired(required = false)
  private com.marketinghub.product.modeling.v1.service.ModelingHandoff modelingContext;

  @Autowired(required = false)
  private com.marketinghub.product.bigidea.v1.service.BigIdeaTaskContext bigIdeaContext;

  @Autowired(required = false)
  private com.marketinghub.repository.jpa.businessprocess
          .IndependentBusinessProcessExecutionRepository
      independentExecutions;

  private static final Logger log = LoggerFactory.getLogger(AgentTaskService.class);
  private static final Set<String> ALLOWED_TRANSITIONS =
      Set.of(
          "PENDING:IN_PROGRESS",
          "PENDING:CANCELLED",
          "IN_PROGRESS:COMPLETED",
          "IN_PROGRESS:BLOCKED",
          "IN_PROGRESS:CANCELLED",
          "BLOCKED:IN_PROGRESS",
          "BLOCKED:CANCELLED");
  private static final Set<String> EXECUTION_MODES =
      Set.of("MODEL", "DETERMINISTIC", "NOT_STARTED");
  private static final Set<String> BLOCKER_CATEGORIES =
      Set.of(
          "FUNCTIONAL_ADJUSTMENT",
          "MISSING_EVIDENCE",
          "COMMERCIAL_RISK",
          "AUTHORIZATION_REQUIRED",
          "EXECUTOR_FAILURE",
          "TECHNICAL_FAILURE");
  private static final Set<String> ACCESS_METHODS =
      Set.of("WEB_SEARCH", "BROWSER", "PLAYWRIGHT", "PUBLIC_API", "HTTP", "HTTP_CLIENT", "MCP");
  private static final Set<String> SENSITIVE_QUERY_PARAMETERS =
      Set.of(
          "accesstoken",
          "apikey",
          "auth",
          "authorization",
          "code",
          "credential",
          "clientsecret",
          "idtoken",
          "jwt",
          "key",
          "password",
          "refreshtoken",
          "secret",
          "session",
          "sessionid",
          "sig",
          "signature",
          "token");
  private static final String ACCESSED_URL_LINK = "ACCESSED_URL";
  private static final String BLOCKER_HELP_LINK = "BLOCKER_HELP";
  private static final String CUSTOMER_AGENT_KEY = "customer-agent";
  private static final String COMMUNICATION_AGENT_KEY = "communication-director";
  private static final String LANDING_GENERATOR_AGENT_KEY = "landing-generator";
  private static final String META_AD_APPROVER_AGENT_KEY = "meta-ad-approver";
  private static final String VIDEO_MAKER_AGENT_KEY = "videomaker";
  private static final String VIDEO_MANAGEMENT_RESOURCE_CODE = "video-management-service";
  static final String APOLLO_AUDIOVISUAL_WORKER_CONTRACT = "APOLLO_AUDIOVISUAL_V1";
  static final String TEMIS_BPM_WORKER_CONTRACT = "TEMIS_BPM_LEASE_V1";
  static final String IRIS_RENDER_WORKER_CONTRACT = "IRIS_RENDER_PLAN_V1";
  static final String PSIQUE_DECISION_REPLAY_CONTRACT = "PSIQUE_CALLBACK_DECISIONS_V2";
  private static final Set<String> APOLLO_AUDIOVISUAL_PROCESS_CODES =
      Set.of("pde-construction-approval", "creative-production-approval");
  private static final Set<String> TEMIS_BPM_QUEUE_CONTRACTS =
      Set.of(
          "pde-commercial-homologation-activation|commercialIntegrityReview",
          "opala-commercial-preparation-v1|commercialIntegrityReview",
          "quartzo-commercial-preparation-v1|commercialIntegrityReview",
          "safira-commercial-preparation-v1|commercialIntegrityReview",
          "creative-production-approval|commercial",
          "landing-page-generation|commercial",
          "pde-construction-approval|commercialIntegrityReview");
  private static final Set<String> CALLBACK_REPLAY_CAPABLE_AGENTS =
      Set.of(CUSTOMER_AGENT_KEY, COMMUNICATION_AGENT_KEY, LANDING_GENERATOR_AGENT_KEY);
  private static final String CUSTOMER_AGENT_TELEMETRY_TYPE = "CUSTOMER_AGENT";
  private static final String DEDALO_BPM_TELEMETRY_TYPE = "DEDALO_BPM";
  private static final String TEMIS_BPM_TELEMETRY_TYPE = "TEMIS_BPM";
  private static final String ORPHANED_LEASE_RECOVERY_PREFIX = "ORPHANED_LEASE_RECOVERY_ONCE|";
  private static final String ORPHANED_LEASE_EXHAUSTED_PREFIX =
      "ORPHANED_LEASE_RECOVERY_EXHAUSTED|";
  private static final String DEDALO_LEASE_RECOVERY_PREFIX = "DEDALO_LEASE_RECOVERY_ONCE|";
  private static final String DEDALO_LEASE_EXHAUSTED_PREFIX = "DEDALO_LEASE_RECOVERY_EXHAUSTED|";
  private static final String TEMIS_LEASE_RECOVERY_PREFIX = "TEMIS_LEASE_RECOVERY_ONCE|";
  private static final String TEMIS_LEASE_EXHAUSTED_PREFIX = "TEMIS_LEASE_RECOVERY_EXHAUSTED|";
  private static final String DETERMINISTIC_RESOURCE_RECOVERY_PREFIX =
      "DETERMINISTIC_RESOURCE_LEASE_RECOVERY_ONCE|";
  private static final String DETERMINISTIC_RESOURCE_EXHAUSTED_PREFIX =
      "DETERMINISTIC_RESOURCE_LEASE_RECOVERY_EXHAUSTED|";
  private static final Duration ORPHANED_LEASE_GRACE = Duration.ofMinutes(2);
  private static final Pattern PROMPT_PHASE_HEADER =
      Pattern.compile("(?m)^--- ([^\\r\\n]+) ---\\r?$");

  private final AgentTaskRepository repository;
  private final BusinessProcessActivityInstanceRepository activityInstanceRepository;
  private final AgentRepository agentRepository;
  private final BusinessProcessDefinitionRepository processRepository;
  private final BusinessProcessActivityDefinitionRepository activityDefinitionRepository;
  private final BusinessProcessExecutionResourceRepository executionResourceRepository;
  private final ObjectMapper objectMapper;
  private final OpenAiPricingService pricingService;
  private final Clock clock;
  private final MarketStrategicContextProvider marketStrategicContextProvider;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.businessprocess.automation.v1.service.continuity
          .ProcessVersionContinuityLookup
      versionContinuity;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private PdeReviewEvidenceProofs reviewProofs;

  private final AgentTaskTargetContextProvider taskTargetContextProvider;

  @Autowired(required = false)
  private com.marketinghub.businessprocesschain.learningcycle.v1.service.LearningCycleTaskContext
      learningCycleTaskContext;

  @Autowired(required = false)
  private com.marketinghub.businessprocesschain.learningcycle.v1.service.SalesFlowResolver
      salesFlowResolver;

  @Autowired(required = false)
  private ResearchIntelligenceService researchIntelligenceService;

  @Autowired(required = false)
  private CommunicationMaterializationContextProvider communicationMaterializationContextProvider =
      CommunicationMaterializationContextProvider.empty();

  @Autowired(required = false)
  private List<AgentTaskCompletionHook> completionHooks = List.of();

  @Autowired(required = false)
  private List<AgentTaskClaimPreparationHook> claimPreparationHooks = List.of();

  @Autowired(required = false)
  private com.marketinghub.opala.commercial.v1.service.OpalaCommercialContext
      opalaCommercialContext;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.quartzo.commercial.v1.service.QuartzoCommercialContext
      quartzoCommercialContext;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.safira.commercial.v1.service.SafiraCommercialContext
      safiraCommercialContext;

  @Autowired(required = false)
  private com.marketinghub.catalogovivo.v1.service.CatalogoVivoService catalogoVivo;

  @Autowired(required = false)
  private CodexAgentExecutionTelemetryService codexTelemetry;

  @Autowired(required = false)
  private ApolloAudiovisualTaskTargetProjector apolloAudiovisualTaskTargetProjector;

  @Autowired(required = false)
  private CreativeFinalVideoEvidence creativeFinalVideoEvidence;

  @Autowired(required = false)
  private com.marketinghub.agenttask.audioreview.v1.service.AgentAudioReviewService audioReviews;

  @Autowired(required = false)
  private com.marketinghub.product.service.agentvalidation.PdeOperationalControlEvidence
      pdeOperationalControlEvidence;

  /** Configura persistência, catálogo e relógio operacional. */
  @Autowired
  public AgentTaskService(
      AgentTaskRepository repository,
      BusinessProcessActivityInstanceRepository activityInstanceRepository,
      AgentRepository agentRepository,
      BusinessProcessDefinitionRepository processRepository,
      BusinessProcessActivityDefinitionRepository activityDefinitionRepository,
      BusinessProcessExecutionResourceRepository executionResourceRepository,
      ObjectMapper objectMapper,
      OpenAiPricingService pricingService,
      MarketStrategicContextProvider marketStrategicContextProvider,
      AgentTaskTargetContextProvider taskTargetContextProvider) {
    this(
        repository,
        activityInstanceRepository,
        agentRepository,
        processRepository,
        activityDefinitionRepository,
        executionResourceRepository,
        objectMapper,
        pricingService,
        Clock.systemUTC(),
        marketStrategicContextProvider,
        taskTargetContextProvider);
  }

  /** Permite testes determinísticos do histórico temporal. */
  AgentTaskService(
      AgentTaskRepository repository,
      AgentRepository agentRepository,
      BusinessProcessDefinitionRepository processRepository,
      ObjectMapper objectMapper,
      Clock clock) {
    this(
        repository,
        null,
        agentRepository,
        processRepository,
        null,
        null,
        objectMapper,
        null,
        clock,
        MarketStrategicContextProvider.empty());
  }

  /** Permite testes determinísticos do custo calculado pelo catálogo. */
  AgentTaskService(
      AgentTaskRepository repository,
      AgentRepository agentRepository,
      BusinessProcessDefinitionRepository processRepository,
      ObjectMapper objectMapper,
      OpenAiPricingService pricingService,
      Clock clock) {
    this(
        repository,
        null,
        agentRepository,
        processRepository,
        null,
        null,
        objectMapper,
        pricingService,
        clock,
        MarketStrategicContextProvider.empty());
  }

  /** Permite testar recursos especializados e custo com todas as fontes de verdade explícitas. */
  AgentTaskService(
      AgentTaskRepository repository,
      AgentRepository agentRepository,
      BusinessProcessDefinitionRepository processRepository,
      BusinessProcessExecutionResourceRepository executionResourceRepository,
      ObjectMapper objectMapper,
      OpenAiPricingService pricingService,
      Clock clock) {
    this(
        repository,
        null,
        agentRepository,
        processRepository,
        null,
        executionResourceRepository,
        objectMapper,
        pricingService,
        clock,
        MarketStrategicContextProvider.empty());
  }

  /** Permite testar o vínculo explícito entre atividade, instância e tarefas. */
  AgentTaskService(
      AgentTaskRepository repository,
      BusinessProcessActivityInstanceRepository activityInstanceRepository,
      AgentRepository agentRepository,
      BusinessProcessDefinitionRepository processRepository,
      BusinessProcessActivityDefinitionRepository activityDefinitionRepository,
      BusinessProcessExecutionResourceRepository executionResourceRepository,
      ObjectMapper objectMapper,
      OpenAiPricingService pricingService,
      Clock clock) {
    this(
        repository,
        activityInstanceRepository,
        agentRepository,
        processRepository,
        activityDefinitionRepository,
        executionResourceRepository,
        objectMapper,
        pricingService,
        clock,
        MarketStrategicContextProvider.empty());
  }

  /** Permite testar o contexto estratégico com todas as fontes explicitamente controladas. */
  AgentTaskService(
      AgentTaskRepository repository,
      BusinessProcessActivityInstanceRepository activityInstanceRepository,
      AgentRepository agentRepository,
      BusinessProcessDefinitionRepository processRepository,
      BusinessProcessActivityDefinitionRepository activityDefinitionRepository,
      BusinessProcessExecutionResourceRepository executionResourceRepository,
      ObjectMapper objectMapper,
      OpenAiPricingService pricingService,
      Clock clock,
      MarketStrategicContextProvider marketStrategicContextProvider) {
    this(
        repository,
        activityInstanceRepository,
        agentRepository,
        processRepository,
        activityDefinitionRepository,
        executionResourceRepository,
        objectMapper,
        pricingService,
        clock,
        marketStrategicContextProvider,
        AgentTaskTargetContextProvider.empty());
  }

  /** Permite testar contexto estratégico e alvo comercial com fontes controladas. */
  AgentTaskService(
      AgentTaskRepository repository,
      BusinessProcessActivityInstanceRepository activityInstanceRepository,
      AgentRepository agentRepository,
      BusinessProcessDefinitionRepository processRepository,
      BusinessProcessActivityDefinitionRepository activityDefinitionRepository,
      BusinessProcessExecutionResourceRepository executionResourceRepository,
      ObjectMapper objectMapper,
      OpenAiPricingService pricingService,
      Clock clock,
      MarketStrategicContextProvider marketStrategicContextProvider,
      AgentTaskTargetContextProvider taskTargetContextProvider) {
    this.repository = repository;
    this.activityInstanceRepository = activityInstanceRepository;
    this.agentRepository = agentRepository;
    this.processRepository = processRepository;
    this.activityDefinitionRepository = activityDefinitionRepository;
    this.executionResourceRepository = executionResourceRepository;
    this.objectMapper = objectMapper;
    this.pricingService = pricingService;
    this.clock = clock;
    this.marketStrategicContextProvider = marketStrategicContextProvider;
    this.taskTargetContextProvider = taskTargetContextProvider;
  }

  /** Abre uma solicitação humana na caixa do agente informado. */
  @Transactional
  public AgentTaskResponse createByHuman(CreateAgentTaskRequest request) {
    Agent assignee = agent(request.assignedAgentKey());
    ProcessBinding binding = validateProcessBinding(request, assignee);
    return save(
        assignee,
        null,
        "HUMAN",
        request.requestedByName(),
        request.title(),
        request.description(),
        request.priority(),
        request.sourceReference(),
        binding);
  }

  /**
   * Reutiliza a atividade humana já aberta para a mesma execução e impede delegações duplicadas.
   */
  @Transactional
  public AgentTaskResponse createByHumanIfAbsent(CreateAgentTaskRequest request) {
    String sourceReference = trimToNull(request.sourceReference());
    if (sourceReference == null) {
      throw new IllegalArgumentException("Tarefa idempotente exige referência de origem.");
    }
    return repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(sourceReference).stream()
        .filter(
            task -> task.getAssignedAgent().getAgentKey().equals(request.assignedAgentKey().trim()))
        .filter(
            task ->
                task.getProcessDefinition() != null
                    && task.getProcessDefinition().getId().equals(request.processDefinitionId()))
        .filter(task -> Objects.equals(task.getProcessActivityId(), request.processActivityId()))
        .filter(task -> !"CANCELLED".equals(task.getStatus()))
        .findFirst()
        .map(this::response)
        .orElseGet(() -> createByHuman(request));
  }

  /**
   * Reutiliza a mesma execução em versões anteriores do processo quando as atividades são aliases
   * compatíveis.
   */
  @Transactional
  public AgentTaskResponse createByHumanIfAbsentAcrossProcessVersions(
      CreateAgentTaskRequest request, List<String> compatibleActivityIds) {
    String sourceReference = trimToNull(request.sourceReference());
    if (sourceReference == null) {
      throw new IllegalArgumentException("Tarefa idempotente exige referência de origem.");
    }
    Agent assignee = agent(request.assignedAgentKey());
    ProcessBinding binding = validateProcessBinding(request, assignee);
    Set<String> normalizedActivityIds =
        compatibleActivityIds == null
            ? Set.of()
            : compatibleActivityIds.stream()
                .map(this::trimToNull)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    if (binding.definition() == null || !normalizedActivityIds.contains(binding.activityId())) {
      throw new IllegalArgumentException(
          "Tarefa entre versões exige uma atividade regular incluída nos aliases compatíveis.");
    }
    String processCode = binding.definition().getProcessCode();
    return repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(sourceReference).stream()
        .filter(task -> task.getAssignedAgent().getAgentKey().equals(assignee.getAgentKey()))
        .filter(
            task ->
                task.getProcessDefinition() != null
                    && processCode.equals(task.getProcessDefinition().getProcessCode()))
        .filter(task -> normalizedActivityIds.contains(task.getProcessActivityId()))
        .filter(task -> !"CANCELLED".equals(task.getStatus()))
        .findFirst()
        .map(this::response)
        .orElseGet(
            () ->
                save(
                    assignee,
                    null,
                    "HUMAN",
                    request.requestedByName(),
                    request.title(),
                    request.description(),
                    request.priority(),
                    request.sourceReference(),
                    binding));
  }

  /** Abre nova tentativa após bloqueio e atualiza o contexto de trabalho ainda não reservado. */
  @Transactional
  public AgentTaskResponse retryBlockedByHumanOrRefreshPending(CreateAgentTaskRequest request) {
    return retryBlockedByHumanOrRefreshPending(request, false);
  }

  /** Abre nova tentativa para uma conclusão anterior apenas quando o gate exige revalidação. */
  @Transactional
  public AgentTaskResponse retryBlockedByHumanOrRefreshPending(
      CreateAgentTaskRequest request, boolean freshExecutionRequired) {
    String sourceReference = trimToNull(request.sourceReference());
    if (sourceReference == null) {
      throw new IllegalArgumentException("Retentativa idempotente exige referência de origem.");
    }
    Optional<AgentTask> latest =
        repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(sourceReference).stream()
            .filter(
                task ->
                    task.getAssignedAgent().getAgentKey().equals(request.assignedAgentKey().trim()))
            .filter(
                task ->
                    task.getProcessDefinition() != null
                        && task.getProcessDefinition()
                            .getId()
                            .equals(request.processDefinitionId()))
            .filter(
                task -> Objects.equals(task.getProcessActivityId(), request.processActivityId()))
            .filter(task -> !"CANCELLED".equals(task.getStatus()))
            .max(
                java.util.Comparator.comparing(
                    AgentTask::getId, java.util.Comparator.nullsFirst(Long::compareTo)));
    if (latest.isEmpty()
        || "BLOCKED".equals(latest.get().getStatus())
        || (freshExecutionRequired && "COMPLETED".equals(latest.get().getStatus()))) {
      return createByHuman(request);
    }
    AgentTask task = latest.get();
    if ("PENDING".equals(task.getStatus())) {
      task.setTitle(request.title().trim());
      task.setDescription(request.description().trim());
      task.setPriority(request.priority());
      task.setUpdatedAt(Instant.now(clock));
      task = repository.save(task);
    }
    return response(task);
  }

  /** Cria uma tentativa técnica privada, mantendo a origem imutável e sem duplicar inferência. */
  @Transactional
  public AgentTaskResponse recomposeCreative(Long sourceId, RecomposeCreativeRequest request) {
    AgentTask source = repository.findLockedById(sourceId).orElseThrow();
    if (!"COMPLETED".equals(source.getStatus())
        || !COMMUNICATION_AGENT_KEY.equals(source.getAssignedAgent().getAgentKey())
        || !callbackCanReplayWithoutInference(source, true, false))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Origem não permite recomposição de Íris.");
    try {
      JsonNode result = objectMapper.readTree(source.getResultJson());
      JsonNode renders = result.path("functionalOutput").path("renderedAssets");
      if (!renders.isArray() || renders.isEmpty())
        throw new ResponseStatusException(HttpStatus.CONFLICT, "Origem sem peça materializada.");
      for (JsonNode render : renders)
        if (!render.path("privateValidation").asBoolean())
          throw new ResponseStatusException(
              HttpStatus.CONFLICT, "Somente peças privadas podem ser recompostas.");
      AgentTask latest =
          repository
              .findBySourceReferenceOrderByCreatedAtAscIdAsc(source.getSourceReference())
              .stream()
              .filter(
                  t ->
                      t.getProcessDefinition() != null
                          && t.getProcessDefinition()
                              .getId()
                              .equals(source.getProcessDefinition().getId())
                          && "nonAudiovisual".equals(t.getProcessActivityId())
                          && !"CANCELLED".equals(t.getStatus()))
              .max(java.util.Comparator.comparing(AgentTask::getId))
              .orElse(source);
      if (!latest.getId().equals(sourceId)) {
        JsonNode evidence =
            readOptionalJson(latest.getEvidenceJson(), "recomposição", latest.getId());
        if (evidence.path("creativeRecomposition").path("sourceTaskId").asLong() == sourceId)
          return response(latest);
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Já existe uma peça mais recente neste contexto.");
      }
      AgentTaskResponse created =
          createByHuman(
              new CreateAgentTaskRequest(
                  COMMUNICATION_AGENT_KEY,
                  request.requestedByName(),
                  "Recompor peça privada #" + sourceId,
                  "Recomposição determinística da tarefa #"
                      + sourceId
                      + ": "
                      + request.reason()
                      + ". Reutilizar o plano sem inferência; novos pixels exigem novas revisões e"
                      + " seleção humana.",
                  "HIGH",
                  source.getSourceReference(),
                  source.getProcessDefinition().getId(),
                  source.getProcessActivityId(),
                  false,
                  null));
      AgentTask queued = task(created.id());
      ObjectNode evidence = (ObjectNode) objectMapper.readTree(source.getEvidenceJson());
      evidence.put("taskId", queued.getId());
      evidence
          .putObject("creativeRecomposition")
          .put("sourceTaskId", sourceId)
          .put("requestedBy", request.requestedByName())
          .put("reason", request.reason())
          .put("modelInvoked", false)
          .put("incrementalModelCostUsd", 0);
      queued.setResultJson(source.getResultJson());
      queued.setEvidenceJson(evidence.toString());
      queued.setExecutionError("AUTO_RETRY_ONCE|DETERMINISTIC_CREATIVE_RECOMPOSITION");
      ensureDeterministicCommandAudit(
          queued,
          "creative-recomposition-v1",
          Map.of(
              "sourceTaskId",
              sourceId,
              "reason",
              request.reason(),
              "requestedBy",
              request.requestedByName(),
              "sourceReference",
              source.getSourceReference()));
      return response(repository.save(queued));
    } catch (java.io.IOException ex) {
      log.error("Falha ao preparar recomposição privada. sourceTaskId={}", sourceId, ex);
      throw new IllegalStateException("Plano preservado de recomposição inválido.", ex);
    }
  }

  /** Importa uma execução já validada, preservando resultado, evidência e consumo reais. */
  @Transactional
  public AgentTaskResponse recordImportedCompletedTask(ImportedCompletedAgentTask importedTask) {
    requireValidJson(importedTask.resultJson(), "resultado");
    requireValidJson(importedTask.evidenceJson(), "evidência");
    CreateAgentTaskRequest request =
        new CreateAgentTaskRequest(
            importedTask.assignedAgentKey(),
            importedTask.requestedByName(),
            importedTask.title(),
            importedTask.description(),
            "HIGH",
            importedTask.sourceReference(),
            importedTask.processDefinitionId(),
            importedTask.processActivityId(),
            false,
            null);
    Agent assignee = agent(request.assignedAgentKey());
    ProcessBinding binding = validateProcessBinding(request, assignee);
    AgentTaskResponse created =
        save(
            assignee,
            null,
            "HUMAN",
            request.requestedByName(),
            request.title(),
            request.description(),
            request.priority(),
            request.sourceReference(),
            binding);
    AgentTask task = repository.findById(created.id()).orElseThrow();
    Instant now = Instant.now(clock);
    task.setResultJson(importedTask.resultJson());
    task.setEvidenceJson(importedTask.evidenceJson());
    applyExecutionAudit(task, importedTask.executionAudit());
    applyModelUsage(task, importedTask.modelUsages());
    requireTerminalExecutionAudit(task, true);
    task.setStatus("COMPLETED");
    task.setReceivedAt(now);
    task.setDeliveredAt(now);
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
    return response(saved);
  }

  /** Abre uma delegação entre agentes com instância regular ou excepcionalidade explícita. */
  @Transactional
  public AgentTaskResponse createByAgent(CreateAgentTaskByAgentRequest request) {
    Agent requester = agent(request.requestedByAgentKey());
    Agent assignee = agent(request.assignedAgentKey());
    ProcessBinding binding = validateProcessBinding(delegationBindingRequest(request), assignee);
    return save(
        assignee,
        requester,
        "AGENT",
        requester.getNickname(),
        request.title(),
        request.description(),
        request.priority(),
        request.sourceReference(),
        binding);
  }

  /**
   * Converte a delegação para o mesmo contrato governado usado pelas tarefas abertas por pessoas.
   */
  private CreateAgentTaskRequest delegationBindingRequest(CreateAgentTaskByAgentRequest request) {
    boolean hasProcess =
        request.processDefinitionId() != null || trimToNull(request.processActivityId()) != null;
    boolean exceptional = request.exceptional() || !hasProcess;
    String exceptionReason =
        exceptional
            ? Optional.ofNullable(trimToNull(request.exceptionReason()))
                .orElse(
                    "Delegação entre agentes sem atividade BPM informada pelo contrato de origem.")
            : null;
    return new CreateAgentTaskRequest(
        request.assignedAgentKey(),
        request.requestedByAgentKey(),
        request.title(),
        request.description(),
        request.priority(),
        request.sourceReference(),
        request.processDefinitionId(),
        request.processActivityId(),
        exceptional,
        exceptionReason);
  }

  /**
   * Abre uma única delegação operacional para uma causa persistida, mesmo sob callbacks repetidos.
   */
  @Transactional
  public AgentTaskResponse createOperationalDelegationIfAbsent(
      CreateAgentTaskByAgentRequest request) {
    String sourceReference = trimToNull(request.sourceReference());
    if (sourceReference == null) {
      throw new IllegalArgumentException("Delegação operacional exige referência de origem.");
    }
    // Uma delegação legada absorvida pelo ciclo mantém a identidade durante qualquer replay do
    // parecer.
    if (sourceReference.matches("pde-review-evidence:[1-9][0-9]{0,17}")
        && request.exceptional()
        && "meta-ad-approver".equals(request.requestedByAgentKey())) {
      var bound =
          repository
              .reviewChildren(
                  Long.valueOf(sourceReference.substring(sourceReference.indexOf(':') + 1)),
                  sourceReference)
              .stream()
              .filter(
                  t ->
                      t.getReviewEvidenceInputJson() != null
                          && !"CANCELLED".equals(t.getStatus())
                          && t.getRequestedByAgent() != null
                          && "meta-ad-approver".equals(t.getRequestedByAgent().getAgentKey())
                          && request.assignedAgentKey().equals(t.getAssignedAgent().getAgentKey()))
              .findFirst();
      if (bound.isPresent()) return response(bound.get());
    }
    Long requestedProcessId = request.processDefinitionId();
    String requestedActivityId = trimToNull(request.processActivityId());
    return repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(sourceReference).stream()
        .filter(
            task -> request.assignedAgentKey().trim().equals(task.getAssignedAgent().getAgentKey()))
        .filter(
            task ->
                Objects.equals(
                    requestedProcessId,
                    task.getProcessDefinition() == null
                        ? null
                        : task.getProcessDefinition().getId()))
        .filter(task -> Objects.equals(requestedActivityId, task.getProcessActivityId()))
        .filter(task -> !"CANCELLED".equals(task.getStatus()))
        .max(
            java.util.Comparator.comparing(
                AgentTask::getId, java.util.Comparator.nullsFirst(Long::compareTo)))
        .map(this::response)
        .orElseGet(() -> createByAgent(request));
  }

  /** Sincroniza a delegação operacional com resultado, consumo e auditoria do executor. */
  @Transactional
  public void finishOperationalDelegation(
      String assignedAgentKey,
      String sourceReference,
      boolean successful,
      AgentTaskExecutionAuditRequest executionAudit,
      List<AgentTaskModelUsageRequest> modelUsages,
      String error) {
    repository
        .findTopByAssignedAgentAgentKeyAndSourceReferenceOrderByUpdatedAtDescIdDesc(
            assignedAgentKey, sourceReference)
        .ifPresent(
            task -> {
              if (List.of("COMPLETED", "CANCELLED").contains(task.getStatus())) return;
              Instant now = Instant.now(clock);
              applyExecutionAudit(task, executionAudit);
              applyModelUsage(task, modelUsages);
              if (successful) {
                requireTerminalExecutionAudit(task, true);
              } else {
                ensurePreModelFailureAudit(task, null, modelUsages);
                applyBlockerGuidance(
                    task,
                    null,
                    trimToNull(error) == null
                        ? "O executor responsável informou que a delegação não foi concluída."
                        : error,
                    null);
                requireTerminalExecutionAudit(task, false);
              }
              task.setStatus(successful ? "COMPLETED" : "BLOCKED");
              if (successful && task.getDeliveredAt() == null) {
                task.setDeliveredAt(now);
              }
              task.setUpdatedAt(now);
              AgentTask saved = repository.save(task);
              synchronizeActivityInstance(saved, now);
            });
  }

  /**
   * Abre na mesa do responsável uma decisão de gate que não pode ser concluída como tarefa comum.
   */
  @Transactional
  public AgentTaskResponse createGateByAgent(
      CreateAgentTaskByAgentRequest request, String gateCode) {
    AgentTaskResponse created = createByAgent(request);
    AgentTask task = repository.findById(created.id()).orElseThrow();
    task.setTaskKind("GATE_DECISION");
    task.setGateCode(gateCode.trim());
    task.setGateStatus("PENDING");
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, Instant.now(clock));
    return response(saved);
  }

  /** Persiste a decisão do gate somente quando tomada pelo agente destinatário da tarefa. */
  @Transactional
  public AgentTaskResponse decideGate(Long taskId, DecideAgentGateRequest request) {
    AgentTask task = task(taskId);
    if (!"GATE_DECISION".equals(task.getTaskKind())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "A tarefa não representa um gate.");
    }
    if (!task.getAssignedAgent().getAgentKey().equals(request.decidedByAgentKey().trim())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Somente o agente responsável pode decidir este gate.");
    }
    if (!"PENDING".equals(task.getGateStatus())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "O gate já recebeu uma decisão.");
    }
    Instant now = Instant.now(clock);
    ensureDeterministicCommandAudit(
        task,
        "agent-gate-decision-v1",
        Map.of(
            "taskId", task.getId(),
            "gateCode", task.getGateCode(),
            "decision", request.decision(),
            "reason", request.reason().trim(),
            "decidedByAgentKey", request.decidedByAgentKey().trim()));
    if (!"APPROVED".equals(request.decision())) {
      applyBlockerGuidance(task, null, request.reason(), null);
      requireTerminalExecutionAudit(task, false);
    } else {
      requireTerminalExecutionAudit(task, true);
    }
    task.setGateStatus(request.decision());
    task.setGateDecisionReason(request.reason().trim());
    task.setGateDecidedAt(now);
    task.setStatus("APPROVED".equals(request.decision()) ? "COMPLETED" : "BLOCKED");
    if ("APPROVED".equals(request.decision()) && task.getDeliveredAt() == null) {
      task.setDeliveredAt(now);
    }
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
    return response(saved);
  }

  /** Persiste a interação de modelo do gate pendente sem antecipar sua decisão funcional. */
  @Transactional
  public void recordPendingGateModelResult(
      String agentKey,
      Long taskId,
      String rawModelResponse,
      AgentTaskExecutionAuditRequest audit,
      List<AgentTaskModelUsageRequest> modelUsages) {
    AgentTask task = task(taskId);
    if (!task.getAssignedAgent().getAgentKey().equals(agentKey.trim())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tarefa pertence a outro agente.");
    }
    if (!"GATE_DECISION".equals(task.getTaskKind()) || !"PENDING".equals(task.getGateStatus())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "O gate não está pendente para auditoria.");
    }
    if (trimToNull(task.getResultJson()) != null) {
      if (task.getResultJson().equals(rawModelResponse)) return;
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "O gate já possui outra resposta de modelo auditada.");
    }
    applyExecutionAudit(task, audit);
    if (!"MODEL".equals(task.getExecutionMode())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "O parecer de Plutus deve declarar execução de modelo.");
    }
    task.setResultJson(rawModelResponse);
    applyModelUsage(task, modelUsages);
    requireExecutionAuditShape(task, false);
    Instant now = Instant.now(clock);
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Devolve a resposta já auditada para impedir nova chamada de modelo após falha de rede. */
  @Transactional(readOnly = true)
  public String pendingGateModelResult(String agentKey, Long taskId) {
    AgentTask task = task(taskId);
    if (!task.getAssignedAgent().getAgentKey().equals(agentKey.trim())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tarefa pertence a outro agente.");
    }
    if (!"GATE_DECISION".equals(task.getTaskKind())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "A tarefa não representa um gate.");
    }
    return task.getResultJson();
  }

  /** Lista exclusivamente as tarefas destinadas ao agente solicitado. */
  @Transactional(readOnly = true)
  public List<AgentTaskResponse> inbox(String agentKey) {
    agent(agentKey);
    return repository
        .findByAssignedAgentAgentKeyOrderByCreatedAtDescIdDesc(agentKey.trim())
        .stream()
        .map(this::response)
        .toList();
  }

  /** Lista a fila operacional central com todo trabalho pendente, ativo ou bloqueado. */
  @Transactional(readOnly = true)
  public List<AgentTaskResponse> activeTasks() {
    return activeTasks(null);
  }

  /**
   * Isola a fila de uma origem sem transferir tarefas, custos ou auditorias de outros contextos.
   */
  @Transactional(readOnly = true)
  public List<AgentTaskResponse> activeTasks(String sourceReference) {
    var statuses = List.of("IN_PROGRESS", "BLOCKED", "PENDING");
    String reference = trimToNull(sourceReference);
    if (reference != null && reference.matches("pde-review-evidence:[1-9][0-9]{0,17}")) {
      var linked =
          repository.reviewChildren(
              Long.valueOf(reference.substring(reference.indexOf(':') + 1)), reference);
      return linked.stream()
          .sorted(java.util.Comparator.comparing(AgentTask::getId).reversed())
          .map(this::response)
          .toList();
    }
    var tasks =
        reference == null
            ? repository.findByStatusInOrderByUpdatedAtDescIdDesc(statuses)
            : repository.findBySourceReferenceAndStatusInOrderByUpdatedAtDescIdDesc(
                reference, statuses);
    return tasks.stream().map(this::response).toList();
  }

  /** Monta as instâncias BPM de uma entidade com liberação, bloqueios e legado substituído. */
  @Transactional(readOnly = true)
  public List<ProcessInstanceResponse> processInstances(String sourceReference) {
    String reference = trimToNull(sourceReference);
    if (reference == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Informe a referência da entidade.");
    }
    List<AgentTask> history = repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(reference);
    Map<Long, List<AgentTask>> grouped = new java.util.LinkedHashMap<>();
    history.stream()
        .filter(task -> task.getProcessDefinition() != null)
        .forEach(
            task ->
                grouped
                    .computeIfAbsent(
                        task.getProcessDefinition().getId(), ignored -> new ArrayList<>())
                    .add(task));
    List<AgentTask> legacy =
        history.stream().filter(task -> task.getProcessDefinition() == null).toList();
    return grouped.values().stream()
        .map(tasks -> processInstance(reference, tasks, legacy))
        .toList();
  }

  /** Monta uma instância de processo preservando atividade, ocorrência e tentativa separadas. */
  private ProcessInstanceResponse processInstance(
      String sourceReference, List<AgentTask> tasks, List<AgentTask> legacy) {
    BusinessProcessDefinition process = tasks.get(0).getProcessDefinition();
    List<ProcessInstanceTaskResponse> items = processInstanceTasks(tasks, false);
    List<ProcessInstanceTaskResponse> superseded = processInstanceTasks(legacy, true);
    return new ProcessInstanceResponse(
        process.getId(),
        process.getProcessCode(),
        process.getVersionNumber(),
        sourceReference,
        processInstanceActivities(tasks),
        items,
        superseded);
  }

  /** Agrupa tentativas pela ocorrência persistida, com fallback legível para registros legados. */
  private List<ProcessInstanceActivityResponse> processInstanceActivities(List<AgentTask> tasks) {
    Map<String, List<AgentTask>> grouped = new java.util.LinkedHashMap<>();
    for (AgentTask task : tasks) {
      String key =
          task.getActivityInstance() == null
              ? "legacy:" + task.getProcessActivityId()
              : "instance:" + task.getActivityInstance().getId();
      grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(task);
    }
    return grouped.values().stream().map(this::processInstanceActivity).toList();
  }

  /** Converte uma ocorrência e suas tentativas no contrato gerencial da tela. */
  private ProcessInstanceActivityResponse processInstanceActivity(List<AgentTask> attempts) {
    AgentTask representative = attempts.get(attempts.size() - 1);
    BusinessProcessActivityInstance instance = representative.getActivityInstance();
    String status = instance == null ? aggregateStatus(attempts) : instance.getStatus();
    String operationalState = activityOperationalState(status, attempts);
    String stateReason = activityStateReason(operationalState, instance);
    BigDecimal fallbackCost =
        attempts.stream()
            .map(AgentTask::getEstimatedCostUsd)
            .filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO.setScale(8), BigDecimal::add);
    boolean fallbackHasCost =
        attempts.stream().anyMatch(task -> task.getEstimatedCostUsd() != null);
    boolean fallbackCompleteCoverage =
        attempts.stream()
            .allMatch(
                task ->
                    "ESTIMATED".equals(task.getCostEstimationStatus())
                        || "NOT_APPLICABLE".equals(task.getCostEstimationStatus()));
    BusinessProcessActivityDefinition definition =
        instance == null ? null : instance.getActivityDefinition();
    return new ProcessInstanceActivityResponse(
        instance == null ? null : instance.getId(),
        definition == null ? null : definition.getId(),
        representative.getProcessActivityId(),
        representative.getProcessActivityName() == null
            ? representative.getTitle()
            : representative.getProcessActivityName(),
        definition == null ? null : definition.getObjective(),
        instance == null ? 1 : instance.getOccurrenceNumber(),
        status,
        operationalState,
        stateReason,
        instance == null
            ? attempts.stream()
                .map(AgentTask::getCreatedAt)
                .filter(Objects::nonNull)
                .min(Instant::compareTo)
                .orElse(null)
            : instance.getEnteredAt(),
        instance == null ? null : instance.getExitedAt(),
        instance != null && instance.isObjectiveAchieved(),
        instance == null
            ? (fallbackHasCost ? fallbackCost.setScale(8) : null)
            : instance.getKnownCostUsd(),
        instance == null
            ? (fallbackCompleteCoverage ? "COMPLETE" : fallbackHasCost ? "PARTIAL" : "NOT_REPORTED")
            : instance.getCostCoverage(),
        instance == null ? "LEGACY_DERIVED" : instance.getEvidenceQuality(),
        processInstanceTasks(attempts, false));
  }

  /** Consolida o estado das tentativas quando uma linha histórica ainda não possui instância. */
  private String aggregateStatus(List<AgentTask> attempts) {
    List<AgentTask> currentAttempts = currentAttemptsByAgent(attempts);
    if (currentAttempts.stream().anyMatch(task -> "IN_PROGRESS".equals(task.getStatus()))) {
      return "IN_PROGRESS";
    }
    if (currentAttempts.stream().anyMatch(task -> "BLOCKED".equals(task.getStatus()))) {
      return "BLOCKED";
    }
    if (currentAttempts.stream().anyMatch(task -> "PENDING".equals(task.getStatus()))) {
      return "PENDING";
    }
    if (!currentAttempts.isEmpty()
        && currentAttempts.stream().allMatch(task -> "COMPLETED".equals(task.getStatus()))) {
      return "COMPLETED";
    }
    return "CANCELLED";
  }

  /** Mantém a tentativa mais recente de cada responsável para calcular o estado funcional. */
  private List<AgentTask> currentAttemptsByAgent(List<AgentTask> attempts) {
    Map<String, AgentTask> latestAttemptByAgent = new java.util.LinkedHashMap<>();
    attempts.forEach(task -> latestAttemptByAgent.put(task.getAssignedAgent().getAgentKey(), task));
    return List.copyOf(latestAttemptByAgent.values());
  }

  /** Traduz o estado persistido da instância e a elegibilidade do grafo. */
  private String activityOperationalState(String status, List<AgentTask> attempts) {
    if (!"PENDING".equals(status)) return status;
    return attempts.stream()
            .filter(task -> "PENDING".equals(task.getStatus()))
            .anyMatch(this::predecessorsCompleted)
        ? "RELEASED"
        : "WAITING_PREDECESSOR";
  }

  /** Explica a situação da ocorrência sem obrigar o usuário a interpretar as tentativas. */
  private String activityStateReason(
      String operationalState, BusinessProcessActivityInstance instance) {
    return switch (operationalState) {
      case "RELEASED" -> "Atividade liberada para consumo pelo executor responsável.";
      case "WAITING_PREDECESSOR" ->
          "Aguardando a conclusão das atividades predecessoras do processo.";
      case "IN_PROGRESS" -> "Atividade com uma ou mais tentativas em execução.";
      case "BLOCKED" ->
          instance == null || trimToNull(instance.getBlockedReason()) == null
              ? "Atividade bloqueada por uma tentativa ainda não resolvida."
              : instance.getBlockedReason();
      case "COMPLETED" -> "Objetivo da instância atingido pelas tentativas concluídas.";
      case "CANCELLED" -> "Instância encerrada sem atingir o objetivo.";
      default -> "Estado consolidado pelo backend.";
    };
  }

  /** Numera as tentativas dentro de sua instância sem usar o índice como identidade. */
  private List<ProcessInstanceTaskResponse> processInstanceTasks(
      List<AgentTask> tasks, boolean supersededLegacy) {
    List<ProcessInstanceTaskResponse> responses = new ArrayList<>();
    for (int index = 0; index < tasks.size(); index++) {
      responses.add(processInstanceTask(tasks.get(index), supersededLegacy, index + 1));
    }
    return List.copyOf(responses);
  }

  /** Traduz o status persistido e a elegibilidade do grafo em situação legível. */
  private ProcessInstanceTaskResponse processInstanceTask(
      AgentTask task, boolean supersededLegacy, int attemptNumber) {
    String state;
    String reason;
    if (supersededLegacy) {
      state = "SUPERSEDED_LEGACY";
      reason = "Tarefa legada substituída pela instância BPM vinculada à mesma entidade.";
    } else if ("PENDING".equals(task.getStatus()) && predecessorsCompleted(task)) {
      state = "RELEASED";
      reason = "Atividade liberada para consumo pelo executor responsável.";
    } else if ("PENDING".equals(task.getStatus())) {
      state = "WAITING_PREDECESSOR";
      reason = "Aguardando a conclusão das atividades predecessoras do processo.";
    } else if ("IN_PROGRESS".equals(task.getStatus())) {
      state = "IN_PROGRESS";
      reason = "Atividade recebida e em execução pelo agente.";
    } else if ("BLOCKED".equals(task.getStatus())) {
      state = "BLOCKED";
      reason =
          task.getExecutionError() == null
              ? "Atividade bloqueada pelo executor."
              : task.getExecutionError();
    } else {
      state = task.getStatus();
      reason = "Estado final registrado na tarefa.";
    }
    return new ProcessInstanceTaskResponse(
        task.getId(),
        task.getActivityInstance() == null ? null : task.getActivityInstance().getId(),
        attemptNumber,
        task.getProcessActivityId(),
        task.getProcessActivityName() == null ? task.getTitle() : task.getProcessActivityName(),
        task.getAssignedAgent().getAgentKey(),
        task.getAssignedAgent().getNickname(),
        task.getStatus(),
        state,
        reason,
        failureAudit(task),
        task.getExecutionMode(),
        task.getExecutionModelCode(),
        task.getExecutionReasoningEffort(),
        task.getExecutionPrompt(),
        task.getExecutionAgentPrompt(),
        task.getExecutionActivityPrompt(),
        AgentTaskAuditView.blockerGuidance(task),
        AgentTaskAuditView.accessedUrls(task),
        AgentTaskAuditView.visualEvidence(task),
        AgentTaskResultView.section(task, "visualAudit"),
        AgentTaskResultView.section(task, "purchaseEmotion"),
        task.getInputTokens(),
        task.getCachedInputTokens(),
        task.getOutputTokens(),
        task.getEstimatedCostUsd(),
        task.getCostEstimationStatus(),
        task.getReceivedAt(),
        task.getDeliveredAt());
  }

  /**
   * Atualiza o estado e retoma callbacks ou planos de renderização preservados sem nova inferência.
   * A fila exige worker compatível; estratégia paga só reabre para reaplicar a mesma saída íntegra.
   */
  @Transactional
  public AgentTaskResponse updateStatus(Long taskId, UpdateAgentTaskStatusRequest request) {
    AgentTask task = task(taskId);
    String next = request.status();
    if ("GATE_DECISION".equals(task.getTaskKind()) && !"PENDING".equals(task.getGateStatus())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Gate decidido não pode ser reaberto pelo status da tarefa.");
    }
    if ("GATE_DECISION".equals(task.getTaskKind())
        && ("COMPLETED".equals(next) || "CANCELLED".equals(next))) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Gate deve ser encerrado pelo contrato de decisão.");
    }
    if (!task.getStatus().equals(next)
        && !ALLOWED_TRANSITIONS.contains(task.getStatus() + ":" + next)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Transição de status inválida.");
    }
    if ("COMPLETED".equals(next)) {
      ensureDeterministicCommandAudit(
          task,
          "agent-task-status-command-v1",
          Map.of(
              "taskId", task.getId(),
              "previousStatus", task.getStatus(),
              "requestedStatus", next,
              "sourceReference", Objects.toString(task.getSourceReference(), ""),
              "processActivityId", Objects.toString(task.getProcessActivityId(), "")));
      requireTerminalExecutionAudit(task, true);
    } else if ("BLOCKED".equals(next)) {
      ensurePreModelFailureAudit(task, null, null);
      applyBlockerGuidance(task, null, task.getExecutionError(), task.getResultJson());
      requireTerminalExecutionAudit(task, false);
    }
    Instant now = Instant.now(clock);
    if ("BLOCKED".equals(task.getStatus())
        && "IN_PROGRESS".equals(next)
        && AtenaPreservedStrategyRecovery.supports(task)
        && task.getResultJson() != null
        && (!AtenaPreservedStrategyRecovery.available(task, objectMapper)
            || task.getExecutionError().startsWith("AUTO_RETRY_ONCE|")
            || repository.existsNewerAttemptForCallback(
                task.getSourceReference(),
                task.getProcessDefinition().getProcessCode(),
                task.getProcessActivityId(),
                task.getId())))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "A análise paga ainda não pode ser reaproveitada com segurança. Preserve o resultado e"
              + " confira o impedimento antes de retomar.");
    if ("BLOCKED".equals(task.getStatus())
        && "IN_PROGRESS".equals(next)
        && AtenaPreservedStrategyRecovery.supports(task)
        && task.getResultJson() != null)
      AtenaPreservedStrategyRecovery.requireCurrentContext(
          task,
          taskTargetContextProvider
              .resolve(task.getSourceReference(), task.getProcessDefinition().getProcessCode())
              .orElse(null),
          processContext(task),
          objectMapper);
    if ("BLOCKED".equals(task.getStatus())
        && "IN_PROGRESS".equals(next)
        && trimToNull(task.getExecutionError()) != null
        && callbackCanReplayWithoutInference(task, true, true)
        && !task.getExecutionError().startsWith("AUTO_RETRY_ONCE|"))
      task.setExecutionError("AUTO_RETRY_ONCE|" + task.getExecutionError());
    task.setStatus(next);
    if ("IN_PROGRESS".equals(next) && task.getReceivedAt() == null) {
      task.setReceivedAt(now);
    }
    if ("COMPLETED".equals(next) && task.getDeliveredAt() == null) {
      task.setDeliveredAt(now);
    }
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
    return response(saved);
  }

  /**
   * Cancela o trabalho ainda reabrível de uma entidade encerrada e preserva o diagnóstico já
   * registrado em cada tarefa.
   */
  @Transactional
  public int cancelActiveTasksBySourceReference(String sourceReference, String reason) {
    String reference = trimToNull(sourceReference);
    if (reference == null) {
      return 0;
    }
    Instant now = Instant.now(clock);
    String normalizedReason = trimToNull(reason);
    List<AgentTask> changed =
        repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(reference).stream()
            .filter(task -> List.of("PENDING", "IN_PROGRESS", "BLOCKED").contains(task.getStatus()))
            .peek(
                task -> {
                  task.setStatus("CANCELLED");
                  if (normalizedReason != null
                      && !org.springframework.util.StringUtils.hasText(task.getExecutionError())) {
                    task.setExecutionError(normalizedReason);
                  }
                  task.setUpdatedAt(now);
                })
            .toList();
    repository.saveAll(changed);
    changed.stream()
        .filter(task -> task.getActivityInstance() != null)
        .collect(
            java.util.stream.Collectors.toMap(
                task -> task.getActivityInstance().getId(),
                task -> task,
                (first, ignored) -> first))
        .values()
        .forEach(task -> synchronizeActivityInstance(task, now));
    return changed.size();
  }

  /** Migra uma tarefa excepcional ainda não recebida para uma atividade BPM publicada. */
  @Transactional
  public AgentTaskResponse bindProcess(Long taskId, BindAgentTaskProcessRequest request) {
    AgentTask task = task(taskId);
    if (!task.isExceptional() || task.getProcessDefinition() != null) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Somente tarefa excepcional sem processo pode ser vinculada.");
    }
    if (!"PENDING".equals(task.getStatus()) || task.getReceivedAt() != null) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Somente tarefa pendente e ainda não recebida pode ser vinculada.");
    }
    CreateAgentTaskRequest bindingRequest =
        new CreateAgentTaskRequest(
            task.getAssignedAgent().getAgentKey(),
            task.getRequestedByName(),
            task.getTitle(),
            task.getDescription(),
            task.getPriority(),
            task.getSourceReference(),
            request.processDefinitionId(),
            request.processActivityId(),
            false,
            null);
    ProcessBinding binding = validateProcessBinding(bindingRequest, task.getAssignedAgent());
    Instant now = Instant.now(clock);
    task.setProcessDefinition(binding.definition());
    task.setProcessActivityId(binding.activityId());
    task.setProcessActivityName(binding.activityName());
    task.setActivityInstance(
        resolveActivityInstance(binding, task.getSourceReference(), task.getCreatedAt(), now));
    task.setExceptional(false);
    task.setExceptionReason(null);
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
    return response(saved);
  }

  /** Persiste a tarefa e fixa versões textual e de Big Idea antes de disponibilizá-la. */
  private AgentTaskResponse save(
      Agent assignee,
      Agent requester,
      String requesterType,
      String requesterName,
      String title,
      String description,
      String priority,
      String sourceReference,
      ProcessBinding binding) {
    Instant now = Instant.now(clock);
    AgentTask task = new AgentTask();
    task.setAssignedAgent(assignee);
    task.setRequestedByAgent(requester);
    task.setRequestedByType(requesterType);
    task.setRequestedByName(requesterName.trim());
    task.setTitle(title.trim());
    task.setDescription(description.trim());
    task.setPriority(priority);
    task.setStatus("PENDING");
    task.setSourceReference(trimToNull(sourceReference));
    task.setTaskKind("WORK");
    task.setProcessDefinition(binding == null ? null : binding.definition());
    task.setProcessActivityId(binding == null ? null : binding.activityId());
    task.setProcessActivityName(binding == null ? null : binding.activityName());
    task.setActivityInstance(resolveActivityInstance(binding, sourceReference, now, now));
    task.setExceptional(binding != null && binding.exceptional());
    task.setExceptionReason(binding == null ? null : binding.exceptionReason());
    task.setReceivedAt(null);
    task.setCreatedAt(now);
    task.setUpdatedAt(now);
    if (bigIdeaContext != null) bigIdeaContext.pin(task);
    AgentTask saved = repository.save(task);
    if (catalogoVivo != null) catalogoVivo.pin(saved);
    synchronizeActivityInstance(saved, now);
    return response(saved);
  }

  /** Resolve ou abre a ocorrência que agrupa as tentativas da atividade para a mesma referência. */
  private BusinessProcessActivityInstance resolveActivityInstance(
      ProcessBinding binding, String sourceReference, Instant enteredAt, Instant now) {
    if (binding == null || binding.exceptional() || binding.activityDefinition() == null)
      return null;
    if (activityInstanceRepository == null) return null;
    String reference = trimToNull(sourceReference);
    if (reference == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Tarefa regular exige referência operacional para criar a instância da atividade.");
    }
    Optional<BusinessProcessActivityInstance> latest =
        activityInstanceRepository
            .findTopByActivityDefinitionIdAndSourceReferenceOrderByOccurrenceNumberDesc(
                binding.activityDefinition().getId(), reference);
    if (latest.isPresent() && !isTerminalActivityInstance(latest.get())) {
      return latest.get();
    }
    BusinessProcessActivityInstance instance = new BusinessProcessActivityInstance();
    instance.setActivityDefinition(binding.activityDefinition());
    instance.setSourceReference(reference);
    instance.setOccurrenceNumber(latest.map(value -> value.getOccurrenceNumber() + 1).orElse(1));
    instance.setStatus("PENDING");
    instance.setEnteredAt(enteredAt);
    instance.setExitedAt(null);
    instance.setObjectiveAchieved(false);
    instance.setKnownCostUsd(null);
    instance.setCostCoverage("NOT_REPORTED");
    instance.setEvidenceQuality("DIRECT");
    instance.setCreatedAt(now);
    instance.setUpdatedAt(now);
    return activityInstanceRepository.save(instance);
  }

  /** Preserva ocorrências encerradas e abre uma nova quando a atividade for executada novamente. */
  private boolean isTerminalActivityInstance(BusinessProcessActivityInstance instance) {
    return "COMPLETED".equals(instance.getStatus()) || "CANCELLED".equals(instance.getStatus());
  }

  /**
   * Recalcula a verdade consolidada da instância a partir de todas as suas tentativas persistidas.
   */
  private void synchronizeActivityInstance(AgentTask changedTask, Instant now) {
    if (changedTask == null) return;
    BusinessProcessActivityInstance instance = changedTask.getActivityInstance();
    if (instance == null || activityInstanceRepository == null) return;
    List<AgentTask> persistedAttempts =
        repository.findByActivityInstanceIdOrderByCreatedAtAscIdAsc(instance.getId());
    List<AgentTask> attempts =
        persistedAttempts == null || persistedAttempts.isEmpty()
            ? List.of(changedTask)
            : persistedAttempts;
    List<AgentTask> currentAttempts = currentAttemptsByAgent(attempts);
    boolean inProgress =
        currentAttempts.stream().anyMatch(task -> "IN_PROGRESS".equals(task.getStatus()));
    boolean blocked = currentAttempts.stream().anyMatch(task -> "BLOCKED".equals(task.getStatus()));
    boolean pending = currentAttempts.stream().anyMatch(task -> "PENDING".equals(task.getStatus()));
    boolean completed =
        !currentAttempts.isEmpty()
            && currentAttempts.stream().allMatch(task -> "COMPLETED".equals(task.getStatus()));
    String status =
        inProgress
            ? "IN_PROGRESS"
            : blocked ? "BLOCKED" : pending ? "PENDING" : completed ? "COMPLETED" : "CANCELLED";
    instance.setStatus(status);
    instance.setEnteredAt(
        attempts.stream()
            .map(AgentTask::getCreatedAt)
            .filter(Objects::nonNull)
            .min(Instant::compareTo)
            .orElse(instance.getEnteredAt()));
    if ("COMPLETED".equals(status)) {
      instance.setObjectiveAchieved(true);
      instance.setExitedAt(
          currentAttempts.stream()
              .map(
                  task ->
                      task.getDeliveredAt() == null ? task.getUpdatedAt() : task.getDeliveredAt())
              .filter(Objects::nonNull)
              .max(Instant::compareTo)
              .orElse(now));
      instance.setObjectiveEvidenceJson(
          currentAttempts.stream()
              .filter(task -> "COMPLETED".equals(task.getStatus()))
              .map(task -> trimToNull(task.getEvidenceJson()))
              .filter(Objects::nonNull)
              .reduce((ignored, latest) -> latest)
              .orElse(null));
      instance.setBlockedReason(null);
    } else {
      instance.setObjectiveAchieved(false);
      instance.setExitedAt("CANCELLED".equals(status) ? now : null);
      instance.setObjectiveEvidenceJson(null);
      instance.setBlockedReason(
          currentAttempts.stream()
              .filter(task -> "BLOCKED".equals(task.getStatus()))
              .map(task -> trimToNull(task.getExecutionError()))
              .filter(Objects::nonNull)
              .reduce((ignored, latest) -> latest)
              .orElse(null));
    }
    BigDecimal knownCost =
        attempts.stream()
            .map(AgentTask::getEstimatedCostUsd)
            .filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO.setScale(8), BigDecimal::add);
    boolean hasKnownCost = attempts.stream().anyMatch(task -> task.getEstimatedCostUsd() != null);
    boolean completeCoverage =
        attempts.stream()
            .allMatch(
                task ->
                    "ESTIMATED".equals(task.getCostEstimationStatus())
                        || "NOT_APPLICABLE".equals(task.getCostEstimationStatus()));
    instance.setKnownCostUsd(hasKnownCost ? knownCost.setScale(8) : null);
    instance.setCostCoverage(
        completeCoverage ? "COMPLETE" : hasKnownCost ? "PARTIAL" : "NOT_REPORTED");
    if ("BACKFILLED_FROM_TASKS".equals(instance.getEvidenceQuality())) {
      instance.setEvidenceQuality("MIXED");
    }
    instance.setUpdatedAt(now);
    activityInstanceRepository.save(instance);
  }

  /** Resolve um agente ativo no catálogo pela identidade técnica estável. */
  private Agent agent(String agentKey) {
    return agentRepository
        .findByAgentKey(agentKey.trim())
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agente não encontrado."));
  }

  /** Converte a persistência em contrato público sem expor entidades JPA. */
  private AgentTaskResponse response(AgentTask task) {
    Agent requester = task.getRequestedByAgent();
    Agent assignee = task.getAssignedAgent();
    return new AgentTaskResponse(
        task.getId(),
        assignee.getId(),
        assignee.getAgentKey(),
        assignee.getNickname(),
        task.getRequestedByType(),
        requester == null ? null : requester.getId(),
        requester == null ? null : requester.getAgentKey(),
        task.getRequestedByName(),
        task.getTitle(),
        task.getDescription(),
        task.getPriority(),
        task.getStatus(),
        task.getSourceReference(),
        task.getProcessDefinition() == null ? null : task.getProcessDefinition().getId(),
        task.getProcessDefinition() == null ? null : task.getProcessDefinition().getProcessCode(),
        task.getProcessDefinition() == null ? null : task.getProcessDefinition().getVersionNumber(),
        task.getProcessActivityId(),
        task.getProcessActivityName(),
        task.isExceptional(),
        task.getExceptionReason(),
        task.getTaskKind(),
        task.getGateCode(),
        task.getGateStatus(),
        task.getGateDecisionReason(),
        task.getGateDecidedAt(),
        task.getResultJson(),
        task.getEvidenceJson(),
        task.getExecutionError(),
        failureAudit(task),
        task.getInputTokens(),
        task.getCachedInputTokens(),
        task.getOutputTokens(),
        task.getEstimatedCostUsd(),
        task.getCostEstimationStatus(),
        task.getModelUsageUpdatedAt(),
        task.getExecutionModelCode(),
        task.getExecutionMode(),
        task.getExecutionReasoningEffort(),
        task.getExecutionPrompt(),
        task.getExecutionAgentPrompt(),
        task.getExecutionActivityPrompt(),
        AgentTaskAuditView.blockerGuidance(task),
        AgentTaskAuditView.accessedUrls(task),
        AgentTaskAuditView.visualEvidence(task),
        AgentTaskResultView.section(task, "visualAudit"),
        AgentTaskResultView.section(task, "purchaseEmotion"),
        task.getReceivedAt(),
        task.getDeliveredAt(),
        task.getCreatedAt(),
        task.getUpdatedAt());
  }

  /** Reconstrói intenção, contexto, acesso, saída e erro sem depender de logs técnicos. */
  private AgentTaskFailureAuditResponse failureAudit(AgentTask task) {
    if (!"BLOCKED".equals(task.getStatus())) return null;
    List<String> missing = new ArrayList<>();
    String intendedWork = trimToNull(task.getDescription());
    if (intendedWork == null) intendedWork = trimToNull(task.getTitle());
    String sourceReference = trimToNull(task.getSourceReference());
    String evidence = trimToNull(task.getEvidenceJson());
    String error = trimToNull(task.getExecutionError());
    if (error == null) error = trimToNull(task.getGateDecisionReason());
    BusinessProcessDefinition process = task.getProcessDefinition();
    String processCode = process == null ? null : trimToNull(process.getProcessCode());
    String activityId = trimToNull(task.getProcessActivityId());
    String authorityPolicy = trimToNull(task.getAssignedAgent().getAuthorityPolicy());
    if (intendedWork == null) missing.add("trabalho pretendido");
    if (sourceReference == null) missing.add("referência da entidade");
    if (processCode == null || activityId == null) missing.add("processo e atividade");
    if (authorityPolicy == null) missing.add("limite de autoridade");
    if (error == null) missing.add("causa da falha ou bloqueio");
    AgentTaskBlockerGuidanceResponse guidance = AgentTaskAuditView.blockerGuidance(task);
    if (guidance == null || guidance.helpLinks().isEmpty()) {
      missing.add("orientação acionável com link");
    }
    if (evidence == null) {
      missing.add("evidências acessadas");
    } else if (!isValidJson(task.getId(), evidence)) {
      missing.add("evidências em JSON válido");
    }
    return new AgentTaskFailureAuditResponse(
        missing.isEmpty() ? "COMPLETE" : "PARTIAL",
        intendedWork,
        sourceReference,
        processCode,
        activityId,
        task.getProcessActivityName(),
        authorityPolicy,
        evidence,
        trimToNull(task.getResultJson()),
        error,
        guidance,
        AgentTaskAuditView.accessedUrls(task),
        List.copyOf(missing));
  }

  /** Confirma que a evidência persistida pode ser lida de forma determinística. */
  private boolean isValidJson(Long taskId, String value) {
    try {
      objectMapper.readTree(value);
      return true;
    } catch (Exception ex) {
      log.warn(
          "Evidência inválida ao reconstruir o log governado da tarefa. taskId={}", taskId, ex);
      return false;
    }
  }

  /** Bloqueia a importação quando resultado ou evidência não são JSON auditável. */
  private void requireValidJson(String value, String label) {
    if (value == null || value.isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " obrigatória.");
    }
    try {
      objectMapper.readTree(value);
    } catch (Exception ex) {
      log.error("Falha ao validar JSON de execução importada. campo={}", label, ex);
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, label + " deve ser um JSON válido.", ex);
    }
  }

  /** Resolve uma tarefa existente para mudanças auditáveis de estado ou gate. */
  private AgentTask task(Long taskId) {
    return repository
        .findById(taskId)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarefa não encontrada."));
  }

  /** Normaliza referências opcionais sem persistir texto vazio. */
  private String trimToNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  /**
   * Confirma uma versão congelada por ficha ou execução independente persistida, nunca pelo texto
   * do pedido.
   */
  private boolean pinsExistingExecution(String reference, Long processId) {
    if (trimToNull(reference) == null) return false;
    return (executionProfileContext != null && executionProfileContext.pins(reference, processId))
        || (independentExecutions != null
            && independentExecutions.existsBySourceReferenceAndProcessDefinitionId(
                reference, processId));
  }

  /** Valida atividade publicada, isola captura complementar e preserva os gates da execução. */
  private ProcessBinding validateProcessBinding(CreateAgentTaskRequest request, Agent assignee) {
    if (request.sourceReference() != null
        && request.sourceReference().endsWith("@video-proof-v1")
        && (!request.sourceReference().matches("experiment:[1-9][0-9]*@video-proof-v1")
            || request.exceptional()
            || !"technicalHomologation".equals(request.processActivityId())
            || !"customer-agent".equals(request.assignedAgentKey())))
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Captura complementar exige experimento, Psique e homologação técnica.");
    if (request.exceptional()) {
      String reason = trimToNull(request.exceptionReason());
      if (reason == null) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Tarefa excepcional exige justificativa.");
      }
      if (request.processDefinitionId() != null
          || trimToNull(request.processActivityId()) != null) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Tarefa excepcional não pode apontar para atividade regular.");
      }
      return new ProcessBinding(null, null, null, "Atividade excepcional", true, reason);
    }
    if (request.processDefinitionId() == null || trimToNull(request.processActivityId()) == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Selecione um processo publicado e uma atividade.");
    }
    BusinessProcessDefinition definition =
        processRepository
            .findById(request.processDefinitionId())
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Processo não encontrado."));
    if (request.sourceReference() != null
        && request.sourceReference().endsWith("@video-proof-v1")
        && !"pde-construction-approval".equals(definition.getProcessCode()))
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Captura complementar exige o processo de construção do PDE.");
    if (reviewProofs != null
        && "commercialIntegrityReview".equals(request.processActivityId())
        && "pde-construction-approval".equals(definition.getProcessCode())
        && reviewProofs.waitingForPriorProof(
            definition.getId(), request.sourceReference(), taskTargetContextProvider))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "O BPM está reunindo as provas da candidata para a nova revisão de Têmis.");
    if (!"PUBLISHED".equals(definition.getStatus())
        && !("RETIRED".equals(definition.getStatus())
            && pinsExistingExecution(request.sourceReference(), definition.getId()))) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "A tarefa só pode usar uma versão publicada do processo.");
    }
    if (executionProfileContext != null) {
      String profileBlocker =
          executionProfileContext.taskBlocker(
              definition.getId(),
              definition.getProcessCode(),
              request.processActivityId(),
              request.sourceReference());
      if (profileBlocker != null)
        throw new ResponseStatusException(HttpStatus.CONFLICT, profileBlocker);
    }
    try {
      JsonNode nodes = objectMapper.readTree(definition.getDiagramJson()).path("nodes");
      for (JsonNode node : nodes) {
        if (request.processActivityId().trim().equals(node.path("id").asText())
            && "TASK".equals(node.path("type").asText())) {
          String owner = node.path("owner").asText("").trim();
          if (!activityAssigneeMatches(node, owner, assignee)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "A atividade selecionada pertence a outro responsável.");
          }
          validateExecutionResourceAssignee(node, assignee);
          BusinessProcessActivityDefinition activityDefinition =
              resolveActivityDefinition(definition, node.path("id").asText());
          return new ProcessBinding(
              definition,
              activityDefinition,
              node.path("id").asText(),
              node.path("label").asText(),
              false,
              null);
        }
      }
    } catch (ResponseStatusException ex) {
      throw ex;
    } catch (Exception ex) {
      log.error(
          "Falha ao validar vínculo da tarefa ao processo. processDefinitionId={} activityId={}"
              + " agentKey={}",
          request.processDefinitionId(),
          request.processActivityId(),
          assignee.getAgentKey(),
          ex);
      throw new IllegalStateException("Não foi possível validar o processo da tarefa.", ex);
    }
    throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST, "Atividade do processo não encontrada.");
  }

  /** Exige a identidade relacional da atividade quando a nova persistência está disponível. */
  private BusinessProcessActivityDefinition resolveActivityDefinition(
      BusinessProcessDefinition process, String activityId) {
    if (activityDefinitionRepository == null) return null;
    return activityDefinitionRepository
        .findByProcessDefinitionIdAndActivityId(process.getId(), activityId)
        .orElseThrow(
            () ->
                new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A atividade publicada ainda não possui identidade operacional persistida."));
  }

  /** Reconhece o responsável do BPM pelo apelido, chave técnica ou nome funcional do agente. */
  private boolean activityOwnerMatchesAgent(String owner, Agent assignee) {
    String normalizedOwner = owner.toLowerCase(Locale.ROOT);
    String[] identities = {assignee.getNickname(), assignee.getAgentKey(), assignee.getName()};
    for (String identity : identities) {
      if (identity != null
          && !identity.isBlank()
          && normalizedOwner.contains(identity.toLowerCase(Locale.ROOT))) {
        return true;
      }
    }
    return false;
  }

  /** Prioriza as identidades técnicas dos coautores e mantém o texto legado como fallback. */
  private boolean activityAssigneeMatches(JsonNode node, String owner, Agent assignee) {
    JsonNode responsibleAgentKeys = node.path("responsibleAgentKeys");
    if (responsibleAgentKeys.isArray() && !responsibleAgentKeys.isEmpty()) {
      for (JsonNode responsibleAgentKey : responsibleAgentKeys) {
        if (assignee.getAgentKey().equals(responsibleAgentKey.asText())) return true;
      }
      return false;
    }
    return owner.isEmpty() || activityOwnerMatchesAgent(owner, assignee);
  }

  /** Impede vincular uma atividade especializada ao agente diferente do catálogo do recurso. */
  private void validateExecutionResourceAssignee(JsonNode node, Agent assignee) {
    String resourceCode = trimToNull(node.path("executionResourceCode").asText(null));
    if (resourceCode == null) return;
    BusinessProcessExecutionResource resource = requiredExecutionResource(resourceCode);
    if (!resource.getResponsibleAgentKey().equals(assignee.getAgentKey())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "O recurso especializado pertence a outro agente responsável.");
    }
  }

  /** Mantém os dados validados do vínculo antes da persistência da tarefa. */
  private record ProcessBinding(
      BusinessProcessDefinition definition,
      BusinessProcessActivityDefinition activityDefinition,
      String activityId,
      String activityName,
      boolean exceptional,
      String exceptionReason) {}

  /** Reserva atomicamente a primeira atividade liberada pelo grafo do processo. */
  @Transactional
  public Optional<AgentTaskPendingResponse> claimEligibleProcessTask(String agentKey) {
    return claimEligibleProcessTask(agentKey, null, null, null);
  }

  /** Reserva somente a atividade suportada pelo executor especializado informado. */
  @Transactional
  public Optional<AgentTaskPendingResponse> claimEligibleProcessTask(
      String agentKey, String processCode, String activityId) {
    return claimEligibleProcessTask(agentKey, processCode, activityId, null);
  }

  /** Reserva somente trabalho compatível com processo, atividade e recurso deste executor. */
  @Transactional
  public Optional<AgentTaskPendingResponse> claimEligibleProcessTask(
      String agentKey, String processCode, String activityId, String executionResourceCode) {
    return claimEligibleProcessTask(agentKey, processCode, activityId, executionResourceCode, null);
  }

  /** Exige imagem compatível e recupera reservas anteriores à auditoria sem repetir inferência. */
  @Transactional
  public Optional<AgentTaskPendingResponse> claimEligibleProcessTask(
      String agentKey,
      String processCode,
      String activityId,
      String executionResourceCode,
      String workerContract) {
    agent(agentKey);
    boolean atenaBpmQueue = AtenaBpmWorkerContract.supports(agentKey, processCode, activityId);
    boolean atenaBpmContract = atenaBpmQueue && AtenaBpmWorkerContract.accepts(workerContract);
    boolean apolloAudiovisualQueue =
        isApolloAudiovisualQueue(agentKey, processCode, activityId, executionResourceCode);
    boolean temisBpmQueue = isTemisBpmQueue(agentKey, processCode, activityId);
    boolean apolloAudiovisualContract =
        apolloAudiovisualQueue
            && validateApolloAudiovisualWorkerContract(
                agentKey, processCode, activityId, executionResourceCode, workerContract);
    boolean temisBpmContract =
        temisBpmQueue
            && validateTemisBpmWorkerContract(agentKey, processCode, activityId, workerContract);
    boolean irisRenderContract =
        IRIS_RENDER_WORKER_CONTRACT.equals(trimToNull(workerContract))
            && COMMUNICATION_AGENT_KEY.equals(agentKey.trim())
            && "creative-production-approval".equals(trimToNull(processCode))
            && "nonAudiovisual".equals(trimToNull(activityId));
    boolean psiqueDecisionReplay =
        CUSTOMER_AGENT_KEY.equals(agentKey.trim())
            && PSIQUE_DECISION_REPLAY_CONTRACT.equals(trimToNull(workerContract));
    rejectWorkerContractOutsideItsQueue(
        workerContract,
        apolloAudiovisualContract,
        temisBpmContract,
        irisRenderContract,
        atenaBpmContract,
        psiqueDecisionReplay);
    if ((apolloAudiovisualQueue && !apolloAudiovisualContract)
        || (temisBpmQueue && !temisBpmContract)
        || (atenaBpmQueue && !atenaBpmContract)) {
      return Optional.empty();
    }
    Optional<AgentTask> replayable =
        replayInterruptedCallback(
            agentKey,
            processCode,
            activityId,
            executionResourceCode,
            irisRenderContract,
            psiqueDecisionReplay);
    if (replayable.isPresent())
      return Optional.of(pendingResponse(replayable.get(), apolloAudiovisualContract));
    Optional<AgentTask> unreceivedAtena =
        recoverUnreceivedAtenaLease(
            agentKey, processCode, activityId, executionResourceCode, atenaBpmContract);
    if (unreceivedAtena.isPresent())
      return Optional.of(pendingResponse(unreceivedAtena.get(), false));
    Optional<AgentTask> orphaned =
        recoverOrphanedCustomerAgentLease(agentKey, processCode, activityId, executionResourceCode);
    if (orphaned.isPresent())
      return Optional.of(pendingResponse(orphaned.get(), apolloAudiovisualContract));
    Optional<AgentTask> orphanedDedalo =
        recoverOrphanedDedaloLease(agentKey, processCode, activityId, executionResourceCode);
    if (orphanedDedalo.isPresent())
      return Optional.of(pendingResponse(orphanedDedalo.get(), apolloAudiovisualContract));
    Optional<AgentTask> orphanedTemis =
        recoverOrphanedTemisLease(
            agentKey, processCode, activityId, executionResourceCode, temisBpmContract);
    if (orphanedTemis.isPresent())
      return Optional.of(pendingResponse(orphanedTemis.get(), apolloAudiovisualContract));
    Optional<AgentTask> deterministicResourceOrphan =
        recoverOrphanedDeterministicResourceLease(
            agentKey, processCode, activityId, executionResourceCode, apolloAudiovisualContract);
    if (deterministicResourceOrphan.isPresent())
      return Optional.of(
          pendingResponse(deterministicResourceOrphan.get(), apolloAudiovisualContract));
    Optional<AgentTask> recovered =
        recoverInterruptedCallbackOnce(
            agentKey,
            processCode,
            activityId,
            executionResourceCode,
            irisRenderContract,
            psiqueDecisionReplay);
    if (recovered.isPresent())
      return Optional.of(pendingResponse(recovered.get(), apolloAudiovisualContract));
    for (AgentTask task :
        repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            agentKey.trim(), "WORK", "PENDING")) {
      if (task.getProcessDefinition() == null
          || !matchesExecutionContract(task, processCode, activityId, executionResourceCode)
          || !predecessorsCompleted(task)
          || !preparedForClaim(task)) continue;
      Instant now = Instant.now(clock);
      task.setStatus("IN_PROGRESS");
      if (task.getReceivedAt() == null) task.setReceivedAt(now);
      task.setUpdatedAt(now);
      AgentTask saved = repository.save(task);
      synchronizeActivityInstance(saved, now);
      return Optional.of(pendingResponse(task, apolloAudiovisualContract));
    }
    return Optional.empty();
  }

  /** Valida o handshake que habilita a entrada mínima e a retomada segura de Apolo. */
  private boolean validateApolloAudiovisualWorkerContract(
      String agentKey,
      String processCode,
      String activityId,
      String executionResourceCode,
      String workerContract) {
    String normalizedContract = trimToNull(workerContract);
    if (normalizedContract == null) return false;
    boolean valid =
        APOLLO_AUDIOVISUAL_WORKER_CONTRACT.equals(normalizedContract)
            && VIDEO_MAKER_AGENT_KEY.equals(agentKey.trim())
            && APOLLO_AUDIOVISUAL_PROCESS_CODES.contains(trimToNull(processCode))
            && "audiovisual".equals(trimToNull(activityId))
            && VIDEO_MANAGEMENT_RESOURCE_CODE.equals(trimToNull(executionResourceCode));
    if (!valid) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Contrato versionado do worker incompatível com a fila solicitada.");
    }
    return true;
  }

  /** Reconhece a fila que exige handshake para impedir claims por uma imagem antiga do worker. */
  private boolean isApolloAudiovisualQueue(
      String agentKey, String processCode, String activityId, String executionResourceCode) {
    return VIDEO_MAKER_AGENT_KEY.equals(agentKey.trim())
        && APOLLO_AUDIOVISUAL_PROCESS_CODES.contains(trimToNull(processCode))
        && "audiovisual".equals(trimToNull(activityId))
        && VIDEO_MANAGEMENT_RESOURCE_CODE.equals(trimToNull(executionResourceCode));
  }

  /** Valida o handshake que habilita polling e retomada segura do BPM de Têmis. */
  private boolean validateTemisBpmWorkerContract(
      String agentKey, String processCode, String activityId, String workerContract) {
    String normalizedContract = trimToNull(workerContract);
    if (normalizedContract == null) return false;
    boolean valid =
        TEMIS_BPM_WORKER_CONTRACT.equals(normalizedContract)
            && isTemisBpmQueue(agentKey, processCode, activityId);
    if (!valid) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Contrato versionado do worker incompatível com a fila solicitada.");
    }
    return true;
  }

  /** Reconhece cada fila comercial cujo claim exige a imagem versionada de Têmis. */
  private boolean isTemisBpmQueue(String agentKey, String processCode, String activityId) {
    String normalizedProcess = trimToNull(processCode);
    String normalizedActivity = trimToNull(activityId);
    return META_AD_APPROVER_AGENT_KEY.equals(agentKey.trim())
        && normalizedProcess != null
        && normalizedActivity != null
        && TEMIS_BPM_QUEUE_CONTRACTS.contains(normalizedProcess + "|" + normalizedActivity);
  }

  /** Recusa um contrato conhecido ou desconhecido quando ele foi enviado para outra fila. */
  private void rejectWorkerContractOutsideItsQueue(
      String workerContract,
      boolean apolloAudiovisualContract,
      boolean temisBpmContract,
      boolean irisRenderContract,
      boolean atenaBpmContract,
      boolean psiqueDecisionReplay) {
    if (trimToNull(workerContract) != null
        && !apolloAudiovisualContract
        && !temisBpmContract
        && !irisRenderContract
        && !atenaBpmContract
        && !psiqueDecisionReplay) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Contrato versionado do worker incompatível com a fila solicitada.");
    }
  }

  /**
   * Reentrega uma única lease determinística de Apolo cuja resposta HTTP não chegou ao worker
   * versionado, sem liberar modelo ou provider.
   */
  private Optional<AgentTask> recoverOrphanedDeterministicResourceLease(
      String agentKey,
      String processCode,
      String activityId,
      String executionResourceCode,
      boolean apolloAudiovisualContract) {
    if (!apolloAudiovisualContract) return Optional.empty();
    Instant now = Instant.now(clock);
    List<AgentTask> inProgress =
        repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            VIDEO_MAKER_AGENT_KEY, "WORK", "IN_PROGRESS");
    if (inProgress == null) return Optional.empty();
    for (AgentTask task : inProgress) {
      if (task.getProcessDefinition() == null
          || !matchesExecutionContract(task, processCode, activityId, executionResourceCode)) {
        continue;
      }
      if (isRecoveredDeterministicResourceLease(task)) {
        if (deterministicResourceLeaseIsStale(task, now)) {
          blockExhaustedDeterministicResourceLease(task, now);
        }
        continue;
      }
      if (!canRecoverDeterministicResourceLease(task, now)) continue;
      task.setExecutionError(
          DETERMINISTIC_RESOURCE_RECOVERY_PREFIX
              + "A reserva foi persistida, mas o worker não recebeu o contrato antes da"
              + " interrupção.");
      task.setUpdatedAt(now);
      AgentTask saved = repository.save(task);
      synchronizeActivityInstance(saved, now);
      return Optional.of(saved);
    }
    return Optional.empty();
  }

  /** Confirma ausência de saída, auditoria, consumo e progresso antes da retomada de custo zero. */
  private boolean canRecoverDeterministicResourceLease(AgentTask task, Instant now) {
    if (trimToNull(task.getExecutionError()) != null
        || trimToNull(task.getResultJson()) != null
        || trimToNull(task.getEvidenceJson()) != null
        || trimToNull(task.getExecutionMode()) != null
        || trimToNull(task.getExecutionModelCode()) != null
        || trimToNull(task.getExecutionPrompt()) != null
        || task.getInputTokens() != null
        || task.getCachedInputTokens() != null
        || task.getOutputTokens() != null
        || task.getEstimatedCostUsd() != null
        || task.getModelUsageUpdatedAt() != null
        || task.getDeliveredAt() != null) {
      return false;
    }
    return deterministicResourceLeaseIsStale(task, now);
  }

  /** Reconhece a única retomada já concedida ao contrato determinístico especializado. */
  private boolean isRecoveredDeterministicResourceLease(AgentTask task) {
    return task.getExecutionError() != null
        && task.getExecutionError().startsWith(DETERMINISTIC_RESOURCE_RECOVERY_PREFIX);
  }

  /** Mede a ausência de progresso pelo instante mais recente persistido na própria lease. */
  private boolean deterministicResourceLeaseIsStale(AgentTask task, Instant now) {
    Instant lastProgress = task.getUpdatedAt() == null ? task.getReceivedAt() : task.getUpdatedAt();
    return lastProgress != null && lastProgress.plus(ORPHANED_LEASE_GRACE).isBefore(now);
  }

  /** Encerra a segunda interrupção sem oferecer uma terceira retomada ou chamar provider. */
  private void blockExhaustedDeterministicResourceLease(AgentTask task, Instant now) {
    String error =
        DETERMINISTIC_RESOURCE_EXHAUSTED_PREFIX
            + "Apolo foi interrompido novamente após a única retomada segura; nenhum modelo ou"
            + " provider foi chamado.";
    task.setExecutionError(error);
    ensurePreModelFailureAudit(task, null, null);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /**
   * Reentrega o callback já preservado cuja retomada ficou sem executor, sem repetir inferência,
   * captura visual ou consumo.
   */
  private Optional<AgentTask> replayInterruptedCallback(
      String agentKey,
      String processCode,
      String activityId,
      String executionResourceCode,
      boolean irisRenderContract,
      boolean psiqueDecisionReplay) {
    if (!CALLBACK_REPLAY_CAPABLE_AGENTS.contains(agentKey.trim())
        && !AtenaBpmWorkerContract.supports(agentKey, processCode, activityId))
      return Optional.empty();
    return repository.findReplayableClaimedCallbackCandidates(agentKey.trim()).stream()
        .filter(task -> task.getProcessDefinition() != null)
        .filter(
            task ->
                callbackCanReplayWithoutInference(task, irisRenderContract, psiqueDecisionReplay))
        .filter(
            task -> matchesExecutionContract(task, processCode, activityId, executionResourceCode))
        .findFirst();
  }

  /**
   * Reentrega uma reserva de Atena perdida no HTTP antes da auditoria obrigatória. O worker
   * serializa o consumo e só inicia o modelo após confirmar execution-audit; ausência dessa
   * auditoria após cinco minutos permite uma reentrega, nunca a repetição de uma inferência.
   */
  private Optional<AgentTask> recoverUnreceivedAtenaLease(
      String agentKey,
      String processCode,
      String activityId,
      String executionResourceCode,
      boolean compatibleWorker) {
    if (!compatibleWorker) return Optional.empty();
    Instant now = Instant.now(clock);
    for (AgentTask task :
        repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            agentKey.trim(), "WORK", "IN_PROGRESS")) {
      if (task.getProcessDefinition() == null
          || !matchesExecutionContract(task, processCode, activityId, executionResourceCode)
          || !AtenaUnreceivedLease.eligible(task, now)) continue;
      if (task.getExecutionError() != null
          && task.getExecutionError().startsWith(AtenaUnreceivedLease.RECOVERED)) {
        String error =
            "ATENA_UNRECEIVED_LEASE_EXHAUSTED|A entrega da reserva falhou novamente antes do"
                + " modelo; conferir a conexão do executor com o backend.";
        task.setExecutionError(error);
        ensurePreModelFailureAudit(task, null, null);
        applyBlockerGuidance(task, null, error, null);
        requireTerminalExecutionAudit(task, false);
        task.setStatus("BLOCKED");
      } else {
        task.setExecutionError(
            AtenaUnreceivedLease.RECOVERED
                + "Reserva reentregue sem auditoria, saída ou consumo do modelo; mesma tarefa"
                + " preservada.");
      }
      task.setUpdatedAt(now);
      AgentTask saved = repository.save(task);
      synchronizeActivityInstance(saved, now);
      log.warn(
          "Atena recuperando reserva anterior ao modelo. taskId={} sourceReference={} status={}",
          saved.getId(),
          saved.getSourceReference(),
          saved.getStatus());
      if ("IN_PROGRESS".equals(saved.getStatus())) return Optional.of(saved);
    }
    return Optional.empty();
  }

  /**
   * Reentrega uma única lease da Psique que perdeu o worker antes de produzir qualquer saída do
   * modelo. Heartbeat recente protege uma revisão ainda ativa; tarefas legadas sem telemetria só
   * podem voltar após a mesma janela de atraso prevista no cânone.
   */
  private Optional<AgentTask> recoverOrphanedCustomerAgentLease(
      String agentKey, String processCode, String activityId, String executionResourceCode) {
    if (!CUSTOMER_AGENT_KEY.equals(agentKey.trim())) return Optional.empty();
    Instant now = Instant.now(clock);
    List<AgentTask> inProgress =
        repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            CUSTOMER_AGENT_KEY, "WORK", "IN_PROGRESS");
    if (inProgress == null) return Optional.empty();
    for (AgentTask task : inProgress) {
      if (task.getProcessDefinition() == null
          || !matchesExecutionContract(task, processCode, activityId, executionResourceCode))
        continue;
      if (isRecoveredOrphan(task)) {
        if (orphanedCustomerAgentLeaseIsStale(task, now)) {
          blockExhaustedCustomerAgentLease(task, now);
        }
        continue;
      }
      if (!canRecoverOrphanedCustomerAgentLease(task, now)) continue;
      task.setExecutionError(
          ORPHANED_LEASE_RECOVERY_PREFIX
              + "A reserva não registrou processo ativo nem saída do modelo antes da interrupção.");
      task.setUpdatedAt(now);
      AgentTask saved = repository.save(task);
      synchronizeActivityInstance(saved, now);
      return Optional.of(saved);
    }
    return Optional.empty();
  }

  /** Confirma que a retomada não concorre com processo ativo, saída ou consumo já auditados. */
  private boolean canRecoverOrphanedCustomerAgentLease(AgentTask task, Instant now) {
    if (trimToNull(task.getResultJson()) != null
        || trimToNull(task.getEvidenceJson()) != null
        || task.getInputTokens() != null
        || task.getCachedInputTokens() != null
        || task.getOutputTokens() != null) return false;
    CodexAgentExecutionTelemetryService.Response telemetry =
        codexTelemetry == null
            ? null
            : codexTelemetry.get(CUSTOMER_AGENT_TELEMETRY_TYPE, task.getId());
    if (telemetry != null) {
      return telemetry.stale() && telemetry.eventCount() == 0L && telemetry.outputBytes() == 0L;
    }
    Instant lastProgress = task.getUpdatedAt() == null ? task.getReceivedAt() : task.getUpdatedAt();
    return lastProgress != null && lastProgress.plus(ORPHANED_LEASE_GRACE).isBefore(now);
  }

  /** Reconhece a tentativa automática já consumida por esta mesma tarefa. */
  private boolean isRecoveredOrphan(AgentTask task) {
    return task.getExecutionError() != null
        && task.getExecutionError().startsWith(ORPHANED_LEASE_RECOVERY_PREFIX);
  }

  /** Mede a segunda interrupção pela telemetria ou, em tarefa legada, pelo último progresso. */
  private boolean orphanedCustomerAgentLeaseIsStale(AgentTask task, Instant now) {
    CodexAgentExecutionTelemetryService.Response telemetry =
        codexTelemetry == null
            ? null
            : codexTelemetry.get(CUSTOMER_AGENT_TELEMETRY_TYPE, task.getId());
    if (telemetry != null) return telemetry.stale();
    Instant lastProgress = task.getUpdatedAt() == null ? task.getReceivedAt() : task.getUpdatedAt();
    return lastProgress != null && lastProgress.plus(ORPHANED_LEASE_GRACE).isBefore(now);
  }

  /** Encerra a segunda lease órfã com orientação auditável e sem uma terceira inferência. */
  private void blockExhaustedCustomerAgentLease(AgentTask task, Instant now) {
    String error =
        ORPHANED_LEASE_EXHAUSTED_PREFIX
            + "Psique foi interrompida novamente depois da única retomada automática; nenhuma nova"
            + " inferência foi iniciada para evitar cobrança duplicada.";
    task.setExecutionError(error);
    ensurePreModelFailureAudit(task, null, null);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Reserva uma identidade pequena; reenvio do mesmo pedido nunca cria nova tentativa. */
  @Transactional
  public Optional<com.marketinghub.agenttask.service.receipt.DedaloClaimReceipt> claimDedaloReceipt(
      String processCode, String activityId, String claimId) {
    java.util.UUID.fromString(claimId);
    var existing = repository.findByExecutionClaimId(claimId);
    if (existing.isPresent()) {
      AgentTask task = existing.get();
      if (!matchesExecutionContract(task, processCode, activityId, null))
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Reserva pertence a outro contrato.");
      return Optional.of(dedaloReceipt(task));
    }
    // Recupera somente retorno já preservado; REPLAY nunca permite claim-start.
    for (AgentTask candidate :
        repository.findReplayableClaimedCallbackCandidates(LANDING_GENERATOR_AGENT_KEY)) {
      AgentTask task = repository.findLockedById(candidate.getId()).orElseThrow();
      if (task.getExecutionClaimId() == null
          && task.getProcessDefinition() != null
          && callbackCanReplayWithoutInference(task, false, false)
          && matchesExecutionContract(task, processCode, activityId, null)) {
        task.setExecutionClaimId(claimId);
        task.setExecutionClaimPhase("REPLAY");
        task.setExecutionClaimHeartbeatAt(Instant.now(clock));
        repository.save(task);
        return Optional.of(dedaloReceipt(task));
      }
    }
    for (AgentTask task :
        repository.findPendingForClaim(LANDING_GENERATOR_AGENT_KEY, processCode, activityId)) {
      if (Boolean.FALSE.equals(task.getAssignedAgent().getAutomaticExecutionEnabled())
          || task.getProcessDefinition() == null
          || !matchesExecutionContract(task, processCode, activityId, null)
          || !predecessorsCompleted(task)
          || !preparedForClaim(task)) continue;
      Instant now = Instant.now(clock);
      task.setExecutionClaimId(claimId);
      task.setExecutionClaimPhase("CLAIMED");
      task.setExecutionClaimHeartbeatAt(now);
      task.setStatus("IN_PROGRESS");
      task.setReceivedAt(now);
      task.setUpdatedAt(now);
      repository.save(task);
      synchronizeActivityInstance(task, now);
      return Optional.of(dedaloReceipt(task));
    }
    return Optional.empty();
  }

  /** Expõe somente identidade e estado persistidos do transporte. */
  private com.marketinghub.agenttask.service.receipt.DedaloClaimReceipt dedaloReceipt(
      AgentTask task) {
    return new com.marketinghub.agenttask.service.receipt.DedaloClaimReceipt(
        task.getId(), task.getExecutionClaimId(), task.getExecutionClaimPhase(), task.getStatus());
  }

  /** Confere fencing sem autorizar uma chamada ao modelo nem alterar o estado de negócio. */
  @Transactional(readOnly = true)
  public void requireDedaloClaim(Long taskId, String claimId) {
    AgentTask task = ownedBy(LANDING_GENERATOR_AGENT_KEY, taskId);
    if (task.getExecutionClaimId() == null || !Objects.equals(task.getExecutionClaimId(), claimId))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Identidade da reserva divergente.");
  }

  /** Exige fencing quando a tarefa pertence ao protocolo novo e preserva callbacks legados. */
  @Transactional(readOnly = true)
  public void requireCallbackClaim(String agentKey, Long taskId, String claimId) {
    AgentTask task = ownedBy(agentKey, taskId);
    if (task.getExecutionClaimId() != null && !Objects.equals(task.getExecutionClaimId(), claimId))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Callback não pertence à reserva original.");
  }

  /** Recusa MODEL sem início e preserva a auditoria original também em reenvios legados. */
  @Transactional(readOnly = true)
  public void requireCallbackClaim(
      String agentKey, Long taskId, String claimId, AgentTaskExecutionAuditRequest audit) {
    requireCallbackClaim(agentKey, taskId, claimId);
    AgentTask task = ownedBy(agentKey, taskId);
    if (task.getExecutionClaimId() == null) return;
    if ("START_AUTHORIZED".equals(task.getExecutionClaimPhase())
        || "REPLAY".equals(task.getExecutionClaimPhase())) {
      if (audit == null
          || !Objects.equals(task.getExecutionMode(), audit.executionMode())
          || !Objects.equals(task.getExecutionModelCode(), audit.modelCode())
          || !Objects.equals(task.getExecutionReasoningEffort(), audit.reasoningEffort())
          || !Objects.equals(task.getExecutionPrompt(), audit.promptSent())
          || !Objects.equals(task.getExecutionAgentPrompt(), audit.agentPromptPart())
          || !Objects.equals(task.getExecutionActivityPrompt(), audit.activityPromptPart()))
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Retorno não preserva a auditoria original.");
    } else if (audit != null && "MODEL".equals(audit.executionMode())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Resultado de modelo sem início autorizado.");
    }
  }

  /** Mantém preparação e execução observáveis sem transformar heartbeat em consumo. */
  @Transactional
  public void heartbeatDedaloClaim(Long taskId, String claimId) {
    AgentTask task = repository.findLockedById(taskId).orElseThrow();
    requireDedaloClaim(taskId, claimId);
    requireClaimed(task);
    task.setExecutionClaimHeartbeatAt(Instant.now(clock));
    if ("CLAIMED".equals(task.getExecutionClaimPhase())) task.setExecutionClaimPhase("PREPARING");
    repository.save(task);
  }

  /** Autoriza o início uma única vez; resposta HTTP perdida não permite repetir a inferência. */
  @Transactional
  public void startDedaloClaim(Long taskId, String claimId, AgentTaskExecutionAuditRequest audit) {
    AgentTask task = repository.findLockedById(taskId).orElseThrow();
    requireDedaloClaim(taskId, claimId);
    requireClaimed(task);
    if (Boolean.FALSE.equals(task.getAssignedAgent().getAutomaticExecutionEnabled())
        || !predecessorsCompleted(task))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Execução pausada ou entrada não liberada; início recusado.");
    if (!Set.of("CLAIMED", "PREPARING").contains(task.getExecutionClaimPhase())
        || !"MODEL".equals(audit.executionMode()))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Início já autorizado ou contrato inválido; não repetir modelo.");
    applyExecutionAudit(task, audit);
    requireExecutionAuditShape(task, false);
    task.setExecutionClaimPhase("START_AUTHORIZED");
    task.setExecutionClaimHeartbeatAt(Instant.now(clock));
    repository.save(task);
  }

  /**
   * Reentrega uma única lease de Dédalo interrompida antes de produzir saída ou consumo auditável.
   */
  private Optional<AgentTask> recoverOrphanedDedaloLease(
      String agentKey, String processCode, String activityId, String executionResourceCode) {
    if (!LANDING_GENERATOR_AGENT_KEY.equals(agentKey.trim())) return Optional.empty();
    Instant now = Instant.now(clock);
    List<AgentTask> inProgress =
        repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            LANDING_GENERATOR_AGENT_KEY, "WORK", "IN_PROGRESS");
    if (inProgress == null) return Optional.empty();
    for (AgentTask task : inProgress) {
      if (task.getProcessDefinition() == null
          || !matchesExecutionContract(task, processCode, activityId, executionResourceCode)) {
        continue;
      }
      if (task.getExecutionClaimId() != null) {
        // Uma reserva identificada nunca é transferida nem autoriza outra inferência.
        continue;
      }
      if (isRecoveredDedaloLease(task)) {
        if (dedaloLeaseIsStale(task, now)) blockExhaustedDedaloLease(task, now);
        continue;
      }
      if (canRecoverOrphanedDedaloLease(task, now)) {
        task.setExecutionError(
            DEDALO_LEASE_RECOVERY_PREFIX
                + "A reserva perdeu o executor antes de produzir saída ou consumo auditável.");
        task.setUpdatedAt(now);
        AgentTask saved = repository.save(task);
        synchronizeActivityInstance(saved, now);
        return Optional.of(saved);
      }
      if (dedaloProducedOutputBeforeInterruption(task, now)) {
        blockDedaloLeaseWithObservedOutput(task, now);
      } else if (dedaloInvocationWithoutTelemetryIsStale(task, now)) {
        blockDedaloLeaseWithoutSufficientTelemetry(task, now);
      }
    }
    return Optional.empty();
  }

  /** Confirma ausência de resposta, consumo e telemetria de saída antes da retomada única. */
  private boolean canRecoverOrphanedDedaloLease(AgentTask task, Instant now) {
    if (trimToNull(task.getResultJson()) != null
        || trimToNull(task.getEvidenceJson()) != null
        || task.getInputTokens() != null
        || task.getCachedInputTokens() != null
        || task.getOutputTokens() != null
        || task.getEstimatedCostUsd() != null
        || task.getModelUsageUpdatedAt() != null
        || task.getDeliveredAt() != null) {
      return false;
    }
    CodexAgentExecutionTelemetryService.Response telemetry = dedaloTelemetry(task);
    if (telemetry != null) {
      return dedaloTelemetryIsStale(telemetry, now)
          && Objects.equals(telemetry.eventCount(), 0L)
          && Objects.equals(telemetry.outputBytes(), 0L)
          && telemetry.inputTokens() == null
          && telemetry.outputTokens() == null;
    }
    if (trimToNull(task.getExecutionMode()) != null
        || trimToNull(task.getExecutionModelCode()) != null
        || trimToNull(task.getExecutionPrompt()) != null) {
      return false;
    }
    return taskLeaseIsStale(task, now);
  }

  /** Reconhece a retomada automática já consumida pela mesma tarefa de Dédalo. */
  private boolean isRecoveredDedaloLease(AgentTask task) {
    return task.getExecutionError() != null
        && task.getExecutionError().startsWith(DEDALO_LEASE_RECOVERY_PREFIX);
  }

  /** Mede a interrupção por heartbeat e usa a lease somente no legado sem telemetria. */
  private boolean dedaloLeaseIsStale(AgentTask task, Instant now) {
    CodexAgentExecutionTelemetryService.Response telemetry = dedaloTelemetry(task);
    return telemetry == null ? taskLeaseIsStale(task, now) : dedaloTelemetryIsStale(telemetry, now);
  }

  /** Lê a telemetria da tarefa BPM sem confundi-la com jobs de landing do mesmo worker. */
  private CodexAgentExecutionTelemetryService.Response dedaloTelemetry(AgentTask task) {
    return codexTelemetry == null
        ? null
        : codexTelemetry.get(DEDALO_BPM_TELEMETRY_TYPE, task.getId());
  }

  /** Considera atrasado tanto processo RUNNING sem heartbeat quanto término sem callback. */
  private boolean dedaloTelemetryIsStale(
      CodexAgentExecutionTelemetryService.Response telemetry, Instant now) {
    if (telemetry.stale()) return true;
    return !"RUNNING".equals(telemetry.status())
        && telemetry.lastActivityAt() != null
        && telemetry.lastActivityAt().plus(ORPHANED_LEASE_GRACE).isBefore(now);
  }

  /** Usa o instante persistido mais recente para tarefas legadas sem heartbeat. */
  private boolean taskLeaseIsStale(AgentTask task, Instant now) {
    Instant lastProgress = task.getUpdatedAt() == null ? task.getReceivedAt() : task.getUpdatedAt();
    return lastProgress != null && lastProgress.plus(ORPHANED_LEASE_GRACE).isBefore(now);
  }

  /** Detecta saída observada que impede uma nova inferência automática com custo duplicado. */
  private boolean dedaloProducedOutputBeforeInterruption(AgentTask task, Instant now) {
    CodexAgentExecutionTelemetryService.Response telemetry = dedaloTelemetry(task);
    return telemetry != null
        && dedaloTelemetryIsStale(telemetry, now)
        && ((telemetry.eventCount() != null && telemetry.eventCount() > 0L)
            || (telemetry.outputBytes() != null && telemetry.outputBytes() > 0L)
            || telemetry.inputTokens() != null
            || telemetry.outputTokens() != null);
  }

  /** Detecta auditoria de modelo antiga cuja telemetria não permite repetir a chamada. */
  private boolean dedaloInvocationWithoutTelemetryIsStale(AgentTask task, Instant now) {
    return dedaloTelemetry(task) == null
        && "MODEL".equals(trimToNull(task.getExecutionMode()))
        && taskLeaseIsStale(task, now);
  }

  /** Bloqueia a primeira lease quando já há saída e a repetição poderia cobrar novamente. */
  private void blockDedaloLeaseWithObservedOutput(AgentTask task, Instant now) {
    String error =
        DEDALO_LEASE_EXHAUSTED_PREFIX
            + "Dédalo produziu saída antes da interrupção; nova inferência automática foi recusada"
            + " para evitar cobrança duplicada.";
    task.setExecutionError(error);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Bloqueia uma chamada auditada sem heartbeat suficiente para decidir por nova cobrança. */
  private void blockDedaloLeaseWithoutSufficientTelemetry(AgentTask task, Instant now) {
    String error =
        DEDALO_LEASE_EXHAUSTED_PREFIX
            + "A chamada de Dédalo foi auditada, mas a telemetria se perdeu; nova inferência"
            + " automática foi recusada para evitar cobrança duplicada.";
    task.setExecutionError(error);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Encerra a segunda interrupção de Dédalo sem permitir uma terceira inferência. */
  private void blockExhaustedDedaloLease(AgentTask task, Instant now) {
    String error =
        DEDALO_LEASE_EXHAUSTED_PREFIX
            + "Dédalo foi interrompido novamente após a única retomada; nova inferência automática"
            + " foi recusada para evitar cobrança duplicada.";
    task.setExecutionError(error);
    ensurePreModelFailureAudit(task, null, null);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Reentrega uma única lease de Têmis interrompida antes de qualquer saída ou consumo. */
  private Optional<AgentTask> recoverOrphanedTemisLease(
      String agentKey,
      String processCode,
      String activityId,
      String executionResourceCode,
      boolean temisBpmContract) {
    if (!temisBpmContract || !META_AD_APPROVER_AGENT_KEY.equals(agentKey.trim())) {
      return Optional.empty();
    }
    Instant now = Instant.now(clock);
    List<AgentTask> inProgress =
        repository.findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
            META_AD_APPROVER_AGENT_KEY, "WORK", "IN_PROGRESS");
    if (inProgress == null) return Optional.empty();
    for (AgentTask task : inProgress) {
      if (task.getProcessDefinition() == null
          || !matchesExecutionContract(task, processCode, activityId, executionResourceCode)) {
        continue;
      }
      if (isRecoveredTemisLease(task)) {
        if (temisLeaseIsStale(task, now)) blockExhaustedTemisLease(task, now);
        continue;
      }
      if (canRecoverOrphanedTemisLease(task, now)) {
        task.setExecutionError(
            TEMIS_LEASE_RECOVERY_PREFIX
                + "A reserva perdeu o executor antes de produzir saída ou consumo auditável.");
        task.setUpdatedAt(now);
        AgentTask saved = repository.save(task);
        synchronizeActivityInstance(saved, now);
        return Optional.of(saved);
      }
      if (temisProducedOutputBeforeInterruption(task, now)) {
        blockTemisLeaseWithObservedOutput(task, now);
      } else if (temisInvocationWithoutTelemetryIsStale(task, now)) {
        blockTemisLeaseWithoutSufficientTelemetry(task, now);
      }
    }
    return Optional.empty();
  }

  /** Confirma ausência de resposta, consumo e telemetria de saída antes da retomada de Têmis. */
  private boolean canRecoverOrphanedTemisLease(AgentTask task, Instant now) {
    if (trimToNull(task.getResultJson()) != null
        || trimToNull(task.getEvidenceJson()) != null
        || task.getInputTokens() != null
        || task.getCachedInputTokens() != null
        || task.getOutputTokens() != null
        || task.getEstimatedCostUsd() != null
        || task.getModelUsageUpdatedAt() != null
        || task.getDeliveredAt() != null) {
      return false;
    }
    CodexAgentExecutionTelemetryService.Response telemetry = temisTelemetry(task);
    if (telemetry != null) {
      return temisTelemetryIsStale(telemetry, now)
          && Objects.equals(telemetry.eventCount(), 0L)
          && Objects.equals(telemetry.outputBytes(), 0L)
          && telemetry.inputTokens() == null
          && telemetry.outputTokens() == null;
    }
    if (trimToNull(task.getExecutionMode()) != null
        || trimToNull(task.getExecutionModelCode()) != null
        || trimToNull(task.getExecutionPrompt()) != null) {
      return false;
    }
    return taskLeaseIsStale(task, now);
  }

  /** Reconhece a retomada automática já consumida pela mesma tarefa de Têmis. */
  private boolean isRecoveredTemisLease(AgentTask task) {
    return task.getExecutionError() != null
        && task.getExecutionError().startsWith(TEMIS_LEASE_RECOVERY_PREFIX);
  }

  /** Mede a interrupção por heartbeat e usa a lease somente no legado sem telemetria. */
  private boolean temisLeaseIsStale(AgentTask task, Instant now) {
    CodexAgentExecutionTelemetryService.Response telemetry = temisTelemetry(task);
    return telemetry == null ? taskLeaseIsStale(task, now) : temisTelemetryIsStale(telemetry, now);
  }

  /** Lê a telemetria BPM de Têmis sem confundi-la com revisões de criativos. */
  private CodexAgentExecutionTelemetryService.Response temisTelemetry(AgentTask task) {
    return codexTelemetry == null
        ? null
        : codexTelemetry.get(TEMIS_BPM_TELEMETRY_TYPE, task.getId());
  }

  /** Considera atrasado tanto processo sem heartbeat quanto término sem callback. */
  private boolean temisTelemetryIsStale(
      CodexAgentExecutionTelemetryService.Response telemetry, Instant now) {
    if (telemetry.stale()) return true;
    return !"RUNNING".equals(telemetry.status())
        && telemetry.lastActivityAt() != null
        && telemetry.lastActivityAt().plus(ORPHANED_LEASE_GRACE).isBefore(now);
  }

  /** Detecta saída observada que torna insegura uma nova inferência comercial. */
  private boolean temisProducedOutputBeforeInterruption(AgentTask task, Instant now) {
    CodexAgentExecutionTelemetryService.Response telemetry = temisTelemetry(task);
    return telemetry != null
        && temisTelemetryIsStale(telemetry, now)
        && ((telemetry.eventCount() != null && telemetry.eventCount() > 0L)
            || (telemetry.outputBytes() != null && telemetry.outputBytes() > 0L)
            || telemetry.inputTokens() != null
            || telemetry.outputTokens() != null);
  }

  /** Detecta auditoria de modelo antiga cuja telemetria não autoriza repetir o custo. */
  private boolean temisInvocationWithoutTelemetryIsStale(AgentTask task, Instant now) {
    return temisTelemetry(task) == null
        && "MODEL".equals(trimToNull(task.getExecutionMode()))
        && taskLeaseIsStale(task, now);
  }

  /** Bloqueia Têmis quando a execução interrompida já produziu saída observável. */
  private void blockTemisLeaseWithObservedOutput(AgentTask task, Instant now) {
    String error =
        TEMIS_LEASE_EXHAUSTED_PREFIX
            + "Têmis produziu saída antes da interrupção; nova inferência automática foi recusada"
            + " para evitar cobrança duplicada.";
    task.setExecutionError(error);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Bloqueia uma chamada de Têmis auditada sem heartbeat suficiente para repetir o modelo. */
  private void blockTemisLeaseWithoutSufficientTelemetry(AgentTask task, Instant now) {
    String error =
        TEMIS_LEASE_EXHAUSTED_PREFIX
            + "A chamada de Têmis foi auditada, mas a telemetria se perdeu; nova inferência"
            + " automática foi recusada para evitar cobrança duplicada.";
    task.setExecutionError(error);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Encerra a segunda interrupção de Têmis sem permitir uma terceira inferência. */
  private void blockExhaustedTemisLease(AgentTask task, Instant now) {
    String error =
        TEMIS_LEASE_EXHAUSTED_PREFIX
            + "Têmis foi interrompida novamente após a única retomada; nova inferência automática"
            + " foi recusada para evitar cobrança duplicada.";
    task.setExecutionError(error);
    ensurePreModelFailureAudit(task, null, null);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Reserva idempotentemente a tarefa exata já correlacionada por outro contrato do backend. */
  @Transactional
  public AgentTaskPendingResponse claimLinkedProcessTask(String agentKey, Long taskId) {
    agent(agentKey);
    AgentTask linkedTask = task(taskId);
    if (!linkedTask.getAssignedAgent().getAgentKey().equals(agentKey.trim())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tarefa pertence a outro agente.");
    }
    if (linkedTask.getProcessDefinition() == null) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Tarefa correlacionada não pertence a um processo publicado.");
    }
    if ("IN_PROGRESS".equals(linkedTask.getStatus())) {
      if (linkedTask.getReceivedAt() == null) {
        Instant now = Instant.now(clock);
        linkedTask.setReceivedAt(now);
        linkedTask.setUpdatedAt(now);
        AgentTask saved = repository.save(linkedTask);
        synchronizeActivityInstance(saved, now);
        return pendingResponse(saved);
      }
      return pendingResponse(linkedTask);
    }
    if (!"PENDING".equals(linkedTask.getStatus())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Tarefa correlacionada não está disponível para reserva.");
    }
    if (!predecessorsCompleted(linkedTask)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "As atividades predecessoras ainda não foram concluídas.");
    }
    if (!preparedForClaim(linkedTask)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, linkedTask.getBlockerAction());
    }
    Instant now = Instant.now(clock);
    linkedTask.setStatus("IN_PROGRESS");
    if (linkedTask.getReceivedAt() == null) linkedTask.setReceivedAt(now);
    linkedTask.setUpdatedAt(now);
    AgentTask saved = repository.save(linkedTask);
    synchronizeActivityInstance(saved, now);
    return pendingResponse(saved);
  }

  /**
   * Persiste a auditoria disponível de uma execução correlacionada sem inventar tier, custo ou
   * raciocínio ausente.
   */
  @Transactional
  public void recordClaimedProcessTaskExecutionAudit(
      String agentKey,
      Long taskId,
      String modelCode,
      String reasoningEffort,
      String promptSent,
      String agentPromptPart,
      String activityPromptPart,
      Long inputTokens,
      Long cachedInputTokens,
      Long outputTokens,
      Boolean modelInvocation) {
    AgentTask task = claimedBy(agentKey, taskId);
    String normalizedModel = trimToNull(modelCode);
    String normalizedReasoning = trimToNull(reasoningEffort);
    String normalizedPrompt = trimToNull(promptSent) == null ? null : promptSent;
    if (Boolean.TRUE.equals(modelInvocation)) {
      task.setExecutionMode("MODEL");
    } else if (Boolean.FALSE.equals(modelInvocation)) {
      task.setExecutionMode("DETERMINISTIC");
      normalizedReasoning = "NOT_APPLICABLE";
    }
    if (normalizedModel != null) task.setExecutionModelCode(normalizedModel);
    if (normalizedReasoning != null) task.setExecutionReasoningEffort(normalizedReasoning);
    if (normalizedPrompt != null) task.setExecutionPrompt(normalizedPrompt);
    if (Boolean.TRUE.equals(modelInvocation)) {
      task.setExecutionAgentPrompt(agentPromptPart);
      task.setExecutionActivityPrompt(activityPromptPart);
    } else if (Boolean.FALSE.equals(modelInvocation) && normalizedPrompt != null) {
      task.setExecutionAgentPrompt(null);
      task.setExecutionActivityPrompt(normalizedPrompt);
    }

    boolean anyTokenReported =
        inputTokens != null || cachedInputTokens != null || outputTokens != null;
    boolean everyTokenReported =
        inputTokens != null && cachedInputTokens != null && outputTokens != null;
    if (anyTokenReported && !everyTokenReported) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "A auditoria exige todos os contadores de tokens.");
    }
    if (everyTokenReported
        && (inputTokens < 0
            || cachedInputTokens < 0
            || outputTokens < 0
            || cachedInputTokens > inputTokens)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Contadores de tokens inválidos na execução correlacionada.");
    }

    Instant now = Instant.now(clock);
    if (Boolean.FALSE.equals(modelInvocation)) {
      task.setInputTokens(0L);
      task.setCachedInputTokens(0L);
      task.setOutputTokens(0L);
      task.setEstimatedCostUsd(BigDecimal.ZERO.setScale(8));
      task.setCostEstimationStatus("NOT_APPLICABLE");
      task.setModelUsageUpdatedAt(now);
    } else if (everyTokenReported) {
      task.setInputTokens(inputTokens);
      task.setCachedInputTokens(cachedInputTokens);
      task.setOutputTokens(outputTokens);
      task.setEstimatedCostUsd(null);
      task.setCostEstimationStatus("PRICING_UNAVAILABLE");
      task.setModelUsageUpdatedAt(now);
    }
    if (modelInvocation != null) requireExecutionAuditShape(task, false);
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Persiste o envelope tipado antes ou depois da chamada sem encerrar a tarefa. */
  @Transactional
  public void recordClaimedProcessTaskExecutionAudit(
      String agentKey, Long taskId, AgentTaskExecutionAuditRequest audit) {
    AgentTask task = claimedBy(agentKey, taskId);
    if (task.getExecutionClaimId() != null
        && (!"DETERMINISTIC".equals(audit.executionMode())
            || Set.of("START_AUTHORIZED", "REPLAY").contains(task.getExecutionClaimPhase())))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Reserva identificada exige autorização única de início.");
    if (task.getExecutionClaimId() != null) task.setExecutionClaimPhase("DETERMINISTIC");
    applyExecutionAudit(task, audit);
    requireExecutionAuditShape(task, false);
    Instant now = Instant.now(clock);
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Impede que um prompt especializado reserve atividade de outro processo ou responsabilidade. */
  private boolean matchesExecutionContract(
      AgentTask task,
      String expectedProcessCode,
      String expectedActivityId,
      String expectedExecutionResourceCode) {
    String actualResourceCode = activityExecutionResourceCode(task);
    boolean resourceMatches =
        expectedExecutionResourceCode == null || expectedExecutionResourceCode.isBlank()
            ? actualResourceCode == null
            : expectedExecutionResourceCode.trim().equals(actualResourceCode);
    return (expectedProcessCode == null
            || expectedProcessCode.isBlank()
            || expectedProcessCode.trim().equals(task.getProcessDefinition().getProcessCode()))
        && (expectedActivityId == null
            || expectedActivityId.isBlank()
            || expectedActivityId.trim().equals(task.getProcessActivityId()))
        && resourceMatches;
  }

  /**
   * Retoma uma única vez falhas candidatas filtradas no banco, preservando contrato e limite de
   * tentativa por classe técnica sem reler os prompts de todos os bloqueios funcionais.
   */
  private Optional<AgentTask> recoverInterruptedCallbackOnce(
      String agentKey,
      String processCode,
      String activityId,
      String executionResourceCode,
      boolean irisRenderContract,
      boolean psiqueDecisionReplay) {
    if (!CALLBACK_REPLAY_CAPABLE_AGENTS.contains(agentKey.trim())) return Optional.empty();
    return repository.findRetryableCallbackCandidates(agentKey.trim()).stream()
        .filter(task -> task.getProcessDefinition() != null)
        .filter(
            task ->
                callbackCanReplayWithoutInference(task, irisRenderContract, psiqueDecisionReplay))
        .filter(
            task -> matchesExecutionContract(task, processCode, activityId, executionResourceCode))
        .filter(
            task ->
                isRetryableCallbackFailure(task.getExecutionError())
                    || delegatedRenderPlan(task) != null
                    || canRecoverFrozenCycleVisualAuthority(task))
        .findFirst()
        .map(
            task -> {
              Instant now = Instant.now(clock);
              markFrozenCycleVisualAuthorityRecovery(task);
              task.setStatus("IN_PROGRESS");
              task.setExecutionError("AUTO_RETRY_ONCE|" + task.getExecutionError());
              task.setUpdatedAt(now);
              AgentTask saved = repository.save(task);
              synchronizeActivityInstance(saved, now);
              return saved;
            });
  }

  /**
   * Recupera uma vez o PNG recusado pelo leitor legado, somente com a autoridade privada atual
   * íntegra.
   */
  private boolean canRecoverFrozenCycleVisualAuthority(AgentTask task) {
    String error = task.getExecutionError();
    if (!"BLOCKED".equals(task.getStatus())
        || error == null
        || !error.startsWith("AUTO_RETRY_MATERIALIZATION_ONCE|")
        || !error.contains("409 Conflict")
        || !error.contains(
            "A autorização visual congelada da tarefa não corresponde à prova aprovada.")
        || task.getResultJson() == null
        || task.getEvidenceJson() == null) return false;
    try {
      var audit = objectMapper.readTree(task.getEvidenceJson());
      var previous = audit.path("delegatedRenderingRecovery");
      var result = objectMapper.readTree(task.getResultJson());
      if (audit.has("frozenCycleVisualAuthorityRecovery")
          || !"IRIS_DELEGATED_RENDER_RECOVERY_V1".equals(previous.path("contractVersion").asText())
          || previous.path("originalTaskId").asLong() != task.getId()
          || previous.path("modelInvoked").asBoolean(true)
          || !previous.path("incrementalModelCostUsd").isNumber()
          || previous.path("incrementalModelCostUsd").asDouble(-1) != 0
          || !"READY_FOR_RENDER".equals(result.path("executionStatus").asText())
          || !task.getSourceReference().equals(result.path("sourceReference").asText()))
        return false;
      var frozen = audit.path("communicationInputReference");
      String url =
          FrozenCreativeVisualAuthorization.privateCycleTarget(frozen, task.getSourceReference());
      if (url == null) return false;
      var current =
          communicationMaterializationContextProvider
              .resolve(task.getSourceReference())
              .map(value -> objectMapper.<JsonNode>valueToTree(value))
              .orElse(null);
      return current != null
          && url.equals(
              FrozenCreativeVisualAuthorization.privateCycleTarget(
                  current, task.getSourceReference()))
          && frozen.path("prototypeVersion").equals(current.path("prototypeVersion"))
          && frozen.path("gateInstanceId").asLong() == current.path("gateInstanceId").asLong()
          && frozen
              .path("marketStrategicContract")
              .path("contentHash")
              .asText()
              .matches("[0-9a-f]{64}")
          && frozen
              .path("marketStrategicContract")
              .path("contentHash")
              .equals(current.path("marketStrategicContract").path("contentHash"))
          && frozen
              .path("marketStrategicContract")
              .path("contentHash")
              .equals(result.path("strategicContractReference").path("contentHash"));
    } catch (Exception ex) {
      log.error(
          "Recuperação da autorização visual privada recusada. taskId={} sourceReference={}",
          task.getId(),
          task.getSourceReference(),
          ex);
      return false;
    }
  }

  /** Persiste a tentativa específica antes do upload, preservando custo e impedindo novo loop. */
  private void markFrozenCycleVisualAuthorityRecovery(AgentTask task) {
    if (!canRecoverFrozenCycleVisualAuthority(task)) return;
    try {
      ObjectNode evidence = (ObjectNode) objectMapper.readTree(task.getEvidenceJson());
      evidence
          .putObject("frozenCycleVisualAuthorityRecovery")
          .put("contractVersion", "IRIS_FROZEN_CYCLE_VISUAL_AUTHORITY_RECOVERY_V1")
          .put("originalTaskId", task.getId())
          .put("recoveredAt", Instant.now(clock).toString())
          .put("previousError", task.getExecutionError())
          .put("modelInvoked", false)
          .put("incrementalModelCostUsd", 0)
          .put("attempt", 1);
      task.setEvidenceJson(evidence.toString());
    } catch (Exception ex) {
      log.error(
          "Falha ao registrar a recuperação da autorização visual. taskId={} sourceReference={}",
          task.getId(),
          task.getSourceReference(),
          ex);
      throw new IllegalStateException("Auditoria da recuperação visual inválida.", ex);
    }
  }

  /**
   * Autoriza retomada automática somente quando o executor sabe reaplicar a saída preservada sem
   * chamar o modelo; Psique V2 também recupera ajustes/bloqueios e Íris somente refaz a
   * materialização não audiovisual. Especificações prontas exigem o worker compatível para permitir
   * publicação gradual sem expor o estado novo ao executor anterior. Atena exige retomada explícita
   * validada e não participa da busca automática de bloqueios recuperáveis.
   */
  private boolean callbackCanReplayWithoutInference(
      AgentTask task, boolean irisRenderContract, boolean psiqueDecisionReplay) {
    if (trimToNull(task.getResultJson()) == null || trimToNull(task.getEvidenceJson()) == null) {
      return false;
    }
    String agentKey = task.getAssignedAgent().getAgentKey();
    if (AtenaPreservedStrategyRecovery.supports(task))
      return AtenaPreservedStrategyRecovery.available(task, objectMapper);
    if (LANDING_GENERATOR_AGENT_KEY.equals(agentKey)) return true;
    if (COMMUNICATION_AGENT_KEY.equals(agentKey)) {
      try {
        return task.getProcessDefinition() != null
            && "creative-production-approval".equals(task.getProcessDefinition().getProcessCode())
            && "nonAudiovisual".equals(task.getProcessActivityId())
            && ("COMPLETED"
                    .equals(
                        objectMapper
                            .readTree(task.getResultJson())
                            .path("executionStatus")
                            .asText())
                || (irisRenderContract
                    && ("READY_FOR_RENDER"
                            .equals(
                                objectMapper
                                    .readTree(task.getResultJson())
                                    .path("executionStatus")
                                    .asText())
                        || delegatedRenderPlan(task) != null)));
      } catch (Exception ex) {
        log.error(
            "Saída preservada de Íris ilegível; materialização automática recusada. taskId={}"
                + " agentKey={}",
            task.getId(),
            agentKey,
            ex);
        return false;
      }
    }
    if (!CUSTOMER_AGENT_KEY.equals(agentKey)) return false;
    try {
      String decision = objectMapper.readTree(task.getResultJson()).path("decision").asText();
      return "APPROVED".equals(decision)
          || (psiqueDecisionReplay && Set.of("ADJUST", "BLOCKED").contains(decision));
    } catch (Exception ex) {
      log.error(
          "Callback preservado ilegível; retomada automática recusada. taskId={} agentKey={}",
          task.getId(),
          agentKey,
          ex);
      return false;
    }
  }

  /** Distingue indisponibilidade transitória do backend de falha funcional do agente. */
  private boolean isRetryableCallbackFailure(String error) {
    return error != null
        && !error.startsWith("AUTO_RETRY_ONCE|")
        && !error.startsWith("AUTO_RETRY_CALLBACK_ONCE|")
        && !error.startsWith("AUTO_RETRY_MATERIALIZATION_ONCE|")
        && (error.startsWith("500 :")
            || error.contains("Internal Server Error")
            || error.contains("HTML integral alterou o destino protegido do checkout")
            || error.contains("A tarefa não possui uma URL visual congelada e auditável."));
  }

  /** Reexpõe a lease ativa ao mesmo executor para permitir retomada após interrupção. */
  @Transactional(readOnly = true)
  public AgentTaskPendingResponse claimedProcessTask(String agentKey, Long taskId) {
    return pendingResponse(claimedBy(agentKey, taskId));
  }

  /** Entrega tarefa, pesquisa do executor e versão textual fixada para atividades migradas. */
  private AgentTaskPendingResponse pendingResponse(AgentTask task) {
    return pendingResponse(task, false);
  }

  /** Entrega o alvo necessário e revalida o contexto antes de expor uma recuperação de Atena. */
  private AgentTaskPendingResponse pendingResponse(AgentTask task, boolean targetOnly) {
    BusinessProcessDefinition process = task.getProcessDefinition();
    boolean complement = reviewProofs != null && reviewProofs.supports(task);
    JsonNode work =
        complement ? reviewProofs.read(task.getReviewEvidenceInputJson()) : objectMapper.nullNode();
    String source = complement ? work.path("sourceReference").asText() : task.getSourceReference();
    AgentTaskTargetResponse taskTarget =
        taskTargetContextProvider
            .resolve(source, complement ? "pde-construction-approval" : process.getProcessCode())
            .orElse(null);
    if (targetOnly && apolloAudiovisualTaskTargetProjector != null) {
      taskTarget = apolloAudiovisualTaskTargetProjector.project(task, taskTarget);
    }
    if (!targetOnly && creativeFinalVideoEvidence != null)
      taskTarget = creativeFinalVideoEvidence.project(task, taskTarget);
    if (bigIdeaContext != null) taskTarget = bigIdeaContext.project(task, taskTarget);
    if (complement) {
      if (taskTarget == null
          || taskTarget.productId() == null
          || taskTarget.productId() != work.path("productId").asLong(-1)
          || !work.path("prototypeVersion").asText().equals(taskTarget.experienceVersion())
          || taskTarget.pdeContext() == null
          || taskTarget.pdeContext().at("/lineage/learningCycleId").asLong(-1)
              != work.path("cycleId").asLong())
        throw new IllegalArgumentException(
            "A candidata do complemento diverge da execução que solicitou a prova.");
      taskTarget = taskTarget.withEvidence("reviewEvidenceWork", work);
    } else if (reviewProofs != null && taskTarget != null) {
      var supplement = reviewProofs.before(task);
      if (supplement.isPresent()
          && Objects.equals(taskTarget.productId(), supplement.get().path("productId").asLong())
          && Objects.equals(
              taskTarget.experienceVersion(), supplement.get().path("prototypeVersion").asText()))
        taskTarget = taskTarget.withEvidence("reviewEvidenceSupplement", supplement.get());
    }
    String processContextJson =
        complement ? work.toString() : targetOnly ? null : processContext(task);
    if (AtenaPreservedStrategyRecovery.supports(task) && retryCallbackPayloadAvailable(task))
      AtenaPreservedStrategyRecovery.requireCurrentContext(
          task, taskTarget, processContextJson, objectMapper);
    return new AgentTaskPendingResponse(
        task.getId(),
        task.getAssignedAgent().getAgentKey(),
        process.getProcessCode(),
        process.getVersionNumber(),
        task.getProcessActivityId(),
        task.getProcessActivityName(),
        task.getTitle(),
        task.getDescription(),
        source,
        task.getReceivedAt(),
        executionResource(task),
        taskTarget,
        processContextJson,
        targetOnly || researchIntelligenceService == null
            ? null
            : researchIntelligenceService.selectForAgentTask(
                task.getAssignedAgent().getAgentKey(),
                process.getProcessCode(),
                task.getProcessActivityId(),
                task.getTitle(),
                task.getDescription(),
                task.getSourceReference(),
                processContextJson,
                String.valueOf(taskTarget)),
        targetOnly || catalogoVivo == null ? null : catalogoVivo.prompt(task),
        retryResultJson(task),
        retryEvidenceJson(task));
  }

  /** Executa uma única preparação especializada e persiste a espera sem consumir o executor. */
  private boolean preparedForClaim(AgentTask task) {
    List<AgentTaskClaimPreparationHook> matched =
        claimPreparationHooks.stream().filter(hook -> hook.supports(task)).toList();
    if (matched.size() > 1) {
      throw new IllegalStateException("Mais de uma preparação governa a reserva da mesma tarefa.");
    }
    if (matched.isEmpty()) return true;
    AgentTaskClaimPreparationHook.Preparation preparation = matched.getFirst().prepare(task);
    if (preparation.ready()) {
      if (task.getBlockerCategory() != null || task.getBlockerAction() != null) {
        clearBlockerGuidance(task);
        task.setUpdatedAt(Instant.now(clock));
        repository.save(task);
      }
      return true;
    }
    String category = normalizedUpper(preparation.blockerCategory());
    String reason = trimToNull(preparation.reason());
    if (!BLOCKER_CATEGORIES.contains(category) || reason == null) {
      throw new IllegalStateException("A preparação bloqueada não informou orientação válida.");
    }
    if (!Objects.equals(task.getBlockerCategory(), category)
        || !Objects.equals(task.getBlockerAction(), reason)) {
      applyBlockerGuidance(
          task,
          new AgentTaskBlockerGuidanceRequest(category, reason, defaultHelpLinks(task)),
          null,
          null);
      task.setUpdatedAt(Instant.now(clock));
      repository.save(task);
    }
    return false;
  }

  /** Reentrega a saída auditada ou o plano privado técnico, sem repetir a inferência original. */
  private String retryResultJson(AgentTask task) {
    if (!retryCallbackPayloadAvailable(task)) return null;
    JsonNode plan = delegatedRenderPlan(task);
    return plan == null ? task.getResultJson() : plan.toString();
  }

  /**
   * Preserva o parecer bruto e identifica a transferência técnica sem custo adicional de modelo.
   */
  private String retryEvidenceJson(AgentTask task) {
    if (!retryCallbackPayloadAvailable(task)) return null;
    if (delegatedRenderPlan(task) == null) return task.getEvidenceJson();
    try {
      ObjectNode evidence = (ObjectNode) objectMapper.readTree(task.getEvidenceJson());
      evidence.put("rawModelResponse", task.getResultJson());
      evidence
          .putObject("delegatedRenderingRecovery")
          .put("contractVersion", "IRIS_DELEGATED_RENDER_RECOVERY_V1")
          .put("originalTaskId", task.getId())
          .put("previousExecutionStatus", "BLOCKED")
          .put("technicalErrorCode", "MODEL_NAMESPACE_DENIED")
          .put("modelInvoked", false)
          .put("incrementalModelCostUsd", 0);
      return evidence.toString();
    } catch (Exception ex) {
      log.error(
          "Falha ao preservar auditoria da renderização delegada. taskId={} sourceReference={}",
          task.getId(),
          task.getSourceReference(),
          ex);
      throw new IllegalStateException("Auditoria da especificação preservada inválida.", ex);
    }
  }

  /** Confere o contexto atual antes de recuperar a especificação privada impedida pelo shell. */
  private JsonNode delegatedRenderPlan(AgentTask task) {
    if (task.getAssignedAgent() == null
        || !COMMUNICATION_AGENT_KEY.equals(task.getAssignedAgent().getAgentKey())
        || task.getResultJson() == null
        || !task.getResultJson().contains(IrisRenderPlanRecovery.NAMESPACE_DENIED)) return null;
    try {
      return communicationMaterializationContextProvider
          .resolve(task.getSourceReference())
          .map(
              current -> {
                try {
                  return IrisRenderPlanRecovery.pendingPlan(
                      task, objectMapper.valueToTree(current), objectMapper);
                } catch (java.io.IOException ex) {
                  throw new java.io.UncheckedIOException(ex);
                }
              })
          .orElse(null);
    } catch (Exception ex) {
      log.error(
          "Plano privado não pôde ser recuperado sem inferência. taskId={} sourceReference={}",
          task.getId(),
          task.getSourceReference(),
          ex);
      return null;
    }
  }

  /** Confirma que a retomada automática preserva um parecer e sua prova completos. */
  private boolean retryCallbackPayloadAvailable(AgentTask task) {
    return task.getExecutionError() != null
        && task.getExecutionError().startsWith("AUTO_RETRY_ONCE|")
        && trimToNull(task.getResultJson()) != null
        && trimToNull(task.getEvidenceJson()) != null;
  }

  /** Resolve o recurso exigido pela atividade e entrega instruções oficiais ao executor correto. */
  private AgentTaskExecutionResourceResponse executionResource(AgentTask task) {
    String resourceCode = activityExecutionResourceCode(task);
    if (resourceCode == null) return null;
    BusinessProcessExecutionResource resource = requiredExecutionResource(resourceCode);
    if (!resource.getResponsibleAgentKey().equals(task.getAssignedAgent().getAgentKey())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "O recurso especializado não pertence ao agente responsável pela tarefa.");
    }
    return new AgentTaskExecutionResourceResponse(
        resource.getResourceCode(),
        resource.getName(),
        resource.getResourceType(),
        resource.getExecutorReference(),
        resource.getUsageInstructions());
  }

  /** Lê da versão imutável do processo o código de recurso da atividade vinculada. */
  private String activityExecutionResourceCode(AgentTask task) {
    try {
      JsonNode nodes =
          objectMapper.readTree(task.getProcessDefinition().getDiagramJson()).path("nodes");
      for (JsonNode node : nodes) {
        if (task.getProcessActivityId().equals(node.path("id").asText())) {
          return trimToNull(node.path("executionResourceCode").asText(null));
        }
      }
      return null;
    } catch (Exception ex) {
      log.error(
          "Falha ao ler recurso da atividade. taskId={} processDefinitionId={} activityId={}",
          task.getId(),
          task.getProcessDefinition().getId(),
          task.getProcessActivityId(),
          ex);
      throw new IllegalStateException(
          "Não foi possível ler o recurso especializado da atividade.", ex);
    }
  }

  /** Exige recurso ativo para impedir execução silenciosa por container ausente ou aposentado. */
  private BusinessProcessExecutionResource requiredExecutionResource(String resourceCode) {
    if (executionResourceRepository == null) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "O catálogo de recursos especializados não está disponível.");
    }
    return executionResourceRepository
        .findByResourceCodeAndActiveTrue(resourceCode)
        .orElseThrow(
            () ->
                new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O recurso especializado da atividade não está disponível."));
  }

  /**
   * Consolida resultados vigentes por responsável e atividade, ficha e fontes comerciais; preserva
   * histórico na auditoria, inclui fontes adotadas pelo ciclo exato e evita repassar bloqueios
   * superados ou conclusões invalidadas; separa aceites compatíveis de artefatos históricos
   * pendentes.
   */
  private String processContext(AgentTask task) {
    try {
      var continuity =
          versionContinuity == null
              ? objectMapper.nullNode()
              : versionContinuity.revalidationContext(
                  task.getSourceReference(), task.getProcessDefinition().getId());
      java.util.Set<Long> reusedTaskIds =
          continuity.isNull()
              ? java.util.Set.of()
              : versionContinuity.reusedTasks(
                  task.getSourceReference(), task.getProcessDefinition().getId());
      List<AgentTask> processTasks = new java.util.ArrayList<>(processContextTasks(task));
      if (!reusedTaskIds.isEmpty()) processTasks.addAll(repository.findAllById(reusedTaskIds));
      boolean prototypeCorrection = isPdePrototypeCorrection(task);
      List<AgentTask> currentOutcomes =
          AgentTaskContextSelector.currentOutcomes(processTasks, task.getSourceReference());
      List<Map<String, Object>> completedActivities =
          currentOutcomes.stream()
              .filter(sibling -> "COMPLETED".equals(sibling.getStatus()))
              .filter(
                  sibling ->
                      continuity.isNull()
                          || reusedTaskIds.contains(sibling.getId())
                          || (sibling.getProcessDefinition() != null
                              && Objects.equals(
                                  task.getProcessDefinition().getId(),
                                  sibling.getProcessDefinition().getId())))
              .map(this::agentActivityContext)
              .toList();
      List<Map<String, Object>> blockedActivities =
          currentOutcomes.stream()
              .filter(sibling -> "BLOCKED".equals(sibling.getStatus()))
              .filter(sibling -> !prototypeCorrection || !isPdePrototypeCorrection(sibling))
              .map(this::blockedActivityContext)
              .toList();
      List<Map<String, Object>> completedHumanActivities = completedHumanActivities(task);
      Map<String, Object> context = new java.util.LinkedHashMap<>();
      context.put("handoffContractVersion", "AGENT_HANDOFF_CONTEXT_V1");
      if (versionContinuity != null) {
        context.put("versionContinuity", continuity);
        if (!continuity.isNull())
          context.put(
              "historicalContinuityArtifacts",
              repository
                  .findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
                      continuity.path("binding").path("sourceProcessId").asLong(),
                      task.getSourceReference())
                  .stream()
                  .map(this::agentActivityContext)
                  .toList());
      }
      if (modelingContext != null)
        context.put(
            "referenceModeling",
            modelingContext.snapshot(task.getSourceReference(), task.getCreatedAt()));
      if (bigIdeaContext != null) context.put("productBigIdea", bigIdeaContext.snapshot(task));
      context.put("completedActivities", completedActivities);
      if (opalaCommercialContext != null
          && com.marketinghub.opala.commercial.v1.service.OpalaCommercialContext.CODE.equals(
              task.getProcessDefinition().getProcessCode())) {
        context.put("opalaCommercial", opalaCommercialContext.snapshot(task.getSourceReference()));
      }
      if (quartzoCommercialContext != null
          && com.marketinghub.quartzo.commercial.v1.service.QuartzoCommercialContext.CODE.equals(
              task.getProcessDefinition().getProcessCode())) {
        context.put(
            "quartzoCommercial", quartzoCommercialContext.snapshot(task.getSourceReference()));
      }
      if (safiraCommercialContext != null
          && com.marketinghub.safira.commercial.v1.service.SafiraCommercialContext.CODE.equals(
              task.getProcessDefinition().getProcessCode())) {
        context.put(
            "safiraCommercial", safiraCommercialContext.snapshot(task.getSourceReference()));
      }
      context.put("completedHumanActivities", completedHumanActivities);
      context.put("blockedActivities", blockedActivities);
      if (executionProfileContext != null) {
        executionProfileContext
            .taskContext(task.getSourceReference())
            .ifPresent(profile -> context.put("productExecutionProfile", profile));
      }
      if ("pde-construction-approval".equals(task.getProcessDefinition().getProcessCode())
          && task.getProcessDefinition().getVersionNumber() != null
          && task.getProcessDefinition().getVersionNumber() >= 7) {
        context.put(
            "validationPolicy",
            Map.of(
                "contractVersion",
                "PDE_AGENT_VALIDATION_POLICY_V1",
                "mode",
                "AGENT_VALIDATION",
                "humanReadingsRequired",
                false,
                "humanEvidenceClaimed",
                false,
                "commercialEvidenceClaimed",
                false,
                "canonicalReference",
                "docs/canonical/pde-validacao-multiagente-canon.v1.md",
                "requiredSequence",
                List.of(
                    "technicalHomologation",
                    "psiqueAdherent",
                    "psiqueRecovery",
                    "psiqueSafety",
                    "commercialIntegrityReview")));
      }
      if (learningCycleTaskContext != null) {
        learningCycleTaskContext
            .resolve(task.getSourceReference(), task.getCreatedAt())
            .ifPresent(
                value -> {
                  context.put("learningSalesCycle", value);
                  if (modelingContext != null) {
                    var modeling =
                        modelingContext.forLearningCycle(
                            ((Number) value.get("cycleId")).longValue(),
                            ((Number) value.get("productId")).longValue(),
                            task.getCreatedAt());
                    if (!modeling.isNull()) context.put("referenceModeling", modeling);
                  }
                });
      }
      if (prototypeCorrection) {
        context.put(
            "correctionAttempts",
            processTasks.stream()
                .filter(this::isPdePrototypeCorrection)
                .filter(sibling -> "BLOCKED".equals(sibling.getStatus()))
                .sorted(java.util.Comparator.comparing(AgentTask::getId))
                .map(this::blockedActivityContext)
                .toList());
      }
      marketStrategicContextProvider
          .resolve(task.getSourceReference())
          .ifPresent(contract -> context.put("marketStrategicContract", contract));
      if ("communication-director".equals(task.getAssignedAgent().getAgentKey())) {
        communicationMaterializationContextProvider
            .resolve(task.getSourceReference())
            .ifPresent(
                contract -> {
                  context.put("communicationMaterializationContext", contract);
                  if (java.util.Set.of(
                          "LEARNING_CYCLE_PRIVATE", "PRODUCT_PRIVATE", "INITIAL_EXPERIMENT_PRIVATE")
                      .contains(contract.getOrDefault("mode", ""))) {
                    context.put(
                        "marketStrategicContract",
                        contract.getOrDefault(
                            "marketStrategicContract", Map.of("availability", "MISSING")));
                  }
                });
      }
      return objectMapper.writeValueAsString(context);
    } catch (Exception ex) {
      log.error(
          "Falha ao consolidar contexto do processo. taskId={} processDefinitionId={}"
              + " sourceReference={}",
          task.getId(),
          task.getProcessDefinition().getId(),
          task.getSourceReference(),
          ex);
      throw new IllegalStateException("Não foi possível consolidar o contexto do processo", ex);
    }
  }

  /** Amplia o contexto entre versões somente para a correção oficial do protótipo PDE. */
  private List<AgentTask> processContextTasks(AgentTask task) {
    if (!isPdePrototypeCorrection(task)) {
      return repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
          task.getProcessDefinition().getId(), task.getSourceReference());
    }
    return repository
        .findBySourceReferenceOrderByCreatedAtAscIdAsc(task.getSourceReference())
        .stream()
        .filter(candidate -> candidate.getProcessDefinition() != null)
        .filter(
            candidate ->
                task.getProcessDefinition()
                    .getProcessCode()
                    .equals(candidate.getProcessDefinition().getProcessCode()))
        .toList();
  }

  /** Identifica o retrabalho PDE cujo histórico não substitui o parecer independente de origem. */
  private boolean isPdePrototypeCorrection(AgentTask task) {
    return task.getProcessDefinition() != null
        && "pde-construction-approval".equals(task.getProcessDefinition().getProcessCode())
        && "prototypeCorrection".equals(task.getProcessActivityId());
  }

  /** Entrega resultado e prova vigentes com identidade rastreável, sem reescrever sua auditoria. */
  private Map<String, Object> agentActivityContext(AgentTask sibling) {
    Map<String, Object> context = activityContextIdentity(sibling);
    context.put("result", readOptionalJson(sibling.getResultJson(), "resultado", sibling.getId()));
    context.put(
        "evidence", readOptionalJson(sibling.getEvidenceJson(), "evidência", sibling.getId()));
    context.put(
        "deliveredAt",
        sibling.getDeliveredAt() == null ? null : sibling.getDeliveredAt().toString());
    return context;
  }

  /** Converte um bloqueio em causa, ação e evidência estruturadas para a tarefa de correção. */
  private Map<String, Object> blockedActivityContext(AgentTask sibling) {
    Map<String, Object> context = activityContextIdentity(sibling);
    context.put("category", sibling.getBlockerCategory());
    context.put("recommendedAction", sibling.getBlockerAction());
    context.put("error", sibling.getExecutionError());
    context.put("result", readOptionalJson(sibling.getResultJson(), "resultado", sibling.getId()));
    context.put(
        "evidence", readOptionalJson(sibling.getEvidenceJson(), "evidência", sibling.getId()));
    context.put(
        "blockedAt", sibling.getUpdatedAt() == null ? null : sibling.getUpdatedAt().toString());
    return context;
  }

  /** Identifica origem, versão do processo e estado sem confundi-los com aprovação do artefato. */
  private Map<String, Object> activityContextIdentity(AgentTask sibling) {
    Map<String, Object> context = new LinkedHashMap<>();
    context.put("taskId", sibling.getId());
    context.put("agentKey", sibling.getAssignedAgent().getAgentKey());
    context.put("activityId", sibling.getProcessActivityId());
    context.put("activityName", sibling.getProcessActivityName());
    context.put("status", sibling.getStatus());
    context.put("sourceReference", sibling.getSourceReference());
    context.put("processDefinitionId", sibling.getProcessDefinition().getId());
    context.put("processCode", sibling.getProcessDefinition().getProcessCode());
    context.put("processVersion", sibling.getProcessDefinition().getVersionNumber());
    return context;
  }

  /** Lista decisões humanas concluídas para os agentes posteriores avaliarem fatos persistidos. */
  private List<Map<String, Object>> completedHumanActivities(AgentTask task) {
    if (activityInstanceRepository == null) return List.of();
    Map<String, BusinessProcessActivityInstance> latest = new LinkedHashMap<>();
    activityInstanceRepository
        .findAllByActivityDefinitionProcessDefinitionIdAndSourceReferenceOrderByActivityDefinitionIdAscOccurrenceNumberAsc(
            task.getProcessDefinition().getId(), task.getSourceReference())
        .stream()
        .filter(instance -> "COMPLETED".equals(instance.getStatus()))
        .filter(BusinessProcessActivityInstance::isObjectiveAchieved)
        .filter(instance -> instance.getActivityDefinition() != null)
        .filter(
            instance ->
                instance.getActivityDefinition().getOwnerName() != null
                    && "operador humano"
                        .equalsIgnoreCase(instance.getActivityDefinition().getOwnerName().trim()))
        .forEach(
            instance ->
                latest.merge(
                    instance.getActivityDefinition().getActivityId(),
                    instance,
                    (current, replacement) ->
                        replacement.getOccurrenceNumber() >= current.getOccurrenceNumber()
                            ? replacement
                            : current));
    return latest.values().stream()
        .sorted(java.util.Comparator.comparing(BusinessProcessActivityInstance::getId))
        .map(this::humanActivityContext)
        .toList();
  }

  /** Converte uma decisão humana concluída em evidência própria para o contexto do processo. */
  private Map<String, Object> humanActivityContext(BusinessProcessActivityInstance instance) {
    Map<String, Object> context = new LinkedHashMap<>();
    context.put("activityInstanceId", instance.getId());
    context.put("activityId", instance.getActivityDefinition().getActivityId());
    context.put("activityName", instance.getActivityDefinition().getName());
    context.put(
        "objectiveEvidence",
        readOptionalJson(
            instance.getObjectiveEvidenceJson(), "evidência humana", instance.getId()));
    context.put(
        "exitedAt", instance.getExitedAt() == null ? null : instance.getExitedAt().toString());
    return context;
  }

  /** Lê JSON opcional preservando objeto nulo e falhando com contexto quando estiver corrompido. */
  private JsonNode readOptionalJson(String raw, String label, Long entityId) {
    if (raw == null || raw.isBlank()) return objectMapper.nullNode();
    try {
      return objectMapper.readTree(raw);
    } catch (Exception ex) {
      log.error("Falha ao ler {} do contexto BPM. entityId={}", label, entityId, ex);
      throw new IllegalStateException("JSON inválido no contexto BPM: " + label + ".", ex);
    }
  }

  /**
   * Conclui trabalho ou recupera retorno original após lease perdida, sem duplicar efeitos e
   * consumo. Recusa semântica preserva o envelope e bloqueia a atividade em transação confirmada. A
   * retomada de Atena exige os bytes originais e mantém sua auditoria anterior.
   */
  @Transactional(noRollbackFor = AgentTaskResultRejectedException.class)
  public void completeClaimedProcessTask(
      String agentKey, Long taskId, CompleteAgentTaskRequest request) {
    AgentTask task = lockedForCallback(agentKey, taskId);
    if (completedCallbackReplay(task, request)) return;
    if (terminalCallbackRecorded(
        task,
        "COMPLETED",
        request.resultJson(),
        request.evidenceJson(),
        null,
        request.executionAudit())) return;
    boolean recovery = rejectedOriginalCallback(task, request);
    if (recovery) {
      requireNoNewerCallbackAttempt(task);
    } else {
      requireClaimedOrOriginalDedaloCallback(task, request.executionAudit(), true);
    }
    AtenaPreservedStrategyRecovery.requireOriginal(task, request, objectMapper);
    if (audioReviews != null) audioReviews.validateCompletion(task, request.resultJson());
    Instant now = Instant.now(clock);
    task.setResultJson(request.resultJson());
    task.setEvidenceJson(request.evidenceJson());
    if (!recovery) {
      applyExecutionAudit(task, request.executionAudit());
      applyModelUsage(task, request.modelUsages());
    }
    requireTerminalExecutionAudit(task, true);
    task.setExecutionError(null);
    clearBlockerGuidance(task);
    AgentTaskCompletionHook.CompletionDisposition disposition;
    try {
      if (reviewProofs != null) reviewProofs.validateReview(task);
      disposition = applyCompletionHooks(task, request);
    } catch (AgentTaskResultRejectedException ex) {
      log.warn(
          "Resultado recusado e preservado para recuperação. taskId={} sourceReference={}",
          taskId,
          task.getSourceReference(),
          ex);
      task.setExecutionError(ex.getMessage());
      applyBlockerGuidance(
          task,
          new AgentTaskBlockerGuidanceRequest(
              "TECHNICAL_FAILURE",
              AgentTaskResultView.businessReason(ex.getMessage()),
              defaultHelpLinks(task)),
          ex.getMessage(),
          request.resultJson());
      task.setStatus("BLOCKED");
      task.setUpdatedAt(now);
      repository.save(task);
      synchronizeActivityInstance(task, now);
      throw ex;
    }
    if (AgentTaskCompletionHook.CompletionDisposition.DEFERRED.equals(disposition)) {
      task.setUpdatedAt(now);
      AgentTask saved = repository.save(task);
      synchronizeActivityInstance(saved, now);
      return;
    }
    task.setStatus("COMPLETED");
    if (task.getDeliveredAt() == null) task.setDeliveredAt(now);
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Reconhece exclusivamente o envelope recusado já persistido, conservando seu consumo. */
  private boolean rejectedOriginalCallback(AgentTask task, CompleteAgentTaskRequest request) {
    return task.getExecutionError() != null
        && task.getExecutionError().startsWith(AgentTaskResultRejectedException.CODE + "|")
        && terminalCallbackRecorded(
            task,
            "BLOCKED",
            request.resultJson(),
            request.evidenceJson(),
            task.getExecutionError(),
            request.executionAudit());
  }

  /** Impede que recuperar retorno antigo substitua uma tentativa posterior da mesma atividade. */
  private void requireNoNewerCallbackAttempt(AgentTask task) {
    if (repository.existsNewerAttemptForCallback(
        task.getSourceReference(),
        task.getProcessDefinition().getProcessCode(),
        task.getProcessActivityId(),
        task.getId()))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Uma tentativa posterior governa a atividade; preservar o retorno histórico.");
  }

  /**
   * Revalida somente o retorno original recusado, sem inferência, edição ou nova contabilização.
   */
  @Transactional(noRollbackFor = AgentTaskResultRejectedException.class)
  public void replayRejectedResult(Long taskId) {
    AgentTask task =
        repository
            .findLockedById(taskId)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarefa não encontrada"));
    if ("landing-generator".equals(task.getAssignedAgent().getAgentKey())
        && "COMPLETED".equals(task.getStatus())
        && trimToNull(task.getResultJson()) != null
        && trimToNull(task.getEvidenceJson()) != null) return;
    if (!"landing-generator".equals(task.getAssignedAgent().getAgentKey())
        || !"BLOCKED".equals(task.getStatus())
        || task.getExecutionError() == null
        || !task.getExecutionError().startsWith(AgentTaskResultRejectedException.CODE + "|"))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Não há retorno recusado disponível para recuperação.");
    var audit =
        new AgentTaskExecutionAuditRequest(
            task.getExecutionMode(),
            task.getExecutionModelCode(),
            task.getExecutionReasoningEffort(),
            task.getExecutionPrompt(),
            task.getExecutionAgentPrompt(),
            task.getExecutionActivityPrompt(),
            AgentTaskAuditView.accessedUrls(task).stream()
                .map(
                    link ->
                        new AgentTaskAccessedUrlRequest(
                            link.url(), link.label(), link.accessMethod(), link.accessedAt()))
                .toList());
    completeClaimedProcessTask(
        task.getAssignedAgent().getAgentKey(),
        taskId,
        new CompleteAgentTaskRequest(task.getResultJson(), task.getEvidenceJson(), null, audit));
  }

  /** Consulta recibo de aceite sem reservar trabalho nem modificar a execução. */
  @Transactional(readOnly = true)
  public com.marketinghub.agenttask.service.receipt.AgentTaskResultReceipt resultReceipt(
      String agentKey, Long taskId) {
    AgentTask task = ownedBy(agentKey, taskId);
    return new com.marketinghub.agenttask.service.receipt.AgentTaskResultReceipt(
        taskId,
        task.getStatus(),
        callbackHash(task.getResultJson()),
        callbackHash(task.getEvidenceJson()));
  }

  /** Identifica bytes UTF-8 originais sem normalizar ou reserializar o parecer. */
  private String callbackHash(String value) {
    if (value == null) return null;
    try {
      return java.util.HexFormat.of()
          .formatHex(
              java.security.MessageDigest.getInstance("SHA-256")
                  .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException ex) {
      log.error("Falha ao identificar callback preservado", ex);
      throw new IllegalStateException("SHA-256 indisponível", ex);
    }
  }

  /** Reconhece o reenvio exato e remove uma orientação de bloqueio superada sem repetir efeitos. */
  private boolean completedCallbackReplay(AgentTask task, CompleteAgentTaskRequest request) {
    boolean exactReplay =
        "COMPLETED".equals(task.getStatus())
            && Objects.equals(task.getResultJson(), request.resultJson())
            && Objects.equals(task.getEvidenceJson(), request.evidenceJson());
    if (!exactReplay) return false;
    if (hasBlockerGuidance(task)) {
      clearBlockerGuidance(task);
      task.setUpdatedAt(Instant.now(clock));
      repository.save(task);
    }
    return true;
  }

  /** Informa se a tarefa ainda expõe uma orientação incompatível com sua conclusão. */
  private boolean hasBlockerGuidance(AgentTask task) {
    return trimToNull(task.getBlockerCategory()) != null
        || trimToNull(task.getBlockerAction()) != null
        || task.getAuditLinks().stream()
            .anyMatch(link -> "BLOCKER_HELP".equals(link.getLinkType()));
  }

  /** Executa no máximo um efeito especializado antes da mudança final de status. */
  private AgentTaskCompletionHook.CompletionDisposition applyCompletionHooks(
      AgentTask task, CompleteAgentTaskRequest request) {
    List<AgentTaskCompletionHook> matched =
        completionHooks.stream().filter(hook -> hook.supports(task)).toList();
    if (matched.size() > 1) {
      throw new IllegalStateException("Mais de um handler governa a conclusão da mesma tarefa.");
    }
    return matched.isEmpty()
        ? AgentTaskCompletionHook.CompletionDisposition.COMPLETE
        : matched.getFirst().apply(task, request);
  }

  /** Retorna a identidade persistida do responsável por uma tarefa BPM. */
  @Transactional(readOnly = true)
  public String assignedAgentKey(Long taskId) {
    return repository
        .findById(taskId)
        .map(task -> task.getAssignedAgent().getAgentKey())
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarefa não encontrada"));
  }

  /** Conclui uma materialização cuja aprovação técnica assíncrona foi persistida. */
  @Transactional
  public void completeDeferredProcessTask(
      String agentKey, Long taskId, String technicalEvidenceJson) {
    AgentTask task = claimedBy(agentKey, taskId);
    Instant now = Instant.now(clock);
    requireTerminalExecutionAudit(task, true);
    task.setEvidenceJson(mergeEvidence(task.getEvidenceJson(), technicalEvidenceJson));
    task.setExecutionError(null);
    clearBlockerGuidance(task);
    task.setStatus("COMPLETED");
    task.setDeliveredAt(now);
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Bloqueia uma materialização quando o gate técnico assíncrono rejeita o artefato. */
  @Transactional
  public void failDeferredProcessTask(
      String agentKey, Long taskId, String error, String technicalEvidenceJson) {
    AgentTask task = claimedBy(agentKey, taskId);
    Instant now = Instant.now(clock);
    task.setEvidenceJson(mergeEvidence(task.getEvidenceJson(), technicalEvidenceJson));
    task.setExecutionError(error);
    ensurePreModelFailureAudit(task, null, null);
    applyBlockerGuidance(task, null, error, null);
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Separa a evidência de materialização do parecer técnico posterior. */
  private String mergeEvidence(String materializationEvidenceJson, String technicalEvidenceJson) {
    try {
      Map<String, Object> evidence = new java.util.LinkedHashMap<>();
      evidence.put(
          "materialization",
          materializationEvidenceJson == null
              ? null
              : objectMapper.readTree(materializationEvidenceJson));
      evidence.put(
          "technicalGate",
          technicalEvidenceJson == null ? null : objectMapper.readTree(technicalEvidenceJson));
      return objectMapper.writeValueAsString(evidence);
    } catch (Exception ex) {
      log.error(
          "Falha ao consolidar evidências de gate assíncrono. taskEvidencePresent={}"
              + " technicalEvidencePresent={}",
          materializationEvidenceJson != null,
          technicalEvidenceJson != null,
          ex);
      throw new IllegalArgumentException(
          "Evidência do gate assíncrono não contém JSON válido.", ex);
    }
  }

  /**
   * Preserva falha e consumo e reconhece recusa repetida da recuperação sem substituir auditoria.
   */
  @Transactional
  public void failClaimedProcessTask(String agentKey, Long taskId, FailAgentTaskRequest request) {
    AgentTask task = lockedForCallback(agentKey, taskId);
    request = AtenaPreservedStrategyRecovery.preserveFailure(task, request);
    if (AtenaPreservedStrategyRecovery.repeatedFailure(task, request)) return;
    if (recordCancelledFailure(task, request)) return;
    if (terminalCallbackRecorded(
        task,
        "BLOCKED",
        request.resultJson(),
        request.evidenceJson(),
        request.error(),
        request.executionAudit())) return;
    requireClaimedOrOriginalDedaloCallback(task, request.executionAudit(), false);
    task.setExecutionError(request.error());
    task.setResultJson(request.resultJson());
    task.setEvidenceJson(request.evidenceJson());
    applyExecutionAudit(task, request.executionAudit());
    applyModelUsage(task, request.modelUsages());
    ensurePreModelFailureAudit(task, request.resultJson(), request.modelUsages());
    var guidance = request.blockerGuidance();
    if (guidance != null && "MISSING_EVIDENCE".equals(guidance.category())) {
      var output = readOptionalJson(request.resultJson(), "resultado", task.getId());
      if (reviewProofs != null
          && reviewProofs.declaredRoute(task).isPresent()
          && output != null
          && "BLOCKED".equals(output.path("decision").asText())
          && "EVIDENCE_SUPPLEMENT".equals(output.path("remediationKind").asText())
          && !output.path("evidenceGaps").isEmpty()) {
        guidance =
            new AgentTaskBlockerGuidanceRequest(
                "MISSING_EVIDENCE",
                "O BPM encaminhará os critérios pendentes de "
                    + output.path("prototypeVersion").asText()
                    + " aos agentes e devolverá as provas a Têmis.",
                List.of(
                    new AgentTaskHelpLinkRequest(
                        "Acompanhar complemento da revisão #" + task.getId(),
                        "/agent-tasks?sourceReference=pde-review-evidence%3A" + task.getId())));
      } else {
        guidance =
            PdeReviewEvidenceDelegation.route(
                task, output, guidance, this::createOperationalDelegationIfAbsent);
      }
    }
    applyBlockerGuidance(task, guidance, request.error(), request.resultJson());
    requireTerminalExecutionAudit(task, false);
    task.setStatus("BLOCKED");
    Instant now = Instant.now(clock);
    task.setUpdatedAt(now);
    AgentTask saved = repository.save(task);
    synchronizeActivityInstance(saved, now);
  }

  /** Encaminha uma resposta histórica rejeitada pelo contrato sem reexecutar o modelo. */
  @Transactional
  public Optional<String> routePreservedPdeReviewEvidence(
      Long processId, Long productId, String reference) {
    var tasks =
        repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            processId, reference);
    var latest =
        tasks.stream()
            .filter(task -> "commercialIntegrityReview".equals(task.getProcessActivityId()))
            .max(java.util.Comparator.comparing(AgentTask::getId))
            .flatMap(task -> repository.findLockedById(task.getId()));
    if (latest.isEmpty()) return Optional.empty();
    AgentTask review = latest.orElseThrow();
    if (!"BLOCKED".equals(review.getStatus())
        || !"TECHNICAL_FAILURE".equals(review.getBlockerCategory())
        || review.getExecutionError() == null
        || !review
            .getExecutionError()
            .endsWith("Resposta de Têmis reprovada pelo contrato funcional."))
      return Optional.empty();
    JsonNode result =
        readOptionalJson(review.getResultJson(), "parecer preservado", review.getId());
    if (result.path("productId").asLong(-1) != productId) return Optional.empty();
    String version = result.path("prototypeVersion").asText();
    if (pdeOperationalControlEvidence != null
        && pdeOperationalControlEvidence
            .resolve(result.path("productSlug").asText(), version)
            .filter(
                report ->
                    com.marketinghub.product.service.agentvalidation.PdeReviewEvidenceReevaluation
                        .isNewerMatch(report, review, productId, reference))
            .isPresent()) return Optional.empty();
    var technical =
        tasks.stream()
            .filter(task -> "technicalHomologation".equals(task.getProcessActivityId()))
            .filter(task -> "COMPLETED".equals(task.getStatus()))
            .max(java.util.Comparator.comparing(AgentTask::getId));
    if (technical.isEmpty()) return Optional.empty();
    var technicalTask = technical.orElseThrow();
    if (technicalTask.getId() >= review.getId()) return Optional.empty();
    var recovered = legacyEvidenceReport(review, result, technicalTask, tasks);
    if (recovered == null) return Optional.empty();
    var guidance =
        new AgentTaskBlockerGuidanceRequest(
            "MISSING_EVIDENCE",
            "Têmis precisa das provas complementares da mesma candidata antes de revisar novamente.",
            defaultHelpLinks(review));
    var routed =
        PdeReviewEvidenceDelegation.route(
            review, recovered, guidance, this::createOperationalDelegationIfAbsent);
    return routed == guidance ? Optional.empty() : Optional.of(routed.recommendedAction());
  }

  /**
   * Reconstitui apenas o contrato legado identificado, usando os pareceres aceitos da mesma matriz.
   */
  JsonNode legacyEvidenceReport(
      AgentTask review, JsonNode result, AgentTask technicalTask, List<AgentTask> tasks) {
    if (!"TECHNICAL_FAILURE".equals(review.getBlockerCategory())
        || review.getExecutionError() == null
        || !review
            .getExecutionError()
            .endsWith("Resposta de Têmis reprovada pelo contrato funcional.")) return null;
    String version = result.path("prototypeVersion").asText();
    var technicalResult =
        readOptionalJson(technicalTask.getResultJson(), "homologação", technicalTask.getId());
    var specialties =
        tasks.stream()
            .filter(
                task ->
                    List.of("psiqueAdherent", "psiqueRecovery")
                        .contains(task.getProcessActivityId()))
            .filter(
                task ->
                    "COMPLETED".equals(task.getStatus())
                        && task.getId() > technicalTask.getId()
                        && task.getId() < review.getId())
            .map(task -> reviewedKitSpecialty(task, version))
            .flatMap(Optional::stream)
            .collect(java.util.stream.Collectors.toSet());
    return PdeReviewEvidenceDelegation.recoverLegacyKitReport(result, technicalResult, specialties);
  }

  /** Lê o escopo executado no prompt congelado dos pareceres anteriores ao vínculo explícito. */
  private Optional<String> reviewedKitSpecialty(AgentTask task, String version) {
    var review = readOptionalJson(task.getResultJson(), "parecer de Psique", task.getId());
    if (!"APPROVED".equals(review.path("decision").asText())
        || !version.equals(review.path("prototypeVersion").asText())
        || review.path("visualQuality").path("assessments").isEmpty()
        || task.getExecutionPrompt() == null) return Optional.empty();
    String marker = "\"agentScenarioExecution\":";
    String prompt = task.getExecutionPrompt();
    int index = prompt.indexOf(marker);
    if (index < 0) return Optional.empty();
    try {
      var scope = objectMapper.readTree(prompt.substring(index + marker.length()));
      if (!version.equals(scope.path("prototypeVersion").asText())
          || !task.getSourceReference().equals(scope.path("sourceReference").asText())
          || scope.path("scenarios").size() != 1) return Optional.empty();
      var scenario = scope.path("scenarios").get(0);
      if (!scenario.path("scenarioCode").equals(review.path("scenarioCode")))
        return Optional.empty();
      var ids = new java.util.HashSet<Long>();
      scenario.path("screenshotEvidenceIds").forEach(id -> ids.add(id.asLong(-1)));
      for (var assessment : review.path("visualQuality").path("assessments"))
        if (!ids.contains(assessment.path("evidenceId").asLong(-2))) return Optional.empty();
      return Optional.of(scenario.path("visualReferences").path("profileCode").asText())
          .filter(code -> !code.isBlank());
    } catch (java.io.IOException ex) {
      log.warn(
          "Não foi possível recuperar o escopo visual do parecer histórico #{}", task.getId(), ex);
      return Optional.empty();
    }
  }

  /** Confirma falha tardia auditada mantendo o cancelamento e sem executar efeitos do processo. */
  private boolean recordCancelledFailure(AgentTask task, FailAgentTaskRequest request) {
    if (!"CANCELLED".equals(task.getStatus())) return false;
    boolean samePayload =
        Objects.equals(task.getExecutionError(), request.error())
            && Objects.equals(task.getResultJson(), request.resultJson())
            && Objects.equals(task.getEvidenceJson(), request.evidenceJson());
    if (samePayload
        && ((request.executionAudit() == null && "NOT_STARTED".equals(task.getExecutionMode()))
            || terminalCallbackRecorded(
                task,
                "CANCELLED",
                request.resultJson(),
                request.evidenceJson(),
                request.error(),
                request.executionAudit()))) return true;
    if (trimToNull(task.getExecutionError()) != null
        || trimToNull(task.getResultJson()) != null
        || trimToNull(task.getEvidenceJson()) != null) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Tarefa cancelada já preserva outro retorno; sua auditoria não pode ser substituída.");
    }
    task.setExecutionError(request.error());
    task.setResultJson(request.resultJson());
    task.setEvidenceJson(request.evidenceJson());
    applyExecutionAudit(task, request.executionAudit());
    applyModelUsage(task, request.modelUsages());
    ensurePreModelFailureAudit(task, request.resultJson(), request.modelUsages());
    requireTerminalExecutionAudit(task, false);
    task.setUpdatedAt(Instant.now(clock));
    repository.save(task);
    return true;
  }

  /** Acumula tokens reais e custo estimado sem permitir que o executor escolha as tarifas. */
  private void applyModelUsage(AgentTask task, List<AgentTaskModelUsageRequest> usages) {
    if (usages == null) return;
    Instant now = Instant.now(clock);
    if (usages.isEmpty()) {
      if ("MODEL".equals(task.getExecutionMode())) {
        return;
      }
      if (task.getInputTokens() == null) {
        task.setInputTokens(0L);
        task.setCachedInputTokens(0L);
        task.setOutputTokens(0L);
        task.setEstimatedCostUsd(BigDecimal.ZERO.setScale(8));
        task.setCostEstimationStatus("NOT_APPLICABLE");
        task.setModelUsageUpdatedAt(now);
      }
      return;
    }
    long input = task.getInputTokens() == null ? 0 : task.getInputTokens();
    long cached = task.getCachedInputTokens() == null ? 0 : task.getCachedInputTokens();
    long output = task.getOutputTokens() == null ? 0 : task.getOutputTokens();
    BigDecimal knownCost =
        task.getEstimatedCostUsd() == null
            ? BigDecimal.ZERO.setScale(8)
            : task.getEstimatedCostUsd();
    boolean hasKnownCost = task.getEstimatedCostUsd() != null;
    boolean missingPrice =
        "PRICING_UNAVAILABLE".equals(task.getCostEstimationStatus())
            || "PARTIALLY_ESTIMATED".equals(task.getCostEstimationStatus());
    for (AgentTaskModelUsageRequest usage : usages) {
      validateModelUsage(usage);
      input = Math.addExact(input, usage.inputTokens());
      cached = Math.addExact(cached, usage.cachedInputTokens());
      output = Math.addExact(output, usage.outputTokens());
      Optional<BigDecimal> estimated =
          pricingService == null
              ? Optional.empty()
              : pricingService.estimateTaskCost(
                  usage.modelCode(),
                  usage.serviceTier(),
                  usage.inputTokens(),
                  usage.cachedInputTokens(),
                  usage.outputTokens());
      if (estimated.isPresent()) {
        knownCost = knownCost.add(estimated.get());
        hasKnownCost = true;
      } else {
        missingPrice = true;
      }
    }
    task.setInputTokens(input);
    task.setCachedInputTokens(cached);
    task.setOutputTokens(output);
    task.setEstimatedCostUsd(hasKnownCost ? knownCost.setScale(8) : null);
    task.setCostEstimationStatus(
        missingPrice
            ? (hasKnownCost ? "PARTIALLY_ESTIMATED" : "PRICING_UNAVAILABLE")
            : "ESTIMATED");
    task.setModelUsageUpdatedAt(now);
  }

  /** Preserva modo, modelo, esforço, partes do prompt integral e URLs acessadas na tentativa. */
  private void applyExecutionAudit(AgentTask task, AgentTaskExecutionAuditRequest audit) {
    if (audit == null) return;
    String mode = normalizedUpper(audit.executionMode());
    if (!EXECUTION_MODES.contains(mode)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Modo de execução inválido.");
    }
    task.setExecutionMode(mode);
    task.setExecutionModelCode(trimToNull(audit.modelCode()));
    task.setExecutionReasoningEffort(trimToNull(audit.reasoningEffort()));
    task.setExecutionPrompt(audit.promptSent());
    task.setExecutionAgentPrompt(audit.agentPromptPart());
    task.setExecutionActivityPrompt(audit.activityPromptPart());
    if ("DETERMINISTIC".equals(mode) && trimToNull(audit.promptSent()) != null) {
      task.setExecutionAgentPrompt(null);
      task.setExecutionActivityPrompt(audit.promptSent());
    }
    if ("NOT_STARTED".equals(mode)) {
      task.setExecutionModelCode(null);
      task.setExecutionReasoningEffort("NOT_APPLICABLE");
      task.setExecutionPrompt(null);
      task.setExecutionAgentPrompt(null);
      task.setExecutionActivityPrompt(null);
    }
    replaceAccessedUrls(task, audit.accessedUrls());
  }

  /** Exige auditoria coerente e, no Opala, comprovação da instrução textual fixada na tarefa. */
  private void requireExecutionAuditShape(AgentTask task, boolean terminalCompletion) {
    String mode = trimToNull(task.getExecutionMode());
    if (catalogoVivo != null) catalogoVivo.requireModelAudit(task, mode, terminalCompletion);
    if (mode == null || !EXECUTION_MODES.contains(mode)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "A tarefa exige modo de execução auditável.");
    }
    if ("MODEL".equals(mode)
        && (trimToNull(task.getExecutionModelCode()) == null
            || trimToNull(task.getExecutionReasoningEffort()) == null
            || trimToNull(task.getExecutionPrompt()) == null
            || trimToNull(task.getExecutionAgentPrompt()) == null
            || trimToNull(task.getExecutionActivityPrompt()) == null)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Execução de modelo exige modelo, tipo de raciocínio, parte do agente, parte da atividade"
              + " e prompt integral.");
    }
    if ("MODEL".equals(mode)) {
      validatePromptComposition(task);
      if (catalogoVivo != null)
        catalogoVivo.validateExecution(task, task.getExecutionActivityPrompt());
    }
    if ("DETERMINISTIC".equals(mode)
        && (!"NOT_APPLICABLE".equals(task.getExecutionReasoningEffort())
            || trimToNull(task.getExecutionModelCode()) == null
            || trimToNull(task.getExecutionPrompt()) == null)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Execução determinística exige identificador, entrada integral e raciocínio não"
              + " aplicável.");
    }
    if (terminalCompletion && "NOT_STARTED".equals(mode)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Tarefa concluída não pode declarar modelo não iniciado.");
    }
  }

  /** Aplica a validação terminal comum antes de concluir ou bloquear uma tarefa. */
  private void requireTerminalExecutionAudit(AgentTask task, boolean completed) {
    requireExecutionAuditShape(task, completed);
  }

  /** Registra a entrada integral de um comando sem modelo quando nenhuma auditoria já existe. */
  private void ensureDeterministicCommandAudit(
      AgentTask task, String executionIdentifier, Map<String, Object> fullInput) {
    if (trimToNull(task.getExecutionMode()) != null) return;
    try {
      task.setExecutionMode("DETERMINISTIC");
      task.setExecutionModelCode(executionIdentifier);
      task.setExecutionReasoningEffort("NOT_APPLICABLE");
      String serializedInput = objectMapper.writeValueAsString(fullInput);
      task.setExecutionPrompt(serializedInput);
      task.setExecutionAgentPrompt(null);
      task.setExecutionActivityPrompt(serializedInput);
      task.setInputTokens(0L);
      task.setCachedInputTokens(0L);
      task.setOutputTokens(0L);
      task.setEstimatedCostUsd(BigDecimal.ZERO.setScale(8));
      task.setCostEstimationStatus("NOT_APPLICABLE");
      task.setModelUsageUpdatedAt(Instant.now(clock));
    } catch (Exception ex) {
      log.error(
          "Falha ao registrar entrada determinística da tarefa. taskId={} executionIdentifier={}",
          task.getId(),
          executionIdentifier,
          ex);
      throw new IllegalStateException("Não foi possível auditar o comando determinístico.", ex);
    }
  }

  /** Registra explicitamente uma falha anterior ao modelo quando não houve saída nem consumo. */
  private void ensurePreModelFailureAudit(
      AgentTask task, String resultJson, List<AgentTaskModelUsageRequest> modelUsages) {
    if (trimToNull(task.getExecutionMode()) != null) return;
    if (trimToNull(resultJson) != null || (modelUsages != null && !modelUsages.isEmpty())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Falha após uso do modelo exige prompt e tipo de raciocínio auditados.");
    }
    task.setExecutionMode("NOT_STARTED");
    task.setExecutionModelCode(null);
    task.setExecutionReasoningEffort("NOT_APPLICABLE");
    task.setExecutionPrompt(null);
    task.setExecutionAgentPrompt(null);
    task.setExecutionActivityPrompt(null);
  }

  /** Confirma que as duas partes declaradas pertencem, na ordem correta, ao prompt enviado. */
  private void validatePromptComposition(AgentTask task) {
    String fullPrompt = task.getExecutionPrompt();
    String agentPrompt = task.getExecutionAgentPrompt();
    String activityPrompt = task.getExecutionActivityPrompt();
    if (matchesPhasedPromptComposition(fullPrompt, agentPrompt, activityPrompt)) return;
    int agentStart = fullPrompt.indexOf(agentPrompt);
    int activityStart =
        agentStart < 0 ? -1 : fullPrompt.indexOf(activityPrompt, agentStart + agentPrompt.length());
    if (agentStart < 0 || activityStart < 0) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "As partes do agente e da atividade devem compor, nesta ordem, o prompt integral.");
    }
  }

  /** Valida cada interação de um prompt multifase sem reordenar o que foi enviado ao modelo. */
  private boolean matchesPhasedPromptComposition(
      String fullPrompt, String agentPrompt, String activityPrompt) {
    Map<String, String> fullPhases = promptPhases(fullPrompt);
    Map<String, String> agentPhases = promptPhases(agentPrompt);
    Map<String, String> activityPhases = promptPhases(activityPrompt);
    if (fullPhases.isEmpty()
        || !List.copyOf(fullPhases.keySet()).equals(List.copyOf(agentPhases.keySet()))
        || !List.copyOf(fullPhases.keySet()).equals(List.copyOf(activityPhases.keySet()))) {
      return false;
    }
    return fullPhases.entrySet().stream()
        .allMatch(
            phase ->
                phase
                    .getValue()
                    .equals(
                        agentPhases.get(phase.getKey())
                            + "\n\n"
                            + activityPhases.get(phase.getKey())));
  }

  /** Separa os blocos nomeados do dossiê de prompts preservando sua ordem declarada. */
  private Map<String, String> promptPhases(String prompt) {
    Map<String, String> phases = new LinkedHashMap<>();
    Matcher matcher = PROMPT_PHASE_HEADER.matcher(prompt);
    String currentName = null;
    int contentStart = -1;
    while (matcher.find()) {
      if (currentName != null) {
        if (phases.putIfAbsent(currentName, prompt.substring(contentStart, matcher.start()).trim())
            != null) {
          return Map.of();
        }
      }
      currentName = matcher.group(1).trim();
      contentStart = matcher.end();
    }
    if (currentName != null
        && phases.putIfAbsent(currentName, prompt.substring(contentStart).trim()) != null) {
      return Map.of();
    }
    return phases;
  }

  /** Persiste orientação explícita ou deriva um fallback acionável sem depender de logs. */
  private void applyBlockerGuidance(
      AgentTask task, AgentTaskBlockerGuidanceRequest guidance, String error, String resultJson) {
    String category =
        guidance == null
            ? (trimToNull(resultJson) == null ? "TECHNICAL_FAILURE" : "FUNCTIONAL_ADJUSTMENT")
            : normalizedUpper(guidance.category());
    if (!BLOCKER_CATEGORIES.contains(category)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categoria de bloqueio inválida.");
    }
    String action =
        guidance == null
            ? derivedBlockerAction(resultJson, error)
            : trimToNull(guidance.recommendedAction());
    if (action == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Bloqueio exige orientação de correção.");
    }
    List<AgentTaskHelpLinkRequest> links =
        guidance == null
            ? defaultHelpLinks(task)
            : guidance.helpLinks() == null ? List.of() : guidance.helpLinks();
    if (links.isEmpty()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Bloqueio exige ao menos um link de ajuda.");
    }
    task.setBlockerCategory(category);
    task.setBlockerAction(action);
    replaceHelpLinks(task, links);
  }

  /** Remove a orientação superada quando a mesma tarefa volta a produzir resultado válido. */
  private void clearBlockerGuidance(AgentTask task) {
    task.setBlockerCategory(null);
    task.setBlockerAction(null);
    replaceHelpLinks(task, List.of());
  }

  /** Extrai a mudança pedida pelo parecer e mantém fallback técnico simples. */
  private String derivedBlockerAction(String resultJson, String error) {
    if (trimToNull(resultJson) != null) {
      try {
        JsonNode result = objectMapper.readTree(resultJson);
        for (String field : List.of("recommendedAction", "nextAction", "remediation")) {
          String direct = textValue(result.path(field));
          if (direct != null) return direct;
        }
        JsonNode changes = result.path("requiredChanges");
        if (changes.isArray() && !changes.isEmpty()) {
          List<String> actions = new ArrayList<>();
          for (JsonNode change : changes) {
            String action =
                change.isTextual()
                    ? trimToNull(change.asText())
                    : firstText(change, "action", "description", "change", "requiredChange");
            if (action != null) actions.add(action);
            if (actions.size() == 3) break;
          }
          if (!actions.isEmpty())
            return "Corrija antes de reiniciar: " + String.join("; ", actions);
        }
      } catch (Exception ex) {
        log.warn("Resultado bloqueado não contém JSON legível. error={}", error, ex);
      }
    }
    String cause = trimToNull(error);
    return cause == null
        ? "Revise a causa registrada e reinicie a tarefa depois da correção."
        : "Corrija a causa registrada e reinicie a tarefa: " + cause;
  }

  /** Monta links seguros mínimos e acrescenta o artefato público quando ele foi congelado. */
  private List<AgentTaskHelpLinkRequest> defaultHelpLinks(AgentTask task) {
    List<AgentTaskHelpLinkRequest> links = new ArrayList<>();
    links.add(new AgentTaskHelpLinkRequest("Abrir tarefas dos agentes", "/agent-tasks"));
    try {
      JsonNode evidence =
          trimToNull(task.getEvidenceJson()) == null
              ? objectMapper.createObjectNode()
              : objectMapper.readTree(task.getEvidenceJson());
      String publicUrl = textValue(evidence.path("taskTarget").path("publicUrl"));
      if (publicUrl != null) {
        links.add(new AgentTaskHelpLinkRequest("Abrir experiência revisada", publicUrl));
      }
    } catch (Exception ex) {
      log.debug("Evidência sem alvo navegável na tarefa {}.", task.getId(), ex);
    }
    return List.copyOf(links);
  }

  /** Substitui somente as URLs de acesso, preservando os links de orientação. */
  private void replaceAccessedUrls(AgentTask task, List<AgentTaskAccessedUrlRequest> accessedUrls) {
    if (accessedUrls == null) return;
    task.getAuditLinks().removeIf(link -> ACCESSED_URL_LINK.equals(link.getLinkType()));
    Map<String, AgentTaskAccessedUrlRequest> unique = new java.util.LinkedHashMap<>();
    for (AgentTaskAccessedUrlRequest access : accessedUrls) {
      if (access == null) continue;
      String url = validatedUrl(access.url(), false);
      String method = normalizedUpper(access.accessMethod());
      if (!ACCESS_METHODS.contains(method)) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Método de acesso da URL inválido.");
      }
      unique.putIfAbsent(
          url,
          new AgentTaskAccessedUrlRequest(
              url,
              requiredText(access.label(), "Rótulo da URL acessada"),
              method,
              access.accessedAt()));
    }
    int order = 0;
    for (AgentTaskAccessedUrlRequest access : unique.values()) {
      addAuditLink(
          task,
          ACCESSED_URL_LINK,
          access.label(),
          access.url(),
          access.accessMethod(),
          access.accessedAt(),
          order++);
    }
  }

  /** Substitui os links de ajuda depois de validar protocolo e ausência de credenciais. */
  private void replaceHelpLinks(AgentTask task, List<AgentTaskHelpLinkRequest> helpLinks) {
    task.getAuditLinks().removeIf(link -> BLOCKER_HELP_LINK.equals(link.getLinkType()));
    Map<String, AgentTaskHelpLinkRequest> unique = new java.util.LinkedHashMap<>();
    for (AgentTaskHelpLinkRequest help : helpLinks) {
      if (help == null) continue;
      String url = validatedUrl(help.url(), true);
      unique.putIfAbsent(
          url,
          new AgentTaskHelpLinkRequest(requiredText(help.label(), "Rótulo do link de ajuda"), url));
    }
    int order = 0;
    for (AgentTaskHelpLinkRequest help : unique.values()) {
      addAuditLink(task, BLOCKER_HELP_LINK, help.label(), help.url(), null, null, order++);
    }
  }

  /** Adiciona um link já validado à coleção governada pela tarefa. */
  private void addAuditLink(
      AgentTask task,
      String linkType,
      String label,
      String url,
      String accessMethod,
      Instant accessedAt,
      int displayOrder) {
    AgentTaskAuditLink link = new AgentTaskAuditLink();
    link.setTask(task);
    link.setLinkType(linkType);
    link.setLabel(label);
    link.setUrl(url);
    link.setAccessMethod(accessMethod);
    link.setAccessedAt(accessedAt);
    link.setDisplayOrder(displayOrder);
    link.setCreatedAt(Instant.now(clock));
    task.getAuditLinks().add(link);
  }

  /** Aceita somente links internos ou HTTP seguros e rejeita parâmetros de credencial. */
  private String validatedUrl(String value, boolean allowRelative) {
    String normalized = trimToNull(value);
    if (normalized == null || normalized.length() > 2048) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL de auditoria inválida.");
    }
    try {
      URI uri = URI.create(normalized);
      if (allowRelative
          && uri.getScheme() == null
          && uri.getRawAuthority() == null
          && uri.getRawPath() != null
          && uri.getRawPath().startsWith("/")) {
        requireUrlWithoutCredentials(uri);
        return uri.toString();
      }
      if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
          || trimToNull(uri.getHost()) == null
          || uri.getUserInfo() != null) {
        throw new IllegalArgumentException("protocolo, host ou usuário inválido");
      }
      requireUrlWithoutCredentials(uri);
      return uri.toString();
    } catch (IllegalArgumentException ex) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL de auditoria insegura.", ex);
    }
  }

  /** Rejeita credenciais em query ou fragmento inclusive quando o link é interno. */
  private void requireUrlWithoutCredentials(URI uri) {
    for (String section : new String[] {uri.getRawQuery(), uri.getRawFragment()}) {
      if (section == null) continue;
      for (String parameter : section.split("[?&;]")) {
        String rawName = parameter.split("=", 2)[0];
        String name =
            URLDecoder.decode(rawName, StandardCharsets.UTF_8)
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
        if (SENSITIVE_QUERY_PARAMETERS.contains(name)) {
          throw new IllegalArgumentException("parâmetro sensível");
        }
      }
    }
  }

  /** Normaliza um valor obrigatório sem alterar seu conteúdo interno. */
  private String requiredText(String value, String label) {
    String normalized = trimToNull(value);
    if (normalized == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " é obrigatório.");
    }
    return normalized;
  }

  /** Normaliza vocabulários contratuais em maiúsculas. */
  private String normalizedUpper(String value) {
    String normalized = trimToNull(value);
    return normalized == null ? null : normalized.toUpperCase(Locale.ROOT);
  }

  /** Lê o primeiro texto preenchido de uma saída estruturada. */
  private String firstText(JsonNode node, String... fields) {
    for (String field : fields) {
      String value = textValue(node.path(field));
      if (value != null) return value;
    }
    return null;
  }

  /** Converte somente nós textuais preenchidos em orientação. */
  private String textValue(JsonNode node) {
    return node != null && node.isTextual() ? trimToNull(node.asText()) : null;
  }

  /** Revalida contadores para chamadas internas que não passam pela validação HTTP. */
  private void validateModelUsage(AgentTaskModelUsageRequest usage) {
    if (usage == null
        || usage.modelCode() == null
        || usage.modelCode().isBlank()
        || !supportedServiceTier(usage.serviceTier())
        || usage.inputTokens() == null
        || usage.cachedInputTokens() == null
        || usage.outputTokens() == null
        || usage.inputTokens() < 0
        || usage.cachedInputTokens() < 0
        || usage.outputTokens() < 0
        || usage.cachedInputTokens() > usage.inputTokens()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Consumo de modelo inválido.");
    }
  }

  /** Aceita somente os tiers para os quais o catálogo possui política de preço definida. */
  private boolean supportedServiceTier(String serviceTier) {
    return serviceTier != null
        && ("STANDARD".equalsIgnoreCase(serviceTier)
            || "FLEX".equalsIgnoreCase(serviceTier)
            || "BATCH".equalsIgnoreCase(serviceTier));
  }

  /**
   * Trava a tarefa para impedir que confirmação perdida repita efeitos em callbacks concorrentes.
   */
  private AgentTask lockedForCallback(String agentKey, Long taskId) {
    AgentTask task =
        repository
            .findLockedById(taskId)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarefa não encontrada"));
    requireTaskOwner(agentKey, task);
    return task;
  }

  /** Confirma autoria sem revelar conteúdo ou estado a outro agente. */
  private void requireTaskOwner(String agentKey, AgentTask task) {
    if (!task.getAssignedAgent().getAgentKey().equals(agentKey.trim())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tarefa pertence a outro agente.");
    }
  }

  /** Confirma a autoria antes de consultar estado ou reconhecer callback repetido. */
  private AgentTask ownedBy(String agentKey, Long taskId) {
    AgentTask task = task(taskId);
    requireTaskOwner(agentKey, task);
    return task;
  }

  /** Exige reserva ativa para qualquer alteração operacional ainda não confirmada. */
  private void requireClaimed(AgentTask task) {
    if (!"IN_PROGRESS".equals(task.getStatus())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Tarefa não está reservada.");
    }
  }

  /**
   * Recupera somente o retorno auditado perdido; tentativas substituídas não liberam a atividade.
   */
  private void requireClaimedOrOriginalDedaloCallback(
      AgentTask task, AgentTaskExecutionAuditRequest audit, boolean completing) {
    if (DedaloLateCallback.recoverable(task, audit)) {
      if (completing
          && repository.existsNewerAttemptForCallback(
              task.getSourceReference(), task.getProcessDefinition().getProcessCode(),
              task.getProcessActivityId(), task.getId())) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Uma tentativa posterior já governa esta atividade; preserve o retorno antigo como"
                + " falha auditada.");
      }
      log.info(
          "Recuperando callback original de Dédalo sem nova inferência. taskId={}"
              + " sourceReference={} completing={}",
          task.getId(),
          task.getSourceReference(),
          completing);
      return;
    }
    requireClaimed(task);
  }

  /** Confirma identidade e lease antes de aceitar callback operacional. */
  private AgentTask claimedBy(String agentKey, Long taskId) {
    AgentTask task = ownedBy(agentKey, taskId);
    requireClaimed(task);
    return task;
  }

  /** Reconhece somente o mesmo parecer terminal auditado, sem repetir efeitos, tokens ou avanço. */
  private boolean terminalCallbackRecorded(
      AgentTask task,
      String status,
      String result,
      String evidence,
      String error,
      AgentTaskExecutionAuditRequest audit) {
    return status.equals(task.getStatus())
        && Objects.equals(task.getResultJson(), result)
        && Objects.equals(task.getEvidenceJson(), evidence)
        && Objects.equals(task.getExecutionError(), error)
        && audit != null
        && Objects.equals(task.getExecutionMode(), audit.executionMode())
        && Objects.equals(task.getExecutionModelCode(), audit.modelCode())
        && Objects.equals(task.getExecutionReasoningEffort(), audit.reasoningEffort())
        && Objects.equals(task.getExecutionPrompt(), audit.promptSent())
        && Objects.equals(task.getExecutionAgentPrompt(), audit.agentPromptPart())
        && Objects.equals(task.getExecutionActivityPrompt(), audit.activityPromptPart());
  }

  /**
   * Valida ficha financeira, passagem comercial e predecessoras antes de disponibilizar trabalho ao
   * agente.
   */
  private boolean predecessorsCompleted(AgentTask candidate) {
    try {
      if (executionProfileContext != null
          && executionProfileContext.taskBlocker(
                  candidate.getProcessDefinition().getId(),
                      candidate.getProcessDefinition().getProcessCode(),
                  candidate.getProcessActivityId(), candidate.getSourceReference())
              != null) return false;
      if (salesFlowResolver != null
          && salesFlowResolver.executionBlocker(
                  candidate.getProcessDefinition(), candidate.getSourceReference())
              != null) return false;
      if (salesFlowResolver != null
          && Set.of("operacao-otimizacao-experimento", "venda-entrega-satisfacao-cliente")
              .contains(candidate.getProcessDefinition().getProcessCode())) {
        var target =
            taskTargetContextProvider.resolve(
                candidate.getSourceReference(), candidate.getProcessDefinition().getProcessCode());
        if (target.isPresent()
            && target.get().productId() != null
            && salesFlowResolver.executionBlocker(
                    target.get().productId(),
                    candidate.getProcessDefinition(),
                    candidate.getSourceReference())
                != null) return false;
      }
      JsonNode diagram = objectMapper.readTree(candidate.getProcessDefinition().getDiagramJson());
      Map<String, List<String>> incoming = new HashMap<>();
      Map<String, List<String>> outgoing = new HashMap<>();
      Set<String> graphNodes = new HashSet<>();
      JsonNode connections =
          diagram.path("flows").isArray() ? diagram.path("flows") : diagram.path("edges");
      for (JsonNode edge : connections) {
        if ("REWORK".equalsIgnoreCase(edge.path("kind").asText())) continue;
        String target =
            edge.hasNonNull("to") ? edge.path("to").asText() : edge.path("target").asText();
        String source =
            edge.hasNonNull("from") ? edge.path("from").asText() : edge.path("source").asText();
        incoming.computeIfAbsent(target, ignored -> new ArrayList<>()).add(source);
        outgoing.computeIfAbsent(source, ignored -> new ArrayList<>()).add(target);
        graphNodes.add(source);
        graphNodes.add(target);
      }
      Map<String, Integer> distanceFromStart =
          shortestDistancesFromStart(incoming, outgoing, graphNodes);
      List<AgentTask> siblings =
          repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
              candidate.getProcessDefinition().getId(), candidate.getSourceReference());
      Map<String, Map<String, AgentTask>> latestTasksByActivityAndOwner = new HashMap<>();
      siblings.forEach(
          sibling ->
              latestTasksByActivityAndOwner
                  .computeIfAbsent(sibling.getProcessActivityId(), ignored -> new HashMap<>())
                  .merge(
                      sibling.getAssignedAgent().getAgentKey(),
                      sibling,
                      (current, replacement) ->
                          replacement.getId() > current.getId() ? replacement : current));
      Map<String, BusinessProcessActivityInstance> latestInstancesByActivity = new HashMap<>();
      if (activityInstanceRepository != null) {
        activityInstanceRepository
            .findAllByActivityDefinitionProcessDefinitionIdAndSourceReferenceOrderByActivityDefinitionIdAscOccurrenceNumberAsc(
                candidate.getProcessDefinition().getId(), candidate.getSourceReference())
            .stream()
            .filter(instance -> instance.getActivityDefinition() != null)
            .forEach(
                instance ->
                    latestInstancesByActivity.merge(
                        instance.getActivityDefinition().getActivityId(),
                        instance,
                        (current, replacement) ->
                            replacement.getOccurrenceNumber() >= current.getOccurrenceNumber()
                                ? replacement
                                : current));
      }
      Set<String> executionNodes = new HashSet<>();
      siblings.stream().map(AgentTask::getProcessActivityId).forEach(executionNodes::add);
      executionNodes.addAll(latestInstancesByActivity.keySet());
      Set<String> predecessors = new HashSet<>();
      Set<String> visited = new HashSet<>();
      ArrayDeque<String> queue = new ArrayDeque<>();
      queue.add(candidate.getProcessActivityId());
      while (!queue.isEmpty()) {
        String current = queue.removeFirst();
        for (String source : incoming.getOrDefault(current, List.of())) {
          if (distanceFromStart.getOrDefault(source, Integer.MAX_VALUE)
              >= distanceFromStart.getOrDefault(current, Integer.MAX_VALUE)) continue;
          if (!visited.add(source)) continue;
          if (executionNodes.contains(source)) predecessors.add(source);
          else queue.addLast(source);
        }
      }
      return predecessors.stream()
          .allMatch(
              predecessor ->
                  completedPredecessor(
                      latestInstancesByActivity.get(predecessor),
                      latestTasksByActivityAndOwner.get(predecessor)));
    } catch (Exception ex) {
      log.error(
          "Falha ao avaliar sequência BPM. taskId={} processDefinitionId={} activityId={}",
          candidate.getId(),
          candidate.getProcessDefinition().getId(),
          candidate.getProcessActivityId(),
          ex);
      throw new IllegalStateException(
          "Não foi possível avaliar a sequência BPM da tarefa " + candidate.getId(), ex);
    }
  }

  /**
   * Usa conclusão ou dispensa auditável da instância, mantendo tarefas antigas como
   * compatibilidade.
   */
  private boolean completedPredecessor(
      BusinessProcessActivityInstance instance, Map<String, AgentTask> historicalTasks) {
    if (instance != null) {
      return ("COMPLETED".equals(instance.getStatus()) && instance.isObjectiveAchieved())
          || BusinessProcessOptionalActivity.isOmitted(instance);
    }
    return historicalTasks != null
        && !historicalTasks.isEmpty()
        && historicalTasks.values().stream().allMatch(task -> "COMPLETED".equals(task.getStatus()));
  }

  /**
   * Calcula a progressão inicial do processo sem transformar laços de retrabalho em dependências.
   */
  private Map<String, Integer> shortestDistancesFromStart(
      Map<String, List<String>> incoming,
      Map<String, List<String>> outgoing,
      Set<String> graphNodes) {
    Map<String, Integer> distances = new HashMap<>();
    ArrayDeque<String> queue = new ArrayDeque<>();
    graphNodes.stream()
        .filter(node -> incoming.getOrDefault(node, List.of()).isEmpty())
        .forEach(
            node -> {
              distances.put(node, 0);
              queue.addLast(node);
            });
    while (!queue.isEmpty()) {
      String source = queue.removeFirst();
      int nextDistance = distances.get(source) + 1;
      for (String target : outgoing.getOrDefault(source, List.of())) {
        if (nextDistance >= distances.getOrDefault(target, Integer.MAX_VALUE)) continue;
        distances.put(target, nextDistance);
        queue.addLast(target);
      }
    }
    return distances;
  }
}
