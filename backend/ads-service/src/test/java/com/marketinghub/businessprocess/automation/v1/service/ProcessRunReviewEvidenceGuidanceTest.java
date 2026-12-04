package com.marketinghub.businessprocess.automation.v1.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.marketinghub.agent.Agent;
import com.marketinghub.agenttask.AgentTask;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Responsabilidade: proteger a orientação atual depois da reconciliação do processo. */
class ProcessRunReviewEvidenceGuidanceTest {
  /** Exibe as tarefas da revisão vigente sem deixar o motivo genérico dominar a leitura. */
  @ParameterizedTest
  @CsvSource({"940,941,942,127,113", "97040,97041,97042,97127,97113"})
  void preservesEvidenceActionAfterGenericReconciliation(
      long reviewId, long technicalId, long visualId, long processId, long experimentId) {
    var repository = mock(AgentTaskRepository.class);
    var run = new ProcessRun();
    run.setProcessDefinitionId(processId);
    run.setSourceReference("experiment:" + experimentId);
    run.setStatus("BLOCKED");
    run.setCurrentActivityId("commercialIntegrityReview");
    run.setReason("A tentativa não comprovou o objetivo e as entradas continuam iguais.");
    var temis = agent(6L, "meta-ad-approver", "Têmis");
    var review = task(reviewId, temis, null, run.getSourceReference());
    review.setStatus("BLOCKED");
    review.setProcessActivityId("commercialIntegrityReview");
    String reference = "pde-review-evidence:" + reviewId;
    var technical = task(technicalId, agent(7L, "landing-generator", "Dédalo"), temis, reference);
    var visual = task(visualId, agent(2L, "customer-agent", "Psique"), temis, reference);
    var other = task(visualId + 8, visual.getAssignedAgent(), temis, reference + "8");
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            processId, run.getSourceReference()))
        .thenReturn(List.of(review));
    when(repository.findBySourceReferenceOrderByCreatedAtAscIdAsc(reference))
        .thenReturn(List.of(technical, visual, other));
    var guidance = new ProcessRunGuidance(null, null, null, null, null);
    ReflectionTestUtils.setField(
        guidance, "reviewEvidence", new ProcessRunReviewEvidenceGuidance(repository));

    var action = guidance.resolve(run);
    assertThat(action.waitingStatus()).isEqualTo("BLOCKED");
    assertThat(action.reason())
        .contains("Dédalo · tarefa #" + technicalId, "Psique · tarefa #" + visualId)
        .doesNotContain("#" + other.getId(), "entradas continuam iguais");
    assertThat(action.actionUrl())
        .isEqualTo("/agent-tasks?sourceReference=pde-review-evidence%3A" + reviewId);
    assertThat(run.getStatus()).isEqualTo("BLOCKED");
    assertThat(run.getReason()).contains("entradas continuam iguais");

    var newer = task(visualId + 1, temis, null, run.getSourceReference());
    newer.setProcessActivityId("commercialIntegrityReview");
    when(repository.findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
            processId, run.getSourceReference()))
        .thenReturn(List.of(review, newer));
    assertThat(guidance.resolve(run)).isNull();
  }

  /** Constrói um agente de teste com autoria identificável. */
  private static Agent agent(long id, String key, String nickname) {
    var agent = new Agent();
    agent.setId(id);
    agent.setAgentKey(key);
    agent.setNickname(nickname);
    return agent;
  }

  /** Constrói uma tarefa de prova vinculada à execução exata. */
  private static AgentTask task(long id, Agent owner, Agent requester, String reference) {
    var task = new AgentTask();
    task.setId(id);
    task.setAssignedAgent(owner);
    task.setRequestedByAgent(requester);
    task.setSourceReference(reference);
    task.setStatus("PENDING");
    return task;
  }
}
