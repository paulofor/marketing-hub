package com.marketinghub.turmalina.development.v1.controller;

import com.marketinghub.turmalina.development.v1.service.SoftwareDevelopmentService;
import com.marketinghub.turmalina.development.v1.service.SoftwareDevelopmentService.View;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Expõe o acompanhamento e as decisões de desenvolvimento dentro da execução selecionada do
 * produto.
 */
@RestController
@RequestMapping("/api/products/{productId}/process-runs/{runId}/turmalina-development/v1")
@RequiredArgsConstructor
public class SoftwareDevelopmentController {
  private final SoftwareDevelopmentService development;

  /** Consulta progresso e entregas sem iniciar nenhuma atividade. */
  @GetMapping
  @Operation(summary = "Consultar o desenvolvimento privado do Processo 3")
  public View status(@PathVariable long productId, @PathVariable long runId) {
    return development.view(productId, runId);
  }

  /** Retoma especificação aceita e conserva a mesma execução em chamadas repetidas. */
  @PostMapping("/prototype")
  @Operation(summary = "Construir o protótipo a partir da especificação aceita")
  public View prototype(@PathVariable long productId, @PathVariable long runId) {
    return development.begin(productId, runId, null);
  }

  /** Recupera a fonte produzida ou suas referências verificáveis para compilação e revisão. */
  @GetMapping("/builds/{buildId}/sources")
  @Operation(summary = "Baixar fontes de Dédalo da construção selecionada")
  public com.fasterxml.jackson.databind.JsonNode sources(
      @PathVariable long productId, @PathVariable long runId, @PathVariable long buildId) {
    return development.sources(productId, runId, buildId);
  }

  /** Registra a decisão explícita para a compilação aprovada, preservando o protótipo de origem. */
  @PostMapping("/final/from/{prototypeId}")
  @Operation(summary = "Preparar a versão final a partir do protótipo aprovado por Psique")
  public View prepareFinal(
      @PathVariable long productId, @PathVariable long runId, @PathVariable long prototypeId) {
    return development.begin(productId, runId, prototypeId);
  }
}
