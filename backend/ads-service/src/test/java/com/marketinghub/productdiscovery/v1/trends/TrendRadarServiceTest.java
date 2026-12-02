package com.marketinghub.productdiscovery.v1.trends;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketinghub.agentmonitor.AgentAutomaticExecutionControlResponse;
import com.marketinghub.agentmonitor.AgentAutomaticExecutionControlService;
import com.marketinghub.productdiscovery.v1.trends.service.TrendRadarService;
import com.marketinghub.repository.jdbc.productdiscovery.TrendCollectionRepository;
import com.sun.net.httpserver.HttpServer;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.server.ResponseStatusException;

/** Exercita importação da origem fixa, validação e histórico em banco isolado. */
class TrendRadarServiceTest {
  private final LocalDate day = LocalDate.of(2026, 12, 2);
  private final AtomicInteger reads = new AtomicInteger();
  private final ValidatorFactory validation = Validation.buildDefaultValidatorFactory();
  private final String valid =
      """
      {"collectionDate":"2026-12-02","observedAt":"2026-12-02T12:00:00Z","sources":[
        {"key":"buscas","kind":"SEARCH_TREND","label":"Buscas","url":"https://origem.example",
         "status":"OBSERVED","signals":[{"topic":"assunto novo","headline":"Uso observado",
         "publisher":"Fonte","url":"https://origem.example/item","publishedAt":"2026-12-02T10:00:00Z"}]}]}
      """;
  private String body;
  private HttpServer server;
  private TrendRadarService radar;

  /** Prepara um executor local e a mesma unicidade por dia usada no MySQL. */
  @BeforeEach
  void prepare() throws Exception {
    body = valid;
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/trend-radar/v1/collection",
        exchange -> {
          reads.incrementAndGet();
          byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().set("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, bytes.length);
          try (var output = exchange.getResponseBody()) {
            output.write(bytes);
          }
        });
    server.start();
    var jdbc =
        new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1"));
    jdbc.execute(
        "CREATE TABLE argos_trend_collection_v1(collection_day DATE PRIMARY KEY,report_json TEXT"
            + " NOT NULL)");
    var automation = mock(AgentAutomaticExecutionControlService.class);
    when(automation.current("market-radar"))
        .thenReturn(
            new AgentAutomaticExecutionControlResponse(
                3L, "market-radar", false, "STOP", null, null));
    radar =
        new TrendRadarService(
            new TrendCollectionRepository(jdbc),
            automation,
            new ObjectMapper().findAndRegisterModules(),
            validation.getValidator(),
            "http://127.0.0.1:" + server.getAddress().getPort());
  }

  /** Libera o servidor e o validador utilizados somente no teste. */
  @AfterEach
  void close() {
    server.stop(0);
    validation.close();
  }

  /** Confere histórico imutável, recibo idempotente e visibilidade independente do PLAY. */
  @Test
  void readsOnceAndKeepsSource() {
    assertFalse(radar.recorded(day));
    radar.collect(day);
    radar.collect(day);
    var report = radar.report();
    assertEquals(1, reads.get());
    assertFalse(report.automaticExecutionEnabled());
    assertEquals(1, report.collections().size());
    assertEquals(
        "https://origem.example/item",
        report.collections().getFirst().sources().getFirst().signals().getFirst().url());
  }

  /** Rejeita dados inconsistentes e permite registrar a resposta corrigida. */
  @Test
  void rejectsInvalidEvidenceWithoutCreatingReceipt() {
    for (String malformed :
        new String[] {
          valid.replace("OBSERVED", "EMPTY"),
          valid.replace("https://origem.example/item", "javascript:alert(1)"),
          valid.replace("2026-12-02", "2026-12-01")
        }) {
      body = malformed;
      assertThrows(ResponseStatusException.class, () -> radar.collect(day));
      assertFalse(radar.recorded(day));
    }
    body = valid;
    radar.collect(day);
    assertTrue(radar.recorded(day));
  }
}
