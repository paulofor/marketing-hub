package com.marketinghub.productdiscovery.v1.trends.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketinghub.agentmonitor.AgentAutomaticExecutionControlService;
import com.marketinghub.productdiscovery.v1.trends.service.collect.TrendCollection;
import com.marketinghub.productdiscovery.v1.trends.service.report.TrendRadarReport;
import com.marketinghub.repository.jdbc.productdiscovery.TrendCollectionRepository;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Recebe por referência a coleta do executor oficial e entrega o histórico factual do Radar. */
@Service
public class TrendRadarService {
  private static final Logger log = LoggerFactory.getLogger(TrendRadarService.class);
  private static final String AGENT = "market-radar";
  private final TrendCollectionRepository repository;
  private final AgentAutomaticExecutionControlService automation;
  private final RestClient executor;
  private final ObjectMapper mapper;
  private final Validator validator;

  /**
   * Fixa a origem do executor na configuração de implantação e limita a espera por sua resposta.
   */
  public TrendRadarService(
      TrendCollectionRepository repository,
      AgentAutomaticExecutionControlService automation,
      ObjectMapper mapper,
      Validator validator,
      @Value("${argos.trends.executor-url:http://163.245.202.80:18081}") String executorUrl) {
    this.repository = repository;
    this.automation = automation;
    this.mapper = mapper;
    this.validator = validator;
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(3000);
    factory.setReadTimeout(5000);
    this.executor = RestClient.builder().baseUrl(executorUrl).requestFactory(factory).build();
  }

  /** Mostra o estado oficial da automação e as coletas com origem e horário preservados. */
  public TrendRadarReport report() {
    return new TrendRadarReport(
        AGENT,
        automation.current(AGENT).automaticExecutionEnabled(),
        repository.recent().stream().map(this::decode).toList());
  }

  /** Informa a existência de recibo durável para retomadas do executor. */
  public boolean recorded(LocalDate date) {
    return repository.contains(date);
  }

  /** Importa somente a fotografia produzida pelo executor para o dia solicitado. */
  public void collect(LocalDate date) {
    if (recorded(date)) return;
    try {
      var snapshot =
          executor.get().uri("/trend-radar/v1/collection").retrieve().body(TrendCollection.class);
      if (snapshot == null
          || !validator.validate(snapshot).isEmpty()
          || !date.equals(snapshot.collectionDate())
          || !date.equals(snapshot.observedAt().atZone(ZoneOffset.UTC).toLocalDate())
          || snapshot.sources().stream().map(TrendCollection.Source::key).distinct().count()
              != snapshot.sources().size()
          || snapshot.sources().stream()
              .anyMatch(
                  source ->
                      (source.status() == TrendCollection.Status.OBSERVED)
                          == source.signals().isEmpty())) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Argos ainda não disponibilizou uma coleta válida para esse dia.");
      }
      repository.save(date, mapper.writeValueAsString(snapshot));
    } catch (RestClientException | JsonProcessingException ex) {
      log.error("Falha ao registrar coleta de tendências de Argos, dia={}", date, ex);
      throw new ResponseStatusException(
          HttpStatus.BAD_GATEWAY, "Falha na leitura da coleta de Argos.", ex);
    }
  }

  /** Reconstrói a fotografia armazenada para o relatório administrativo. */
  private TrendCollection decode(String json) {
    try {
      return mapper.readValue(json, TrendCollection.class);
    } catch (JsonProcessingException ex) {
      log.error("Falha ao ler contrato persistido do radar de tendências de Argos", ex);
      throw new IllegalStateException("Coleta de tendências ilegível.", ex);
    }
  }
}
