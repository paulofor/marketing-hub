package com.marketinghub.businessprocess.automation.v1.service;

import com.marketinghub.agenttask.AgentTask;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.businessprocess.automation.v1.service.status.ProcessRunUserAction;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import java.util.Comparator;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Responsabilidade: mostrar as tarefas de prova do parecer vigente na leitura da execução. */
@Component
@RequiredArgsConstructor
class ProcessRunReviewEvidenceGuidance {
  private static final String INTEGRITY_ACTIVITY = "commercialIntegrityReview";
  private final AgentTaskRepository tasks;

  /** Projeta delegações persistidas sem repetir a revisão nem autorizar a passagem do gate. */
  @Transactional(readOnly = true)
  public ProcessRunUserAction resolve(ProcessRun run) {
    if ((!"BLOCKED".equals(run.getStatus()) && !"WAITING_ACTIVITY".equals(run.getStatus()))
        || !INTEGRITY_ACTIVITY.equals(run.getCurrentActivityId())
        || run.getSourceReference() == null) return null;
    var review =
        tasks
            .findByProcessDefinitionIdAndSourceReferenceOrderByCreatedAtAscIdAsc(
                run.getProcessDefinitionId(), run.getSourceReference())
            .stream()
            .filter(task -> INTEGRITY_ACTIVITY.equals(task.getProcessActivityId()))
            .max(Comparator.comparing(AgentTask::getId))
            .filter(task -> "BLOCKED".equals(task.getStatus()))
            .filter(task -> "meta-ad-approver".equals(task.getAssignedAgent().getAgentKey()));
    if (review.isEmpty()) return null;

    long reviewId = review.orElseThrow().getId();
    String reference = "pde-review-evidence:" + reviewId;
    var delegated =
        tasks.reviewChildren(reviewId, reference).stream()
            .filter(
                task ->
                    reference.equals(task.getSourceReference())
                        || Objects.equals(reviewId, task.getReviewEvidenceParentId()))
            .filter(task -> !"CANCELLED".equals(task.getStatus()))
            .filter(
                task ->
                    task.getRequestedByAgent() != null
                        && Objects.equals(
                            review.orElseThrow().getAssignedAgent().getId(),
                            task.getRequestedByAgent().getId()))
            .filter(
                task ->
                    Set.of("customer-agent", "landing-generator")
                        .contains(task.getAssignedAgent().getAgentKey()))
            .toList();
    if (delegated.isEmpty()) return null;

    boolean bound = delegated.stream().anyMatch(t -> t.getReviewEvidenceParentId() != null);
    if (bound)
      return new ProcessRunUserAction(
          "WAITING_ACTIVITY".equals(run.getStatus())
              ? "PDE_EVIDENCE_IN_PROGRESS"
              : "PDE_REVIEW_EVIDENCE",
          "Complemento da revisão #" + reviewId,
          run.getReason(),
          run.getCurrentOwnerName(),
          "Acompanhar provas e resultados",
          "/agent-tasks?sourceReference=" + reference,
          "O BPM devolve os resultados a Têmis ao completar os critérios.",
          "internal://agent-tasks/" + reviewId);
    String responsible =
        delegated.stream()
            .map(task -> task.getAssignedAgent().getNickname())
            .distinct()
            .collect(Collectors.joining(" e "));
    String summary =
        delegated.stream()
            .map(task -> task.getAssignedAgent().getNickname() + " · tarefa #" + task.getId())
            .collect(Collectors.joining(" e "));
    return new ProcessRunUserAction(
        "PDE_REVIEW_EVIDENCE",
        "Aguardando provas complementares",
        "O parecer #"
            + reviewId
            + " foi preservado. "
            + summary
            + " têm os critérios de aceite e as provas exigidas para a mesma candidata.",
        responsible,
        "Acompanhar tarefas de prova",
        "/agent-tasks?sourceReference="
            + java.net.URLEncoder.encode(reference, java.nio.charset.StandardCharsets.UTF_8),
        "Têmis revisa a candidata após o complemento. O gate final permanece fechado até a revisão.",
        "internal://agent-tasks/" + reviewId);
  }
}
