package com.marketinghub.pde.kit.privateprototype.v1.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.marketinghub.businessprocess.automation.v1.ProcessRun;
import com.marketinghub.repository.jpa.kit.KitPrivateArtifactRepository;
import com.marketinghub.repository.jpa.kit.KitPrivateSessionRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Recupera provas observadas do kit privado sem emitir acessos, compor arquivos ou consumir quota.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KitReviewEvidence {
  private final KitPrivateSessionRepository sessions;
  private final KitPrivateArtifactRepository artifacts;
  private final ObjectMapper json;

  /** Vincula uma inspeção visual ao original aprovado, recusando duas composições ambíguas. */
  public Optional<ObjectNode> original(ProcessRun run, String version, String specialty) {
    var entries =
        artifacts.reviewOriginals(
            run.getLearningCycleId(), run.getProductId(), experiment(run), version, specialty);
    if (entries.size() != 1) return Optional.empty();
    var entry = entries.getFirst();
    var manifest = read(entry.getManifestJson());
    var input = read(entry.getInputJson());
    if (!entry.getZipSha256().equals(manifest.path("zipSha256").asText())
        || !specialty.equals(manifest.at("/visualReferences/profileCode").asText())
        || !input.path("email").asText().endsWith("@sandbox.local")
        || !"00000000000".equals(input.path("whatsapp").asText())) return Optional.empty();
    var selected = json.createObjectNode().put("packageSha256", entry.getZipSha256());
    selected.set("fixtureInput", input);
    return Optional.of(selected);
  }

  /**
   * Confronta as nove observações aceitas com sessões persistidas, salvamento e inventário da mesma
   * versão.
   */
  public ArrayNode terminals(ProcessRun run, JsonNode technical) {
    var result = json.createArrayNode();
    if (technical.path("cycleId").asLong(-1) != run.getLearningCycleId()
        || technical.path("productId").asLong(-1) != run.getProductId()
        || !run.getSourceReference().equals(technical.path("sourceReference").asText())
        || !"APPROVED".equals(technical.path("decision").asText())) return result;
    var observed = new HashSet<String>();
    for (var scenario : technical.path("scenarios")) {
      String code = scenario.path("scenarioCode").asText();
      String device = scenario.path("deviceProfile").asText();
      var session = sessions.findById(scenario.path("evidenceId").asText()).orElse(null);
      if (!Set.of("ADHERENT", "RECOVERY", "SAFETY").contains(code)
          || !Set.of("DESKTOP_1440", "IPHONE_15_PRO", "PIXEL_7").contains(device)
          || !"PASS".equals(scenario.path("status").asText())
          || session == null
          || !run.getProductId().equals(session.getProductId())
          || !run.getLearningCycleId().equals(session.getCycleId())
          || !Objects.equals(experiment(run), session.getExperimentId())
          || !technical.path("prototypeVersion").asText().equals(session.getPrototypeVersion())
          || !code.equals(session.getScenarioCode())
          || !device.equals(session.getDeviceProfile())
          || !observed.add(code + "/" + device)) return json.createArrayNode();
      var data = read(session.getPayloadJson());
      var row =
          result
              .addObject()
              .put("scenario", code)
              .put("device", device)
              .put("sessionId", session.getId())
              .put("persistedStatus", data.path("status").asText())
              .put("transfers", data.path("transfers").asInt());
      row.set("events", scenario.path("events"));
      if ("SAFETY".equals(code)) {
        if (session.getArtifactId() != null || !"BLOCKED_SAFE".equals(data.path("status").asText()))
          return json.createArrayNode();
        row.set("safetyOutcome", scenario.path("safetyOutcome"));
      } else {
        String hash = scenario.path("zipSha256").asText();
        var manifest =
            artifacts
                .reviewManifest(
                    session.getArtifactId(),
                    run.getLearningCycleId(),
                    run.getProductId(),
                    experiment(run),
                    session.getPrototypeVersion(),
                    data.path("input")
                        .path("specialtyCode")
                        .asText(data.path("profileCode").asText()))
                .map(this::read);
        if (!hash.matches("[a-f0-9]{64}")
            || session.getArtifactId() == null
            || manifest.isEmpty()
            || !hash.equals(manifest.get().path("zipSha256").asText())
            || manifest.get().path("files").size() != 36
            || !scenario.path("resumed").asBoolean()
            || data.path("transfers").asInt() < 1) return json.createArrayNode();
        row.put("artifactId", session.getArtifactId())
            .put("artifactStatus", "READY")
            .put("packageSha256", hash)
            .put("fileCount", 36)
            .put("resumed", true)
            .put("recovered", scenario.path("recovered").asBoolean());
        row.set("captureIds", scenario.path("screenshotEvidenceIds"));
      }
    }
    return result.size() == 9 ? result : json.createArrayNode();
  }

  /** Recupera o identificador do experimento privado aceito. */
  private Long experiment(ProcessRun run) {
    return Long.valueOf(run.getSourceReference().substring("experiment:".length()));
  }

  /** Lê metadados de QA sem colocar briefing, credenciais ou conteúdo binário em logs. */
  private JsonNode read(String value) {
    try {
      return json.readTree(value);
    } catch (java.io.IOException ex) {
      log.error("Falha ao ler prova do kit privado", ex);
      throw new IllegalArgumentException("Prova persistida do kit inválida.", ex);
    }
  }
}
