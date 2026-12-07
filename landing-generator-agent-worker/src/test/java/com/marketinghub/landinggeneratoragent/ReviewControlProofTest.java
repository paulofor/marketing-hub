package com.marketinghub.landinggeneratoragent;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/**
 * Responsabilidade: garantir que Dédalo devolva medições reais do código homologado e da candidata
 * exata.
 */
class ReviewControlProofTest {
  /**
   * Reconcilia os bytes executados, a origem de cada medição, o replay e a rejeição de outra
   * versão.
   */
  @Test
  void returnsExecutedControlsWithStableIdentityWithoutInference() throws Exception {
    var json = new ObjectMapper();
    var bytes =
        new ClassPathResource("proofs/private-kit/v1/controls.json").getContentAsByteArray();
    var evidence = json.readTree(bytes);
    var digest = MessageDigest.getInstance("SHA-256");
    var root = Path.of("").toAbsolutePath();
    while (root != null
        && !Files.isRegularFile(root.resolve("infra/testing/private-kit/controls.mjs")))
      root = root.getParent();
    assertThat(root).as("Checkout das fontes do recibo").isNotNull();
    for (var it = evidence.path("sourceFiles").fields(); it.hasNext(); ) {
      var entry = it.next();
      assertThat(
              HexFormat.of()
                  .formatHex(digest.digest(Files.readAllBytes(root.resolve(entry.getKey())))))
          .as(entry.getKey())
          .isEqualTo(entry.getValue().asText());
    }
    assertThat(evidence.path("recovery")).hasSize(3);
    assertThat(evidence.at("/observations/inventoryFiles").asInt()).isEqualTo(36);
    var source = "experiment:701";
    var spec =
        json.createObjectNode()
            .put("contractVersion", "PDE_REVIEW_EVIDENCE_WORK_V1")
            .put("productId", 45)
            .put("reviewId", 7011)
            .put("cycleId", 44)
            .put("sourceReference", source)
            .put("reviewSha256", "e".repeat(64))
            .put("prototypeVersion", "privada-2")
            .put("controlReceiptSha256", HexFormat.of().formatHex(digest.digest(bytes)));
    spec.putArray("gaps").add("limite");
    var states = spec.putArray("technicalObservations");
    for (int i = 0; i < 9; i++) states.addObject().put("sessionId", "fixture-" + i);
    Map<String, Object> task =
        Map.of(
            "sourceReference",
            source,
            "processCode",
            "pde-review-evidence-v1",
            "activityId",
            "collectControls",
            "taskTarget",
            Map.of(
                "productId",
                45,
                "experienceVersion",
                "privada-2",
                "pdeContext",
                Map.of("reviewEvidenceWork", spec)));
    var callback = ReviewControlProof.collect(task, json);
    assertThat(callback).isEqualTo(ReviewControlProof.collect(task, json));
    assertThat(callback.get("evidenceJson")).isEqualTo(new String(bytes, StandardCharsets.UTF_8));
    assertThat(json.valueToTree(callback).at("/executionAudit/executionMode").asText())
        .isEqualTo("DETERMINISTIC");
    spec.put("prototypeVersion", "outra");
    assertThatThrownBy(() -> ReviewControlProof.collect(task, json))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
