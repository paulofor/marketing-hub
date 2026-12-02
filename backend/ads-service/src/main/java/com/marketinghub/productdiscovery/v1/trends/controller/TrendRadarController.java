package com.marketinghub.productdiscovery.v1.trends.controller;

import com.marketinghub.productdiscovery.v1.trends.service.TrendRadarService;
import com.marketinghub.productdiscovery.v1.trends.service.report.TrendRadarReport;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Expõe a consulta administrativa e os recibos diários do monitor de Argos. */
@RestController
@RequiredArgsConstructor
public class TrendRadarController {
  private static final String RECEIPT =
      "/api/internal/product-discovery/v1/trends/collections/{date}";
  private final TrendRadarService service;

  /** Lista os sinais já persistidos sem acionar coleta ou pesquisa paga. */
  @GetMapping("/api/product-discovery/v1/trends")
  public TrendRadarReport report() {
    return service.report();
  }

  /** Confirma que a leitura do dia já possui registro durável. */
  @RequestMapping(path = RECEIPT, method = RequestMethod.HEAD)
  public ResponseEntity<Void> receipt(@PathVariable LocalDate date) {
    return ResponseEntity.status(service.recorded(date) ? HttpStatus.OK : HttpStatus.NOT_FOUND)
        .build();
  }

  /** Recebe o aviso de conclusão e confirma a importação da origem fixa. */
  @PostMapping(RECEIPT)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void collect(@PathVariable LocalDate date) {
    service.collect(date);
  }
}
