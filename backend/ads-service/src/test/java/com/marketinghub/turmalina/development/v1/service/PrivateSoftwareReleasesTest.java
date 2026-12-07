package com.marketinghub.turmalina.development.v1.service;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Confere a identidade HTTP da candidata e os bytes entregues antes de liberar a revisão privada.
 */
class PrivateSoftwareReleasesTest {
  private final ObjectMapper json = new ObjectMapper();
  private final RestClient.Builder client = RestClient.builder();
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(client).build();
  private final PrivateSoftwareReleases releases =
      new PrivateSoftwareReleases(json, new DefaultResourceLoader(), client.build());
  private static final String SPEC =
      "88b3ca8009fd8ab34a0ef59343c733284477a2d4291ad1c4f3cc46e0c1198323";

  /** Usa o recibo real em classpath e comprova que outra especificação ou fase nunca o herda. */
  @Test
  void resolvesTheTestedPrototypeOnlyByProductSpecificationAndMode() {
    var receipt = releases.find("metodo-musa-7-dias", SPEC, "PROTOTYPE", "").orElseThrow();
    assertThat(receipt.path("scenarios").size()).isEqualTo(9);
    assertThat(receipt.path("openRequirements").size()).isGreaterThan(0);
    assertThat(releases.find("outro-produto", SPEC, "PROTOTYPE", "")).isEmpty();
    assertThat(
            releases.find(
                "metodo-musa-7-dias", SPEC, "FINAL", receipt.path("sourceSha256").asText()))
        .isEmpty();
  }

  /**
   * Verifica servindo bytes controlados que um slot com HTML válido precisa entregar o mesmo
   * bundle.
   */
  @Test
  void checksServedCodeAndRuntimeContractBeforeHandOff() {
    var candidate =
        releases.find("metodo-musa-7-dias", SPEC, "PROTOTYPE", "").orElseThrow().deepCopy();
    byte[] content = "versão testada".getBytes(java.nio.charset.StandardCharsets.UTF_8);
    candidate
        .putArray("assets")
        .addObject()
        .put("path", "/assets/app.js")
        .put("sha256", PrivateSoftwareReleases.sha(content));
    responses(candidate, "versão anterior".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    responses(candidate, content);
    assertThatThrownBy(() -> releases.published(candidate)).hasMessageContaining("diverge");
    var proof = releases.published(candidate);
    assertThat(proof.path("deployedCommit").asText()).isEqualTo("e".repeat(40));
    server.verify();
  }

  /** Enfileira as respostas das três fronteiras da publicação e do arquivo efetivamente servido. */
  private void responses(ObjectNode candidate, byte[] bytes) {
    String root = "https://v10.clubemusa.com.br";
    server
        .expect(requestTo(root + "/version-diagnostics.json"))
        .andRespond(
            withSuccess(
                json.createObjectNode()
                    .put("status", "UP")
                    .put("productSlug", "metodo-musa-7-dias")
                    .put("commitSha", "e".repeat(40))
                    .set("frontendSourceSha256", candidate.get("sourceSha256"))
                    .toString(),
                MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(root + candidate.path("contractPath").asText()))
        .andRespond(
            withSuccess(
                json.createObjectNode()
                    .put("prototypeVersion", "musa-consultor-pwa-v1")
                    .put("trafficClass", "AGENT_VALIDATION")
                    .put("commercialEvidenceClaimed", false)
                    .put("paymentEnabled", false)
                    .put("photoInputMode", "LOCAL_GARMENT_COLOR")
                    .put("providerCalls", 0)
                    .toString(),
                MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(candidate.path("privateUrl").asText()))
        .andRespond(withSuccess("<main>Protótipo</main>", MediaType.TEXT_HTML));
    server
        .expect(requestTo(root + "/assets/app.js"))
        .andRespond(withSuccess(bytes, MediaType.APPLICATION_OCTET_STREAM));
  }
}
