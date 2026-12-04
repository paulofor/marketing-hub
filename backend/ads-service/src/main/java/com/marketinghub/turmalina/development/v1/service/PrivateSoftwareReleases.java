package com.marketinghub.turmalina.development.v1.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.marketinghub.product.valuedelivery.v1.service.ProductValueContract;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Resolve a compilação testada no catálogo versionado e confere o software servido antes da entrega
 * privada.
 */
@Component
@Slf4j
public class PrivateSoftwareReleases {
  private final ObjectMapper json;
  private final ResourceLoader resources;
  private final RestClient http;

  /** Usa somente destinos do catálogo do repositório, com tempo limitado e sem redirecionamento. */
  @org.springframework.beans.factory.annotation.Autowired
  public PrivateSoftwareReleases(ObjectMapper json, ResourceLoader resources) {
    this.json = json;
    this.resources = resources;
    var factory =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
    factory.setReadTimeout(Duration.ofSeconds(5));
    http = RestClient.builder().requestFactory(factory).build();
  }

  /** Permite exercitar a mesma fronteira HTTP contra uma candidata isolada. */
  PrivateSoftwareReleases(ObjectMapper json, ResourceLoader resources, RestClient http) {
    this.json = json;
    this.resources = resources;
    this.http = http;
  }

  /**
   * Exige fonte, modo, especificação e origem aprovada exatos; um relatório antigo permanece
   * histórico.
   */
  public Optional<ObjectNode> find(String slug, String spec, String mode, String baseFingerprint) {
    try (var in =
        resources
            .getResource("classpath:contracts/pde-operational-controls-catalog-v1.json")
            .getInputStream()) {
      ObjectNode match = null;
      for (var item : json.readTree(in).path("privateSoftwareBuilds")) {
        if (!slug.equals(item.path("productSlug").asText())
            || !spec.equals(item.path("specificationSha256").asText())
            || !mode.equals(item.path("mode").asText())
            || !baseFingerprint.equals(item.path("prototypeSourceSha256").asText(""))) continue;
        String path = item.path("resource").asText();
        if (match != null || !path.matches("contracts/operational-evidence/[a-z0-9-]+\\.json"))
          throw new IllegalStateException("Compilação ambígua ou recurso inválido.");
        byte[] bytes;
        try (var raw = resources.getResource("classpath:" + path).getInputStream()) {
          bytes = raw.readAllBytes();
        }
        String digest =
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        if (!digest.equals(item.path("sha256").asText()))
          throw new IllegalStateException("O recibo da compilação diverge do catálogo.");
        var receipt = (ObjectNode) json.readTree(bytes);
        if (!slug.equals(receipt.path("productSlug").asText())
            || !spec.equals(receipt.path("specificationSha256").asText())
            || !mode.equals(receipt.path("mode").asText())
            || !baseFingerprint.equals(receipt.path("prototypeSourceSha256").asText(""))
            || !"AGENT_VALIDATION".equals(receipt.path("trafficClass").asText())
            || !receipt.path("commercialEvidenceClaimed").isBoolean()
            || receipt.path("commercialEvidenceClaimed").asBoolean()
            || !receipt.path("sourceSha256").asText().matches("[a-f0-9]{64}")
            || !receipt.path("bundleSha256").asText().matches("[a-f0-9]{64}")
            || receipt.path("scenarios").isEmpty()
            || !receipt.path("scenarios").isArray()
            || !receipt.path("assets").isArray()
            || receipt.path("assets").isEmpty()
            || !receipt.path("sourceFiles").isArray()
            || receipt.path("sourceFiles").isEmpty()
            || !receipt.path("openRequirements").isArray()
            || "FINAL".equals(mode) && !receipt.path("openRequirements").isEmpty())
          throw new IllegalStateException("Recibo privado incompleto.");
        for (var scenario : receipt.path("scenarios"))
          if (!"PASS".equals(scenario.path("status").asText())
              || scenario.path("observed").isEmpty())
            throw new IllegalStateException("Cenário privado sem resultado executado.");
        receipt.put("receiptSha256", digest);
        receipt.put("resource", path);
        match = receipt;
      }
      return Optional.ofNullable(match);
    } catch (IOException | java.security.NoSuchAlgorithmException ex) {
      log.error(
          "Falha ao carregar compilação privada slug={} spec={} mode={}", slug, spec, mode, ex);
      throw new IllegalStateException("O catálogo de compilações privadas está indisponível.", ex);
    }
  }

