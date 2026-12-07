package com.marketinghub.repository.jpa.agenttask;

import com.marketinghub.agenttask.AgentTask;
import com.marketinghub.agenttask.AgentTaskActivityCompletionSnapshot;
import com.marketinghub.agenttask.AgentTaskFunctionalSnapshot;
import com.marketinghub.agenttask.AgentTaskIndependentExecutionSummarySnapshot;
import com.marketinghub.agenttask.AgentTaskMeasurementSnapshot;
import com.marketinghub.agenttask.AgentTaskProcessExecutionEvidenceSnapshot;
import com.marketinghub.agenttask.AgentTaskProcessExecutionListSnapshot;
import com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessExecutionProgressResponse;
import com.marketinghub.businessprocesschain.learningcycle.v1.service.financialReview.FinancialTaskSnapshot;
import com.marketinghub.product.service.agentvalidation.PdeValidationTaskSnapshot;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Responsabilidade: persistir e consultar as caixas de entrada dos agentes. */
public interface AgentTaskRepository extends JpaRepository<AgentTask, Long> {
  /** Recupera a mesma reserva após perda HTTP, sem consumir outra tentativa. */
  Optional<AgentTask> findByExecutionClaimId(String claimId);

  /** Serializa reservas concorrentes antes de escolher a tarefa elegível. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "select t from AgentTask t where t.assignedAgent.agentKey = :agent and t.status = 'PENDING' and t.taskKind = 'WORK' and t.processDefinition.processCode = :processCode and t.processActivityId = :activityId order by t.createdAt, t.id")
  List<AgentTask> findPendingForClaim(
      @Param("agent") String agent,
      @Param("processCode") String processCode,
      @Param("activityId") String activityId);

  /**
   * Lê resultado e interrupção no contexto exato, sem hidratar prompts, provas ou outras tarefas.
   */
  @Query(
      "select new com.marketinghub.agenttask.AgentTaskHumanSummaryInputSnapshot(t.id, t.resultJson, t.status, t.executionError) from AgentTask t where t.id = :taskId and t.processDefinition.id = :processId and t.sourceReference = :reference")
  java.util.Optional<com.marketinghub.agenttask.AgentTaskHumanSummaryInputSnapshot>
      findHumanSummaryInput(
          @Param("taskId") Long taskId,
          @Param("processId") Long processId,
          @Param("reference") String reference);

  /** Impede alterar a entrada de um experimento com trabalho ativo ou resultado já aceito. */
  boolean existsBySourceReferenceAndStatusIn(String sourceReference, List<String> statuses);

  /** Confirma que a tarefa aprovada pertence à ocorrência usada na passagem. */
  boolean existsByIdAndActivityInstance_IdAndStatus(Long id, Long occurrenceId, String status);

  /** Detecta trabalho de uma versão existente na mesma referência, sem carregar tarefas. */
  boolean existsBySourceReferenceAndProcessDefinitionProcessCode(
      String reference, String processCode);

  /** Lê a última avaliação de Plutus do experimento, incluindo tentativa ainda não concluída. */
  @Query(
      """
      select new com.marketinghub.businessprocesschain.learningcycle.v1.service.financialReview.FinancialTaskSnapshot(
        task.id, process.id, task.status, task.createdAt, task.deliveredAt,
        occurrence.objectiveAchieved, task.resultJson)
      from AgentTask task join task.processDefinition process
        left join task.activityInstance occurrence
      where task.sourceReference = :reference
        and process.processCode = 'pde-commercial-plan-offer'
        and task.processActivityId = 'economics'
        and task.assignedAgent.agentKey = 'financial-agent'
      order by task.createdAt desc, task.id desc
      """)
  List<FinancialTaskSnapshot> findFinancialAdviceSnapshots(
      @Param("reference") String reference, Pageable pageable);

