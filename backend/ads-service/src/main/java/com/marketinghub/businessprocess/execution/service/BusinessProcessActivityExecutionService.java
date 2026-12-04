package com.marketinghub.businessprocess.execution.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketinghub.agent.Agent;
import com.marketinghub.agenttask.AgentTask;
import com.marketinghub.agenttask.AgentTaskActivityCoverage;
import com.marketinghub.agenttask.AgentTaskAuditView;
import com.marketinghub.agenttask.AgentTaskBlockerGuidanceResponse;
import com.marketinghub.agenttask.AgentTaskProcessExecutionListSnapshot;
import com.marketinghub.agenttask.AgentTaskResponse;
import com.marketinghub.agenttask.AgentTaskResultView;
import com.marketinghub.agenttask.AgentTaskService;
import com.marketinghub.agenttask.BusinessProcessActivityInstance;
import com.marketinghub.agenttask.CreateAgentTaskRequest;
import com.marketinghub.businessprocess.BusinessProcessActivityDefinition;
import com.marketinghub.businessprocess.BusinessProcessDefinition;
import com.marketinghub.businessprocess.BusinessProcessGraphTopology;
import com.marketinghub.businessprocess.execution.service.agentactivity.AgentProductProcessActivityReadiness;
import com.marketinghub.businessprocess.execution.service.agentactivity.AgentProductProcessActivityReadinessProvider;
import com.marketinghub.businessprocess.execution.service.backendactivity.BackendProductProcessActivityExecutionResult;
import com.marketinghub.businessprocess.execution.service.backendactivity.BackendProductProcessActivityExecutor;
import com.marketinghub.businessprocess.execution.service.backendactivity.BackendProductProcessActivityReadiness;
import com.marketinghub.businessprocess.execution.service.humanactivity.HumanProductProcessActivityExecutionResult;
import com.marketinghub.businessprocess.execution.service.humanactivity.HumanProductProcessActivityExecutor;
import com.marketinghub.businessprocess.execution.service.humanactivity.HumanProductProcessActivityReadiness;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessActivityExecutionControlResponse;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessActivityExecutionGroupResponse;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessActivityExecutionHistoryResponse;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessActivityRecoveryResolver;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessActivityRequirementResponse;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessConditionalActivityResolver;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessExecutionProgressResponse;
import com.marketinghub.businessprocess.execution.service.recentExecutions.BusinessProcessActivityExecutionHistoryResponse;
import com.marketinghub.businessprocess.execution.service.recentExecutions.BusinessProcessActivityExecutionResponse;
import com.marketinghub.businessprocess.execution.service.recentExecutions.BusinessProcessTaskHumanSummaryResponse;
import com.marketinghub.businessprocess.execution.service.recentExecutions.BusinessProcessTaskPromptAuditResponse;
import com.marketinghub.businessprocess.execution.service.requestProductProcessActivityExecution.ProductProcessActivityExecutionRequest;
import com.marketinghub.businessprocess.execution.service.requestProductProcessActivityExecution.ProductProcessActivityExecutionRequestResponse;
import com.marketinghub.businessprocesschain.learningcycle.v1.service.LearningCycleActivityProjection;
import com.marketinghub.businessprocesschain.learningcycle.v1.service.LearningCycleExecutionContext;
import com.marketinghub.businessprocesschain.learningcycle.v1.service.LearningCycleRules;
import com.marketinghub.experiment.Experiment;
import com.marketinghub.experiment.ExperimentStatus;
import com.marketinghub.geralanding.GeraLandingStageExecution;
import com.marketinghub.planning.CommercialPlan;
import com.marketinghub.planning.CommercialPlanStatus;
import com.marketinghub.product.Product;
import com.marketinghub.repository.jpa.agenttask.AgentTaskActivityCoverageRepository;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import com.marketinghub.repository.jpa.agenttask.BusinessProcessActivityInstanceRepository;
import com.marketinghub.repository.jpa.businessprocess.BusinessProcessActivityDefinitionRepository;
import com.marketinghub.repository.jpa.businessprocess.BusinessProcessDefinitionRepository;
import com.marketinghub.repository.jpa.experiment.ExperimentRepository;
import com.marketinghub.repository.jpa.geralanding.GeraLandingStageExecutionRepository;
import com.marketinghub.repository.jpa.planning.CommercialPlanRepository;
import com.marketinghub.repository.jpa.product.ProductRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Responsabilidade: consultar e solicitar tarefas BPM auditáveis por atividade, processo e produto.
 */
@Service
public class BusinessProcessActivityExecutionService {
  private static final String FIRST_CONSTRUCTION_RESUME_REASON =
      "Retome a construção preparada pelo comando oficial no mesmo ciclo.";

  private static final int RECENT_EXECUTION_LIMIT = 10;
  private static final String UNLINKED_ACTIVITY_ID = "__unlinked__";
  private static final Pattern COMMERCIAL_PLAN_REFERENCE =
      Pattern.compile("^commercial-plan:(\\d+)@.*$");
  private static final Pattern EXPERIMENT_REFERENCE = Pattern.compile("^experiment:(\\d+)$");
  private static final Logger LOGGER =
      LoggerFactory.getLogger(BusinessProcessActivityExecutionService.class);

  private final BusinessProcessDefinitionRepository processRepository;
  private final BusinessProcessActivityDefinitionRepository activityDefinitionRepository;
  private final AgentTaskRepository taskRepository;
  private final AgentTaskActivityCoverageRepository activityCoverageRepository;
  private final BusinessProcessActivityInstanceRepository activityInstanceRepository;
  private final CommercialPlanRepository commercialPlanRepository;
  private final GeraLandingStageExecutionRepository landingExecutionRepository;
  private final ProductRepository productRepository;
  private final ExperimentRepository experimentRepository;
  private final AgentTaskService agentTaskService;
  private final ObjectMapper objectMapper;
  private final List<BackendProductProcessActivityExecutor> backendActivityExecutors;
  private final List<HumanProductProcessActivityExecutor> humanActivityExecutors;
  private final List<AgentProductProcessActivityReadinessProvider> agentActivityReadinessProviders;

  @Autowired(required = false)
  private LearningCycleExecutionContext learningCycleContext;

  @Autowired private LearningCycleActivityProjection learningCycleActivityProjection;

  @Autowired(required = false)
  private com.marketinghub.businessprocesschain.learningcycle.v1.service.SalesFlowResolver
      salesFlowResolver;

  @Autowired(required = false)
  private com.marketinghub.product.executionprofile.v1.service.ExecutionProfileActivityPolicy
      executionProfilePolicy;

  @Autowired(required = false)
  private com.marketinghub.catalogovivo.v1.service.OpalaAdoptionChainPositionResolver
      opalaAdoptionChainPositionResolver;

  @Autowired(required = false)
  private com.marketinghub.businessprocess.automation.v1.service.continuity
          .ProcessVersionContinuityLookup
      versionContinuity;

  /** Configura as fontes canônicas do processo, das tarefas, da cobertura e do produto. */
  @Autowired
  public BusinessProcessActivityExecutionService(
      BusinessProcessDefinitionRepository processRepository,
      BusinessProcessActivityDefinitionRepository activityDefinitionRepository,
      AgentTaskRepository taskRepository,
      AgentTaskActivityCoverageRepository activityCoverageRepository,
      BusinessProcessActivityInstanceRepository activityInstanceRepository,
      CommercialPlanRepository commercialPlanRepository,
      GeraLandingStageExecutionRepository landingExecutionRepository,
      ProductRepository productRepository,
      ExperimentRepository experimentRepository,
      AgentTaskService agentTaskService,
      ObjectMapper objectMapper,
      List<BackendProductProcessActivityExecutor> backendActivityExecutors,
      List<HumanProductProcessActivityExecutor> humanActivityExecutors,
      List<AgentProductProcessActivityReadinessProvider> agentActivityReadinessProviders) {
    this.processRepository = processRepository;
    this.activityDefinitionRepository = activityDefinitionRepository;
    this.taskRepository = taskRepository;
    this.activityCoverageRepository = activityCoverageRepository;
    this.activityInstanceRepository = activityInstanceRepository;
    this.commercialPlanRepository = commercialPlanRepository;
    this.landingExecutionRepository = landingExecutionRepository;
    this.productRepository = productRepository;
    this.experimentRepository = experimentRepository;
    this.agentTaskService = agentTaskService;
    this.objectMapper = objectMapper;
    this.backendActivityExecutors = List.copyOf(backendActivityExecutors);
    this.humanActivityExecutors = List.copyOf(humanActivityExecutors);
    this.agentActivityReadinessProviders = List.copyOf(agentActivityReadinessProviders);
  }

  /** Mantém testes que configuram executores backend e gates de agente sem decisão humana. */
  BusinessProcessActivityExecutionService(
      BusinessProcessDefinitionRepository processRepository,
      BusinessProcessActivityDefinitionRepository activityDefinitionRepository,
      AgentTaskRepository taskRepository,
      AgentTaskActivityCoverageRepository activityCoverageRepository,
      BusinessProcessActivityInstanceRepository activityInstanceRepository,
      CommercialPlanRepository commercialPlanRepository,
      GeraLandingStageExecutionRepository landingExecutionRepository,
      ProductRepository productRepository,
      ExperimentRepository experimentRepository,
      AgentTaskService agentTaskService,
      ObjectMapper objectMapper,
      List<BackendProductProcessActivityExecutor> backendActivityExecutors,
      List<AgentProductProcessActivityReadinessProvider> agentActivityReadinessProviders) {
    this(
        processRepository,
        activityDefinitionRepository,
        taskRepository,
        activityCoverageRepository,
        activityInstanceRepository,
        commercialPlanRepository,
        landingExecutionRepository,
        productRepository,
        experimentRepository,
        agentTaskService,
        objectMapper,
        backendActivityExecutors,
        List.of(),
        agentActivityReadinessProviders);
  }

  /** Mantém compatibilidade dos testes que não exercitam atividades determinísticas do backend. */
  BusinessProcessActivityExecutionService(
      BusinessProcessDefinitionRepository processRepository,
      BusinessProcessActivityDefinitionRepository activityDefinitionRepository,
      AgentTaskRepository taskRepository,
      AgentTaskActivityCoverageRepository activityCoverageRepository,
      BusinessProcessActivityInstanceRepository activityInstanceRepository,
      CommercialPlanRepository commercialPlanRepository,
      GeraLandingStageExecutionRepository landingExecutionRepository,
      ProductRepository productRepository,
      ExperimentRepository experimentRepository,
      AgentTaskService agentTaskService,
      ObjectMapper objectMapper) {
    this(
        processRepository,
        activityDefinitionRepository,
        taskRepository,
        activityCoverageRepository,
        activityInstanceRepository,
        commercialPlanRepository,
        landingExecutionRepository,
        productRepository,
        experimentRepository,
        agentTaskService,
        objectMapper,
        List.of(),
        List.of(),
        List.of());
  }

  /** Permite testes unitários sem carregar o catálogo comercial. */
  BusinessProcessActivityExecutionService(
      BusinessProcessDefinitionRepository processRepository,
      AgentTaskRepository taskRepository,
      ObjectMapper objectMapper) {
    this(
        processRepository,
        null,
        taskRepository,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        objectMapper);
  }

  /** Permite comprovar a projeção da auditoria técnica na tarefa composta. */
  BusinessProcessActivityExecutionService(
      BusinessProcessDefinitionRepository processRepository,
      AgentTaskRepository taskRepository,
      GeraLandingStageExecutionRepository landingExecutionRepository,
      ObjectMapper objectMapper) {
    this(
        processRepository,
        null,
        taskRepository,
        null,
        null,
        null,
        landingExecutionRepository,
        null,
        null,
        null,
        objectMapper);
  }

  /** Retorna as dez tarefas mais recentes da atividade em todas as versões do processo canônico. */
  @Transactional(readOnly = true)
  public BusinessProcessActivityExecutionHistoryResponse recentExecutions(
      Long processDefinitionId, String activityId) {
    BusinessProcessDefinition selectedProcess = requiredProcess(processDefinitionId);
    JsonNode activity = requireTaskActivity(selectedProcess, activityId);
    String normalizedActivityId = activity.path("id").asText();
    List<BusinessProcessActivityExecutionResponse> executions =
        taskRepository
            .findRecentActivityExecutions(
                selectedProcess.getProcessCode(),
                normalizedActivityId,
                PageRequest.of(0, RECENT_EXECUTION_LIMIT))
            .stream()
            .limit(RECENT_EXECUTION_LIMIT)
            .map(this::response)
            .toList();
    return new BusinessProcessActivityExecutionHistoryResponse(
        selectedProcess.getId(),
        selectedProcess.getProcessCode(),
        selectedProcess.getName(),
        selectedProcess.getVersionNumber(),
        selectedProcess.getStatus(),
        normalizedActivityId,
        activity.path("label").asText(normalizedActivityId),
        textOrNull(activity.path("owner")),
        executions);
  }