  /**
   * Confirma a página, a identidade da imagem e o contrato das capacidades na mesma origem HTTPS.
   */
  public ObjectNode published(ObjectNode candidate) {
    String url = candidate.path("privateUrl").asText();
    URI page = URI.create(url);
    if (!"https".equals(page.getScheme())
        || page.getHost() == null
        || page.getUserInfo() != null
        || page.getQuery() != null
        || page.getFragment() != null)
      throw new IllegalStateException(
          "A URL cadastrada da candidata precisa ser privada e sem credenciais.");
    URI capabilities = page.resolve(candidate.path("contractPath").asText());
    if (!candidate.path("contractPath").asText().startsWith("/")
        || !page.resolve("/").equals(capabilities.resolve("/")))
      throw new IllegalStateException("Contrato fora da origem cadastrada.");
    var diagnostic =
        http.get().uri(page.resolve("/version-diagnostics.json")).retrieve().body(JsonNode.class);
    var contract = http.get().uri(capabilities).retrieve().body(JsonNode.class);
    var surface = http.get().uri(page).retrieve().toBodilessEntity();
    if (diagnostic == null
        || contract == null
        || !surface.getStatusCode().is2xxSuccessful()
        || surface.getHeaders().getContentType() == null
        || !org.springframework.http.MediaType.TEXT_HTML.isCompatibleWith(
            surface.getHeaders().getContentType())
        || !"UP".equals(diagnostic.path("status").asText())
        || !candidate.path("sourceSha256").equals(diagnostic.path("frontendSourceSha256"))
        || !candidate.path("productSlug").equals(diagnostic.path("productSlug"))
        || !diagnostic.path("commitSha").asText().matches("[a-f0-9]{40}")
        || !candidate.path("prototypeVersion").equals(contract.path("prototypeVersion"))
        || !"AGENT_VALIDATION".equals(contract.path("trafficClass").asText())
        || contract.path("paymentEnabled").asBoolean(true)
        || contract.path("commercialEvidenceClaimed").asBoolean(true)
        || candidate.path("requiredCapabilities").isEmpty())
      throw new IllegalStateException(
          "A versão servida ainda não corresponde ao software privado testado.");
    candidate
        .path("requiredCapabilities")
        .fields()
        .forEachRemaining(
            required -> {
              if (!required.getValue().equals(contract.get(required.getKey())))
                throw new IllegalStateException(
                    "Capacidade ausente na versão privada: " + required.getKey());
            });
    for (var asset : candidate.path("assets")) {
      String path = asset.path("path").asText();
      if (!path.matches("/assets/[A-Za-z0-9_.-]+")
          || !asset.path("sha256").asText().matches("[a-f0-9]{64}"))
        throw new IllegalStateException("Arquivo da compilação privada inválido.");
      byte[] bytes = http.get().uri(page.resolve(path)).retrieve().body(byte[].class);
      if (bytes == null || !asset.path("sha256").asText().equals(sha(bytes)))
        throw new IllegalStateException(
            "O arquivo servido diverge da compilação que passou nos testes.");
    }
    ObjectNode proof = candidate.deepCopy();
    proof.put("deployedCommit", diagnostic.path("commitSha").asText());
    proof.put("runtimeContractSha256", ProductValueContract.hash(contract));
    return proof;
  }

  /**
   * Recupera os arquivos do protótipo aprovado no commit privado testado e confere cada hash antes
   * da decisão final.
   */
  public JsonNode approvedSources(JsonNode proof) {
    String revision = proof.path("deployedCommit").asText();
    if (!revision.matches("[a-f0-9]{40}")
        || !proof.path("sourceFiles").isArray()
        || proof.path("sourceFiles").isEmpty())
      throw new IllegalStateException("Falta a origem versionada do protótipo aprovado.");
    var files = json.createArrayNode();
    for (var file : proof.path("sourceFiles")) {
      String path = file.path("path").asText();
      if (!path.matches("[A-Za-z0-9_-]+(/[A-Za-z0-9_-][A-Za-z0-9_.-]*)+")
          || !file.path("sha256").asText().matches("[a-f0-9]{64}"))
        throw new IllegalStateException("Referência de fonte inválida.");
      var bytes =
          http.get()
              .uri(
                  URI.create(
                      "https://raw.githubusercontent.com/paulofor/marketing-hub/"
                          + revision
                          + "/"
                          + path))
              .retrieve()
              .body(byte[].class);
      if (bytes == null || !sha(bytes).equals(file.path("sha256").asText()))
        throw new IllegalStateException("A fonte do protótipo diverge do arquivo aprovado.");
      files
          .addObject()
          .put("path", path)
          .put("sha256", sha(bytes))
          .put("content", new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
    }
    return files;
  }

  /** Calcula a impressão digital dos bytes efetivamente recebidos. */
  static String sha(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException ex) {
      log.error("SHA-256 indisponível na validação da entrega privada", ex);
      throw new IllegalStateException(ex);
    }
  }
}
