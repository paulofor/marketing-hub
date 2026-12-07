package com.marketinghub.landinggeneratoragent;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.junit.jupiter.api.Test;

/**
 * Confere que a reserva de Dédalo reutiliza apenas a compilação da mesma ordem, sem segunda
 * inferência.
 */
class TurmalinaSoftwareBuildTest {
  /** Valida a segregação do alvo, a origem aprovada da fase final e o retorno determinístico. */
  @Test
  void reusesOnlyTheExactScopedRelease() throws Exception {
    var json = new ObjectMapper();
    var work =
        json.createObjectNode()
            .put("buildId", 100)
            .put("parentRunId", 103)
            .put("productId", 4)
            .put("sourceReference", "experiment:115")
            .put("specificationSha256", "a".repeat(64))
            .put("mode", "PROTOTYPE");
    work.putObject("specification").putArray("stories").addObject().put("id", "J01");
    var task =
        new HashMap<String, Object>(
            Map.of(
                "processCode",
                "turmalina-software-development-v1",
                "activityId",
                "implementSoftware",
                "sourceReference",
                "experiment:115",
                "taskTarget",
                Map.of(
                    "productId",
                    4,
                    "pdeContext",
                    Map.of("productValueDelivery", Map.of("softwareDevelopment", work)))));
    assertThat(TurmalinaSoftwareBuild.reuse(task, json)).isNull();
    var release =
        work.putObject("testedRelease")
            .put("mode", "PROTOTYPE")
            .put("specificationSha256", "a".repeat(64))
            .put("receiptSha256", "b".repeat(64))
            .put("bundleSha256", "c".repeat(64));
    release.putArray("scenarios").addObject().put("status", "PASS");
    var response = TurmalinaSoftwareBuild.reuse(task, json);
    var result = json.readTree((String) response.get("resultJson"));
    assertThat(result.path("receiptSha256").asText()).isEqualTo("b".repeat(64));
    assertThat(json.valueToTree(response).at("/executionAudit/executionMode").asText())
        .isEqualTo("DETERMINISTIC");
    var contract =
        new PdeConstructionBpmTaskConsumer.BpmContract(
            "turmalina-software-development-v1", "implementSoftware", "p", "s", "t", "READY");
    task.put("retryResultJson", response.get("resultJson"));
    task.put("retryEvidenceJson", response.get("evidenceJson"));
    assertThat(PdeConstructionBpmTaskConsumer.preservedCallback(json, task, contract).result())
        .isEqualTo(result);
    work.put("productId", 8);
    assertThatThrownBy(() -> TurmalinaSoftwareBuild.reuse(task, json))
        .hasMessageContaining("especificação");
    work.put("productId", 4).put("mode", "FINAL");
    assertThatThrownBy(() -> TurmalinaSoftwareBuild.reuse(task, json))
        .hasMessageContaining("especificação");
    var finalDecision = work.putObject("finalDecision");
    finalDecision.putObject("approvedPrototype").put("sourceSha256", "c".repeat(64));
    finalDecision.putArray("prototypeSources").add("fonte");
    assertThatThrownBy(() -> TurmalinaSoftwareBuild.reuse(task, json))
        .hasMessageContaining("compilação");
  }
}
