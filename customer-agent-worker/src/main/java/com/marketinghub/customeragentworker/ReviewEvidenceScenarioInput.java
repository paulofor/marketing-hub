package com.marketinghub.customeragentworker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/** Preserva o complemento de Psique junto ao checkpoint da tarefa que solicitou a inspeção. */
final class ReviewEvidenceScenarioInput {
  /** Restringe a criação do contrato ao preparo de cenário do consumidor. */
  private ReviewEvidenceScenarioInput() {}

  /** Confere a linhagem e disponibiliza ao navegador a composição exata solicitada por Têmis. */
  static void prepare(ObjectMapper json, Map<String, Object> task, String scenario, Path directory)
      throws IOException {
    Path file = directory.resolve("review-evidence-scope.json");
    if (!"pde-review-evidence-v1".equals(task.get("processCode"))) {
      if (Files.exists(file))
        throw PdeAgentValidationHarnessRunner.HarnessException.executor(
            "O checkpoint da tarefa contém uma inspeção de outra atividade.");
      return;
    }
    JsonNode target = json.valueToTree(task.get("taskTarget"));
    var work = target.at("/pdeContext/reviewEvidenceWork");
    boolean kit =
        "DETERMINISTIC_PRIVATE_KIT_V1"
            .equals(target.at("/pdeContext/privatePrototypeAcceptance/runtimeKind").asText());
    if (!"ADHERENT".equals(scenario)
        || !work.path("sourceReference").asText().equals(task.get("sourceReference"))
        || !work.path("productId").isIntegralNumber()
        || work.path("productId").asLong() != target.path("productId").asLong(-1)
        || !work.path("cycleId").isIntegralNumber()
        || work.path("cycleId").asLong()
            != target.at("/pdeContext/lineage/learningCycleId").asLong(-1)
        || !work.path("prototypeVersion").asText().equals(target.path("experienceVersion").asText())
        || work.path("specialtyCode").asText().isBlank()
        || (kit
            ? !work.path("packageSha256").asText().matches("[a-f0-9]{64}")
                || !work.path("fixtureInput").isObject()
            : !"ADHERENT".equals(work.path("repeatAcceptedScenario").asText())
                || !"ALL".equals(work.path("specialtyCode").asText())))
      throw new PdeAgentValidationHarnessRunner.HarnessException(
          "O cenário de Psique exige a mesma execução, candidata e entrada da especialidade pedida.");
    if (!kit) return;
    var input = json.createObjectNode();
    for (String key :
        java.util.List.of(
            "sourceReference",
            "productId",
            "cycleId",
            "prototypeVersion",
            "specialtyCode",
            "packageSha256",
            "fixtureInput")) input.set(key, work.get(key));
    if (Files.isRegularFile(file)) {
      if (!json.readTree(file.toFile()).equals(json.readTree(json.writeValueAsBytes(input))))
        throw PdeAgentValidationHarnessRunner.HarnessException.executor(
            "O checkpoint de inspeção pertence a outra composição ou especialidade.");
      return;
    }
    Files.createDirectories(directory);
    Path temporary = Files.createTempFile(directory, "review-evidence-", ".tmp");
    try {
      json.writeValue(temporary.toFile(), input);
      Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE);
    } finally {
      Files.deleteIfExists(temporary);
    }
  }
}
