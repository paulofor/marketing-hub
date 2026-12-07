package com.marketinghub.landinggeneratoragent;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;

/**
 * Responsabilidade: confrontar o recibo executado com a matriz e a identidade da candidata
 * reservada.
 */
final class ReviewControlProof {
  /** Mantém a coleta determinística independente de configuração e de modelo. */
  private ReviewControlProof() {}

  /** Seleciona somente a atividade de provas técnicas do subprocesso. */
  static boolean supports(Map<String, Object> task) {
    return "pde-review-evidence-v1".equals(task.get("processCode"))
        && "collectControls".equals(task.get("activityId"));
  }

  /** Entrega o resultado literal dos controles e a matriz preservada pelo backend para Têmis. */
  static Map<String, Object> collect(Map<String, Object> task, ObjectMapper json)
      throws IOException, java.security.NoSuchAlgorithmException {
    var target = json.valueToTree(task).path("taskTarget");
    var work = target.at("/pdeContext/reviewEvidenceWork");
    if (!supports(task)
        || !"PDE_REVIEW_EVIDENCE_WORK_V1".equals(work.path("contractVersion").asText())
        || !work.path("sourceReference").asText().equals(task.get("sourceReference"))
        || work.path("reviewId").asLong() <= 0
        || work.path("cycleId").asLong() <= 0
        || work.path("productId").asLong(-1) <= 0
        || work.path("productId").asLong() != target.path("productId").asLong(-1)
        || !work.path("prototypeVersion").equals(target.path("experienceVersion"))
        || work.path("gaps").isEmpty())
      throw new IllegalArgumentException(
          "Os controles exigem a revisão, o experimento e a candidata da ordem.");
    var result =
        json.createObjectNode()
            .put("contractVersion", "PDE_TESTED_CONTROLS_V1")
            .put("decision", "OBSERVED");
    for (String field :
        List.of(
            "productId", "prototypeVersion", "sourceReference", "reviewSha256", "technicalTaskId"))
      result.set(field, work.path(field));
    var evidence = work.path("operationalControlEvidence");
    String rawEvidence = evidence.toString();
    if (work.has("controlReceiptSha256")) {
      var bytes =
          new ClassPathResource("proofs/private-kit/v1/controls.json").getContentAsByteArray();
      if (!HexFormat.of()
              .formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))
              .equals(work.path("controlReceiptSha256").asText())
          || work.path("technicalObservations").size() != 9)
        throw new IllegalArgumentException(
            "Dédalo precisa da matriz da candidata e do mesmo recibo de controles da implementação.");
      rawEvidence = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
      result.set("technicalObservations", work.path("technicalObservations"));
    } else if (!evidence.isObject()
        || !evidence.path("reportSha256").asText().matches("[a-f0-9]{64}")) {
      throw new IllegalArgumentException(
          "Dédalo precisa disponibilizar a prova executada e versionada dos controles desta implementação.");
    }
    var audit =
        Map.of(
            "executionMode",
            "DETERMINISTIC",
            "modelCode",
            "PDE_REVIEW_CONTROLS_V1",
            "reasoningEffort",
            "NOT_APPLICABLE",
            "promptSent",
            work.toString(),
            "activityPromptPart",
            "Coleta de controles medidos da candidata em revisão.",
            "accessedUrls",
            List.of());
    return Map.of(
        "resultJson", result.toString(), "evidenceJson", rawEvidence, "executionAudit", audit);
  }
}