  /** Detecta estratégia posterior que exige reavaliar a economia sem carregar o histórico. */
  boolean existsBySourceReferenceAndProcessDefinitionIdAndProcessActivityIdAndCreatedAtAfter(
      String reference, Long processId, String activityId, java.time.Instant createdAt);

  /** Limita no SQL a tarefa mais recente, inclusive concluída, sem hidratar sua auditoria. */
  @Query(
      """
      select new com.marketinghub.agentmonitor.AgentWorkTaskSnapshot(
        task.id, task.status, task.title, task.description, task.taskKind,
        task.gateStatus, task.gateCode, task.sourceReference, task.updatedAt)
      from AgentTask task where task.assignedAgent.agentKey = :agentKey
      order by task.createdAt desc, task.id desc
      """)
  List<com.marketinghub.agentmonitor.AgentWorkTaskSnapshot> findWorkMonitorSnapshots(
      @Param("agentKey") String agentKey, Pageable pageable);

  /** Filtra a atividade no banco e inclui a tentativa atual mesmo quando ainda não foi aprovada. */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskReviewSnapshot(task.id, task.status, task.evidenceJson, task.resultJson)
      from AgentTask task
      where task.processDefinition.id = :processId and task.sourceReference = :reference
        and task.processActivityId = :activityId
      order by task.createdAt desc, task.id desc
      """)
  List<com.marketinghub.agenttask.AgentTaskReviewSnapshot> findLatestReviewSnapshots(
      @Param("processId") Long processId,
      @Param("reference") String reference,
      @Param("activityId") String activityId,
      Pageable pageable);

  /** Seleciona provas funcionais do contexto exato sem carregar prompts de nenhuma atividade. */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskFunctionalSnapshot(
        task.id, process.id, process.processCode, task.processActivityId,
        agent.agentKey, task.status, task.createdAt, task.deliveredAt, task.resultJson)
      from AgentTask task join task.processDefinition process left join task.assignedAgent agent
      where task.sourceReference = :reference and process.processCode in :processCodes
        and (:since is null or task.createdAt >= :since)
      order by task.createdAt desc, task.id desc
      """)
  List<AgentTaskFunctionalSnapshot> findFunctionalSnapshots(
      @Param("reference") String reference,
      @Param("processCodes") java.util.Collection<String> processCodes,
      @Param("since") java.time.Instant since);

  /**
   * Consulta a definição e referência exatas, com corte de data opcional e sem hidratar auditoria.
   */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskFunctionalSnapshot(
        task.id, process.id, process.processCode, task.processActivityId,
        agent.agentKey, task.status, task.createdAt, task.deliveredAt, task.resultJson)
      from AgentTask task join task.processDefinition process left join task.assignedAgent agent
      where process.id = :processId and task.sourceReference = :reference
        and (:since is null or task.createdAt >= :since)
      order by task.createdAt desc, task.id desc
      """)
  List<AgentTaskFunctionalSnapshot> findFunctionalSnapshotsByProcessSince(
      @Param("processId") Long processId,
      @Param("reference") String reference,
      @Param("since") java.time.Instant since);

  /** Impede dispensa de atividade em execução sem hidratar todo o histórico da entidade. */
  boolean existsByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndStatusIn(
      Long processId, String reference, String activityId, java.util.Collection<String> statuses);

  /** Filtra no banco o processo antes de carregar tarefas destinadas ao relatório completo. */
  List<AgentTask> findBySourceReferenceAndProcessDefinitionProcessCodeOrderByCreatedAtAscIdAsc(
      String sourceReference, String processCode);

  /** Mantém o histórico de versões da origem limitado ao processo consultado no SQL. */
  List<AgentTask>
      findBySourceReferenceStartingWithAndProcessDefinitionProcessCodeOrderByUpdatedAtDescIdDesc(
          String sourceReferencePrefix, String processCode);

  /** Lista o resumo de uma referência e processo sem trazer prompts, resultados ou evidências. */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskProcessExecutionListSnapshot(
        task.id, process.id, process.processCode, process.versionNumber,
        task.title, task.status, task.sourceReference,
        agent.agentKey, agent.nickname,
        task.processActivityId, task.processActivityName, task.executionError,
        task.inputTokens, task.cachedInputTokens, task.outputTokens,
        task.estimatedCostUsd, task.costEstimationStatus,
        task.createdAt, task.receivedAt, task.deliveredAt, task.updatedAt,
        task.executionModelCode, task.executionMode, task.executionReasoningEffort,
        task.blockerCategory, task.blockerAction, instanceProcess.id)
      from AgentTask task
      join task.processDefinition process
      join task.assignedAgent agent
      left join task.activityInstance activityInstance
      left join activityInstance.activityDefinition instanceActivity
      left join instanceActivity.processDefinition instanceProcess
      where task.sourceReference = :sourceReference and process.processCode = :processCode
      order by task.createdAt desc, task.id desc
      """)
  List<AgentTaskProcessExecutionListSnapshot> findProcessExecutionListSnapshots(
      @Param("sourceReference") String sourceReference, @Param("processCode") String processCode);

  /** Lê somente a última conclusão da atividade para revalidar a versão sem hidratar prompts. */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskActivityCompletionSnapshot(
        task.id, task.evidenceJson, task.resultJson)
      from AgentTask task
      where task.processDefinition.id = :processId
        and task.sourceReference = :sourceReference
        and task.processActivityId = :activityId
        and task.status = 'COMPLETED'
      order by task.createdAt desc, task.id desc
      """)
  List<AgentTaskActivityCompletionSnapshot> findCompletedActivitySnapshots(
      @Param("processId") Long processId,
      @Param("sourceReference") String sourceReference,
      @Param("activityId") String activityId,
      Pageable pageable);

  /** Lê somente as provas das últimas tarefas já aprovadas para validar o gate comercial. */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskProcessExecutionEvidenceSnapshot(
        task.id, task.evidenceJson, task.resultJson)
      from AgentTask task
      where task.id in :taskIds
      """)
  List<AgentTaskProcessExecutionEvidenceSnapshot> findProcessExecutionEvidenceSnapshots(
      @Param("taskIds") java.util.Collection<Long> taskIds);

  /**
   * Consulta o retrabalho da origem e processo exatos sem carregar prompts ou entidades completas.
   */
  @Query(
      """
      select new com.marketinghub.product.service.agentvalidation.PdeValidationTaskSnapshot(
        task.id, process.id, task.processActivityId, task.status,
        task.blockerCategory, task.blockerAction, task.resultJson, task.executionError, task.updatedAt)
      from AgentTask task join task.processDefinition process
      where task.sourceReference = :sourceReference and process.processCode = :processCode
      order by task.id
      """)
  List<PdeValidationTaskSnapshot> findPdeValidationTaskSnapshots(
      @Param("sourceReference") String sourceReference, @Param("processCode") String processCode);

  /**
   * Consulta somente identidade, estado e revisão das tarefas do contexto exato em acompanhamento.
   */
  @Query(
      """
      select new com.marketinghub.businessprocess.execution.service.productProcessExecutions.ProductProcessExecutionProgressResponse(
        task.id, task.status, task.updatedAt)
      from AgentTask task
      where task.processDefinition.id = :processDefinitionId and task.sourceReference = :sourceReference
      order by task.id
      """)
  List<ProductProcessExecutionProgressResponse> findProductProcessExecutionProgress(
      @Param("processDefinitionId") Long processDefinitionId,
      @Param("sourceReference") String sourceReference);

  /** Serializa callbacks concorrentes da mesma tarefa até o commit de status e efeitos. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select task from AgentTask task where task.id = :id")
  Optional<AgentTask> findLockedById(@Param("id") Long id);

  /** Informa se uma definição de processo já possui trabalho operacional vinculado. */
  boolean existsByProcessDefinitionId(Long processDefinitionId);

  /** Lista a caixa do agente com as solicitações mais recentes primeiro. */
  List<AgentTask> findByAssignedAgentAgentKeyOrderByCreatedAtDescIdDesc(String agentKey);

  /** Lista todas as tarefas que ainda exigem atuação, priorizando a atividade mais recente. */
  List<AgentTask> findByStatusInOrderByUpdatedAtDescIdDesc(List<String> statuses);

  /** Filtra a fila de uma origem exata com os mesmos estados da visão geral. */
  List<AgentTask> findBySourceReferenceAndStatusInOrderByUpdatedAtDescIdDesc(
      String sourceReference, List<String> statuses);

  /** Lista os registros vinculados a qualquer versão de um plano comercial. */
  List<AgentTask> findBySourceReferenceStartingWithOrderByUpdatedAtDescIdDesc(
      String sourceReferencePrefix);

  /** Lista somente os campos necessários para medir tarefas de todas as versões de um plano. */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskMeasurementSnapshot(
        task.id,
        process.id,
        process.processCode,
        process.parentProcessCode,
        task.processActivityId,
        task.processActivityName,
        task.sourceReference,
        task.status,
        activityInstance.status,
        task.createdAt,
        task.updatedAt,
        task.deliveredAt,
        task.resultJson,
        task.evidenceJson,
        task.estimatedCostUsd)
      from AgentTask task
      left join task.processDefinition process
      left join task.activityInstance activityInstance
      where task.sourceReference like concat(:sourceReferencePrefix, '%')
      order by task.updatedAt desc, task.id desc
      """)
  List<AgentTaskMeasurementSnapshot> findMeasurementSnapshotsBySourceReferenceStartingWith(
      @Param("sourceReferencePrefix") String sourceReferencePrefix);

  /** Busca a tarefa mais recente pela referência exata, sem confundir ids com prefixo comum. */
  Optional<AgentTask> findTopBySourceReferenceOrderByUpdatedAtDescIdDesc(String sourceReference);

  /** Busca a primeira fotografia do contexto exato ou de seus sufixos, sem confundir IDs. */
  @Query(
      value =
          """
      SELECT id, source_reference AS sourceReference, product_big_idea_json AS productBigIdeaJson
      FROM agent_task
      WHERE source_reference = :reference
         OR source_reference LIKE CONCAT(:reference, '@%')
         OR source_reference LIKE CONCAT(:reference, ':%')
      ORDER BY created_at ASC, id ASC LIMIT 1
      """,
      nativeQuery = true)
  Optional<BigIdeaHistory> findFirstBigIdeaHistory(@Param("reference") String reference);

  /** Projeta somente a identidade e a fotografia histórica necessárias ao contrato da Big Idea. */
  interface BigIdeaHistory {
    /** Identifica a primeira tarefa do contexto. */
    Long getId();

    /** Expõe a referência histórica para auditoria. */
    String getSourceReference();

    /** Preserva a fotografia original, inclusive ausência anterior ao contrato. */
    String getProductBigIdeaJson();
  }

  /** Lista todo o histórico operacional de uma entidade para montar a instância BPM. */
  List<AgentTask> findBySourceReferenceOrderByCreatedAtAscIdAsc(String sourceReference);

  /**
   * Lista em lote somente estado, consumo e horários usados no resumo de execuções independentes.
   */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskIndependentExecutionSummarySnapshot(
        task.id,
        task.sourceReference,
        task.processActivityId,
        task.status,
        assignedAgent.agentKey,
        task.executionError,
        task.inputTokens,
        task.cachedInputTokens,
        task.outputTokens,
        task.estimatedCostUsd,
        task.costEstimationStatus,
        task.receivedAt,
        task.updatedAt)
      from AgentTask task
      join task.assignedAgent assignedAgent
      where task.sourceReference in :sourceReferences
      order by task.sourceReference asc, task.id asc
      """)
  List<AgentTaskIndependentExecutionSummarySnapshot>
      findIndependentExecutionSummarySnapshotsBySourceReferences(
          @Param("sourceReferences") List<String> sourceReferences);

  /** Lista somente os campos necessários para medir o histórico exato de um experimento. */
  @Query(
      """
      select new com.marketinghub.agenttask.AgentTaskMeasurementSnapshot(
        task.id,
        process.id,
        process.processCode,
        process.parentProcessCode,
        task.processActivityId,
        task.processActivityName,
        task.sourceReference,
        task.status,
        activityInstance.status,
        task.createdAt,
        task.updatedAt,
        task.deliveredAt,
        task.resultJson,
        task.evidenceJson,
        task.estimatedCostUsd)
      from AgentTask task
      left join task.processDefinition process
      left join task.activityInstance activityInstance
      where task.sourceReference = :sourceReference
      order by task.createdAt asc, task.id asc
      """)
  List<AgentTaskMeasurementSnapshot> findMeasurementSnapshotsBySourceReference(
      @Param("sourceReference") String sourceReference);

  /** Busca a delegação mais recente de um agente para uma origem operacional exata. */
  Optional<AgentTask> findTopByAssignedAgentAgentKeyAndSourceReferenceOrderByUpdatedAtDescIdDesc(
      String agentKey, String sourceReference);

  /** Lista tarefas operacionais da Têmis nos estados que ainda exigem execução. */
  List<AgentTask> findByAssignedAgentAgentKeyAndTaskKindAndStatusInOrderByCreatedAtAscIdAsc(
      String agentKey, String taskKind, List<String> statuses);

  /** Lista o trabalho ainda não reservado de um executor na ordem em que entrou no processo. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  List<AgentTask> findByAssignedAgentAgentKeyAndTaskKindAndStatusOrderByCreatedAtAscIdAsc(
      String agentKey, String taskKind, String status);

  /**
   * Filtra callbacks, planos impedidos pelo shell e recusas do leitor visual legado para validação.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      select task from AgentTask task
      where task.assignedAgent.agentKey = :agentKey
        and task.taskKind = 'WORK' and task.status = 'BLOCKED'
        and task.resultJson is not null and task.resultJson <> ''
        and task.evidenceJson is not null and task.evidenceJson <> ''
        and (task.executionError like '500 :%'
          or task.executionError like '%Internal Server Error%'
          or task.executionError like '%HTML integral alterou o destino protegido do checkout%'
          or task.executionError like '%A tarefa não possui uma URL visual congelada e auditável.%'
          or (task.assignedAgent.agentKey = 'communication-director'
            and task.resultJson like '%bwrap: No permissions to create a new namespace%')
          or (task.assignedAgent.agentKey = 'communication-director'
            and task.resultJson like '%READY_FOR_RENDER%'
            and task.executionError like '%409 Conflict%'
            and task.executionError like '%A autorização visual congelada da tarefa não corresponde à prova aprovada.%'))
      order by task.createdAt asc, task.id asc
      """)
  List<AgentTask> findRetryableCallbackCandidates(@Param("agentKey") String agentKey);

  /** Reexpõe callbacks preservados que já entraram na retomada e perderam o executor original. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      select task from AgentTask task
      where task.assignedAgent.agentKey = :agentKey
        and task.taskKind = 'WORK' and task.status = 'IN_PROGRESS'
        and task.executionError like 'AUTO_RETRY_ONCE|%'
        and task.resultJson is not null and task.resultJson <> ''
        and task.evidenceJson is not null and task.evidenceJson <> ''
      order by task.createdAt asc, task.id asc
      """)
  List<AgentTask> findReplayableClaimedCallbackCandidates(@Param("agentKey") String agentKey);

  /** Impede que um callback tardio conclua uma atividade já substituída no mesmo contexto. */
  @Query(
      """
      select (count(task) > 0) from AgentTask task
      where task.sourceReference = :reference
        and task.processDefinition.processCode = :processCode
        and task.processActivityId = :activityId and task.id > :taskId
      """)
  boolean existsNewerAttemptForCallback(
      @Param("reference") String reference,
      @Param("processCode") String processCode,
      @Param("activityId") String activityId,
      @Param("taskId") Long taskId);

  /** Lista as tarefas da mesma execução de processo para validar predecessoras e gates. */
  List<AgentTask> findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
      Long processDefinitionId, String sourceReference);

  /** Seleciona tentativas da passagem exata no SQL, preservando substituições e bloqueios. */
  @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "assignedAgent")
  List<AgentTask>
      findByProcessDefinitionIdAndSourceReferenceAndCreatedAtGreaterThanEqualOrderByCreatedAtDescIdDesc(
          Long processDefinitionId, String sourceReference, java.time.Instant createdAt);

  /** Lista todas as tentativas de uma instância para consolidar estado, custo e objetivo. */
  List<AgentTask> findByActivityInstanceIdOrderByCreatedAtAscIdAsc(Long activityInstanceId);

  /** Lista as atividades que já produziram ao menos um documento auditável concluído. */
  @Query(
      """
      select distinct task.processActivityId
      from AgentTask task
      where task.processDefinition.id = :processDefinitionId
        and task.processActivityId is not null
        and task.status = 'COMPLETED'
        and ((task.resultJson is not null and task.resultJson <> '')
          or (task.evidenceJson is not null and task.evidenceJson <> ''))
      """)
  List<String> findDocumentActivityIds(@Param("processDefinitionId") Long processDefinitionId);

  /** Busca os documentos mais recentes de uma atividade sem misturar processos ou atividades. */
  @Query(
      """
      select task
      from AgentTask task
      where task.processDefinition.id = :processDefinitionId
        and task.processActivityId = :activityId
        and task.status = 'COMPLETED'
        and ((task.resultJson is not null and task.resultJson <> '')
          or (task.evidenceJson is not null and task.evidenceJson <> ''))
      order by task.deliveredAt desc, task.updatedAt desc, task.id desc
      """)
  List<AgentTask> findRecentActivityDocuments(
      @Param("processDefinitionId") Long processDefinitionId,
      @Param("activityId") String activityId,
      Pageable pageable);

  /** Busca as tarefas mais recentes da atividade estável em todas as versões do mesmo processo. */
  @Query(
      """
      select task
      from AgentTask task
      where task.processDefinition.processCode = :processCode
        and (task.processActivityId = :activityId
          or exists (
            select coverage.id
            from AgentTaskActivityCoverage coverage
            where coverage.agentTask = task
              and coverage.activityDefinition.processDefinition.processCode = :processCode
              and coverage.activityDefinition.activityId = :activityId
          ))
      order by task.createdAt desc, task.id desc
      """)
  List<AgentTask> findRecentActivityExecutions(
      @Param("processCode") String processCode,
      @Param("activityId") String activityId,
      Pageable pageable);

  /** Busca os documentos mais recentes da definição inteira sem misturar outros processos. */
  @Query(
      """
      select task
      from AgentTask task
      where task.processDefinition.id = :processDefinitionId
        and task.processActivityId is not null
        and task.status = 'COMPLETED'
        and ((task.resultJson is not null and task.resultJson <> '')
          or (task.evidenceJson is not null and task.evidenceJson <> ''))
      order by task.deliveredAt desc, task.updatedAt desc, task.id desc
      """)
  List<AgentTask> findRecentProcessDocuments(
      @Param("processDefinitionId") Long processDefinitionId, Pageable pageable);

  /** Localiza o parecer vigente sem carregar o histórico integral do produto. */
  Optional<AgentTask>
      findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
          Long processId, String reference, String activity, Long beforeId);

  /** Inclui as delegações legadas ainda sem vínculo e as tarefas absorvidas pelo subprocesso. */
  @Query(
      "select t from AgentTask t where t.sourceReference=:legacy or t.reviewEvidenceParentId=:review order by t.id")
  List<AgentTask> reviewChildren(@Param("review") Long review, @Param("legacy") String legacy);
}
