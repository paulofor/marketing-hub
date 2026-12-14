package com.marketinghub.businessprocess.automation.v1.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketinghub.businessprocess.automation.v1.*;
import com.marketinghub.businessprocess.automation.v1.service.commands.ProcessRunCommand;
import com.marketinghub.businessprocess.automation.v1.service.commands.ProcessRunPauseRequest;
import com.marketinghub.businessprocess.automation.v1.service.continuity.FirstProcessVersionContinuity;
import com.marketinghub.businessprocess.automation.v1.service.continuity.ProcessVersionContinuityLookup;
import com.marketinghub.businessprocess.automation.v1.service.status.*;
import com.marketinghub.businessprocess.execution.service.BusinessProcessActivityExecutionService;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.*;
import com.marketinghub.repository.jpa.processautomation.*;
import com.marketinghub.repository.jpa.product.ProductRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Responsabilidade: governar comandos e progressão durável dos processos sem agendamento local. */
@Service
@Slf4j
public class ProcessRunService {
  private static final Set<String> ACTIVE_TASK = Set.of("PENDING", "IN_PROGRESS");
  private static final Set<String> OMITTED = Set.of("HISTORICAL", "NOT_APPLICABLE", "RECORDED");
  private final ProcessRunRepository runs;
  private final ProcessRunEventRepository events;
  private final ProductRepository products;
  private final ProcessRunContext context;
  private final ProcessRunNavigation navigation;
  private final ProcessRunSubprocesses subprocesses;
  private final ProcessRunGuidance guidance;
  private final BusinessProcessActivityExecutionService activities;
  private final ObjectMapper json;
  private final TransactionTemplate transaction;
  private final ProcessRunOwnerPortrait ownerPortrait;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private ProcessRunPauseGuidance pauseGuidance;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.agenttask.PdeReviewEvidenceCycle reviewCycle;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.businessprocesschain.learningcycle.v1.service
          .LearningCycleVideoContinuation
      videoContinuation;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private ProcessRunAssumptionRecovery assumptionRecovery;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.turmalina.development.v1.service.SoftwareDevelopmentService
      softwareDevelopment;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.businessprocesschain.learningcycle.v1.service
          .LearningCycleProcessContinuation
      cycleContinuation;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private FirstProcessVersionContinuity firstExecution;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private ProcessVersionContinuityLookup versionContinuity;

  /** Configura transações curtas, contratos de execução e identificação visual do responsável. */
  public ProcessRunService(
      ProcessRunRepository runs,
      ProcessRunEventRepository events,
      ProductRepository products,
      ProcessRunContext context,
      ProcessRunNavigation navigation,
      ProcessRunSubprocesses subprocesses,
      ProcessRunGuidance guidance,
      BusinessProcessActivityExecutionService activities,
      ObjectMapper json,
      PlatformTransactionManager manager,
      ProcessRunOwnerPortrait ownerPortrait) {
    this.runs = runs;
    this.events = events;
    this.products = products;
    this.context = context;
    this.navigation = navigation;
    this.subprocesses = subprocesses;
    this.guidance = guidance;
    this.ownerPortrait = ownerPortrait;
    this.activities = activities;
    this.json = json;
    this.transaction = new TransactionTemplate(manager);
  }

  /** Consulta provas e predecessores sem retomar, autorizar ou habilitar comunicação prematura. */
  public ProcessRunResponse status(Long productId, Long processId, ProcessRunCommand command) {
    return transaction.execute(
        ignored -> {
          var existing = runs.findByScopeKey(scope(productId, processId, command));
          if (existing.isPresent()) {
            var run = existing.get();
            return Set.of("COMPLETED", "PAUSED", "CLOSED", "BLOCKED").contains(run.getStatus())
                ? response(run, context.read(run, false))
                : response(run);
          }
          var history = context.read(productId, processId, command, false);
          var preview = newRun(productId, processId, command, null);
          updateCounts(preview, history);
          boolean enabled =
              !Boolean.FALSE.equals(
                  products.findById(productId).orElseThrow().getAutomaticExecutionEnabled());
          boolean missingReference =
              command.sourceReference() == null || command.sourceReference().isBlank();
          preview.setStatus(
              missingReference
                  ? "UNAVAILABLE"
                  : history.objectiveAchieved()
                      ? "COMPLETED"
                      : enabled
                              && ("PUBLISHED".equals(history.selectedProcessStatus())
                                  || context.executableVersion(
                                      productId,
                                      processId,
                                      command,
                                      history.selectedProcessStatus()))
                          ? "READY"
                          : "UNAVAILABLE");
          preview.setReason(
              missingReference
                  ? "Aguardando o contexto oficial de execução; a navegação entre os processos continua disponível."
                  : history.objectiveAchieved()
                      ? "Os objetivos aplicáveis deste processo já foram comprovados."
                      : !enabled
                          ? "O produto está em STOP."
                          : !"PUBLISHED".equals(history.selectedProcessStatus())
                                  && !context.executableVersion(
                                      productId,
                                      processId,
                                      command,
                                      history.selectedProcessStatus())
                              ? "Esta versão não está publicada."
                              : "Execute o processo para iniciar as atividades em sequência. Você pode fechar esta tela.");
          if ("READY".equals(preview.getStatus())) {
            String blocker = dispatchBlockReason(preview);
            if (blocker != null) {
              preview.setStatus("UNAVAILABLE");
              preview.setReason(blocker);
            }
          }
          var prerequisite = context.constructionPrerequisite(preview);
          if (prerequisite != null) {
            preview.setStatus("WAITING_INPUT");
            preview.setReason(prerequisite.reason());
            preview.setNavigationUrl(prerequisite.url());
          }
          return response(preview);
        });
  }

