package com.marketinghub.agenttask;

import com.fasterxml.jackson.databind.JsonNode;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.businessprocess.automation.v1.service.ProcessRunCorrectionBudget;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import com.marketinghub.repository.jpa.learningcycle.LearningSalesCycleRepository;
import com.marketinghub.repository.jpa.processautomation.ProcessRunRepository;
import com.marketinghub.repository.jpa.product.ProductRepository;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Responsabilidade: respeitar a pausa e a identidade do parecer entre o encaminhamento e a reserva.
 */
@Component
@RequiredArgsConstructor
class PdeReviewEvidenceClaimGuard implements AgentTaskClaimPreparationHook {
  private final PdeReviewEvidenceProofs proofs;
  private final AgentTaskRepository tasks;
  private final ProcessRunRepository runs;
  private final LearningSalesCycleRepository cycles;
  private final ProductRepository products;
  private final AgentTaskTargetContextProvider targets;
  private final ProcessRunCorrectionBudget budget;

  /** Reconhece somente as tarefas do complemento condicional. */
  public boolean supports(AgentTask task) {
    return proofs.supports(task);
  }

  /** Revalida o contexto, o recibo financeiro e a entrada executável antes de consumir a tarefa. */
  public Preparation prepare(AgentTask task) {
    var work = proofs.read(task.getReviewEvidenceInputJson());
    var run = runs.findById(work.path("runId").asLong()).orElse(null);
    if (run == null
        || !Objects.equals(run.getLearningCycleId(), work.path("cycleId").asLong())
        || !Objects.equals(run.getProductId(), work.path("productId").asLong())
        || !Objects.equals(run.getSourceReference(), task.getSourceReference())
        || !Objects.equals(run.getProcessDefinitionId(), work.path("parentProcessId").asLong())
        || !PdeReviewEvidenceProofs.REVIEW.equals(run.getCurrentActivityId())
        || !activeHierarchy(run)
        || !products
            .findById(run.getProductId())
            .map(p -> !Boolean.FALSE.equals(p.getAutomaticExecutionEnabled()))
            .orElse(false)
        || !cycles
            .findById(run.getLearningCycleId())
            .filter(
                c ->
                    "OPEN".equals(c.getStatus())
                        && run.getProductId().equals(c.getProductId())
                        && run.getSourceReference().equals("experiment:" + c.getExperimentId()))
            .isPresent())
      return Preparation.waiting(
          "AUTHORIZATION_REQUIRED",
          "A reserva depende da mesma execução aberta, com o produto em PLAY e sem pausa no processo.");
    var latest =
        tasks
            .findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
                run.getProcessDefinitionId(),
                run.getSourceReference(),
                PdeReviewEvidenceProofs.REVIEW,
                Long.MAX_VALUE);
    var target = targets.resolve(run.getSourceReference(), "pde-construction-approval");
    if (latest.isEmpty()
        || !Objects.equals(latest.get().getId(), task.getReviewEvidenceParentId())
        || !"BLOCKED".equals(latest.get().getStatus())
        || latest.get().getResultJson() == null
        || !com.marketinghub.catalogovivo.v1.service.CatalogoVivoService.sha256(
                latest.get().getResultJson())
            .equals(work.path("reviewSha256").asText())
        || target.isEmpty()
        || !work.path("prototypeVersion").asText().equals(target.get().experienceVersion()))
      return Preparation.waiting(
          "AUTHORIZATION_REQUIRED",
          "A versão ou a revisão desta tarefa já mudou. Confira a candidata indicada na execução.");
    if (work.has("previousProofTaskId")
        && !work.has("packageSha256")
        && !work.has("controlReceiptSha256")
        && !work.has("operationalControlEvidence"))
      return Preparation.waiting(
          "MISSING_EVIDENCE",
          "A prova #"
              + work.path("previousProofTaskId").asLong()
              + " já foi inspecionada. Dédalo deve entregar evidência nova para "
              + criterion(work)
              + ".");
    if (PdeReviewEvidenceProofs.TECH.equals(task.getProcessActivityId())) {
      if (!work.has("controlReceiptSha256") && !work.has("operationalControlEvidence"))
        return Preparation.waiting(
            "MISSING_EVIDENCE",
            "Dédalo precisa da matriz e dos controles executados para o critério "
                + criterion(work)
                + ".");
    } else {
      if (!work.has("repeatAcceptedScenario")
          && (!work.has("packageSha256") || !work.has("fixtureInput")))
        return Preparation.waiting(
            "MISSING_EVIDENCE",
            "Dédalo precisa disponibilizar o original identificável para Psique avaliar "
                + criterion(work)
                + ".");
      String reason = budget.forEstimate(run, () -> work.path("estimatedCostUsd").decimalValue());
      if (reason != null) return Preparation.waiting("AUTHORIZATION_REQUIRED", reason);
    }
    return Preparation.ready("A prova pode ser executada para esta candidata.");
  }

  /** Identifica o critério recebido para mostrar a entrada ausente ao operador. */
  private String criterion(JsonNode work) {
    return work.at("/gaps/0/acceptanceCriterion").asText();
  }

  /** Confere os processos ascendentes e recusa uma árvore inválida. */
  private boolean activeHierarchy(ProcessRun run) {
    Set<Long> seen = new HashSet<>();
    while (run != null && seen.add(run.getId())) {
      if (Set.of("PAUSED", "PAUSING", "CLOSED", "ERROR", "COMPLETED").contains(run.getStatus()))
        return false;
      if (run.getParentRunId() == null) return true;
      run = runs.findById(run.getParentRunId()).orElse(null);
    }
    return false;
  }
}
