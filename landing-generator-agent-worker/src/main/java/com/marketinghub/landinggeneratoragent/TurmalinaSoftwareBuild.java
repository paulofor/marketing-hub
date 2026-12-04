package com.marketinghub.landinggeneratoragent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;

/**
 * Materializa a entrega de software já compilado e testado sem executar o modelo uma segunda vez.
 */
final class TurmalinaSoftwareBuild {
  /** Mantém as regras do contrato sem estado entre reservas. */
  private TurmalinaSoftwareBuild() {}

  /**
   * Confere a origem da ordem antes de gerar fontes, reutilizar a candidata ou consumir o
   * orçamento.
   */
  static JsonNode input(Map<String, Object> task, ObjectMapper json) {
    var target = json.valueToTree(task).path("taskTarget");
    var work = target.at("/pdeContext/productValueDelivery/softwareDevelopment");
    if (work.path("buildId").asLong() <= 0
        || work.path("parentRunId").asLong() <= 0
        || !work.path("sourceReference").asText().equals(task.get("sourceReference"))
        || work.path("productId").asLong() <= 0
        || work.path("productId").asLong() != target.path("productId").asLong()
        || !work.path("specificationSha256").asText().matches("[a-f0-9]{64}")
        || work.at("/specification/stories").isEmpty()
        || !List.of("PROTOTYPE", "FINAL").contains(work.path("mode").asText())
        || ("FINAL".equals(work.path("mode").asText())
            && (work.at("/finalDecision/approvedPrototype/sourceSha256").asText().isBlank()
                || work.at("/finalDecision/prototypeSources").isEmpty())))
      throw new IllegalArgumentException(
          "A ordem de desenvolvimento precisa identificar a execução e a especificação aceitas.");
    return work;
  }

  /**
   * Monta o recibo de Dédalo exclusivamente para os bytes testados do modo e da especificação da
   * reserva.
   */
  static Map<String, Object> reuse(Map<String, Object> task, ObjectMapper json) {
    if (!"turmalina-software-development-v1".equals(task.get("processCode"))
        || !"implementSoftware".equals(task.get("activityId"))) return null;
    var work = input(task, json);
    if (!work.has("testedRelease")) return null;
    var release = work.path("testedRelease");
    if (!work.path("mode").equals(release.path("mode"))
        || !work.path("specificationSha256").equals(release.path("specificationSha256"))
        || !release.path("receiptSha256").asText().matches("[a-f0-9]{64}")
        || !release.path("bundleSha256").asText().matches("[a-f0-9]{64}")
        || release.path("scenarios").isEmpty())
      throw new IllegalArgumentException("A compilação testada não pertence a esta ordem.");
    var result =
        json.createObjectNode()
            .put("decision", "READY")
            .put("kind", "REUSE_TESTED_RELEASE")
            .put("buildId", work.path("buildId").asLong())
            .put("specificationSha256", work.path("specificationSha256").asText())
            .put("receiptSha256", release.path("receiptSha256").asText())
            .put(
                "humanSummary",
                "Compilação e testes recuperados. A entrega privada depende da conferência da mesma versão no destino.");
    var audit =
        Map.of(
            "executionMode",
            "DETERMINISTIC",
            "modelCode",
            "TURMALINA_PRIVATE_BUILD_V1",
            "reasoningEffort",
            "NOT_APPLICABLE",
            "promptSent",
            work.toString(),
            "activityPromptPart",
            work.toString(),
            "accessedUrls",
            List.of());
    return Map.of(
        "resultJson",
        result.toString(),
        "evidenceJson",
        release.toString(),
        "executionAudit",
        audit);
  }
}