  /** Encaminha prova faltante da revisão preservada pelo comando de retomada do processo. */
  public java.util.Optional<String> routePreservedPdeReviewEvidence(
      Long processId, Long productId, String reference) {
    return agentTaskService.routePreservedPdeReviewEvidence(processId, productId, reference);
  }

  /**
   * Consolida a situação das atividades da versão selecionada e todas as tarefas do produto no
   * mesmo processo canônico, preservando atividades históricas e cobertura composta.
   */
  @Transactional(readOnly = true)
  public ProductProcessActivityExecutionHistoryResponse productProcessExecutions(
      Long processDefinitionId, Long productId) {
    return productProcessExecutions(processDefinitionId, productId, null);
  }

  /** Consulta tarefas e chamadas de subprocesso no contexto persistido do produto e do ciclo. */
  @Transactional(readOnly = true)
  public ProductProcessActivityExecutionHistoryResponse productProcessExecutions(
      Long processDefinitionId, Long productId, Long learningCycleId) {
    return productProcessExecutions(processDefinitionId, productId, learningCycleId, null);
  }

  /** Respeita a versão de cadeia explicitamente escolhida ao apresentar a chamada do ciclo. */
  @Transactional(readOnly = true)
  public ProductProcessActivityExecutionHistoryResponse productProcessExecutions(
      Long processDefinitionId, Long productId, Long learningCycleId, Long chainId) {
    return productProcessExecutions(processDefinitionId, productId, learningCycleId, chainId, true);
  }

  /** Expõe a referência inicial canônica e mantém estados, evidências e prompts sob demanda. */
  @Transactional(readOnly = true)
  public ProductProcessActivityExecutionHistoryResponse productProcessExecutions(
      Long processDefinitionId,
      Long productId,
      Long learningCycleId,
      Long chainId,
      boolean includePromptAudit) {
    return productProcessExecutions(
        processDefinitionId, productId, learningCycleId, chainId, includePromptAudit, null);
  }

  /**
   * Consulta somente a referência ou o ciclo escolhido no resumo e mantém a auditoria sob demanda.
   */
  @Transactional(readOnly = true)
  public ProductProcessActivityExecutionHistoryResponse productProcessExecutions(
      Long processDefinitionId,
      Long productId,
      Long learningCycleId,
      Long chainId,
      boolean includePromptAudit,
      String requestedReference) {
    BusinessProcessDefinition selectedProcess = requiredProcess(processDefinitionId);
    Product product = requiredProduct(productId);
    String selectedReference =
        exactReference(
            product, selectedProcess, learningCycleId, chainId, requestedReference, false);
    String explicitReference =
        selectedReference != null
            ? selectedReference
            : learningCycleId != null && !includePromptAudit
                ? cycleSource(learningCycleId, product, selectedProcess, false)
                : null;
    var salesFlow =
        salesFlowResolver == null || explicitReference != null && learningCycleId == null
            ? null
            : salesFlowResolver.resolve(productId, selectedProcess, chainId, learningCycleId);
    List<CommercialPlan> productPlans = commercialPlanRepository.findByProductId(productId);
    // O contexto exato já foi validado; o resumo não precisa dos demais experimentos.
    List<Experiment> productExperiments =
        explicitReference != null && !includePromptAudit
            ? List.of()
            : productExperiments(productId);
    Map<Long, Long> compactTaskStateProcessIds = Map.of();
    List<AgentTask> tasks;
    if (explicitReference != null && !includePromptAudit) {
      var compact = compactProductProcessTasks(explicitReference, selectedProcess.getProcessCode());
      tasks = compact.tasks();
      compactTaskStateProcessIds = compact.stateProcessDefinitionIds();
    } else {
      tasks =
          productProcessTasks(
              productPlans, productExperiments, productId, selectedProcess.getProcessCode());
    }
    List<BusinessProcessActivityInstance> instances =
        explicitReference != null
            ? activityInstanceRepository
                .findAllByActivityDefinitionProcessDefinitionProcessCodeAndSourceReferenceOrderByCreatedAtDescIdDesc(
                    selectedProcess.getProcessCode(), explicitReference)
            : productProcessActivityInstances(
                productPlans, productExperiments, productId, selectedProcess.getProcessCode());
    List<BusinessProcessActivityDefinition> selectedActivities =
        BusinessProcessGraphTopology.orderActivities(
            processDiagram(selectedProcess),
            activityDefinitionRepository.findAllByProcessDefinitionIdOrderByIdAsc(
                processDefinitionId),
            BusinessProcessActivityDefinition::getActivityId);

    String currentExecutionReference =
        explicitReference != null
            ? explicitReference
            : salesFlow != null
                ? "experiment:" + salesFlow.experimentId()
                : learningCycleId == null
                    ? resolveExecutionReference(
                        selectedProcess,
                        product,
                        productExperiments,
                        productPlans,
                        tasks,
                        instances)
                    : cycleSource(learningCycleId, product, selectedProcess, false);
    if (learningCycleId != null || explicitReference != null) {
      var startedAt =
          learningCycleId == null
              ? null
              : learningCycleContext.startedAt(learningCycleId, productId);
      tasks =
          tasks.stream()
              .filter(task -> Objects.equals(currentExecutionReference, task.getSourceReference()))
              .filter(
                  task ->
                      startedAt == null
                          || task.getCreatedAt() != null
                              && !task.getCreatedAt().isBefore(startedAt))
              .toList();
      instances =
          instances.stream()
              .filter(
                  instance ->
                      Objects.equals(currentExecutionReference, instance.getSourceReference()))
              .filter(
                  instance ->
                      startedAt == null
                          || instance.getCreatedAt() != null
                              && !instance.getCreatedAt().isBefore(startedAt))
              .toList();
    }

    Map<String, BusinessProcessActivityDefinition> selectedByActivityId = new LinkedHashMap<>();
    Map<String, List<AgentTask>> tasksByActivityId = new LinkedHashMap<>();
    Map<String, String> historicalActivityNames = new LinkedHashMap<>();
    selectedActivities.forEach(
        activity -> {
          selectedByActivityId.put(activity.getActivityId(), activity);
          tasksByActivityId.put(activity.getActivityId(), new java.util.ArrayList<>());
        });

    Map<Long, Set<String>> activityIdsByTask =
        activityIdsByTask(tasks, selectedProcess, historicalActivityNames);
    tasks.forEach(
        task -> {
          Set<String> activityIds = activityIdsByTask.getOrDefault(task.getId(), Set.of());
          if (activityIds.isEmpty()) {
            tasksByActivityId
                .computeIfAbsent(UNLINKED_ACTIVITY_ID, ignored -> new java.util.ArrayList<>())
                .add(task);
            return;
          }
          activityIds.forEach(
              activityId -> {
                tasksByActivityId
                    .computeIfAbsent(activityId, ignored -> new java.util.ArrayList<>())
                    .add(task);
                if (activityId.equals(task.getProcessActivityId())
                    && task.getProcessActivityName() != null
                    && !task.getProcessActivityName().isBlank()) {
                  historicalActivityNames.putIfAbsent(activityId, task.getProcessActivityName());
                }
              });
        });

    Map<Long, BusinessProcessActivityExecutionResponse> taskResponses = new LinkedHashMap<>();
    tasks.forEach(
        task ->
            taskResponses.put(
                task.getId(), response(task, product.getInternalName(), includePromptAudit)));
    String readinessSourceReference =
        currentExecutionReference == null
            ? initialSourceReference(selectedProcess, product, productExperiments, productPlans)
            : currentExecutionReference;
    boolean hasExecutionContext = readinessSourceReference != null;
    Map<String, List<BusinessProcessActivityInstance>> currentInstancesByActivityId =
        currentInstancesByActivityId(selectedProcess.getId(), currentExecutionReference, instances);
    List<ProductProcessActivityExecutionGroupResponse> activities =
        activityGroups(
            selectedProcess,
            compactTaskStateProcessIds,
            tasksByActivityId,
            selectedByActivityId,
            historicalActivityNames,
            taskResponses,
            currentExecutionReference,
            readinessSourceReference,
            currentInstancesByActivityId,
            product,
            hasExecutionContext,
            !Boolean.FALSE.equals(product.getAutomaticExecutionEnabled()));
    if (learningCycleActivityProjection != null) {
      activities =
          learningCycleActivityProjection.apply(
              selectedProcess,
              productId,
              learningCycleId,
              selectedByActivityId,
              activities,
              chainId);
    }
    ProductProcessSituation situation = processSituation(activities);
    if (salesFlow != null) {
      var current =
          activities.stream()
              .filter(item -> Objects.equals(item.activityId(), salesFlow.currentActivityId()))
              .findFirst()
              .orElse(null);
      situation =
          new ProductProcessSituation(
              salesFlow.state(),
              salesFlow.currentActivityId() == null,
              situation.selectedActivityCount(),
              situation.completedActivityCount(),
              situation.remainingActivityCount(),
              situation.blockedActivityCount(),
              current);
    }
    BigDecimal knownCost = knownEstimatedCost(tasks);
    CommercialPlan commercialPlan = currentCommercialPlan(productPlans, currentExecutionReference);
    var chainPosition =
        opalaAdoptionChainPositionResolver == null
            ? null
            : opalaAdoptionChainPositionResolver
                .resolve(
                    productId,
                    selectedProcess.getId(),
                    selectedProcess.getProcessCode(),
                    learningCycleId,
                    chainId)
                .orElse(null);
    return new ProductProcessActivityExecutionHistoryResponse(
        product.getId(),
        product.getName(),
        product.getInternalName(),
        commercialPlan == null ? null : commercialPlan.getId(),
        commercialPlan == null ? null : commercialPlan.getName(),
        selectedProcess.getId(),
        selectedProcess.getProcessCode(),
        selectedProcess.getName(),
        selectedProcess.getVersionNumber(),
        selectedProcess.getStatus(),
        readinessSourceReference,
        situation.operationalState(),
        situation.objectiveAchieved(),
        situation.selectedActivityCount(),
        situation.completedActivityCount(),
        situation.remainingActivityCount(),
        situation.blockedActivityCount(),
        situation.currentActivity() == null ? null : situation.currentActivity().activityId(),
        situation.currentActivity() == null ? null : situation.currentActivity().activityName(),
        situation.currentActivity() == null ? null : situation.currentActivity().operationalState(),
        situation.currentActivity() == null ? null : situation.currentActivity().stateReason(),
        activities.size(),
        (int) activities.stream().filter(activity -> activity.taskCount() > 0).count(),
        tasks.size(),
        knownCost,
        costCoverage(tasks),
        activities,
        chainPosition,
        salesFlow);
  }

  /**
   * Resolve o plano da referência explícita; somente contextos sem plano ou experimento usam o
   * plano mais recente do produto.
   */
  private CommercialPlan currentCommercialPlan(
      List<CommercialPlan> productPlans, String currentExecutionReference) {
    if (currentExecutionReference != null) {
      Matcher matcher = COMMERCIAL_PLAN_REFERENCE.matcher(currentExecutionReference);
      if (matcher.matches()) {
        String referencedPlanId = matcher.group(1);
        Optional<CommercialPlan> referencedPlan =
            productPlans.stream()
                .filter(plan -> String.valueOf(plan.getId()).equals(referencedPlanId))
                .findFirst();
        return referencedPlan.orElse(null);
      }
      Matcher experimentMatcher = EXPERIMENT_REFERENCE.matcher(currentExecutionReference);
      if (experimentMatcher.matches()) {
        Long experimentId = Long.valueOf(experimentMatcher.group(1));
        Set<Long> productPlanIds =
            productPlans.stream()
                .map(CommercialPlan::getId)
                .collect(java.util.stream.Collectors.toSet());
        return commercialPlanRepository.findByExperimentReference(experimentId).stream()
            .filter(plan -> productPlanIds.contains(plan.getId()))
            .findFirst()
            .orElse(null);
      }
    }
    return productPlans.stream().findFirst().orElse(null);
  }

