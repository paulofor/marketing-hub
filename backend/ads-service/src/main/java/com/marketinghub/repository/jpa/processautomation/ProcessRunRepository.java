package com.marketinghub.repository.jpa.processautomation;

import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.businessprocess.automation.v1.service.status.ProcessRunIdentity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Responsabilidade: persistir execuções e consultar pendências sem carregar auditorias. */
public interface ProcessRunRepository extends JpaRepository<ProcessRun, Long> {
  /**
   * Lê somente identidade, evitando entidade desatualizada no contexto Open EntityManager in View.
   */
  @Query(
      "select new com.marketinghub.businessprocess.automation.v1.service.status.ProcessRunIdentity(r.productId, r.processDefinitionId) from ProcessRun r where r.id = :id")
  Optional<ProcessRunIdentity> identity(@Param("id") Long id);

  /** Localiza o pai da especificação sem escolher outra cadeia ou ciclo por recência. */
  List<ProcessRun> findByProductIdAndProcessDefinitionIdAndSourceReference(
      Long productId, Long processId, String sourceReference);

  /** Localiza a execução idempotente do contexto congelado. */
  Optional<ProcessRun> findByScopeKey(String scopeKey);

  /** Lê o estado do processo da mesma atividade sem misturar produto, cadeia ou ciclo. */
  Optional<ProcessRun>
      findFirstByProductIdAndProcessDefinitionIdAndChainDefinitionIdAndLearningCycleIdAndSourceReferenceOrderByIdDesc(
          Long productId,
          Long processDefinitionId,
          Long chainDefinitionId,
          Long learningCycleId,
          String sourceReference);

  /** Confere versões alternativas da mesma referência antes de preparar a primeira execução. */
  boolean existsByProductIdAndSourceReferenceAndProcessDefinitionIdIn(
      Long productId, String reference, java.util.Collection<Long> processIds);

  /** Impede trocar a ficha de uma referência que já iniciou processo, inclusive histórico. */
  boolean existsByProductIdAndSourceReference(Long productId, String sourceReference);

  /** Oferece a execução menos observada de cada produto, sem colocar pai e filho em disputa. */
  @Query(
      "select r.id from ProcessRun r where r.status not in ('PAUSED', 'COMPLETED', 'ERROR', 'CLOSED') "
          + "and not exists (select older.id from ProcessRun older where older.productId = r.productId "
          + "and older.status not in ('PAUSED', 'COMPLETED', 'ERROR', 'CLOSED') "
          + "and (older.lastReconciledAt < r.lastReconciledAt "
          + "or (older.lastReconciledAt = r.lastReconciledAt and older.id < r.id))) "
          + "order by r.lastReconciledAt, r.id")
  List<Long> pending(Pageable pageable);

  /** Ordena processos ativos sem deixar um ciclo encerrado reservar o produto indefinidamente. */
  @Query(
      "select r from ProcessRun r where r.productId = :productId and r.parentRunId is null and r.status not in ('PAUSED', 'COMPLETED', 'ERROR', 'CLOSED') order by r.id")
  List<ProcessRun> activeRoots(@Param("productId") Long productId);

  /** Localiza delegações para aguardar trabalho em curso antes de liberar outro processo. */
  List<ProcessRun> findAllByParentRunId(Long parentRunId);
}
