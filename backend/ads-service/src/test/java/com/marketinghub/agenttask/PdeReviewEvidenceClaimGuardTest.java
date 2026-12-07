package com.marketinghub.agenttask;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.businessprocess.automation.v1.service.ProcessRunCorrectionBudget;
import com.marketinghub.businessprocesschain.learningcycle.v1.LearningSalesCycle;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import com.marketinghub.repository.jpa.learningcycle.LearningSalesCycleRepository;
import com.marketinghub.repository.jpa.processautomation.ProcessRunRepository;
import com.marketinghub.repository.jpa.product.ProductRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Responsabilidade: comprovar as condições de reserva desde a abertura da tarefa até o consumo. */
class PdeReviewEvidenceClaimGuardTest {
  /** Não inicia o executor após STOP, pausa, fechamento, troca de versão ou falta de saldo. */
  @Test
  void rechecksAuthorityAndRequiredEvidenceAtClaimTime() {
    var json = new ObjectMapper();
    var tasks = mock(AgentTaskRepository.class);
    var runs = mock(ProcessRunRepository.class);
    var cycles = mock(LearningSalesCycleRepository.class);
    var products = mock(ProductRepository.class);
    var targets = mock(AgentTaskTargetContextProvider.class);
    var budget = mock(ProcessRunCorrectionBudget.class);
    var guard =
        new PdeReviewEvidenceClaimGuard(
            new PdeReviewEvidenceProofs(tasks, json),
            tasks,
            runs,
            cycles,
            products,
            targets,
            budget);
    var run = new ProcessRun();
    run.setId(104L);
    run.setProductId(7L);
    run.setLearningCycleId(20L);
    run.setProcessDefinitionId(127L);
    run.setCurrentActivityId("commercialIntegrityReview");
    run.setStatus("WAITING_ACTIVITY");
    run.setSourceReference("experiment:113");
    var input =
        json.createObjectNode()
            .put("runId", 104)
            .put("productId", 7)
            .put("cycleId", 20)
            .put("parentProcessId", 127)
            .put("prototypeVersion", "capella-beleza-v4");
    input
        .putArray("gaps")
        .addObject()
        .put("acceptanceCriterion", "Inspecionar o original da barbearia");
    var task = new AgentTask();
    task.setReviewEvidenceInputJson(input.toString());
    task.setSourceReference(run.getSourceReference());
    task.setReviewEvidenceParentId(940L);
    task.setProcessActivityId("psiqueAdherent");
    var review = new AgentTask();
    review.setId(940L);
    review.setStatus("BLOCKED");
    review.setResultJson("{}");
    input.put(
        "reviewSha256",
        com.marketinghub.catalogovivo.v1.service.CatalogoVivoService.sha256(
            review.getResultJson()));
    task.setReviewEvidenceInputJson(input.toString());
    var product = new com.marketinghub.product.Product();
    product.setId(7L);
    product.setAutomaticExecutionEnabled(true);
    var cycle = new LearningSalesCycle();
    cycle.setProductId(7L);
    cycle.setExperimentId(113L);
    cycle.setStatus("OPEN");
    var target = mock(AgentTaskTargetResponse.class);
    when(target.experienceVersion()).thenReturn("capella-beleza-v4");
    when(runs.findById(104L)).thenReturn(Optional.of(run));
    when(products.findById(7L)).thenReturn(Optional.of(product));
    when(cycles.findById(20L)).thenReturn(Optional.of(cycle));
    when(tasks
            .findFirstByProcessDefinitionIdAndSourceReferenceAndProcessActivityIdAndIdLessThanOrderByIdDesc(
                127L, "experiment:113", "commercialIntegrityReview", Long.MAX_VALUE))
        .thenReturn(Optional.of(review));
    when(targets.resolve("experiment:113", "pde-construction-approval"))
        .thenReturn(Optional.of(target));
    assertThat(guard.prepare(task).reason()).contains("original", "barbearia");
    input
        .put("packageSha256", "b".repeat(64))
        .putObject("fixtureInput")
        .put("specialtyCode", "barber-v3");
    task.setReviewEvidenceInputJson(input.toString());
    assertThat(guard.prepare(task).ready()).isTrue();
    product.setAutomaticExecutionEnabled(null);
    assertThat(guard.prepare(task).ready()).isTrue();
    product.setAutomaticExecutionEnabled(false);
    assertThat(guard.prepare(task).ready()).isFalse();
    product.setAutomaticExecutionEnabled(true);
    run.setStatus("PAUSED");
    assertThat(guard.prepare(task).ready()).isFalse();
    run.setStatus("WAITING_ACTIVITY");
    cycle.setStatus("CLOSED");
    assertThat(guard.prepare(task).ready()).isFalse();
    cycle.setStatus("OPEN");
    when(target.experienceVersion()).thenReturn("outra");
    assertThat(guard.prepare(task).ready()).isFalse();
    when(target.experienceVersion()).thenReturn("capella-beleza-v4");
    when(budget.forEstimate(eq(run), any())).thenReturn("Saldo insuficiente");
    assertThat(guard.prepare(task).reason()).isEqualTo("Saldo insuficiente");
  }
}
