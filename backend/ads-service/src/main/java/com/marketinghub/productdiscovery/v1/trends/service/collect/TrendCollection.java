package com.marketinghub.productdiscovery.v1.trends.service.collect;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Reúne os sinais públicos obtidos por Argos numa leitura diária. */
public record TrendCollection(
    @NotNull LocalDate collectionDate,
    @NotNull Instant observedAt,
    @NotEmpty @Size(max = 12) List<@NotNull @Valid Source> sources) {

  /** Distingue observações factuais, leitura vazia e falha de acesso. */
  public enum Status {
    OBSERVED,
    EMPTY,
    UNAVAILABLE
  }

  /** Identifica o significado da data e do sinal na fonte. */
  public enum Kind {
    SEARCH_TREND,
    NEWS_COVERAGE
  }

  /** Preserva a cobertura de cada fonte mesmo quando outra fonte falha. */
  public record Source(
      @NotBlank @Size(max = 64) String key,
      @NotNull Kind kind,
      @NotBlank @Size(max = 160) String label,
      @NotBlank @Pattern(regexp = "https://[^\\s]+") @Size(max = 2000) String url,
      @NotNull Status status,
      @Size(max = 240) String detail,
      @NotNull @Size(max = 10) List<@NotNull @Valid Signal> signals) {}

  /** Liga um termo à publicação datada e à estimativa de buscas fornecida na origem. */
  public record Signal(
      @NotBlank @Size(max = 191) String topic,
      @NotBlank @Size(max = 400) String headline,
      @NotBlank @Size(max = 140) String publisher,
      @NotBlank @Pattern(regexp = "https://[^\\s]+") @Size(max = 2000) String url,
      @NotNull Instant publishedAt,
      @Size(max = 32) String searchTraffic) {}
}