  /**
   * Consulta revisões leves do contexto do produto para atualizar a tela somente quando houver
   * mudança.
   */
  @Transactional(readOnly = true)
  public List<ProductProcessExecutionProgressResponse> productExecutionProgress(
      Long processDefinitionId, Long productId, String sourceReference) {
    if (!processRepository.existsById(processDefinitionId)
        || !productRepository.existsById(productId)) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Produto ou processo não encontrado.");
    }
    if (!progressReferenceBelongsToProduct(productId, sourceReference)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "A referência acompanhada não pertence a este produto.");
    }
    return taskRepository.findProductProcessExecutionProgress(processDefinitionId, sourceReference);
  }

  /**
   * Lê os prompts integrais de uma única tarefa, validando produto, processo e referência exatos.
   */
  @Transactional(readOnly = true)
  public BusinessProcessTaskPromptAuditResponse taskPromptAudit(
      Long processDefinitionId, Long productId, Long taskId, String sourceReference) {
    if (!productRepository.existsById(productId)
        || !progressReferenceBelongsToProduct(productId, sourceReference)) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Auditoria não encontrada neste produto.");
    }
    AgentTask task =
        taskRepository
            .findById(taskId)
            .filter(
                value ->
                    value.getProcessDefinition() != null
                        && Objects.equals(processDefinitionId, value.getProcessDefinition().getId())
                        && Objects.equals(sourceReference, value.getSourceReference()))
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Auditoria não encontrada neste processo e referência."));
    return new BusinessProcessTaskPromptAuditResponse(
        task.getId(),
        task.getSourceReference(),
        firstPresent(
            task.getExecutionPrompt(),
            landingExecution(task).map(GeraLandingStageExecution::getPrompt).orElse(null)),
        task.getExecutionAgentPrompt(),
        task.getExecutionActivityPrompt());
  }

  /**
   * Lê a auditoria integral de uma tarefa, mantendo a lista do processo restrita ao resumo leve.
   */
  @Transactional(readOnly = true)
  public BusinessProcessActivityExecutionResponse taskAudit(
      Long processDefinitionId, Long productId, Long taskId, String sourceReference) {
    Product product = requiredProduct(productId);
    if (!progressReferenceBelongsToProduct(productId, sourceReference)) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Auditoria não encontrada neste produto.");
    }
    AgentTask task =
        taskRepository
            .findById(taskId)
            .filter(
                value ->
                    value.getProcessDefinition() != null
                        && Objects.equals(processDefinitionId, value.getProcessDefinition().getId())
                        && Objects.equals(sourceReference, value.getSourceReference()))
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Auditoria não encontrada neste processo e referência."));
    return response(task, product.getInternalName(), true);
  }

  /**
   * Entrega a síntese ou interrupção da tarefa corrente sem carregar prompts, provas ou outras
   * tarefas.
   */
  @Transactional(readOnly = true)
  public BusinessProcessTaskHumanSummaryResponse taskHumanSummary(
      Long processDefinitionId, Long productId, Long taskId, String sourceReference) {
    if (!productRepository.existsById(productId)
        || !progressReferenceBelongsToProduct(productId, sourceReference))
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Resumo não encontrado neste produto.");
    var input =
        taskRepository
            .findHumanSummaryInput(taskId, processDefinitionId, sourceReference)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Resumo não encontrado neste contexto."));
    var task = new AgentTask();
    task.setId(input.taskId());
    task.setResultJson(input.resultJson());
    task.setStatus(input.status());
    task.setExecutionError(input.executionError());
    return new BusinessProcessTaskHumanSummaryResponse(AgentTaskResultView.humanSummary(task));
  }

  /** Valida a propriedade da referência exata sem ler auditorias de tarefas ou outro produto. */
  private boolean progressReferenceBelongsToProduct(Long productId, String reference) {
    if (reference == null || reference.length() > 200) return false;
    if (reference.startsWith("product:" + productId + "@")
        && reference.length() > ("product:" + productId + "@").length()) return true;
    if (reference.matches("experiment:[1-9][0-9]{0,17}")) {
      return experimentRepository.existsByIdAndProductId(
          Long.valueOf(reference.substring(11)), productId);
    }
    Matcher plan = COMMERCIAL_PLAN_REFERENCE.matcher(reference);
    return plan.matches()
        && commercialPlanRepository.findIdsByProductId(productId).stream()
            .anyMatch(id -> String.valueOf(id).equals(plan.group(1)));
  }

  /** Valida propriedade, ciclo e ficha antes de aceitar uma referência fornecida pela navegação. */
  private String exactReference(
      Product product,
      BusinessProcessDefinition process,
      Long cycleId,
      Long chainId,
      String requested,
      boolean execution) {
    if (requested == null || requested.isBlank()) return null;
    String reference = requested.trim();
    if (!progressReferenceBelongsToProduct(product.getId(), reference))
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Referência não encontrada neste produto.");
    if (cycleId != null && !reference.equals(cycleSource(cycleId, product, process, execution)))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "A referência não corresponde ao ciclo informado.");
    if (executionProfilePolicy != null)
      executionProfilePolicy.requireReference(
          product.getId(), reference, process, chainId, cycleId);
    return reference;
  }

  /** Mantém o contrato sem corpo usado por atividades de agente e comandos backend legados. */
  @Transactional
  public ProductProcessActivityExecutionRequestResponse requestProductActivityExecution(
      Long processDefinitionId, Long productId, String activityId) {
    return requestProductActivityExecution(processDefinitionId, productId, activityId, null);
  }

  /**
   * Inicia a atividade, revalida uma versão nova ou registra decisão humana após confirmação
   * explícita.
   */
  @Transactional
  public ProductProcessActivityExecutionRequestResponse requestProductActivityExecution(
      Long processDefinitionId,
      Long productId,
      String activityId,
      ProductProcessActivityExecutionRequest request) {
    return requestProductActivityExecution(
        processDefinitionId, productId, activityId, request, null);
  }

  /**
   * Executa contratos gerais e a ficha congelada com revalidação das provas e dos gates humanos.
   */
  @Transactional
  public ProductProcessActivityExecutionRequestResponse requestProductActivityExecution(
      Long processDefinitionId,
      Long productId,
      String activityId,
      ProductProcessActivityExecutionRequest request,
      Long learningCycleId) {
    return requestProductActivityExecution(
        processDefinitionId, productId, activityId, request, learningCycleId, null);
  }

  /** Executa no contexto informado após conferir aprovações e a retomada de um destino adotado. */
  @Transactional
  public ProductProcessActivityExecutionRequestResponse requestProductActivityExecution(
      Long processDefinitionId,
      Long productId,
      String activityId,
      ProductProcessActivityExecutionRequest request,
      Long learningCycleId,
      String requestedReference) {
    if (agentTaskService == null || experimentRepository == null) {
      throw new IllegalStateException("Execução de atividade não configurada neste ambiente.");
    }
    BusinessProcessDefinition process = requiredProcess(processDefinitionId);
    if (LearningCycleRules.PROCESS_CODE.equals(process.getProcessCode())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Retome o subprocesso pela atividade 6.4. Atena prepara a proposta automaticamente e o usuário aprova no formulário do ciclo.");
    }
    Product product = requiredProduct(productId);
    String explicitReference =
        exactReference(product, process, learningCycleId, null, requestedReference, true);
    if (Boolean.FALSE.equals(product.getAutomaticExecutionEnabled())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "O produto está em STOP e não pode iniciar novas atividades.");
    }
    JsonNode activity = requireTaskActivity(process, activityId);
    String normalizedActivityId = activity.path("id").asText();
    BusinessProcessActivityDefinition activityDefinition =
        activityDefinitionRepository
            .findByProcessDefinitionIdAndActivityId(process.getId(), normalizedActivityId)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A atividade publicada não possui definição operacional persistida."));
    List<String> responsibleAgentKeys = responsibleAgentKeys(activityDefinition);
    Optional<BackendProductProcessActivityExecutor> backendExecutor =
        backendActivityExecutor(process, activityDefinition);
    Optional<HumanProductProcessActivityExecutor> humanExecutor =
        humanActivityExecutor(process, activityDefinition);
    if (responsibleAgentKeys.isEmpty() && backendExecutor.isEmpty() && humanExecutor.isEmpty()) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "A atividade não possui contrato de execução configurado.");
    }
    List<Experiment> productExperiments = productExperiments(productId);
    List<CommercialPlan> productPlans = commercialPlanRepository.findByProductId(productId);
    Map<Long, Long> compactTaskStateProcessIds;
    List<AgentTask> processTasks;
    if (explicitReference == null) {
      compactTaskStateProcessIds = Map.of();
      processTasks =
          productProcessTasks(
              productPlans, productExperiments, productId, process.getProcessCode());
    } else {
      var compact = compactProductProcessTasks(explicitReference, process.getProcessCode());
      processTasks = compact.tasks();
      compactTaskStateProcessIds = compact.stateProcessDefinitionIds();
    }
    List<BusinessProcessActivityInstance> processInstances =
        productProcessActivityInstances(
            productPlans, productExperiments, productId, process.getProcessCode());
    String currentSourceReference =
        explicitReference != null
            ? explicitReference
            : learningCycleId == null
                ? resolveExecutionReference(
                    process,
                    product,
                    productExperiments,
                    productPlans,
                    processTasks,
                    processInstances)
                : cycleSource(learningCycleId, product, process, true);
    String sourceReference =
        currentSourceReference == null
            ? initialSourceReference(process, product, productExperiments, productPlans)
            : currentSourceReference;
    if (sourceReference == null) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "O produto ainda não possui experimento nem contrato privado para contextualizar a execução.");
    }
    var firstConstruction = firstConstruction(sourceReference, process);
    if (firstConstruction
        .filter(
            receipt ->
                !Objects.equals(productId, receipt.productId())
                    || !Objects.equals(learningCycleId, receipt.cycleId())
                    || !versionContinuity.released(receipt))
        .isPresent())
      throw new ResponseStatusException(HttpStatus.CONFLICT, FIRST_CONSTRUCTION_RESUME_REASON);
    ActivitySituation currentSituation =
        activitySituation(
            normalizedActivityId,
            processTasks.stream()
                .filter(task -> sourceReference.equals(task.getSourceReference()))
                .filter(task -> normalizedActivityId.equals(task.getProcessActivityId()))
                .filter(
                    task ->
                        belongsToSelectedProcessState(task, process, compactTaskStateProcessIds))
                .toList(),
            currentInstancesByActivityId(process.getId(), sourceReference, processInstances)
                .getOrDefault(normalizedActivityId, List.of()));
    if (executionProfilePolicy != null) {
      executionProfilePolicy.require(productId, sourceReference, process, normalizedActivityId);
    }
    if (!"PUBLISHED".equals(process.getStatus())
        && (executionProfilePolicy == null
            || !executionProfilePolicy.pins(sourceReference, process)))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "A atividade exige a versão publicada ou fixada na ficha desta execução.");
    List<AgentProductProcessActivityReadinessProvider> agentReadinessProviders =
        agentActivityReadinessProviders(process, activityDefinition);
    boolean freshExecutionRequired =
        requiresFreshExecution(
                agentReadinessProviders, process, activityDefinition, product, sourceReference)
            || backendExecutor
                .map(
                    executor ->
                        executor.requiresFreshExecution(
                            process, activityDefinition, product, sourceReference))
                .orElse(false);
    currentSituation = currentVersionSituation(currentSituation, freshExecutionRequired);
    requireRequestableActivityState(currentSituation.operationalState());
    if (backendExecutor.isPresent()) {
      BackendProductProcessActivityReadiness readiness =
          backendExecutor.get().readiness(process, activityDefinition, product, sourceReference);
      if (!readiness.ready()) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, readiness.reason());
      }
      BackendProductProcessActivityExecutionResult result =
          backendExecutor.get().execute(process, activityDefinition, product, sourceReference);
      return new ProductProcessActivityExecutionRequestResponse(
          process.getId(),
          product.getId(),
          normalizedActivityId,
          result.sourceReference(),
          List.of(),
          result.operationalState(),
          result.objectiveAchieved(),
          result.message());
    }
    if (humanExecutor.isPresent()) {
      HumanProductProcessActivityReadiness readiness =
          humanExecutor.get().readiness(process, activityDefinition, product, sourceReference);
      if (!readiness.ready()) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, readiness.reason());
      }
      HumanProductProcessActivityExecutionResult result =
          humanExecutor
              .get()
              .execute(process, activityDefinition, product, sourceReference, request);
      return new ProductProcessActivityExecutionRequestResponse(
          process.getId(),
          product.getId(),
          normalizedActivityId,
          result.sourceReference(),
          List.of(),
          result.operationalState(),
          result.objectiveAchieved(),
          result.message());
    }
    AgentProductProcessActivityReadiness agentReadiness =
        combinedAgentActivityReadiness(
            agentReadinessProviders, process, activityDefinition, product, sourceReference);
    if (agentReadiness != null && !agentReadiness.ready()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, agentReadiness.reason());
    }
    String activityName = activity.path("label").asText(normalizedActivityId);
    String objective = activityObjective(activity, activityDefinition, agentReadiness);
    List<AgentTaskResponse> requestedTasks =
        responsibleAgentKeys.stream()
            .map(
                agentKey ->
                    requestAgentAttempt(
                        new CreateAgentTaskRequest(
                            agentKey,
                            "Operador do Marketing Hub",
                            activityName + " · " + productDisplayName(product),
                            objective,
                            "HIGH",
                            sourceReference,
                            process.getId(),
                            normalizedActivityId,
                            false,
                            null),
                        freshExecutionRequired))
            .toList();
    return new ProductProcessActivityExecutionRequestResponse(
        process.getId(), product.getId(), normalizedActivityId, sourceReference, requestedTasks);
  }

  /** Preserva a idempotência normal e permite nova ocorrência somente por exigência do gate. */
  private AgentTaskResponse requestAgentAttempt(
      CreateAgentTaskRequest request, boolean freshExecutionRequired) {
    return freshExecutionRequired
        ? agentTaskService.retryBlockedByHumanOrRefreshPending(request, true)
        : agentTaskService.retryBlockedByHumanOrRefreshPending(request);
  }

  /** Consulta a política do domínio sem acoplar o motor BPM a uma versão ou produto concreto. */
  private boolean requiresFreshExecution(
      List<AgentProductProcessActivityReadinessProvider> providers,
      BusinessProcessDefinition process,
      BusinessProcessActivityDefinition activity,
      Product product,
      String sourceReference) {
    return sourceReference != null
        && providers.stream()
            .anyMatch(
                provider ->
                    provider.requiresFreshExecution(process, activity, product, sourceReference));
  }

  /**
   * Mantém conclusões e rejeições superadas na auditoria, sem confundir o estado da nova versão.
   */
  private ActivitySituation currentVersionSituation(
      ActivitySituation situation, boolean freshRequired) {
    if (!freshRequired || !List.of("COMPLETED", "BLOCKED").contains(situation.operationalState())) {
      return situation;
    }
    return new ActivitySituation(
        "NOT_STARTED",
        "O histórico foi preservado; a versão atual exige nova execução.",
        false,
        "NOT_RECORDED",
        null,
        null);
  }

  /** Reconhece estados sem trabalho ativo que podem receber uma tentativa após os gates atuais. */
  private boolean requestableActivityState(String operationalState) {
    return List.of("NOT_STARTED", "BLOCKED", "CANCELLED").contains(operationalState);
  }

  /**
   * Permite nova tentativa após cancelamento ou bloqueio, preservando conclusões e trabalho ativo.
   */
  private void requireRequestableActivityState(String operationalState) {
    if (requestableActivityState(operationalState)) return;
    if ("COMPLETED".equals(operationalState)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "O objetivo da atividade já foi atingido neste ciclo.");
    }
    throw new ResponseStatusException(
        HttpStatus.CONFLICT, "A atividade já possui execução ativa neste ciclo.");
  }

  /** Exige um produto existente antes de resolver suas referências operacionais. */
  private Product requiredProduct(Long productId) {
    return productRepository
        .findById(productId)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));
  }

  /** Lista as referências de experimento que pertencem diretamente ao produto. */
  private List<Experiment> productExperiments(Long productId) {
    return experimentRepository == null
        ? List.of()
        : experimentRepository.findByProductIdOrderByUpdatedAtDescIdDesc(productId);
  }

  /** Exige o resolvedor do ciclo para impedir retorno silencioso ao experimento legado. */
  private String cycleSource(
      Long cycleId, Product product, BusinessProcessDefinition process, boolean command) {
    if (learningCycleContext == null)
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Contexto de ciclo indisponível neste ambiente.");
    return learningCycleContext.source(cycleId, product, process, command);
  }

  /**
   * Prioriza o experimento operado e reconhece preparação privada por produto sem fabricar
   * contexto.
   */
  private String initialSourceReference(
      BusinessProcessDefinition process,
      Product product,
      List<Experiment> productExperiments,
      List<CommercialPlan> productPlans) {
    if ("operacao-otimizacao-experimento".equals(process.getProcessCode())) {
      Optional<Experiment> selected =
          productPlans.stream()
              .filter(
                  plan ->
                      plan.getStatus() == CommercialPlanStatus.IN_PROGRESS
                          || plan.getStatus() == CommercialPlanStatus.BLOCKED)
              .findFirst()
              .map(CommercialPlan::getExperiment)
              .flatMap(
                  experiment ->
                      productExperiments.stream()
                          .filter(
                              candidate -> Objects.equals(candidate.getId(), experiment.getId()))
                          .filter(
                              candidate ->
                                  candidate.getStatus() != null
                                      && candidate.getStatus() != ExperimentStatus.PLANNED)
                          .findFirst());
      Optional<Experiment> running =
          productExperiments.stream()
              .filter(experiment -> experiment.getStatus() == ExperimentStatus.RUNNING)
              .findFirst();
      Optional<Experiment> alreadyOperated =
          productExperiments.stream()
              .filter(experiment -> experiment.getStatus() != ExperimentStatus.PLANNED)
              .findFirst();
      return selected
          .or(() -> running)
          .or(() -> alreadyOperated)
          .map(experiment -> "experiment:" + experiment.getId())
          .orElse(null);
    }
    if (!productExperiments.isEmpty()) {
      return "experiment:" + productExperiments.getFirst().getId();
    }
    if ("pde-construction-approval".equals(process.getProcessCode())
        && "PDE_PRIVATE_VALIDATION_V1".equals(product.getValidationDefinitionVersion())) {
      return "product:" + product.getId() + "@private-validation-v1";
    }
    if ("pde-construction-approval".equals(process.getProcessCode())
        && usesPdeAgentValidationV1(product)) {
      return "product:" + product.getId() + "@agent-validation-v1";
    }
    if (Set.of(
                "pde-communication-sales-journey",
                "creative-production-approval",
                "landing-page-generation")
            .contains(process.getProcessCode())
        && "PDE_AGENT_VALIDATED_V1".equals(product.getValidationDefinitionVersion())) {
      return "product:" + product.getId() + "@agent-validation-v1";
    }
    return null;
  }

  /**
   * Mantém leitura e comando na seleção já operada do plano, inclusive pausada, e preserva o
   * fallback legado quando o plano não selecionou um experimento elegível do próprio produto.
   */
  private String resolveExecutionReference(
      BusinessProcessDefinition process,
      Product product,
      List<Experiment> productExperiments,
      List<CommercialPlan> productPlans,
      List<AgentTask> tasks,
      List<BusinessProcessActivityInstance> instances) {
    if ("operacao-otimizacao-experimento".equals(process.getProcessCode())) {
      return initialSourceReference(process, product, productExperiments, productPlans);
    }
    if ("pde-construction-approval".equals(process.getProcessCode())
        && usesPdeAgentValidationV1(product)) {
      return initialSourceReference(process, product, productExperiments, productPlans);
    }
    return currentExecutionReference(tasks, instances);
  }

  /** Limita a referência imutável da execução aos dois estados previstos pelo contrato v1. */
  private boolean usesPdeAgentValidationV1(Product product) {
    return product != null
        && Set.of("PDE_AGENT_VALIDATION_V1", "PDE_AGENT_VALIDATED_V1")
            .contains(product.getValidationDefinitionVersion());
  }

  /** Prefere o nome interno no título operacional sem expor ausência como texto vazio. */
  private String productDisplayName(Product product) {
    if (product.getInternalName() != null && !product.getInternalName().isBlank()) {
      return product.getInternalName();
    }
    return product.getName() == null || product.getName().isBlank()
        ? "Produto " + product.getId()
        : product.getName();
  }

  /** Lê da definição relacional versionada todos os agentes que precisam concluir a atividade. */
  private List<String> responsibleAgentKeys(BusinessProcessActivityDefinition definition) {
    if (definition.getDefinitionJson() == null || definition.getDefinitionJson().isBlank()) {
      return List.of();
    }
    try {
      return responsibleAgentKeys(objectMapper.readTree(definition.getDefinitionJson()));
    } catch (Exception ex) {
      LOGGER.error(
          "Falha ao ler executores da atividade BPM. activityDefinitionId={} activityId={}",
          definition.getId(),
          definition.getActivityId(),
          ex);
      return List.of();
    }
  }

  /** Valida a lista versionada de executores sem aceitar valores vazios ou duplicados. */
  private List<String> responsibleAgentKeys(JsonNode activity) {
    JsonNode values = activity.path("responsibleAgentKeys");
    if (!values.isArray()) return List.of();
    LinkedHashSet<String> keys = new LinkedHashSet<>();
    values.forEach(
        value -> {
          String key = textOrNull(value);
          if (key != null) keys.add(key);
        });
    return List.copyOf(keys);
  }

  /** Acrescenta o diagnóstico vigente à missão das atividades condicionais de retrabalho. */
  private String activityObjective(
      JsonNode activity,
      BusinessProcessActivityDefinition definition,
      AgentProductProcessActivityReadiness readiness) {
    String objective = activity.path("description").asText(activity.path("label").asText());
    if (!"ON_FUNCTIONAL_REJECTION".equals(activityMetadataText(definition, "activationMode"))
        || readiness == null
        || readiness.reason() == null
        || readiness.reason().isBlank()) {
      return objective;
    }
    return objective + " Diagnóstico vigente: " + readiness.reason();
  }

  /**
   * Lê um texto opcional da definição versionada sem permitir que JSON inválido libere comandos.
   */
  private String activityMetadataText(
      BusinessProcessActivityDefinition definition, String fieldName) {
    if (definition == null
        || definition.getDefinitionJson() == null
        || definition.getDefinitionJson().isBlank()) {
      return null;
    }
    try {
      return textOrNull(objectMapper.readTree(definition.getDefinitionJson()).path(fieldName));
    } catch (Exception ex) {
      LOGGER.error(
          "Falha ao ler metadado da atividade BPM. activityDefinitionId={} activityId={} field={}",
          definition.getId(),
          definition.getActivityId(),
          fieldName,
          ex);
      return null;
    }
  }

  /** Consulta o recibo de construção somente para a definição e o experimento informados. */
  private Optional<
          com.marketinghub.businessprocess.automation.v1.service.continuity
              .ProcessVersionContinuityLookup.FirstExecution>
      firstConstruction(String reference, BusinessProcessDefinition process) {
    if (versionContinuity == null || !"pde-construction-approval".equals(process.getProcessCode()))
      return Optional.empty();
    return versionContinuity.firstExecutionForReference(reference, process.getId());
  }

  /** Explica prontidão, versão publicada ou fixada e preservação das tentativas na auditoria. */
  private String executionRequestReason(
      BusinessProcessActivityDefinition definition,
      BusinessProcessDefinition process,
      String operationalState,
      List<String> responsibleAgents,
      boolean hasBackendExecutor,
      BackendProductProcessActivityReadiness backendReadiness,
      boolean hasHumanExecutor,
      HumanProductProcessActivityReadiness humanReadiness,
      boolean hasAgentReadinessProvider,
      AgentProductProcessActivityReadiness agentReadiness,
      boolean hasExecutionContext,
      boolean productExecutionEnabled,
      boolean pinnedVersion) {
    if (definition == null) return "Atividade histórica sem comando operacional.";
    if (!"PUBLISHED".equals(process.getStatus()) && !pinnedVersion) {
      return "Somente a versão publicada pode receber novas execuções.";
    }
    if ("COMPLETED".equals(operationalState)) {
      return "O objetivo da atividade já foi atingido neste ciclo.";
    }
    if (!requestableActivityState(operationalState)) {
      return "A atividade já possui execução registrada neste ciclo.";
    }
    if (hasBackendExecutor && backendReadiness != null && !backendReadiness.ready()) {
      return backendReadiness.reason();
    }
    if (!hasExecutionContext) {
      return "O produto ainda não possui experimento nem contrato privado para contextualizar a execução.";
    }
    if (!productExecutionEnabled) {
      return "O produto está em STOP e não pode iniciar novas atividades.";
    }
    if (hasHumanExecutor && humanReadiness != null && !humanReadiness.ready()) {
      return humanReadiness.reason();
    }
    if (hasAgentReadinessProvider && agentReadiness != null && !agentReadiness.ready()) {
      return agentReadiness.reason();
    }
    if (responsibleAgents.isEmpty() && !hasBackendExecutor && !hasHumanExecutor) {
      return "A atividade não possui contrato de execução configurado.";
    }
    if ("BLOCKED".equals(operationalState)) {
      return "A tentativa bloqueada será preservada e uma nova tarefa será aberta.";
    }
    if ("CANCELLED".equals(operationalState)) {
      return "A ocorrência cancelada será preservada e uma nova ocorrência será aberta no mesmo contexto.";
    }
    if (hasBackendExecutor && backendReadiness != null) return backendReadiness.reason();
    if (hasHumanExecutor && humanReadiness != null) return humanReadiness.reason();
    if (hasAgentReadinessProvider && agentReadiness != null) return agentReadiness.reason();
    return "A atividade está pronta para abrir todas as tarefas responsáveis.";
  }

  /** Monta o comando contextual, as peças revisadas e a consulta do subprocesso concluído. */
  private ProductProcessActivityExecutionControlResponse executionControl(
      BusinessProcessActivityDefinition definition,
      BusinessProcessDefinition process,
      String operationalState,
      List<String> responsibleAgents,
      boolean hasBackendExecutor,
      BackendProductProcessActivityReadiness backendReadiness,
      boolean hasHumanExecutor,
      HumanProductProcessActivityReadiness humanReadiness,
      boolean requestAvailable,
      String requestReason,
      boolean hasExecutionContext,
      boolean productExecutionEnabled,
      boolean subprocessReady) {
    if (definition == null) {
      return new ProductProcessActivityExecutionControlResponse(
          "HISTORICAL",
          "STATUS",
          null,
          "Atividade histórica preservada somente para auditoria.",
          false,
          requestReason,
          false,
          null,
          null,
          null,
          null,
          null,
          null,
          List.of());
    }
    if (hasHumanExecutor) {
      if (humanReadiness == null) {
        return new ProductProcessActivityExecutionControlResponse(
            "HUMAN",
            "APPROVAL",
            "Registrar decisão",
            "A atividade exige uma decisão humana explícita e auditável.",
            false,
            requestReason,
            true,
            "Confirmar decisão humana",
            "Revise objetivo, evidências e impacto antes de decidir.",
            null,
            null,
            null,
            null,
            List.of());
      }
      List<ProductProcessActivityRequirementResponse> requirements =
          humanReadiness.requirements().stream()
              .map(
                  requirement ->
                      new ProductProcessActivityRequirementResponse(
                          requirement.code(),
                          requirement.title(),
                          requirement.satisfied(),
                          requirement.detail(),
                          requirement.recommendation()))
              .toList();
      return new ProductProcessActivityExecutionControlResponse(
          "HUMAN",
          "APPROVAL",
          humanReadiness.actionLabel(),
          humanReadiness.description(),
          requestAvailable,
          requestReason,
          true,
          humanReadiness.confirmationTitle(),
          humanReadiness.confirmationMessage(),
          humanReadiness.confirmationToken(),
          humanReadiness.workspaceCode(),
          humanReadiness.workspaceReferenceId(),
          null,
          requirements,
          humanReadiness.decisionMode(),
          humanReadiness.auditEvidenceReference(),
          null,
          humanReadiness.reviewAssets());
    }
    if (hasBackendExecutor) {
      if (backendReadiness == null) {
        return new ProductProcessActivityExecutionControlResponse(
            "BACKEND",
            "COMMAND",
            null,
            "O backend possui um comando determinístico para esta atividade.",
            false,
            requestReason,
            false,
            null,
            null,
            null,
            null,
            null,
            null,
            List.of());
      }
      if (backendReadiness.targetProcessDefinitionId() != null) {
        return new ProductProcessActivityExecutionControlResponse(
            "BACKEND",
            "SUBPROCESS",
            "Abrir subprocesso",
            backendReadiness.description(),
            true,
            requestReason,
            false,
            null,
            null,
            null,
            null,
            null,
            backendReadiness.targetProcessDefinitionId(),
            backendReadiness.requirements(),
            "DETAILED",
            null,
            backendReadiness.navigationUrl());
      }
      return new ProductProcessActivityExecutionControlResponse(
          "BACKEND",
          backendReadiness.workspaceCode() == null ? "COMMAND" : "WORKSPACE",
          backendReadiness.actionLabel(),
          backendReadiness.description(),
          requestAvailable,
          requestReason,
          false,
          null,
          null,
          null,
          backendReadiness.workspaceCode(),
          backendReadiness.workspaceReferenceId(),
          null,
          backendReadiness.requirements(),
          "DETAILED",
          null,
          backendReadiness.navigationUrl());
    }
    if (!responsibleAgents.isEmpty()) {
      String configuredActionLabel = activityMetadataText(definition, "actionLabel");
      String configuredDescription = activityMetadataText(definition, "controlDescription");
      return new ProductProcessActivityExecutionControlResponse(
          "AGENT",
          "COMMAND",
          configuredActionLabel == null
              ? List.of("BLOCKED", "CANCELLED").contains(operationalState)
                  ? "Reiniciar tarefa"
                  : "Executar atividade"
              : configuredActionLabel,
          configuredDescription == null
              ? "Abre todas as tarefas responsáveis no mesmo ciclo auditável."
              : configuredDescription,
          requestAvailable,
          requestReason,
          false,
          null,
          null,
          null,
          null,
          null,
          null,
          List.of());
    }
    Optional<BusinessProcessDefinition> subprocess = publishedSubprocess(definition);
    if (subprocess.isPresent()) {
      boolean navigationAvailable = subprocessReady;
      String reason =
          navigationAvailable
              ? "Abra o subprocesso oficial; ele preserva tarefas, evidências e custos próprios."
              : requestReason;
      return new ProductProcessActivityExecutionControlResponse(
          "BACKEND",
          "SUBPROCESS",
          "Abrir subprocesso",
          "A atividade delega a execução ao subprocesso publicado e será concluída pelo backend a partir do resultado persistido.",
          navigationAvailable,
          reason,
          false,
          null,
          null,
          null,
          null,
          null,
          subprocess.get().getId(),
          List.of());
    }
    if (isBackendOwner(definition)) {
      return new ProductProcessActivityExecutionControlResponse(
          "BACKEND",
          "AUTOMATIC",
          null,
          "O backend deve concluir esta atividade a partir do evento ou resultado técnico correspondente.",
          false,
          "Nenhum comando manual é seguro para esta atividade; o backend ainda não recebeu o evento conclusivo.",
          false,
          null,
          null,
          null,
          null,
          null,
          null,
          List.of());
    }
    return new ProductProcessActivityExecutionControlResponse(
        "UNCONFIGURED",
        "STATUS",
        null,
        "A definição ainda não declarou uma forma operacional de execução.",
        false,
        requestReason,
        false,
        null,
        null,
        null,
        null,
        null,
        null,
        List.of());
  }

  /** Resolve a versão publicada do subprocesso sem expor código técnico como ação ao usuário. */
  private Optional<BusinessProcessDefinition> publishedSubprocess(
      BusinessProcessActivityDefinition definition) {
    if (definition.getSubprocessCode() == null || definition.getSubprocessCode().isBlank()) {
      return Optional.empty();
    }
    return processRepository.findFirstByProcessCodeAndStatusOrderByVersionNumberDesc(
        definition.getSubprocessCode(), "PUBLISHED");
  }

  /** Reconhece responsabilidades explícitas do backend sem delegar inferência ao frontend. */
  private boolean isBackendOwner(BusinessProcessActivityDefinition definition) {
    return definition.getOwnerName() != null
        && definition.getOwnerName().toLowerCase(java.util.Locale.ROOT).contains("backend");
  }

  /** Localiza o único executor backend compatível com a atividade publicada. */
  private Optional<BackendProductProcessActivityExecutor> backendActivityExecutor(
      BusinessProcessDefinition process, BusinessProcessActivityDefinition activityDefinition) {
    List<BackendProductProcessActivityExecutor> compatible =
        backendActivityExecutors.stream()
            .filter(executor -> executor.supports(process, activityDefinition))
            .toList();
    if (compatible.size() > 1) {
      throw new IllegalStateException(
          "Mais de um executor backend atende à atividade "
              + activityDefinition.getActivityId()
              + " do processo "
              + process.getProcessCode()
              + ".");
    }
    return compatible.stream().findFirst();
  }

  /** Localiza a única autoridade humana compatível com a atividade publicada. */
  private Optional<HumanProductProcessActivityExecutor> humanActivityExecutor(
      BusinessProcessDefinition process, BusinessProcessActivityDefinition activityDefinition) {
    List<HumanProductProcessActivityExecutor> compatible =
        humanActivityExecutors.stream()
            .filter(executor -> executor.supports(process, activityDefinition))
            .toList();
    if (compatible.size() > 1) {
      throw new IllegalStateException(
          "Mais de um executor humano atende à atividade "
              + activityDefinition.getActivityId()
              + " do processo "
              + process.getProcessCode()
              + ".");
    }
    return compatible.stream().findFirst();
  }

  /** Localiza todos os gates independentes aplicáveis à atividade atribuída a agente. */
  private List<AgentProductProcessActivityReadinessProvider> agentActivityReadinessProviders(
      BusinessProcessDefinition process, BusinessProcessActivityDefinition activityDefinition) {
    return agentActivityReadinessProviders.stream()
        .filter(provider -> provider.supports(process, activityDefinition))
        .toList();
  }

  /** Compõe os gates aplicáveis e preserva todos os motivos de bloqueio sem depender da ordem. */
  private AgentProductProcessActivityReadiness combinedAgentActivityReadiness(
      List<AgentProductProcessActivityReadinessProvider> providers,
      BusinessProcessDefinition process,
      BusinessProcessActivityDefinition activityDefinition,
      Product product,
      String sourceReference) {
    if (providers.isEmpty()) return null;
    List<AgentProductProcessActivityReadiness> evaluations =
        providers.stream()
            .map(
                provider ->
                    provider.readiness(process, activityDefinition, product, sourceReference))
            .toList();
    boolean ready = evaluations.stream().allMatch(AgentProductProcessActivityReadiness::ready);
    String reason =
        evaluations.stream()
            .filter(evaluation -> ready || !evaluation.ready())
            .map(AgentProductProcessActivityReadiness::reason)
            .filter(value -> value != null && !value.isBlank())
            .distinct()
            .collect(Collectors.joining(" "));
    return new AgentProductProcessActivityReadiness(
        ready,
        reason.isBlank()
            ? ready
                ? "Todos os pré-requisitos da atividade estão prontos."
                : "A atividade possui pré-requisito pendente."
            : reason);
  }

  /** Busca tarefas do produto, de seus planos e experimentos sem misturar outro processo. */
  private List<AgentTask> productProcessTasks(
      List<CommercialPlan> productPlans,
      List<Experiment> productExperiments,
      Long productId,
      String processCode) {
    Map<Long, AgentTask> uniqueTasks = new LinkedHashMap<>();
    for (CommercialPlan plan : productPlans) {
      taskRepository
          .findBySourceReferenceStartingWithAndProcessDefinitionProcessCodeOrderByUpdatedAtDescIdDesc(
              "commercial-plan:" + plan.getId() + "@", processCode)
          .stream()
          .filter(task -> task.getProcessDefinition() != null)
          .filter(task -> processCode.equals(task.getProcessDefinition().getProcessCode()))
          .forEach(task -> uniqueTasks.put(task.getId(), task));
    }
    for (Experiment experiment : productExperiments) {
      taskRepository
          .findBySourceReferenceAndProcessDefinitionProcessCodeOrderByCreatedAtAscIdAsc(
              "experiment:" + experiment.getId(), processCode)
          .stream()
          .filter(task -> task.getProcessDefinition() != null)
          .filter(task -> processCode.equals(task.getProcessDefinition().getProcessCode()))
          .forEach(task -> uniqueTasks.put(task.getId(), task));
    }
    taskRepository
        .findBySourceReferenceStartingWithAndProcessDefinitionProcessCodeOrderByUpdatedAtDescIdDesc(
            "product:" + productId + "@", processCode)
        .stream()
        .filter(task -> task.getProcessDefinition() != null)
        .filter(task -> processCode.equals(task.getProcessDefinition().getProcessCode()))
        .forEach(task -> uniqueTasks.put(task.getId(), task));
    return uniqueTasks.values().stream()
        .sorted(
            Comparator.comparing(
                    AgentTask::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(AgentTask::getId, Comparator.nullsLast(Comparator.reverseOrder())))
        .toList();
  }

  /** Converte a projeção SQL em tarefas resumidas para não hidratar LOBs na lista da atividade. */
  private CompactProductProcessTasks compactProductProcessTasks(
      String sourceReference, String processCode) {
    var snapshots = taskRepository.findProcessExecutionListSnapshots(sourceReference, processCode);
    return new CompactProductProcessTasks(
        snapshots.stream().map(this::compactTask).toList(),
        snapshots.stream()
            .filter(snapshot -> snapshot.activityInstanceProcessDefinitionId() != null)
            .collect(
                java.util.stream.Collectors.toUnmodifiableMap(
                    AgentTaskProcessExecutionListSnapshot::taskId,
                    AgentTaskProcessExecutionListSnapshot::activityInstanceProcessDefinitionId)));
  }

  /** Mantém tarefas leves e a versão de estado de suas instâncias sem hidratar provas extensas. */
  private record CompactProductProcessTasks(
      List<AgentTask> tasks, Map<Long, Long> stateProcessDefinitionIds) {}

  /** Reconstrói somente os campos de leitura da tarefa, preservando estado, custo e bloqueio. */
  private AgentTask compactTask(AgentTaskProcessExecutionListSnapshot snapshot) {
    BusinessProcessDefinition process = new BusinessProcessDefinition();
    process.setId(snapshot.processDefinitionId());
    process.setProcessCode(snapshot.processCode());
    process.setVersionNumber(snapshot.processVersionNumber());
    Agent agent = new Agent();
    agent.setAgentKey(snapshot.assignedAgentKey());
    agent.setNickname(snapshot.assignedAgentNickname());
    AgentTask task = new AgentTask();
    task.setId(snapshot.taskId());
    task.setProcessDefinition(process);
    task.setTitle(snapshot.title());
    task.setStatus(snapshot.status());
    task.setSourceReference(snapshot.sourceReference());
    task.setAssignedAgent(agent);
    task.setProcessActivityId(snapshot.processActivityId());
    task.setProcessActivityName(snapshot.processActivityName());
    task.setExecutionError(snapshot.executionError());
    task.setInputTokens(snapshot.inputTokens());
    task.setCachedInputTokens(snapshot.cachedInputTokens());
    task.setOutputTokens(snapshot.outputTokens());
    task.setEstimatedCostUsd(snapshot.estimatedCostUsd());
    task.setCostEstimationStatus(snapshot.costEstimationStatus());
    task.setCreatedAt(snapshot.createdAt());
    task.setReceivedAt(snapshot.receivedAt());
    task.setDeliveredAt(snapshot.deliveredAt());
    task.setUpdatedAt(snapshot.updatedAt());
    task.setExecutionModelCode(snapshot.executionModelCode());
    task.setExecutionMode(snapshot.executionMode());
    task.setExecutionReasoningEffort(snapshot.executionReasoningEffort());
    task.setBlockerCategory(snapshot.blockerCategory());
    task.setBlockerAction(snapshot.blockerAction());
    return task;
  }

  /** Busca ocorrências BPM do produto, dos planos e experimentos, inclusive sem tarefa. */
  private List<BusinessProcessActivityInstance> productProcessActivityInstances(
      List<CommercialPlan> productPlans,
      List<Experiment> productExperiments,
      Long productId,
      String processCode) {
    Map<Long, BusinessProcessActivityInstance> uniqueInstances = new LinkedHashMap<>();
    for (CommercialPlan plan : productPlans) {
      activityInstanceRepository
          .findAllByActivityDefinitionProcessDefinitionProcessCodeAndSourceReferenceStartingWithOrderByCreatedAtDescIdDesc(
              processCode, "commercial-plan:" + plan.getId() + "@")
          .forEach(instance -> uniqueInstances.put(instance.getId(), instance));
    }
    for (Experiment experiment : productExperiments) {
      activityInstanceRepository
          .findAllByActivityDefinitionProcessDefinitionProcessCodeAndSourceReferenceOrderByCreatedAtDescIdDesc(
              processCode, "experiment:" + experiment.getId())
          .forEach(instance -> uniqueInstances.put(instance.getId(), instance));
    }
    activityInstanceRepository
        .findAllByActivityDefinitionProcessDefinitionProcessCodeAndSourceReferenceStartingWithOrderByCreatedAtDescIdDesc(
            processCode, "product:" + productId + "@")
        .forEach(instance -> uniqueInstances.put(instance.getId(), instance));
    return uniqueInstances.values().stream()
        .sorted(
            Comparator.comparing(
                    BusinessProcessActivityInstance::getCreatedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(
                    BusinessProcessActivityInstance::getId,
                    Comparator.nullsLast(Comparator.reverseOrder())))
        .toList();
  }

  /** Reúne o vínculo principal e as atividades adicionais cobertas por cada tarefa composta. */
  private Map<Long, Set<String>> activityIdsByTask(
      List<AgentTask> tasks,
      BusinessProcessDefinition selectedProcess,
      Map<String, String> historicalActivityNames) {
    Map<Long, Set<String>> activityIds = new LinkedHashMap<>();
    tasks.forEach(
        task -> {
          LinkedHashSet<String> ids = new LinkedHashSet<>();
          if (task.getProcessActivityId() != null && !task.getProcessActivityId().isBlank()) {
            ids.add(task.getProcessActivityId());
          }
          activityIds.put(task.getId(), ids);
        });
    if (tasks.isEmpty()) return activityIds;
    List<AgentTaskActivityCoverage> coverages =
        activityCoverageRepository.findAllByAgentTaskIdIn(
            tasks.stream().map(AgentTask::getId).toList());
    coverages.stream()
        .filter(coverage -> coverage.getActivityDefinition() != null)
        .filter(
            coverage ->
                coverage.getActivityDefinition().getProcessDefinition() != null
                    && selectedProcess
                        .getProcessCode()
                        .equals(
                            coverage
                                .getActivityDefinition()
                                .getProcessDefinition()
                                .getProcessCode()))
        .forEach(
            coverage -> {
              historicalActivityNames.putIfAbsent(
                  coverage.getActivityDefinition().getActivityId(),
                  coverage.getActivityDefinition().getName());
              activityIds
                  .computeIfAbsent(
                      coverage.getAgentTask().getId(), ignored -> new LinkedHashSet<>())
                  .add(coverage.getActivityDefinition().getActivityId());
            });
    return activityIds;
  }

  /**
   * Projeta o estado e a validade atual das provas pela definição selecionada, preservando versões
   * e retornos condicionais superados na auditoria histórica. O destino preparado expõe comandos de
   * atividade somente após a retomada oficial.
   */
  private List<ProductProcessActivityExecutionGroupResponse> activityGroups(
      BusinessProcessDefinition selectedProcess,
      Map<Long, Long> compactTaskStateProcessIds,
      Map<String, List<AgentTask>> tasksByActivityId,
      Map<String, BusinessProcessActivityDefinition> selectedByActivityId,
      Map<String, String> historicalActivityNames,
      Map<Long, BusinessProcessActivityExecutionResponse> taskResponses,
      String currentExecutionReference,
      String readinessSourceReference,
      Map<String, List<BusinessProcessActivityInstance>> currentInstancesByActivityId,
      Product product,
      boolean hasExecutionContext,
      boolean productExecutionEnabled) {
    List<ProductProcessActivityExecutionGroupResponse> groups = new java.util.ArrayList<>();
    boolean awaitingResume =
        firstConstruction(currentExecutionReference, selectedProcess)
            .filter(receipt -> !versionContinuity.released(receipt))
            .isPresent();
    int sequence = 1;
    for (Map.Entry<String, List<AgentTask>> entry : tasksByActivityId.entrySet()) {
      BusinessProcessActivityDefinition definition = selectedByActivityId.get(entry.getKey());
      List<BusinessProcessActivityExecutionResponse> executions =
          entry.getValue().stream().map(task -> taskResponses.get(task.getId())).toList();
      List<AgentTask> currentExecutionTasks =
          entry.getValue().stream()
              .filter(
                  task ->
                      currentExecutionReference == null
                          || currentExecutionReference.equals(task.getSourceReference()))
              .filter(
                  task ->
                      belongsToSelectedProcessState(
                          task, selectedProcess, compactTaskStateProcessIds))
              .toList();
      ActivitySituation situation =
          activitySituation(
              entry.getKey(),
              currentExecutionTasks,
              currentInstancesByActivityId.getOrDefault(entry.getKey(), List.of()));
      List<String> responsibleAgents =
          definition == null ? List.of() : responsibleAgentKeys(definition);
      Optional<BackendProductProcessActivityExecutor> backendExecutor =
          definition == null
              ? Optional.empty()
              : backendActivityExecutor(selectedProcess, definition);
      BackendProductProcessActivityReadiness backendReadiness =
          backendExecutor
              .filter(
                  executor ->
                      (hasExecutionContext && readinessSourceReference != null)
                          || executor.supportsReadinessWithoutExecutionContext())
              .map(
                  executor ->
                      executor.readiness(
                          selectedProcess, definition, product, readinessSourceReference))
              .orElse(null);
      Optional<HumanProductProcessActivityExecutor> humanExecutor =
          definition == null
              ? Optional.empty()
              : humanActivityExecutor(selectedProcess, definition);
      HumanProductProcessActivityReadiness humanReadiness =
          humanExecutor
              .filter(ignored -> hasExecutionContext && readinessSourceReference != null)
              .map(
                  executor ->
                      executor.readiness(
                          selectedProcess, definition, product, readinessSourceReference))
              .orElse(null);
      List<AgentProductProcessActivityReadinessProvider> agentReadinessProviders =
          definition == null
              ? List.of()
              : agentActivityReadinessProviders(selectedProcess, definition);
      AgentProductProcessActivityReadiness agentReadiness =
          hasExecutionContext && readinessSourceReference != null
              ? combinedAgentActivityReadiness(
                  agentReadinessProviders,
                  selectedProcess,
                  definition,
                  product,
                  readinessSourceReference)
              : null;
      situation =
          currentVersionSituation(
              situation,
              requiresFreshExecution(
                      agentReadinessProviders,
                      selectedProcess,
                      definition,
                      product,
                      readinessSourceReference)
                  || backendExecutor
                      .map(
                          executor ->
                              executor.requiresFreshExecution(
                                  selectedProcess, definition, product, readinessSourceReference))
                      .orElse(false));
      boolean selectedVersionActivity =
          definition != null
              && conditionalActivitySelected(definition, situation, executions, agentReadiness);
      boolean stateAllowsRequest = requestableActivityState(situation.operationalState());
      boolean pinnedVersion =
          executionProfilePolicy != null
              && executionProfilePolicy.pins(currentExecutionReference, selectedProcess);
      boolean executionRequestAvailable =
          definition != null
              && !awaitingResume
              && ("PUBLISHED".equals(selectedProcess.getStatus()) || pinnedVersion)
              && hasExecutionContext
              && productExecutionEnabled
              && ((!responsibleAgents.isEmpty()
                      && stateAllowsRequest
                      && (agentReadiness == null || agentReadiness.ready()))
                  || (backendExecutor.isPresent()
                      && stateAllowsRequest
                      && backendReadiness != null
                      && backendReadiness.ready())
                  || (humanExecutor.isPresent()
                      && stateAllowsRequest
                      && humanReadiness != null
                      && humanReadiness.ready()));
      String executionRequestReason =
          awaitingResume && definition != null
              ? FIRST_CONSTRUCTION_RESUME_REASON
              : executionRequestReason(
                  definition,
                  selectedProcess,
                  situation.operationalState(),
                  responsibleAgents,
                  backendExecutor.isPresent(),
                  backendReadiness,
                  humanExecutor.isPresent(),
                  humanReadiness,
                  !agentReadinessProviders.isEmpty(),
                  agentReadiness,
                  hasExecutionContext,
                  productExecutionEnabled,
                  pinnedVersion);
      ProductProcessActivityExecutionControlResponse executionControl =
          executionControl(
              definition,
              selectedProcess,
              situation.operationalState(),
              responsibleAgents,
              backendExecutor.isPresent(),
              backendReadiness,
              humanExecutor.isPresent(),
              humanReadiness,
              executionRequestAvailable,
              executionRequestReason,
              hasExecutionContext,
              productExecutionEnabled,
              agentReadiness == null || agentReadiness.ready());
      String activityName =
          definition != null
              ? definition.getName()
              : UNLINKED_ACTIVITY_ID.equals(entry.getKey())
                  ? "Tarefas sem atividade BPM vinculada"
                  : historicalActivityNames.getOrDefault(entry.getKey(), entry.getKey());
      groups.add(
          new ProductProcessActivityExecutionGroupResponse(
              definition == null ? null : definition.getId(),
              entry.getKey(),
              activityName,
              definition == null ? null : definition.getObjective(),
              definition == null ? null : definition.getOwnerName(),
              sequence++,
              selectedVersionActivity,
              situation.operationalState(),
              agentReadiness != null
                      && ("NOT_STARTED".equals(situation.operationalState())
                          || (!agentReadiness.ready()
                              && "BLOCKED".equals(situation.operationalState())))
                  ? agentReadiness.reason()
                  : backendReadiness != null
                          && !backendReadiness.ready()
                          && "NOT_STARTED".equals(situation.operationalState())
                      ? backendReadiness.reason()
                      : situation.stateReason(),
              situation.objectiveAchieved(),
              situation.stateEvidence(),
              situation.activityInstanceId(),
              situation.occurrenceNumber(),
              executions.size(),
              executions,
              executionRequestAvailable,
              executionRequestReason,
              executionControl));
    }
    if (executionProfilePolicy != null) {
      groups =
          executionProfilePolicy.decorate(
              product.getId(), currentExecutionReference, selectedProcess, groups);
    }
    groups =
        ProductProcessConditionalActivityResolver.resolve(
            groups, selectedByActivityId, objectMapper);
    return ProductProcessActivityRecoveryResolver.resolve(
        groups,
        selectedByActivityId,
        objectMapper,
        selectedProcess.getId(),
        currentExecutionReference);
  }

  /** Exclui do estado atual tarefas vinculadas por instância a outra versão do processo. */
  private boolean belongsToSelectedProcessState(
      AgentTask task,
      BusinessProcessDefinition selectedProcess,
      Map<Long, Long> compactTaskStateProcessIds) {
    BusinessProcessActivityInstance instance = task.getActivityInstance();
    if (instance != null
        && instance.getActivityDefinition() != null
        && instance.getActivityDefinition().getProcessDefinition() != null) {
      return Objects.equals(
          selectedProcess.getId(), instance.getActivityDefinition().getProcessDefinition().getId());
    }
    Long compactStateProcessId = compactTaskStateProcessIds.get(task.getId());
    return compactStateProcessId == null
        || Objects.equals(selectedProcess.getId(), compactStateProcessId);
  }

  /**
   * Expõe a rota condicional quando o domínio identifica bloqueio recuperável ou histórico próprio.
   */
  private boolean conditionalActivitySelected(
      BusinessProcessActivityDefinition definition,
      ActivitySituation situation,
      List<BusinessProcessActivityExecutionResponse> executions,
      AgentProductProcessActivityReadiness readiness) {
    if (!"ON_FUNCTIONAL_REJECTION".equals(activityMetadataText(definition, "activationMode"))) {
      return true;
    }
    return !executions.isEmpty()
        || !"NOT_STARTED".equals(situation.operationalState())
        || (readiness != null && readiness.ready());
  }

  /**
   * Identifica a execução mais recente do processo para impedir que um ciclo antigo masque a
   * situação atual do produto.
   */
  private String currentExecutionReference(
      List<AgentTask> tasks, List<BusinessProcessActivityInstance> instances) {
    return java.util.stream.Stream.concat(
            tasks.stream()
                .map(
                    task ->
                        new ExecutionReferenceCandidate(
                            task.getSourceReference(), task.getCreatedAt(), task.getId())),
            instances.stream()
                .map(
                    instance ->
                        new ExecutionReferenceCandidate(
                            instance.getSourceReference(),
                            instance.getCreatedAt(),
                            instance.getId())))
        .filter(candidate -> candidate.sourceReference() != null)
        .filter(candidate -> !candidate.sourceReference().isBlank())
        .sorted(
            Comparator.comparing(
                    ExecutionReferenceCandidate::createdAt,
                    Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(
                    ExecutionReferenceCandidate::id,
                    Comparator.nullsLast(Comparator.reverseOrder())))
        .map(ExecutionReferenceCandidate::sourceReference)
        .findFirst()
        .orElse(null);
  }

  /** Agrupa as ocorrências da versão selecionada que pertencem ao ciclo operacional atual. */
  private Map<String, List<BusinessProcessActivityInstance>> currentInstancesByActivityId(
      Long processDefinitionId,
      String currentExecutionReference,
      List<BusinessProcessActivityInstance> instances) {
    Map<String, List<BusinessProcessActivityInstance>> byActivityId = new LinkedHashMap<>();
    if (currentExecutionReference == null) return byActivityId;
    instances.stream()
        .filter(instance -> currentExecutionReference.equals(instance.getSourceReference()))
        .filter(instance -> instance.getActivityDefinition() != null)
        .filter(instance -> instance.getActivityDefinition().getProcessDefinition() != null)
        .filter(
            instance ->
                processDefinitionId.equals(
                    instance.getActivityDefinition().getProcessDefinition().getId()))
        .forEach(
            instance ->
                byActivityId
                    .computeIfAbsent(
                        instance.getActivityDefinition().getActivityId(),
                        ignored -> new java.util.ArrayList<>())
                    .add(instance));
    return byActivityId;
  }

  /** Usa primeiro a instância BPM da própria atividade e mantém fallback explícito para legados. */
  private ActivitySituation activitySituation(
      String activityId,
      List<AgentTask> activityTasks,
      List<BusinessProcessActivityInstance> activityInstances) {
    Optional<BusinessProcessActivityInstance> latestInstance =
        latestMatchingActivityInstance(activityId, activityTasks, activityInstances);
    if (latestInstance.isPresent()) {
      BusinessProcessActivityInstance instance = latestInstance.get();
      return new ActivitySituation(
          instance.getStatus(),
          activityInstanceStateReason(instance),
          instance.isObjectiveAchieved(),
          instance.getEvidenceQuality(),
          instance.getId(),
          instance.getOccurrenceNumber());
    }
    if (activityTasks.isEmpty()) {
      return new ActivitySituation(
          "NOT_STARTED",
          "Nenhuma tarefa ou instância foi registrada para esta atividade.",
          false,
          "NOT_RECORDED",
          null,
          null);
    }

    List<AgentTask> currentAttempts = currentTaskAttempts(activityTasks);
    String operationalState = aggregateTaskStatus(currentAttempts);
    AgentTask latestTask = activityTasks.getFirst();
    boolean directLegacyTask = activityId.equals(latestTask.getProcessActivityId());
    String evidence = directLegacyTask ? "LEGACY_TASK" : "COMPOSITE_TASK_COVERAGE";
    return new ActivitySituation(
        operationalState,
        taskStateReason(operationalState, evidence, currentAttempts, latestTask),
        "COMPLETED".equals(operationalState),
        evidence,
        null,
        null);
  }

  /** Seleciona somente a ocorrência mais recente vinculada diretamente à atividade consultada. */
  private Optional<BusinessProcessActivityInstance> latestMatchingActivityInstance(
      String activityId,
      List<AgentTask> activityTasks,
      List<BusinessProcessActivityInstance> activityInstances) {
    return java.util.stream.Stream.concat(
            activityInstances.stream(),
            activityTasks.stream().map(AgentTask::getActivityInstance).filter(Objects::nonNull))
        .filter(Objects::nonNull)
        .filter(instance -> instance.getActivityDefinition() != null)
        .filter(instance -> activityId.equals(instance.getActivityDefinition().getActivityId()))
        .max(
            Comparator.comparing(
                    BusinessProcessActivityInstance::getUpdatedAt,
                    Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(
                    BusinessProcessActivityInstance::getId,
                    Comparator.nullsFirst(Comparator.naturalOrder())));
  }

  /**
   * Mantém a tentativa mais recente de cada responsável ao projetar tarefas legadas ou compostas.
   */
  private List<AgentTask> currentTaskAttempts(List<AgentTask> activityTasks) {
    Map<String, AgentTask> latestByAgent = new LinkedHashMap<>();
    activityTasks.forEach(
        task -> latestByAgent.putIfAbsent(task.getAssignedAgent().getAgentKey(), task));
    return List.copyOf(latestByAgent.values());
  }

  /** Consolida os estados persistidos das tentativas quando não existe instância da atividade. */
  private String aggregateTaskStatus(List<AgentTask> attempts) {
    if (attempts.stream().anyMatch(task -> "IN_PROGRESS".equals(task.getStatus()))) {
      return "IN_PROGRESS";
    }
    if (attempts.stream().anyMatch(task -> "BLOCKED".equals(task.getStatus()))) {
      return "BLOCKED";
    }
    if (attempts.stream().anyMatch(task -> "PENDING".equals(task.getStatus()))) {
      return "PENDING";
    }
    if (!attempts.isEmpty()
        && attempts.stream().allMatch(task -> "COMPLETED".equals(task.getStatus()))) {
      return "COMPLETED";
    }
    return "CANCELLED";
  }

  /** Expõe a causa persistida de bloqueio ou dispensa, sem confundir adiamento com conclusão. */
  private String activityInstanceStateReason(BusinessProcessActivityInstance instance) {
    return switch (instance.getStatus()) {
      case "COMPLETED" -> "Objetivo da atividade atingido na instância BPM.";
      case "BLOCKED" ->
          firstPresent(
              instance.getBlockedReason(),
              "Atividade bloqueada por uma tentativa ainda não resolvida.");
      case "IN_PROGRESS" -> "Atividade em execução pelo responsável.";
      case "PENDING" -> "Atividade aguardando execução ou liberação pelo backend.";
      case "CANCELLED" -> "Atividade encerrada sem atingir o objetivo.";
      case "NOT_APPLICABLE" ->
          firstPresent(
              instance.getBlockedReason(),
              "Atividade dispensada neste escopo; objetivo não comprovado.");
      default -> "Estado operacional registrado na instância BPM.";
    };
  }

  /**
   * Explica o fallback auditável usado para tarefas compostas e registros anteriores à instância.
   */
  private String taskStateReason(
      String operationalState,
      String evidence,
      List<AgentTask> currentAttempts,
      AgentTask latestTask) {
    return switch (operationalState) {
      case "COMPLETED" ->
          "COMPOSITE_TASK_COVERAGE".equals(evidence)
              ? "Atividade comprovadamente coberta pela tarefa composta #"
                  + latestTask.getId()
                  + "."
              : "Atividade concluída em tarefa legada, sem instância BPM vinculada.";
      case "BLOCKED" ->
          currentAttempts.stream()
              .filter(task -> "BLOCKED".equals(task.getStatus()))
              .map(AgentTask::getExecutionError)
              .filter(Objects::nonNull)
              .filter(value -> !value.isBlank())
              .findFirst()
              .orElse("Atividade bloqueada por uma tarefa ainda não resolvida.");
      case "IN_PROGRESS" -> "Atividade em execução pelo responsável.";
      case "PENDING" -> "Atividade aguardando execução ou liberação pelo backend.";
      case "CANCELLED" -> "Atividade encerrada sem atingir o objetivo.";
      default -> "Estado consolidado pelas tarefas persistidas.";
    };
  }

  /** Resume o progresso da versão selecionada e aponta a atividade que exige atenção primeiro. */
  private ProductProcessSituation processSituation(
      List<ProductProcessActivityExecutionGroupResponse> activities) {
    List<ProductProcessActivityExecutionGroupResponse> selectedActivities =
        activities.stream()
            .filter(ProductProcessActivityExecutionGroupResponse::selectedVersionActivity)
            .toList();
    int completed =
        (int)
            selectedActivities.stream()
                .filter(ProductProcessActivityExecutionGroupResponse::objectiveAchieved)
                .count();
    int blocked =
        (int)
            selectedActivities.stream()
                .filter(activity -> "BLOCKED".equals(activity.operationalState()))
                .count();
    int omitted =
        (int)
            selectedActivities.stream()
                .filter(
                    activity ->
                        Set.of("HISTORICAL", "NOT_APPLICABLE", "RECORDED")
                            .contains(activity.operationalState()))
                .count();
    int remaining = selectedActivities.size() - completed - omitted;
    boolean objectiveAchieved = !selectedActivities.isEmpty() && remaining == 0;
    String operationalState =
        processOperationalState(selectedActivities, objectiveAchieved, completed, blocked);
    ProductProcessActivityExecutionGroupResponse currentActivity =
        objectiveAchieved ? null : currentActivity(selectedActivities);
    return new ProductProcessSituation(
        operationalState,
        objectiveAchieved,
        selectedActivities.size(),
        completed,
        remaining,
        blocked,
        currentActivity);
  }

  /** Classifica progresso e encerramento explícito sem transformar prova parcial em conclusão. */
  private String processOperationalState(
      List<ProductProcessActivityExecutionGroupResponse> activities,
      boolean objectiveAchieved,
      int completed,
      int blocked) {
    if (activities.isEmpty()) return "NOT_RECORDED";
    if (objectiveAchieved) return "COMPLETED";
    if (blocked > 0) return "BLOCKED";
    if (activities.stream()
        .anyMatch(activity -> "IN_PROGRESS".equals(activity.operationalState()))) {
      return "IN_PROGRESS";
    }
    if (activities.stream().noneMatch(activity -> "PENDING".equals(activity.operationalState()))
        && activities.stream()
            .map(ProductProcessActivityExecutionGroupResponse::executionControl)
            .filter(Objects::nonNull)
            .flatMap(
                control ->
                    control.requirements() == null
                        ? java.util.stream.Stream.empty()
                        : control.requirements().stream())
            .anyMatch(
                requirement ->
                    "EXPERIMENT_REFERENCE_CLOSED".equals(requirement.code())
                        && !requirement.satisfied())) return "CLOSED";
    if (completed > 0) return "IN_PROGRESS";
    if (activities.stream().anyMatch(activity -> "PENDING".equals(activity.operationalState()))) {
      return "PENDING";
    }
    if (activities.stream().allMatch(activity -> "CANCELLED".equals(activity.operationalState()))) {
      return "CANCELLED";
    }
    return "NOT_STARTED";
  }

  /** Prioriza correção ativa ou nova revisão acionável sem destacar uma correção inerte. */
  private ProductProcessActivityExecutionGroupResponse currentActivity(
      List<ProductProcessActivityExecutionGroupResponse> activities) {
    Optional<ProductProcessActivityExecutionGroupResponse> actionable =
        activities.stream()
            .filter(activity -> "prototypeCorrection".equals(activity.activityId()))
            .filter(activity -> !activity.objectiveAchieved())
            .filter(
                activity ->
                    activity.executionRequestAvailable()
                        || Set.of("PENDING", "IN_PROGRESS").contains(activity.operationalState()))
            .findFirst();
    if (actionable.isPresent()) return actionable.get();
    if (activities.stream()
        .anyMatch(
            activity ->
                "prototypeCorrection".equals(activity.activityId())
                    && "BLOCKED".equals(activity.operationalState())
                    && !activity.executionRequestAvailable())) {
      var available =
          activities.stream()
              .filter(ProductProcessActivityExecutionGroupResponse::executionRequestAvailable)
              .findFirst();
      if (available.isPresent()) return available.get();
    }
    for (String state : List.of("BLOCKED", "IN_PROGRESS", "PENDING", "NOT_STARTED", "CANCELLED")) {
      Optional<ProductProcessActivityExecutionGroupResponse> matching =
          activities.stream()
              .filter(activity -> state.equals(activity.operationalState()))
              .filter(
                  activity ->
                      !"prototypeCorrection".equals(activity.activityId())
                          || activity.executionRequestAvailable()
                          || Set.of("PENDING", "IN_PROGRESS").contains(activity.operationalState()))
              .findFirst();
      if (matching.isPresent()) return matching.get();
    }
    return activities.stream()
        .filter(activity -> !activity.objectiveAchieved())
        .filter(
            activity ->
                !"prototypeCorrection".equals(activity.activityId())
                    || activity.executionRequestAvailable())
        .findFirst()
        .orElse(null);
  }

  /** Representa a situação auditável de uma atividade antes de montar o contrato público. */
  private record ActivitySituation(
      String operationalState,
      String stateReason,
      boolean objectiveAchieved,
      String stateEvidence,
      Long activityInstanceId,
      Integer occurrenceNumber) {}

  /** Representa o resumo gerencial da versão de processo vinculada ao produto. */
  private record ProductProcessSituation(
      String operationalState,
      boolean objectiveAchieved,
      int selectedActivityCount,
      int completedActivityCount,
      int remainingActivityCount,
      int blockedActivityCount,
      ProductProcessActivityExecutionGroupResponse currentActivity) {}

  /** Representa uma referência operacional candidata com sua ordem de criação auditável. */
  private record ExecutionReferenceCandidate(String sourceReference, Instant createdAt, Long id) {}

  /** Soma custo estimado uma única vez por tarefa, mesmo quando ela cobre várias atividades. */
  private BigDecimal knownEstimatedCost(List<AgentTask> tasks) {
    return tasks.stream()
        .map(AgentTask::getEstimatedCostUsd)
        .filter(java.util.Objects::nonNull)
        .reduce(BigDecimal.ZERO.setScale(8), BigDecimal::add)
        .setScale(8, RoundingMode.HALF_UP);
  }

  /** Classifica a cobertura financeira do conjunto único de tarefas do produto. */
  private String costCoverage(List<AgentTask> tasks) {
    if (tasks.isEmpty()) return "NO_EXECUTIONS";
    long covered =
        tasks.stream()
            .filter(
                task ->
                    task.getEstimatedCostUsd() != null
                        || "NOT_APPLICABLE".equals(task.getCostEstimationStatus()))
            .count();
    if (covered == tasks.size()) return "COMPLETE";
    return tasks.stream().anyMatch(task -> task.getEstimatedCostUsd() != null)
        ? "PARTIAL"
        : "NOT_REPORTED";
  }

  /** Exige uma definição existente antes de consultar seu histórico operacional. */
  private BusinessProcessDefinition requiredProcess(Long processDefinitionId) {
    return processRepository
        .findById(processDefinitionId)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Processo não encontrado."));
  }

  /** Lê o grafo persistido e impede que corrupção altere silenciosamente a ordem operacional. */
  private JsonNode processDiagram(BusinessProcessDefinition process) {
    if (process.getDiagramJson() == null || process.getDiagramJson().isBlank()) return null;
    try {
      return objectMapper.readTree(process.getDiagramJson());
    } catch (Exception ex) {
      LOGGER.error(
          "Falha ao ler grafo BPM para ordenar atividades. processDefinitionId={}",
          process.getId(),
          ex);
      throw new IllegalStateException("O grafo persistido do processo está inválido.", ex);
    }
  }

  /** Confirma que o identificador pertence a uma atividade executável da definição selecionada. */
  private JsonNode requireTaskActivity(BusinessProcessDefinition process, String activityId) {
    String normalized = activityId == null ? "" : activityId.trim();
    if (normalized.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Atividade não informada.");
    }
    try {
      JsonNode nodes = objectMapper.readTree(process.getDiagramJson()).path("nodes");
      return StreamSupport.stream(nodes.spliterator(), false)
          .filter(
              node ->
                  normalized.equals(node.path("id").asText())
                      && "TASK".equals(node.path("type").asText()))
          .findFirst()
          .orElseThrow(
              () ->
                  new ResponseStatusException(
                      HttpStatus.NOT_FOUND, "Atividade não encontrada neste processo."));
    } catch (ResponseStatusException ex) {
      throw ex;
    } catch (Exception ex) {
      LOGGER.error(
          "Falha ao ler diagrama para consultar execuções BPM. processDefinitionId={} activityId={}",
          process.getId(),
          normalized,
          ex);
      throw new IllegalStateException("Não foi possível ler o diagrama do processo.", ex);
    }
  }

  /** Converte a tarefa em uma execução sem perder versão, estado, custo ou conteúdo auditado. */
  private BusinessProcessActivityExecutionResponse response(AgentTask task) {
    return response(task, productInternalName(task));
  }

  /** Converte a tarefa usando a identidade de produto já validada pelo contexto da consulta. */
  private BusinessProcessActivityExecutionResponse response(
      AgentTask task, String knownProductInternalName) {
    return response(task, knownProductInternalName, true);
  }

  /**
   * Projeta a síntese humana também na leitura leve, sem retransmitir prompts ou provas extensas.
   */
  private BusinessProcessActivityExecutionResponse response(
      AgentTask task, String knownProductInternalName, boolean includePromptAudit) {
    BusinessProcessDefinition process = task.getProcessDefinition();
    Optional<GeraLandingStageExecution> technicalExecution =
        includePromptAudit ? landingExecution(task) : Optional.empty();
    return new BusinessProcessActivityExecutionResponse(
        task.getId(),
        process.getId(),
        process.getVersionNumber(),
        task.getTitle(),
        task.getStatus(),
        task.getSourceReference(),
        task.getAssignedAgent().getAgentKey(),
        task.getAssignedAgent().getNickname(),
        includePromptAudit
            ? technicalExecution
                .map(GeraLandingStageExecution::getModelResponse)
                .filter(value -> !value.isBlank())
                .orElse(task.getResultJson())
            : null,
        includePromptAudit ? task.getEvidenceJson() : null,
        includePromptAudit
            ? task.getExecutionError()
            : AgentTaskResultView.businessReason(task.getExecutionError()),
        task.getInputTokens(),
        task.getCachedInputTokens(),
        task.getOutputTokens(),
        task.getEstimatedCostUsd(),
        task.getCostEstimationStatus(),
        task.getCreatedAt(),
        technicalExecution
            .map(GeraLandingStageExecution::getProcessingStartedAt)
            .orElse(task.getReceivedAt()),
        technicalExecution.map(GeraLandingStageExecution::getCompletedAt).orElse(finishedAt(task)),
        firstPresent(
            executionModelCode(task),
            technicalExecution.map(GeraLandingStageExecution::getOpenAiModel).orElse(null)),
        task.getExecutionMode(),
        executionReasoningEffort(task, technicalExecution.orElse(null)),
        knownProductInternalName,
        includePromptAudit
            ? firstPresent(
                task.getExecutionPrompt(),
                technicalExecution.map(GeraLandingStageExecution::getPrompt).orElse(null))
            : null,
        includePromptAudit ? task.getExecutionAgentPrompt() : null,
        includePromptAudit ? task.getExecutionActivityPrompt() : null,
        includePromptAudit
            ? AgentTaskAuditView.blockerGuidance(task)
            : compactBlockerGuidance(task),
        includePromptAudit ? AgentTaskAuditView.accessedUrls(task) : List.of(),
        includePromptAudit ? AgentTaskAuditView.visualEvidence(task) : List.of(),
        includePromptAudit ? AgentTaskResultView.section(task, "visualAudit") : null,
        includePromptAudit ? AgentTaskResultView.section(task, "purchaseEmotion") : null,
        AgentTaskResultView.humanSummary(task));
  }

  /** Mantém a ação de desbloqueio visível na lista sem carregar links ou provas extensas. */
  private AgentTaskBlockerGuidanceResponse compactBlockerGuidance(AgentTask task) {
    if (task.getBlockerCategory() == null || task.getBlockerAction() == null) return null;
    return new AgentTaskBlockerGuidanceResponse(
        task.getBlockerCategory(), task.getBlockerAction(), List.of());
  }

  /** Recupera a chamada real de Dédalo correlacionada à tarefa composta, quando existente. */
  private Optional<GeraLandingStageExecution> landingExecution(AgentTask task) {
    if (landingExecutionRepository == null
        || task.getAssignedAgent() == null
        || !"landing-generator".equals(task.getAssignedAgent().getAgentKey())
        || task.getProcessDefinition() == null
        || !"landing-page-generation".equals(task.getProcessDefinition().getProcessCode())) {
      return Optional.empty();
    }
    return landingExecutionRepository
        .findTop20ByStageCodeAndAutonomousCycleIdOrderByExecutionRequestedAtDesc(
            "landing-generation-agent-v1", "agent-task:" + task.getId())
        .stream()
        .filter(execution -> "CONCLUIDO".equals(execution.getStatus()))
        .findFirst();
  }

  /** Usa o marco entregue ou, para tarefas terminais sem entrega, a última atualização. */
  private Instant finishedAt(AgentTask task) {
    if (task.getDeliveredAt() != null) return task.getDeliveredAt();
    return List.of("BLOCKED", "CANCELLED").contains(task.getStatus()) ? task.getUpdatedAt() : null;
  }

  /** Recupera o modelo das colunas atuais ou das evidências legadas, sem inventar identidade. */
  private String executionModelCode(AgentTask task) {
    return firstPresent(task.getExecutionModelCode(), evidenceText(task, "modelCode", "model"));
  }

  /** Recupera o esforço auditado sem deduzi-lo a partir do modelo ou da configuração atual. */
  private String executionReasoningEffort(
      AgentTask task, GeraLandingStageExecution technicalExecution) {
    return firstPresent(
        task.getExecutionReasoningEffort(),
        firstPresent(
            technicalExecution == null ? null : technicalExecution.getExecutionReasoningEffort(),
            evidenceText(task, "reasoningEffort", "modelReasoningEffort")));
  }

  /** Lê somente atributos textuais conhecidos do JSON legado de evidência. */
  private String evidenceText(AgentTask task, String... fieldNames) {
    if (task.getEvidenceJson() == null || task.getEvidenceJson().isBlank()) return null;
    try {
      JsonNode evidence = objectMapper.readTree(task.getEvidenceJson());
      for (String fieldName : fieldNames) {
        String value = textOrNull(evidence.path(fieldName));
        if (value != null) return value;
      }
    } catch (Exception ex) {
      LOGGER.debug(
          "Evidência legada não contém JSON para auditoria da tarefa {}.", task.getId(), ex);
    }
    return null;
  }

  /** Converte um nó textual preenchido em valor opcional. */
  private String textOrNull(JsonNode value) {
    return value.isTextual() && !value.asText().isBlank() ? value.asText() : null;
  }

  /** Devolve o primeiro texto preenchido e mantém ausente o que não foi registrado. */
  private String firstPresent(String first, String second) {
    if (first != null && !first.isBlank()) return first;
    return second != null && !second.isBlank() ? second : null;
  }

  /** Resolve o produto quando a origem aponta para plano comercial ou experimento canônico. */
  private String productInternalName(AgentTask task) {
    if (task.getSourceReference() == null) return null;
    Matcher planMatcher = COMMERCIAL_PLAN_REFERENCE.matcher(task.getSourceReference());
    Matcher experimentMatcher = EXPERIMENT_REFERENCE.matcher(task.getSourceReference());
    try {
      if (planMatcher.matches() && commercialPlanRepository != null) {
        return commercialPlanRepository
            .findById(Long.valueOf(planMatcher.group(1)))
            .flatMap(this::internalProductName)
            .orElse(null);
      }
      if (experimentMatcher.matches() && experimentRepository != null) {
        return experimentRepository
            .findById(Long.valueOf(experimentMatcher.group(1)))
            .map(Experiment::getProduct)
            .map(Product::getInternalName)
            .filter(value -> value != null && !value.isBlank())
            .orElse(null);
      }
      return null;
    } catch (NumberFormatException ex) {
      LOGGER.warn(
          "Referência operacional inválida ao consultar produto da tarefa {}.", task.getId(), ex);
      return null;
    }
  }

  /** Lê a identidade interna do produto pelos vínculos persistidos do plano. */
  private Optional<String> internalProductName(CommercialPlan plan) {
    if (plan.getHypothesis() != null && plan.getHypothesis().getProduct() != null) {
      return Optional.ofNullable(plan.getHypothesis().getProduct().getInternalName());
    }
    if (plan.getExperiment() != null && plan.getExperiment().getProduct() != null) {
      return Optional.ofNullable(plan.getExperiment().getProduct().getInternalName());
    }
    return plan.getExperiments().stream()
        .map(experiment -> experiment.getProduct())
        .filter(java.util.Objects::nonNull)
        .map(product -> product.getInternalName())
        .filter(value -> value != null && !value.isBlank())
        .findFirst();
  }
}
