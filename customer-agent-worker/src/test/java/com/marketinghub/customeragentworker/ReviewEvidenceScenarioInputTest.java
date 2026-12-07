package com.marketinghub.customeragentworker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Confere a estabilidade da entrada de inspeção e sua separação dos cenários ordinários. */
class ReviewEvidenceScenarioInputTest {
  @TempDir Path directory;
  private final ObjectMapper json = new ObjectMapper();

  /** O mesmo trabalho pode ser retomado, mas outra composição não pode aproveitar o checkpoint. */
  @Test
  void preservesSamePackageOnReplayAndRejectsChanges() throws Exception {
    var work =
        json.createObjectNode()
            .put("sourceReference", "experiment:34")
            .put("productId", 88L)
            .put("cycleId", 15L)
            .put("prototypeVersion", "candidate-4")
            .put("specialtyCode", "barber-v3")
            .put("packageSha256", "a".repeat(64));
    work.putObject("fixtureInput").put("specialtyCode", "barber-v3");
    var target =
        json.createObjectNode().put("productId", 88L).put("experienceVersion", "candidate-4");
    var context = target.putObject("pdeContext");
    context.putObject("lineage").put("learningCycleId", 15L);
    context
        .putObject("privatePrototypeAcceptance")
        .put("runtimeKind", "DETERMINISTIC_PRIVATE_KIT_V1");
    context.set("reviewEvidenceWork", work);
    Map<String, Object> task =
        Map.of(
            "taskTarget",
            target,
            "sourceReference",
            "experiment:34",
            "processCode",
            "pde-review-evidence-v1");
    ReviewEvidenceScenarioInput.prepare(json, task, "ADHERENT", directory);
    var file = directory.resolve("review-evidence-scope.json");
    var before = Files.readAllBytes(file);
    ReviewEvidenceScenarioInput.prepare(json, task, "ADHERENT", directory);
    assertThat(Files.readAllBytes(file)).isEqualTo(before);
    work.put("packageSha256", "b".repeat(64));
    assertThatThrownBy(() -> ReviewEvidenceScenarioInput.prepare(json, task, "ADHERENT", directory))
        .hasMessageContaining("outra composição");
    work.put("cycleId", 16L);
    assertThatThrownBy(() -> ReviewEvidenceScenarioInput.prepare(json, task, "ADHERENT", directory))
        .hasMessageContaining("mesma execução");
    assertThat(Files.readAllBytes(file)).isEqualTo(before);
  }

  /** Um cenário ordinário utiliza o executor homologado sem gravar entrada suplementar. */
  @Test
  void leavesOrdinaryScenarioAlone() throws Exception {
    ReviewEvidenceScenarioInput.prepare(
        json, Map.of("processCode", "pde-construction-approval"), "SAFETY", directory);
    assertThat(directory.resolve("review-evidence-scope.json")).doesNotExist();
  }
}