  /** Registra execução no contexto autorizado e continua a preparação cujas provas já existem. */
  public ProcessRunResponse start(Long productId, Long processId, ProcessRunCommand command) {
    return transaction.execute(
        ignored -> {
          lockProduct(productId);
          var existing = runs.findByScopeKey(scope(productId, processId, command));
          if (existing.isPresent()) return response(existing.get());
          if (softwareDevelopment != null
              && com.marketinghub.turmalina.development.v1.service.SoftwareDevelopmentService
                  .PROCESS
                  .equals(context.process(processId).getProcessCode()))
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "O desenvolvimento começa pela especificação aceita ou pelo protótipo aprovado no Processo 3.");
          var history = context.read(productId, processId, command, true);
          requirePlay(productId);
          if (!"PUBLISHED".equals(history.selectedProcessStatus())
              && !context.executableVersion(
                  productId, processId, command, history.selectedProcessStatus()))
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Somente a versão publicada pode iniciar o processo.");
          context.graph(processId);
          var run = newRun(productId, processId, command, null);
          updateCounts(run, history);
          if (history.objectiveAchieved()) {
            run.setStatus("COMPLETED");
            run.setFinishedAt(Instant.now());
            run.setReason("Os objetivos aplicáveis já foram comprovados.");
          }
          runs.saveAndFlush(run);
          event(
              run,
              "STARTED",
              run.getReason(),
              null,
              Map.of(
                  "sourceReference",
                  run.getSourceReference(),
                  "chainId",
                  run.getChainDefinitionId()));
          if ("COMPLETED".equals(run.getStatus())) continueCycle(run);
          return response(run);
        });
  }

  /** Pausa novos disparos preservando a execução e o resultado de tarefas já reservadas. */
  public ProcessRunResponse pause(Long productId, Long processId, Long runId) {
    return pause(productId, processId, runId, null);
  }

  /** Registra o motivo sem remover uma condição financeira pendente nem decisões anteriores. */
  public ProcessRunResponse pause(
      Long productId, Long processId, Long runId, ProcessRunPauseRequest request) {
    return locked(
        productId,
        processId,
        runId,
        run -> {
          if (!Set.of("COMPLETED", "CLOSED").contains(run.getStatus())
              && (request != null || !Set.of("PAUSED", "PAUSING").contains(run.getStatus()))) {
            if (request != null
                && !"COST_RECONCILIATION".equals(request.reasonCode())
                && pauseGuidance != null
                && pauseGuidance.resolve(run) != null)
              throw new ResponseStatusException(
                  HttpStatus.CONFLICT,
                  "A conferência dos custos continua pendente. Editar o motivo não remove essa condição financeira.");
            String code =
                request == null || request.reasonCode() == null ? "OPERATOR" : request.reasonCode();
            if (!Set.of("OPERATOR", "COST_RECONCILIATION").contains(code))
              throw new ResponseStatusException(
                  HttpStatus.BAD_REQUEST, "Motivo de pausa inválido.");
            String reason =
                request == null || request.reason() == null ? "" : request.reason().trim();
            if (reason.length() > 1000)
              throw new ResponseStatusException(
                  HttpStatus.BAD_REQUEST, "O motivo da pausa deve ter até 1000 caracteres.");
            event(
                run,
                "PAUSE_CONTEXT",
                reason.isBlank() ? "Pausa solicitada pelo operador." : reason,
                null,
                Map.of("reasonCode", code, "reason", reason));
          }
          if (!Set.of("PAUSING", "PAUSED", "COMPLETED", "CLOSED").contains(run.getStatus()))
            transition(
                run,
                "PAUSING",
                "Pausa solicitada. Aguardando tarefas já iniciadas; nenhuma próxima atividade será disparada.",
                "PAUSE_REQUESTED");
          return response(run);
        });
  }

  /**
   * Confere resultados antes de nova tentativa e recusa contextos sem autorização, inclusive na
   * origem de uma delegação; confirma o recibo da primeira construção antes de liberar a fila e
   * exige construção homologada antes de retomar comunicação.
   */
  public ProcessRunResponse resume(Long productId, Long processId, Long runId) {
    return locked(
        productId,
        processId,
        runId,
        run -> {
          var pauseAction = pauseGuidance == null ? null : pauseGuidance.resolve(run);
          if (pauseAction != null)
            throw new ResponseStatusException(HttpStatus.CONFLICT, pauseAction.reason());
          if ("CLOSED".equals(run.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, run.getReason());
          boolean revalidation = "COMPLETED".equals(run.getStatus());
          if (Set.of("PAUSING", "PAUSED", "BLOCKED", "ERROR", "WAITING_INPUT", "COMPLETED")
              .contains(run.getStatus())) {
            var prerequisite = context.constructionPrerequisite(run);
            if (prerequisite != null)
              throw new ResponseStatusException(HttpStatus.CONFLICT, prerequisite.reason());
            var readiness = context.read(run, false);
            if (completedObjectives(readiness) && !hasRequestedChildRevalidation(run)) {
              if (!revalidation) {
                updateCounts(run, readiness);
                complete(run);
              } else continueCycle(run);
              return response(run);
            }
            requirePlay(productId);
            String blocker = dispatchBlockReason(run);
            if (blocker != null) throw new ResponseStatusException(HttpStatus.CONFLICT, blocker);
            if (reviewCycle == null
                && ("BLOCKED".equals(run.getStatus()) || "WAITING_INPUT".equals(run.getStatus()))
                && "commercialIntegrityReview".equals(run.getCurrentActivityId())) {
              var evidence =
                  activities.routePreservedPdeReviewEvidence(
                      processId, productId, run.getSourceReference());
              if (evidence.isPresent()) {
                transition(run, "BLOCKED", evidence.orElseThrow(), "REVIEW_EVIDENCE_REQUESTED");
                return response(run);
              }
            }
            var predecessor =
                firstExecution == null
                    ? Optional.<ProcessRun>empty()
                    : firstExecution.predecessorToRelease(run);
            updateCounts(run, readiness);
            run.setFinishedAt(null);
            run.setRetryEpoch(run.getRetryEpoch() + 1);
            run.setFailureCount(0);
            transition(
                run,
                "QUEUED",
                revalidation
                    ? "Revalidação autorizada. As provas atuais serão conferidas sem apagar as aprovações anteriores."
                    : "Retomada registrada; os contratos e os resultados serão conferidos antes de executar.",
                revalidation ? "REVALIDATION_REQUESTED" : "RESUMED");
            predecessor.ifPresent(
                origin ->
                    recordCycleContinuation(
                        origin,
                        run.getId(),
                        run.getProcessDefinitionId(),
                        context.process(run.getProcessDefinitionId()).getName(),
                        navigation.executionUrl(run)));
          }
          return response(run);
        });
  }

  /** Entrega IDs duráveis em ordem justa para o módulo externo solicitar conciliação. */
  public List<Long> pending(int limit) {
    return runs.pending(PageRequest.of(0, Math.max(1, Math.min(limit, 100))));
  }

  /**
   * Concilia um contexto atomicamente e registra falhas depois de reverter a transação inválida.
   * Disputa transitória preserva o estado para a próxima consulta do executor, sem pendência
   * humana.
   */
  public ProcessRunResponse reconcile(Long runId) {
    var identity =
        runs.identity(runId)
            .orElseThrow(
                () ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Execução não encontrada."));
    try {
      return locked(identity.productId(), identity.processDefinitionId(), runId, this::advance);
    } catch (RuntimeException ex) {
      log.error(
          "Falha na conciliação do processo. runId={} productId={} processDefinitionId={}",
          runId,
          identity.productId(),
          identity.processDefinitionId(),
          ex);
      if (ex instanceof PessimisticLockingFailureException)
        return transaction.execute(
            ignored ->
                response(
                    requiredRun(identity.productId(), identity.processDefinitionId(), runId),
                    null,
                    false));
      return locked(
          identity.productId(),
          identity.processDefinitionId(),
          runId,
          run -> {
            if (Set.of("PAUSING", "PAUSED", "COMPLETED", "CLOSED").contains(run.getStatus()))
              return response(run);
            run.setFailureCount(run.getFailureCount() + 1);
            run.setLastReconciledAt(Instant.now());
            String reason =
                ex instanceof ResponseStatusException response
                    ? response.getReason()
                    : "Falha técnica ao conferir ou executar a atividade. Consulte o registro desta execução.";
            transition(
                run,
                ex instanceof ResponseStatusException
                    ? "BLOCKED"
                    : run.getFailureCount() >= 3 ? "ERROR" : "WAITING_INPUT",
                reason,
                "RECONCILIATION_FAILED");
            return response(run);
          });
    }
  }

  /** Lê o diário paginado exclusivamente dentro do produto, processo e execução solicitados. */
  public List<ProcessRunEventResponse> history(
      Long productId, Long processId, Long runId, Long beforeId) {
    return transaction.execute(
        ignored -> {
          requiredRun(productId, processId, runId);
          return events.history(runId, beforeId, PageRequest.of(0, 50)).stream()
              .map(
                  e -> {
                    try {
                      return new ProcessRunEventResponse(
                          e.getId(),
                          e.getEventType(),
                          e.getStatus(),
                          e.getActivityId(),
                          e.getMessage(),
                          json.readTree(e.getDetailsJson()),
                          e.getCreatedAt());
                    } catch (Exception ex) {
                      log.error(
                          "Falha ao ler diário do processo. runId={} eventId={}",
                          runId,
                          e.getId(),
                          ex);
                      throw new IllegalStateException("Diário da execução inválido.", ex);
                    }
                  })
              .toList();
        });
  }

  /**
   * Observa provas, recupera passagens compatíveis e trata retornos condicionais na referência
   * congelada; preserva esperas legítimas e encerra contextos sem autorização após receber o
   * trabalho das delegações. Lê pareceres pela projeção funcional, sem auditoria, e registra a
   * impressão digital da entrada usada em cada disparo. Toda nova tarefa de agente confere o teto
   * do ciclo antes do disparo, inclusive a primeira; saldo ausente pausa o fluxo. Comunicação sem
   * homologação atual aguarda o Processo 3. A devolução de provas usa o hash aceito como nova
   * entrada da revisão.
   */
  private ProcessRunResponse advance(ProcessRun run) {
    if (Set.of("PAUSED", "COMPLETED", "ERROR", "CLOSED").contains(run.getStatus()))
      return response(run);
    run.setLastReconciledAt(Instant.now());
    if (softwareDevelopment != null
        && run.getParentRunId() != null
        && com.marketinghub.turmalina.development.v1.service.SoftwareDevelopmentService.PROCESS
            .equals(context.process(run.getProcessDefinitionId()).getProcessCode()))
      return advanceSoftwareChild(run);
    var snapshot = context.read(run, false);
    updateCounts(run, snapshot);
    run.setFailureCount(0);
    var graph = context.graph(run.getProcessDefinitionId());
    var ordered = graph.ordered(snapshot.activities());
    if ("PAUSING".equals(run.getStatus())) {
      if (inFlight(run, new HashSet<>())) return response(run);
      if (!completedObjectives(snapshot)) {
        transition(
            run,
            "PAUSED",
            "Pausado. Resultados preservados; retome quando desejar continuar.",
            "PAUSED");
        return response(run);
      }
    }
    var prerequisite = context.constructionPrerequisite(run);
    if (prerequisite != null && !"PAUSING".equals(run.getStatus())) {
      run.setNavigationUrl(prerequisite.url());
      transition(
          run,
          inFlight(run, new HashSet<>()) ? "WAITING_ACTIVITY" : "WAITING_INPUT",
          prerequisite.reason(),
          "CONSTRUCTION_PREREQUISITE_REQUIRED");
      return response(run, snapshot);
    }
    if (dispatchBlockReason(run) == null && awaitRequestedChildRevalidation(run, snapshot))
      return response(run);
    if (videoContinuation != null
        && !"PAUSING".equals(run.getStatus())
        && dispatchBlockReason(run) == null
        && !ancestorPaused(run)) {
      if (hasTurn(run)) {
        var videoProgress = videoContinuation.advance(run);
        if (videoProgress != null) {
          transition(run, videoProgress.status(), videoProgress.reason(), "VIDEO_CONTINUATION");
          return response(run, snapshot);
        }
      }
    }
    var active =
        ordered.stream()
            .filter(
                a ->
                    ACTIVE_TASK.contains(a.operationalState())
                        && (!projectionWithoutExecution(a)
                            || (dispatchBlockReason(run) == null
                                && guidance.awaitingProjectedInput(run, a.activityId()))))
            .findFirst();
    if (active.isPresent()) {
      current(run, active.get());
      var userAction = guidance.resolve(run);
      if (userAction != null) run.setCurrentOwnerName(userAction.responsible());
      transition(
          run,
          userAction == null ? "WAITING_ACTIVITY" : userAction.waitingStatus(),
          userAction == null
              ? (active.get().stateReason() == null || active.get().stateReason().isBlank()
                  ? "Aguardando a conclusão validada da atividade."
                  : active.get().stateReason())
              : userAction.reason(),
          "WAITING");
      return response(run);
    }
    if (!closeUnneededChildren(run, snapshot)) return response(run);
    if (completedObjectives(snapshot)) {
      complete(run);
      return response(run);
    }
    String blocker = dispatchBlockReason(run);
    if (blocker != null) {
      if (inFlight(run, new HashSet<>())) {
        transition(
            run,
            "WAITING_SUBPROCESS",
            blocker + " Aguardando resultados das tarefas já iniciadas antes de liberar o produto.",
            "WAITING_CONTEXT_DRAIN");
        return response(run);
      }
      run.setCurrentActivityId(null);
      run.setCurrentActivityName(null);
      run.setCurrentOwnerName(null);
      run.setCurrentSequence(null);
      run.setFinishedAt(Instant.now());
      run.setNavigationUrl(null);
      transition(run, "CLOSED", blocker, "CONTEXT_CLOSED");
      return response(run);
    }
    recoverCompletedAncestorsForRevalidation(run);
    if (ancestorPaused(run)) {
      transition(run, "WAITING_PARENT", "Aguardando a retomada do processo de origem.", "WAITING");
      return response(run);
    }
    if (Boolean.FALSE.equals(
        products.findById(run.getProductId()).orElseThrow().getAutomaticExecutionEnabled())) {
      transition(
          run,
          "WAITING_INPUT",
          "O produto está em STOP. O processo continuará após o produto voltar a PLAY.",
          "PRODUCT_STOPPED");
      return response(run);
    }
    Long rootId = rootId(run);
    if (!hasTurn(run)) {
      transition(
          run,
          "QUEUED",
          "Aguardando outro processo deste produto encerrar ou ser pausado.",
          "QUEUED");
      return response(run);
    }
    var evidenceTurn = reviewCycle == null ? null : reviewCycle.advance(run);
    if (evidenceTurn != null && evidenceTurn.returnHash() == null) {
      run.setCurrentOwnerName(evidenceTurn.owner());
      transition(run, evidenceTurn.status(), evidenceTurn.message(), "REVIEW_EVIDENCE_CYCLE");
      return response(run, snapshot);
    }
    String developmentWait = softwareDevelopment == null ? null : softwareDevelopment.pending(run);
    var candidates =
        ordered.stream()
            .filter(
                a ->
                    a.selectedVersionActivity()
                        && !a.objectiveAchieved()
                        && !OMITTED.contains(a.operationalState()))
            .toList();
    var recovery = candidates.stream().filter(a -> graph.recovery(a, ordered)).findFirst();
    var selected =
        recovery.or(
            () ->
                candidates.stream()
                    .filter(graph::belongsToRegularSequence)
                    .filter(a -> graph.predecessorsSatisfied(a.activityId(), ordered))
                    .findFirst());
    if (selected.isEmpty()) {
      transition(
          run,
          "BLOCKED",
          "Nenhuma atividade possui predecessoras e contrato de avanço satisfeitos. Revise os bloqueios e o BPM deste processo.",
          "BLOCKED");
      return response(run);
    }
    var activity = selected.get();
    current(run, activity);
    if (developmentWait != null
        && (activity.activityId().equals("technicalHomologation")
            || com.marketinghub.product.valuedelivery.v1.service.ProductValueDeliveryService.REVIEWS
                .contains(activity.activityId())
            || activity.activityId().equals("agentValidationGate"))) {
      run.setCurrentOwnerName("Dédalo");
      transition(run, "WAITING_INPUT", developmentWait, "SOFTWARE_DEVELOPMENT");
      return response(run);
    }
    var control = activity.executionControl();
    if (control == null) {
      transition(
          run, "BLOCKED", "A atividade não possui contrato de execução automática.", "BLOCKED");
      return response(run);
    }
    if (control.confirmationRequired()
        || "HUMAN".equals(control.executorType())
        || "APPROVAL".equals(control.interactionType())) {
      transition(run, "WAITING_HUMAN", control.availabilityReason(), "HUMAN_ACTION_REQUIRED");
      return response(run);
    }
    if ("SUBPROCESS".equals(control.interactionType())) {
      if (!control.actionAvailable() || control.targetProcessDefinitionId() == null) {
        transition(run, "WAITING_INPUT", control.availabilityReason(), "WAITING");
        return response(run);
      }
      var childCommand = context.command(run);
      Long childProcess =
          navigation.children(run).stream()
              .filter(relation -> activity.activityId().equals(relation.activityId()))
              .map(ProcessRunRelationResponse::processDefinitionId)
              .findFirst()
              .orElse(control.targetProcessDefinitionId());
      var childReadiness = context.read(run.getProductId(), childProcess, childCommand, true);
      var child =
          runs.findByScopeKey(scope(run.getProductId(), childProcess, childCommand))
              .orElseGet(
                  () -> {
                    var created =
                        runs.saveAndFlush(
                            newRun(run.getProductId(), childProcess, childCommand, run.getId()));
                    event(
                        created,
                        "STARTED",
                        "Subprocesso iniciado pela chamada do processo de origem.",
                        null,
                        Map.of("parentRunId", run.getId()));
                    return created;
                  });
      if (child.getId().equals(rootId) || child.getId().equals(run.getId()))
        throw new IllegalStateException("Chamada recursiva de subprocesso recusada.");
      if (child.getParentRunId() == null && !"COMPLETED".equals(child.getStatus())) {
        child.setParentRunId(run.getId());
        event(
            child,
            "DELEGATION_LINKED",
            "Execução existente vinculada à chamada do processo de origem, sem duplicar trabalho.",
            null,
            Map.of("parentRunId", run.getId()));
      } else if (child.getParentRunId() != null
          && !Objects.equals(child.getParentRunId(), run.getId())) {
        transition(
            run,
            "BLOCKED",
            "O subprocesso já pertence a outra chamada em andamento. Aguarde sua conclusão.",
            "DELEGATION_CONFLICT");
        return response(run);
      }
      if ("COMPLETED".equals(child.getStatus()) && !childReadiness.objectiveAchieved()) {
        child.setParentRunId(run.getId());
        child.setFinishedAt(null);
        child.setRetryEpoch(child.getRetryEpoch() + 1);
        updateCounts(child, childReadiness);
        transition(
            child,
            "QUEUED",
            "O processo de origem requer revalidação das provas atuais do subprocesso.",
            "REVALIDATION_REQUESTED");
      }
      run.setChildRunId(child.getId());
      run.setNavigationUrl(
          navigation.children(run).stream()
              .filter(relation -> activity.activityId().equals(relation.activityId()))
              .map(ProcessRunRelationResponse::navigationUrl)
              .findFirst()
              .orElse(control.navigationUrl()));
      if ("COMPLETED".equals(child.getStatus()) && completedObjectives(childReadiness)) {
        if (child.getParentRunId() == null) child.setParentRunId(run.getId());
        subprocesses.complete(run, activity, child, childReadiness);
        transition(
            run,
            "RUNNING",
            "Subprocesso concluído e confirmado na atividade de origem.",
            "SUBPROCESS_COMPLETED");
        return response(run);
      }
      transition(
          run,
          "WAITING_SUBPROCESS",
          "Aguardando o subprocesso " + childReadiness.processName() + ": " + child.getReason(),
          "SUBPROCESS");
      return response(run);
    }
    if (!Set.of("COMMAND", "WORKSPACE").contains(control.interactionType())
        || !control.actionAvailable()
        || !activity.executionRequestAvailable()) {
      recoverAssumptionHandoff(run);
      transition(run, "WAITING_INPUT", control.availabilityReason(), "WAITING");
      return response(run);
    }
    var correctionInputs =
        ProcessRunCorrectionInputs.resolve(
            run, activity, ordered, graph, json, context.functionalTasks(run));
    if ("AGENT".equals(control.executorType())) {
      String financialBlocker = context.correctionBudgetBlockReason(run, activity);
      if (financialBlocker != null) {
        transition(run, "PAUSED", financialBlocker, "CORRECTION_BUDGET_REQUIRED");
        return response(run);
      }
    }
    String inputVersion = String.valueOf(context.inputVersion(run));
    if (evidenceTurn != null && "commercialIntegrityReview".equals(activity.activityId()))
      inputVersion += "|review-evidence:" + evidenceTurn.returnHash();
    String actionKey = actionKey(run, activity, ordered, correctionInputs, inputVersion);
    if (events.existsByRunIdAndActionKey(run.getId(), actionKey)) {
      transition(
          run,
          "BLOCKED",
          "A tentativa não comprovou o objetivo e as entradas continuam iguais. "
              + failureReason(run, activity)
              + " Corrija o impedimento antes de retomar o processo.",
          "NO_PROGRESS");
      return response(run);
    }
    var result =
        activities.requestProductActivityExecution(
            run.getProcessDefinitionId(),
            run.getProductId(),
            activity.activityId(),
            null,
            run.getLearningCycleId(),
            run.getSourceReference());
    if (!Objects.equals(run.getSourceReference(), result.sourceReference()))
      throw new IllegalStateException("O comando tentou executar em outra referência operacional.");
    transition(
        run,
        "WAITING_ACTIVITY",
        "Atividade solicitada; aguardando resultado e validação do objetivo.",
        "DISPATCHED");
    event(
        run,
        recovery.isPresent() || !correctionInputs.isEmpty()
            ? "RECOVERY_REQUESTED"
            : "ACTIVITY_REQUESTED",
        run.getReason(),
        actionKey,
        Map.of(
            "sourceReference",
            result.sourceReference(),
            "activityId",
            activity.activityId(),
            "taskIds",
            result.tasks().stream().map(t -> t.id()).toList(),
            "retryEpoch",
            run.getRetryEpoch(),
            "executionInputHash",
            hash(inputVersion),
            "correctionInputHash",
            correctionInputs.isEmpty() ? "" : hash(correctionInputs.toString())));
    return response(run);
  }

  /** Recupera a passagem autorizada após verificar PLAY, pausa, versão, contexto e vez na fila. */
  private void recoverAssumptionHandoff(ProcessRun run) {
    if (assumptionRecovery == null) return;
    assumptionRecovery
        .recover(run, context.process(run.getProcessDefinitionId()).getProcessCode())
        .ifPresent(
            recovered -> {
              String key = "ASSUMPTION_HANDOFF:" + recovered.proposalId();
              if (!events.existsByRunIdAndActionKey(run.getId(), key))
                event(
                    run,
                    "PREREQUISITE_RECOVERED",
                    "Proposta concluída de Atena encaminhada a Plutus sem repetir Atena. A comunicação continua sujeita aos demais pré-requisitos.",
                    key,
                    Map.of(
                        "sourceReference", run.getSourceReference(),
                        "strategistExecutionId", recovered.proposalId(),
                        "financialExecutionId", recovered.financialExecutionId(),
                        "agentTaskId", recovered.taskId()));
            });
  }

  /** Propaga o bloqueio da origem sem autorizar novos disparos em subprocessos já delegados. */
  private String dispatchBlockReason(ProcessRun run) {
    Set<Long> seen = new HashSet<>();
    while (true) {
      if (!seen.add(run.getId()))
        throw new IllegalStateException("Ciclo inválido na delegação do processo.");
      String blocker = context.dispatchBlockReason(run);
      if (blocker != null) return blocker;
      if (run.getParentRunId() == null) return null;
      run = runs.findById(run.getParentRunId()).orElseThrow();
    }
  }

  /** Libera dependência comercial exata sem ultrapassar tarefa real, pausa ou outra ocorrência. */
  private boolean hasTurn(ProcessRun run) {
    return blockingRoot(run, true).isEmpty();
  }

  /**
   * Identifica a reserva pela tarefa solicitada ao revalidar origem concluída, sem alterar a árvore
   * durante consultas nem liberar outro trabalho da origem.
   */
  private Optional<ProcessRun> blockingRoot(ProcessRun run, boolean refreshProgress) {
    var roots = runs.activeRoots(run.getProductId());
    Long currentRootId = rootId(run);
    if (roots.isEmpty() || Objects.equals(roots.getFirst().getId(), currentRootId))
      return Optional.empty();
    var root = runs.findById(currentRootId).orElseThrow();
    boolean completedRootRevalidation =
        "COMPLETED".equals(root.getStatus())
            && revalidationAncestors(run).stream()
                .anyMatch(parent -> Objects.equals(parent.getId(), currentRootId));
    var candidate = completedRootRevalidation ? run : root;
    for (var waiting : roots) {
      if (Objects.equals(waiting.getId(), currentRootId)) return Optional.empty();
      if (!context.permitsCommercialContinuation(waiting, candidate)
          || inFlight(waiting, new HashSet<>(), refreshProgress)) return Optional.of(waiting);
    }
    return completedRootRevalidation ? Optional.empty() : Optional.of(roots.getFirst());
  }

  /**
   * Projeta causa e link da reserva sem disparar trabalho, pausar processos ou aprovar objetivos.
   */
  private ProcessRunQueueBlocker queueBlocker(ProcessRun run) {
    if (run.getId() == null || !"QUEUED".equals(run.getStatus())) return null;
    return blockingRoot(run, false)
        .map(
            blocker -> {
              var definition = context.process(blocker.getProcessDefinitionId());
              return new ProcessRunQueueBlocker(
                  blocker.getId(),
                  blocker.getProcessDefinitionId(),
                  definition.getName(),
                  definition.getVersionNumber(),
                  blocker.getChainDefinitionId(),
                  blocker.getLearningCycleId(),
                  blocker.getSourceReference(),
                  blocker.getStatus(),
                  blocker.getReason(),
                  blocker.getCurrentActivityName(),
                  navigation.executionUrl(blocker));
            })
        .orElse(null);
  }

  /**
   * Encerra filhos cuja chamada foi substituída por objetivo backend comprovado, sem aprovar
   * tarefas.
   */
  private boolean closeUnneededChildren(
      ProcessRun parent, ProductProcessActivityExecutionHistoryResponse snapshot) {
    for (var child : runs.findAllByParentRunId(parent.getId())) {
      if (Set.of("COMPLETED", "CLOSED").contains(child.getStatus())) continue;
      var relation =
          navigation.children(parent).stream()
              .filter(r -> child.getProcessDefinitionId().equals(r.processDefinitionId()))
              .findFirst();
      if (relation.isEmpty()) continue;
      var activity =
          snapshot.activities().stream()
              .filter(a -> relation.get().activityId().equals(a.activityId()))
              .findFirst();
      if (activity.isEmpty() || !activity.get().objectiveAchieved()) continue;
      var control = activity.get().executionControl();
      if (control == null
          || !"BACKEND".equals(control.executorType())
          || !"COMMAND".equals(control.interactionType())
          || control.targetProcessDefinitionId() != null) continue;
      if (inFlight(child, new HashSet<>())) {
        transition(
            parent,
            "WAITING_SUBPROCESS",
            "O objetivo do destino já foi comprovado; aguardando a tarefa em curso antes de encerrar a chamada anterior.",
            "WAITING_SUPERSEDED_SUBPROCESS");
        return false;
      }
      closeUnneededTree(child);
      if (Objects.equals(parent.getChildRunId(), child.getId())) parent.setChildRunId(null);
      event(
          parent,
          "SUBPROCESS_NOT_REQUIRED",
          "Destino aprovado confirmado; o subprocesso anterior foi encerrado.",
          null,
          Map.of(
              "childRunId",
              child.getId(),
              "activityId",
              activity.get().activityId(),
              "activityInstanceId",
              activity.get().activityInstanceId()));
    }
    return true;
  }

  /** Preserva resultados e custos ao encerrar uma árvore sem trabalho em curso e sem uso no pai. */
  private void closeUnneededTree(ProcessRun run) {
    for (var child : runs.findAllByParentRunId(run.getId())) {
      if (!Set.of("COMPLETED", "CLOSED").contains(child.getStatus())) closeUnneededTree(child);
    }
    run.setFinishedAt(Instant.now());
    transition(
        run,
        "CLOSED",
        "Subprocesso não necessário neste ciclo: o destino aprovado já atende ao objetivo do processo pai. Consulte as tentativas anteriores no histórico.",
        "SUBPROCESS_NOT_REQUIRED");
  }

  /** Expõe o parecer vigente, inclusive ajuste concluído, sem ressuscitar falhas antigas. */
  private String failureReason(
      ProcessRun run, ProductProcessActivityExecutionGroupResponse activity) {
    var task =
        activity.tasks().stream()
            .filter(t -> t.taskId() != null)
            .max(Comparator.comparing(t -> t.taskId()));
    if (task.isEmpty()) return activity.stateReason();
    var blocker = task.get().blockerGuidance();
    if (blocker != null && "MISSING_EVIDENCE".equals(blocker.category())) {
      return "Tarefa #" + task.get().taskId() + ": " + blocker.recommendedAction();
    }
    String reason = task.get().executionError();
    String result =
        context.functionalTasks(run).stream()
            .filter(
                t ->
                    Objects.equals(t.id(), task.get().taskId())
                        && Objects.equals(t.processDefinitionId(), run.getProcessDefinitionId())
                        && Objects.equals(t.processActivityId(), activity.activityId()))
            .map(com.marketinghub.agenttask.AgentTaskFunctionalSnapshot::resultJson)
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(task.get().comments());
    if (result != null) {
      try {
        var parsed = json.readTree(result);
        var gaps =
            parsed.path(
                "ADJUST".equals(parsed.path("decision").asText())
                    ? "requiredChanges"
                    : "evidenceGaps");
        List<String> details = new ArrayList<>();
        if (gaps.isArray())
          for (var gap : gaps)
            if (gap.isTextual() && !gap.asText().isBlank()) details.add(gap.asText());
        if (!details.isEmpty()) reason = String.join("; ", details);
      } catch (Exception ex) {
        log.warn(
            "Falha ao ler lacunas da tentativa. taskId={} activityId={}",
            task.get().taskId(),
            activity.activityId(),
            ex);
      }
    }
    return "Tarefa #"
        + task.get().taskId()
        + ": "
        + (reason == null ? activity.stateReason() : reason);
  }

  /** Exige todos os objetivos aplicáveis comprovados e nenhuma tarefa ainda pendente. */
  private boolean completedObjectives(ProductProcessActivityExecutionHistoryResponse snapshot) {
    return snapshot.objectiveAchieved()
        && snapshot.remainingActivityCount() == 0
        && snapshot.completedActivityCount() > 0
        && snapshot.activities().stream()
            .noneMatch(a -> ACTIVE_TASK.contains(a.operationalState()));
  }

  /** Registra conclusão comprovada e encaminha a preparação restante do mesmo ciclo. */
  private void complete(ProcessRun run) {
    boolean continuePreparation = !"PAUSING".equals(run.getStatus());
    run.setCurrentActivityId(null);
    run.setCurrentActivityName(null);
    run.setCurrentOwnerName(null);
    run.setCurrentSequence(null);
    run.setNavigationUrl(null);
    run.setFinishedAt(Instant.now());
    transition(
        run,
        "COMPLETED",
        "Todos os objetivos aplicáveis foram comprovados pelos contratos do processo.",
        "COMPLETED");
    if (continuePreparation) continueCycle(run);
  }

  /** Enfileira o processo irmão ou conserva a conclusão com um caminho de adoção de versão. */
  private void continueCycle(ProcessRun run) {
    if (cycleContinuation == null
        || run.getLearningCycleId() == null
        || run.getParentRunId() != null
        || dispatchBlockReason(run) != null
        || ancestorPaused(run)) return;
    var continuation = cycleContinuation.next(run);
    if (continuation == null) return;
    var next = continuation.work();
    var command =
        new ProcessRunCommand(
            run.getChainDefinitionId(), run.getLearningCycleId(), continuation.sourceReference());
    Long processId = next.processDefinitionId();
    if (versionContinuity != null
        && versionContinuity
            .firstExecution(
                run.getProductId(),
                run.getLearningCycleId(),
                command.sourceReference(),
                null,
                processId)
            .isPresent()) return;
    var definition = context.process(processId);
    if (definition != null
        && FirstProcessVersionContinuity.CONSTRUCTION.equals(definition.getProcessCode())
        && "RETIRED".equals(definition.getStatus())
        && !context.executableVersion(
            run.getProductId(), processId, command, definition.getStatus())
        && runs.findByScopeKey(scope(run.getProductId(), processId, command)).isEmpty()) {
      String key = "cycle-version-required:" + processId;
      String reason =
          "Planejamento concluído. A versão prevista da construção foi aposentada antes de começar. Abra a construção e prepare a versão publicada para este ciclo.";
      run.setReason(reason);
      run.setNavigationUrl(next.url());
      if (!events.existsByRunIdAndActionKey(run.getId(), key))
        event(
            run,
            "CYCLE_PROCESS_VERSION_REQUIRED",
            reason,
            key,
            Map.of("cycleId", run.getLearningCycleId(), "nextProcessDefinitionId", processId));
      return;
    }
    var destination = start(run.getProductId(), processId, command);
    recordCycleContinuation(run, destination.id(), processId, next.processName(), next.url());
  }

  /** Registra o vínculo de passagem no diário em que a execução de origem foi concluída. */
  private void recordCycleContinuation(
      ProcessRun run, Long destinationId, Long processId, String name, String url) {
    String key = "cycle-continuation:" + destinationId;
    if (events.existsByRunIdAndActionKey(run.getId(), key)) return;
    run.setNavigationUrl(url);
    if ("COMPLETED".equals(run.getStatus())) {
      run.setReason("Objetivos comprovados. A preparação seguiu para " + name + ".");
      run.setUpdatedAt(Instant.now());
    }
    event(
        run,
        "CYCLE_PROCESS_CONTINUED",
        "Preparação encaminhada ao processo " + name + " · execução #" + destinationId + ".",
        key,
        Map.of(
            "cycleId",
            run.getLearningCycleId(),
            "sourceReference",
            run.getSourceReference(),
            "nextRunId",
            destinationId,
            "nextProcessDefinitionId",
            processId));
    log.info(
        "Continuidade do ciclo productId={} cycleId={} originRunId={} nextRunId={} processId={}",
        run.getProductId(),
        run.getLearningCycleId(),
        run.getId(),
        destinationId,
        processId);
  }

  /** Consolida contagens e custo oficiais sem tratar omissão como sucesso ou ausência como zero. */
  private void updateCounts(
      ProcessRun run, ProductProcessActivityExecutionHistoryResponse snapshot) {
    run.setTotalActivities(snapshot.selectedActivityCount());
    run.setCompletedActivities(snapshot.completedActivityCount());
    run.setRemainingActivities(snapshot.remainingActivityCount());
    run.setOmittedActivities(
        Math.max(
            0,
            snapshot.selectedActivityCount()
                - snapshot.completedActivityCount()
                - snapshot.remainingActivityCount()));
    run.setKnownCostUsd(knownCost(snapshot));
    run.setCostCoverage(snapshot.costCoverage());
  }

  /** Preserva ausência de custo e usa somente estimativas presentes nas provas consultadas. */
  private BigDecimal knownCost(ProductProcessActivityExecutionHistoryResponse snapshot) {
    return snapshot.costCoverage() == null
            || Set.of("NO_EXECUTIONS", "NOT_REPORTED").contains(snapshot.costCoverage())
        ? null
        : snapshot.knownEstimatedCostUsd();
  }

  /** Mantém no cabeçalho a atividade e o responsável escolhidos pelo backend. */
  private void current(ProcessRun run, ProductProcessActivityExecutionGroupResponse activity) {
    run.setCurrentActivityId(activity.activityId());
    run.setCurrentActivityName(activity.activityName());
    run.setCurrentSequence(activity.sequenceNumber());
    run.setCurrentOwnerName(activity.activityOwnerName());
    run.setNavigationUrl(
        activity.executionControl() == null ? null : activity.executionControl().navigationUrl());
  }

  /**
   * Relaciona a tentativa à entrada já resolvida, às provas e ao parecer novo; preserva chaves
   * históricas sem correção e nunca inclui a própria falha como progresso.
   */
  private String actionKey(
      ProcessRun run,
      ProductProcessActivityExecutionGroupResponse activity,
      List<ProductProcessActivityExecutionGroupResponse> ordered,
      List<String> correctionInputs,
      String inputVersion) {
    var proofs =
        ordered.stream()
            .filter(a -> !a.activityId().equals(activity.activityId()) && a.objectiveAchieved())
            .map(
                a ->
                    a.activityId()
                        + ":"
                        + a.activityInstanceId()
                        + ":"
                        + a.occurrenceNumber()
                        + ":"
                        + a.tasks().stream()
                            .filter(t -> "COMPLETED".equals(t.status()))
                            .map(t -> t.taskId())
                            .sorted()
                            .toList())
            .toList();
    return hash(
        run.getRetryEpoch()
            + "|"
            + activity.activityId()
            + "|"
            + inputVersion
            + "|"
            + activity.activityObjective()
            + "|"
            + proofs
            + (correctionInputs.isEmpty() ? "" : "|correction:" + correctionInputs));
  }

  /**
   * Vincula o subprocesso à execução e reutiliza sua identidade ao iniciar a próxima versão do
   * software.
   */
  public Long attachSoftwareChild(ProcessRun parent, Long processId, String mode) {
    var command = context.command(parent);
    var existing = runs.findByScopeKey(scope(parent.getProductId(), processId, command));
    var child =
        existing.orElseGet(
            () ->
                runs.saveAndFlush(
                    newRun(parent.getProductId(), processId, command, parent.getId())));
    if (!parent.getId().equals(child.getParentRunId()))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "A chamada de desenvolvimento pertence a outra execução.");
    if (existing.isPresent() && !"COMPLETED".equals(child.getStatus()))
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Há uma construção anterior em andamento nesta execução.");
    child.setFinishedAt(null);
    child.setTotalActivities(2);
    child.setCompletedActivities(0);
    child.setRemainingActivities(2);
    child.setCurrentOwnerName("Dédalo");
    child.setCurrentActivityId("implementSoftware");
    child.setCurrentActivityName("Desenvolver a candidata privada");
    child.setStatus("QUEUED");
    child.setReason("Construção de software aguardando Dédalo.");
    if (!"COMPLETED".equals(parent.getStatus()) && parent.getChildRunId() == null)
      parent.setChildRunId(child.getId());
    event(
        child,
        "SOFTWARE_BUILD_REQUESTED",
        child.getReason(),
        null,
        Map.of("parentRunId", parent.getId(), "mode", mode));
    return child.getId();
  }

  /**
   * Avança as duas atividades da construção e devolve a entrega ao pai sem alterar seus aceites
   * anteriores.
   */
  private ProcessRunResponse advanceSoftwareChild(ProcessRun child) {
    var parent = runs.findById(child.getParentRunId()).orElseThrow();
    String blocker = dispatchBlockReason(child);
    if (blocker != null) {
      transition(child, "CLOSED", blocker, "CONTEXT_CLOSED");
      return response(child);
    }
    if ("PAUSING".equals(child.getStatus())) {
      transition(child, "PAUSED", "Desenvolvimento pausado.", "PAUSED");
      return response(child);
    }
    if (ancestorPaused(parent)
        || Set.of("PAUSED", "PAUSING", "ERROR", "CLOSED").contains(parent.getStatus())
        || Boolean.FALSE.equals(
            products.findById(child.getProductId()).orElseThrow().getAutomaticExecutionEnabled())) {
      transition(
          child,
          "WAITING_PARENT",
          "Aguardando a retomada do produto e do processo de origem.",
          "WAITING");
      return response(child);
    }
    if (!hasTurn(child)) {
      transition(child, "QUEUED", "Aguardando a vez deste produto.", "QUEUED");
      return response(child);
    }
    var result = softwareDevelopment.advanceChild(parent, child);
    boolean delivered = "DELIVERED".equals(result.getStage());
    int completed = delivered ? 2 : "AWAITING_RELEASE".equals(result.getStage()) ? 1 : 0;
    child.setCompletedActivities(completed);
    child.setRemainingActivities(2 - completed);
    child.setCurrentSequence(delivered ? null : completed + 1);
    child.setCurrentActivityId(
        delivered ? null : completed == 0 ? "implementSoftware" : "privateDelivery");
    child.setCurrentActivityName(
        delivered
            ? null
            : completed == 0
                ? "Desenvolver a candidata privada"
                : "Entregar o software privado a Psique");
    child.setCurrentOwnerName(delivered ? null : "Dédalo");
    if (delivered) {
      child.setFinishedAt(Instant.now());
      if (Objects.equals(parent.getChildRunId(), child.getId())) parent.setChildRunId(null);
    }
    transition(
        child,
        delivered
            ? "COMPLETED"
            : "DEVELOPING".equals(result.getStage()) ? "WAITING_ACTIVITY" : "WAITING_INPUT",
        result.getReason(),
        delivered ? "SOFTWARE_DELIVERED" : "SOFTWARE_PROGRESS");
    return response(child);
  }

  /** Cria o controle com referência explícita, sem executar trabalho durante sua construção. */
  private ProcessRun newRun(
      Long productId, Long processId, ProcessRunCommand command, Long parentId) {
    var run = new ProcessRun();
    run.setProductId(productId);
    run.setProcessDefinitionId(processId);
    run.setChainDefinitionId(command.chainId());
    run.setLearningCycleId(command.learningCycleId());
    run.setSourceReference(command.sourceReference());
    run.setScopeKey(scope(productId, processId, command));
    run.setParentRunId(parentId);
    run.setStatus("QUEUED");
    run.setReason("Processo na fila para execução automática.");
    run.setCreatedAt(Instant.now());
    run.setUpdatedAt(run.getCreatedAt());
    run.setLastReconciledAt(run.getCreatedAt());
    return run;
  }

  /** Serializa somente operações do mesmo produto, preservando paralelismo entre produtos. */
  private <T> T locked(Long productId, Long processId, Long runId, Function<ProcessRun, T> action) {
    return transaction.execute(
        ignored -> {
          lockProduct(productId);
          return action.apply(requiredRun(productId, processId, runId));
        });
  }

  /** Obtém o lock também usado pelo controle PLAY/STOP do produto. */
  private void lockProduct(Long productId) {
    products
        .findLockedById(productId)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));
  }

  /** Recusa uma nova autorização enquanto o produto estiver em STOP. */
  private void requirePlay(Long productId) {
    if (Boolean.FALSE.equals(
        products.findById(productId).orElseThrow().getAutomaticExecutionEnabled()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "O produto está em STOP.");
  }

  /** Protege a leitura e os comandos contra IDs de outro produto ou processo. */
  private ProcessRun requiredRun(Long productId, Long processId, Long id) {
    return runs.findById(id)
        .filter(
            r -> productId.equals(r.getProductId()) && processId.equals(r.getProcessDefinitionId()))
        .orElseThrow(
            () ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Execução não encontrada neste produto e processo."));
  }

  /** Encontra a raiz da delegação recusando ciclos de referência. */
  private Long rootId(ProcessRun run) {
    Set<Long> seen = new HashSet<>();
    while (run.getParentRunId() != null) {
      if (!seen.add(run.getId()))
        throw new IllegalStateException("Ciclo inválido na delegação do processo.");
      run = runs.findById(run.getParentRunId()).orElseThrow();
    }
    return run.getId();
  }

  /**
   * Reabre somente a espera dos ancestrais concluídos após comando novo e contexto ainda válido.
   */
  private void recoverCompletedAncestorsForRevalidation(ProcessRun run) {
    var ancestors = revalidationAncestors(run);
    if (ancestors.stream().noneMatch(parent -> "COMPLETED".equals(parent.getStatus()))
        || !hasTurn(run)) return;
    var cursor = run;
    for (var parent : ancestors) {
      if ("COMPLETED".equals(parent.getStatus())) {
        parent.setChildRunId(cursor.getId());
        parent.setFinishedAt(null);
        parent.setNavigationUrl(navigation.executionUrl(cursor));
        transition(
            parent,
            "WAITING_SUBPROCESS",
            "Revalidação autorizada do subprocesso. As entregas anteriores permanecem preservadas.",
            "SUBPROCESS_REVALIDATION_REQUESTED");
        String key = "revalidation-child:" + cursor.getId();
        if (!events.existsByRunIdAndActionKey(parent.getId(), key))
          event(
              parent,
              "SUBPROCESS_REVALIDATION_AUTHORIZED",
              parent.getReason(),
              key,
              Map.of("childRunId", cursor.getId(), "requestedRunId", run.getId()));
      }
      cursor = parent;
    }
  }

  /** Confere a autorização da árvore concluída sem modificar reservas, pausas ou provas. */
  private List<ProcessRun> revalidationAncestors(ProcessRun run) {
    if (run.getParentRunId() == null
        || run.getRetryEpoch() < 1
        || Boolean.FALSE.equals(
            products.findById(run.getProductId()).orElseThrow().getAutomaticExecutionEnabled()))
      return List.of();
    var ancestors = new ArrayList<ProcessRun>();
    var cursor = run;
    var seen = new HashSet<Long>();
    while (cursor.getParentRunId() != null) {
      if (!seen.add(cursor.getId()))
        throw new IllegalStateException("Ciclo inválido na delegação do processo.");
      var parent = runs.findById(cursor.getParentRunId()).orElseThrow();
      if (!Objects.equals(parent.getProductId(), run.getProductId())
          || !Objects.equals(parent.getChainDefinitionId(), run.getChainDefinitionId())
          || !Objects.equals(parent.getLearningCycleId(), run.getLearningCycleId())
          || !Objects.equals(parent.getSourceReference(), run.getSourceReference())
          || Set.of("PAUSING", "PAUSED", "ERROR", "CLOSED").contains(parent.getStatus()))
        return List.of();
      if ("COMPLETED".equals(parent.getStatus())
          && (parent.getFinishedAt() == null
              || !events.existsByRunIdAndEventTypeAndCreatedAtAfter(
                  run.getId(), "REVALIDATION_REQUESTED", parent.getFinishedAt()))) return List.of();
      ancestors.add(parent);
      cursor = parent;
    }
    return ancestors;
  }

  /**
   * Identifica a chamada reaberta ainda não recebida, inclusive após pausa e nova tentativa do
   * filho.
   */
  private boolean hasRequestedChildRevalidation(ProcessRun run) {
    return run.getChildRunId() != null
        && events.existsByRunIdAndActionKey(
            run.getId(), "revalidation-child:" + run.getChildRunId());
  }

  /** Mantém a reserva do pai durante a revisão solicitada e aplica seu retorno uma única vez. */
  private boolean awaitRequestedChildRevalidation(
      ProcessRun run, ProductProcessActivityExecutionHistoryResponse snapshot) {
    if (!hasRequestedChildRevalidation(run)) return false;
    var child = runs.findById(run.getChildRunId()).orElseThrow();
    var relation =
        navigation.children(run).stream()
            .filter(
                item -> Objects.equals(item.processDefinitionId(), child.getProcessDefinitionId()))
            .findFirst();
    var activity =
        relation.flatMap(
            item ->
                snapshot.activities().stream()
                    .filter(value -> Objects.equals(item.activityId(), value.activityId()))
                    .findFirst());
    if ("COMPLETED".equals(child.getStatus()) && activity.isPresent()) {
      var childSnapshot = context.read(child, false);
      if (completedObjectives(childSnapshot)) {
        subprocesses.complete(run, activity.get(), child, childSnapshot);
        run.setChildRunId(null);
        event(
            run,
            "SUBPROCESS_REVALIDATION_COMPLETED",
            "Revisão recebida sem repetir as entregas anteriores.",
            null,
            Map.of("childRunId", child.getId()));
        return false;
      }
    }
    if ("PAUSING".equals(run.getStatus())) {
      transition(
          run, "PAUSED", "Pausado antes de continuar a revalidação do subprocesso.", "PAUSED");
    } else {
      transition(
          run,
          "CLOSED".equals(child.getStatus()) ? "BLOCKED" : "WAITING_SUBPROCESS",
          "Aguardando a revalidação do subprocesso: " + child.getReason(),
          "WAITING_REVALIDATION");
    }
    return true;
  }

  /** Respeita pausa de qualquer processo de origem, inclusive em delegações aninhadas. */
  private boolean ancestorPaused(ProcessRun run) {
    Set<Long> seen = new HashSet<>();
    while (run.getParentRunId() != null) {
      if (!seen.add(run.getId()))
        throw new IllegalStateException("Ciclo inválido na delegação do processo.");
      run = runs.findById(run.getParentRunId()).orElseThrow();
      if (Set.of("PAUSING", "PAUSED", "ERROR", "COMPLETED", "CLOSED").contains(run.getStatus()))
        return true;
    }
    return false;
  }

  /** Aguarda trabalho real, permitindo pausar um ciclo que espera apenas entrada do operador. */
  private boolean inFlight(ProcessRun run, Set<Long> seen) {
    return inFlight(run, seen, true);
  }

  /** Observa tarefas e delegações sem modificar entidades quando a operação é apenas leitura. */
  private boolean inFlight(ProcessRun run, Set<Long> seen, boolean refreshProgress) {
    if (!seen.add(run.getId())) throw new IllegalStateException("Ciclo inválido de subprocessos.");
    var snapshot = context.read(run, false);
    if (refreshProgress) updateCounts(run, snapshot);
    return (reviewCycle != null && reviewCycle.inFlight(run))
        || snapshot.activities().stream().anyMatch(a -> activityInFlight(run, a))
        || runs.findAllByParentRunId(run.getId()).stream()
            .anyMatch(child -> inFlight(child, seen, refreshProgress));
  }

  /** Protege tarefas e instâncias reais; projeção da medição não é execução nem delegação. */
  private boolean activityInFlight(
      ProcessRun run, ProductProcessActivityExecutionGroupResponse activity) {
    if (!ACTIVE_TASK.contains(activity.operationalState())) return false;
    if (activity.tasks().stream().anyMatch(task -> ACTIVE_TASK.contains(task.status())))
      return true;
    if (projectionWithoutExecution(activity)) return false;
    return !Objects.equals(run.getCurrentActivityId(), activity.activityId())
        || !guidance.awaitingInput(run);
  }

  /** Identifica estado projetado sem execução, distinguindo-o de tarefas e instâncias reais. */
  private boolean projectionWithoutExecution(
      ProductProcessActivityExecutionGroupResponse activity) {
    return "SALES_FLOW_EVENT".equals(activity.stateEvidence())
        && activity.activityInstanceId() == null
        && activity.tasks().stream().noneMatch(task -> ACTIVE_TASK.contains(task.status()));
  }

  /** Registra apenas alterações de estado e causa, mantendo o diário legível durante esperas. */
  private void transition(ProcessRun run, String status, String reason, String type) {
    reason =
        reason == null || reason.isBlank()
            ? "Aguardando as condições de execução da atividade."
            : reason;
    if (!Objects.equals(run.getStatus(), status) || !Objects.equals(run.getReason(), reason)) {
      run.setStatus(status);
      run.setReason(reason);
      run.setUpdatedAt(Instant.now());
      event(
          run,
          type,
          reason,
          null,
          Map.of(
              "completedActivities",
              run.getCompletedActivities(),
              "remainingActivities",
              run.getRemainingActivities()));
    }
  }

  /** Persiste decisão e entradas/saídas resumidas na mesma transação do disparo. */
  private void event(
      ProcessRun run, String type, String message, String actionKey, Object details) {
    var event = new ProcessRunEvent();
    event.setRunId(run.getId());
    event.setEventType(type);
    event.setStatus(run.getStatus());
    event.setActivityId(run.getCurrentActivityId());
    event.setMessage(message);
    event.setActionKey(actionKey);
    event.setCreatedAt(Instant.now());
    try {
      event.setDetailsJson(json.writeValueAsString(details));
    } catch (Exception ex) {
      log.error("Falha ao registrar decisão. runId={} eventType={}", run.getId(), type, ex);
      throw new IllegalStateException("Falha no diário do processo.", ex);
    }
    events.save(event);
  }

  /** Expõe estado persistido e disponibilidade explícita dos comandos, sem inferência na tela. */
  private ProcessRunResponse response(ProcessRun run) {
    return response(run, null);
  }

  /**
   * Expõe progresso e custos das provas consultadas, incluindo callbacks tardios, sem reescrever a
   * pausa histórica ou apresentar atividade encerrada como trabalho atual; o retrato acompanha o
   * mesmo responsável e o acesso financeiro preserva produto, cadeia e ciclo. Bloqueios antigos
   * mostram a origem atualmente pendente sem reativar o processo por uma consulta. A falta de
   * homologação da construção bloqueia retomada e aponta o predecessor no mesmo ciclo.
   */
  private ProcessRunResponse response(
      ProcessRun run, ProductProcessActivityExecutionHistoryResponse readiness) {
    return response(run, readiness, true);
  }

  /** Preserva a leitura durável após disputa de lock, sem recalcular dependências nesse retorno. */
  private ProcessRunResponse response(
      ProcessRun run,
      ProductProcessActivityExecutionHistoryResponse readiness,
      boolean refreshPrerequisites) {
    boolean persisted = run.getId() != null;
    boolean closed = readiness != null && "CLOSED".equals(readiness.operationalState());
    var prerequisite =
        !refreshPrerequisites || closed || Set.of("COMPLETED", "CLOSED").contains(run.getStatus())
            ? null
            : context.constructionPrerequisite(run);
    boolean revalidation =
        !closed
            && readiness != null
            && "COMPLETED".equals(run.getStatus())
            && !readiness.objectiveAchieved();
    int total = readiness == null ? run.getTotalActivities() : readiness.selectedActivityCount();
    int completed =
        readiness == null ? run.getCompletedActivities() : readiness.completedActivityCount();
    int remaining =
        readiness == null ? run.getRemainingActivities() : readiness.remainingActivityCount();
    int omitted =
        readiness == null ? run.getOmittedActivities() : Math.max(0, total - completed - remaining);
    int applicable = total - omitted;
    String resumeBlocker =
        persisted
                && (revalidation
                    || Set.of("PAUSING", "PAUSED", "BLOCKED", "ERROR", "WAITING_INPUT")
                        .contains(run.getStatus()))
            ? prerequisite == null ? dispatchBlockReason(run) : prerequisite.reason()
            : null;
    var pauseAction = closed || pauseGuidance == null ? null : pauseGuidance.resolve(run);
    String pauseReason = closed || pauseGuidance == null ? null : pauseGuidance.reason(run);
    var userAction = closed ? null : pauseAction != null ? pauseAction : guidance.resolve(run);
    boolean redirected =
        readiness != null
            && !closed
            && !readiness.objectiveAchieved()
            && readiness.currentActivityId() != null
            && !Objects.equals(run.getCurrentActivityId(), readiness.currentActivityId());
    var currentActivity =
        readiness == null
            ? null
            : readiness.activities().stream()
                .filter(activity -> activity.selectedVersionActivity())
                .filter(
                    activity ->
                        Objects.equals(activity.activityId(), readiness.currentActivityId()))
                .findFirst()
                .orElse(null);
    String ownerName =
        closed
            ? null
            : userAction != null
                ? userAction.responsible()
                : readiness == null
                    ? run.getCurrentOwnerName()
                    : currentActivity == null ? null : currentActivity.activityOwnerName();
    return new ProcessRunResponse(
        run.getId(),
        run.getProductId(),
        run.getProcessDefinitionId(),
        run.getChainDefinitionId(),
        run.getLearningCycleId(),
        run.getSourceReference(),
        closed
            ? "CLOSED"
            : revalidation
                ? "REVALIDATION_REQUIRED"
                : userAction != null && pauseAction == null
                    ? userAction.waitingStatus()
                    : run.getStatus(),
        closed
            ? readiness.currentActivityStateReason()
            : prerequisite != null
                ? prerequisite.reason()
                : resumeBlocker != null
                    ? resumeBlocker
                    : revalidation
                        ? "As provas atuais já não comprovam todos os objetivos. Retome o processo para revalidar; as conclusões anteriores permanecem no histórico."
                        : userAction != null
                            ? userAction.reason()
                            : redirected
                                ? "Etapa pendente nesta execução: "
                                    + readiness.currentActivityName()
                                    + ". "
                                    + Objects.toString(readiness.currentActivityStateReason(), "")
                                : pauseReason != null ? pauseReason : run.getReason(),
        closed
            ? null
            : readiness == null ? run.getCurrentActivityId() : readiness.currentActivityId(),
        closed
            ? null
            : readiness == null ? run.getCurrentActivityName() : readiness.currentActivityName(),
        ownerName,
        ownerPortrait.resolve(ownerName),
        closed
            ? null
            : readiness == null
                ? run.getCurrentSequence()
                : currentActivity == null ? null : currentActivity.sequenceNumber(),
        total,
        completed,
        remaining,
        omitted,
        applicable <= 0 ? 0 : Math.min(100, completed * 100 / applicable),
        readiness == null ? run.getKnownCostUsd() : knownCost(readiness),
        readiness == null ? run.getCostCoverage() : readiness.costCoverage(),
        !closed && prerequisite == null && !persisted && "READY".equals(run.getStatus()),
        !closed
            && persisted
            && !Set.of("PAUSING", "PAUSED", "COMPLETED", "CLOSED").contains(run.getStatus()),
        !closed
            && persisted
            && pauseAction == null
            && prerequisite == null
            && resumeBlocker == null
            && (revalidation
                || Set.of("PAUSING", "PAUSED", "BLOCKED", "ERROR", "WAITING_INPUT")
                    .contains(run.getStatus())),
        true,
        run.getChildRunId(),
        prerequisite == null ? run.getNavigationUrl() : prerequisite.url(),
        persisted ? run.getCreatedAt() : null,
        persisted ? run.getUpdatedAt() : null,
        persisted ? run.getLastReconciledAt() : null,
        run.getFinishedAt(),
        run.getRevision(),
        navigation.parents(run),
        navigation.children(run),
        userAction,
        queueBlocker(run),
        run.getLearningCycleId() == null
            ? "/financial/plans?productId=" + run.getProductId()
            : "/financial/execution?productId="
                + run.getProductId()
                + "&chainId="
                + run.getChainDefinitionId()
                + "&cycleId="
                + run.getLearningCycleId());
  }

  /** Gera identidade compacta com todos os limites de segregação, inclusive ciclo ausente. */
  private String scope(Long productId, Long processId, ProcessRunCommand command) {
    if (command == null)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contexto obrigatório.");
    return hash(
        productId
            + "|"
            + processId
            + "|"
            + command.chainId()
            + "|"
            + command.learningCycleId()
            + "|"
            + command.sourceReference());
  }

  /** Produz impressão SHA-256 sem persistir conteúdo comercial ou credenciais no identificador. */
  private String hash(String value) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException ex) {
      log.error("SHA-256 indisponível para identidade do processo", ex);
      throw new IllegalStateException(ex);
    }
  }
}
