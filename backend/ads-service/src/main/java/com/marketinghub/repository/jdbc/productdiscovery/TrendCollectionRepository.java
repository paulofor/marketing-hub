package com.marketinghub.repository.jdbc.productdiscovery;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Persiste uma fotografia imutável por dia e recupera o histórico do radar factual. */
@Repository
@RequiredArgsConstructor
public class TrendCollectionRepository {
  private final JdbcTemplate jdbc;

  /** Confere o recibo antes de pedir nova leitura ao executor. */
  public boolean contains(LocalDate date) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "SELECT EXISTS(SELECT 1 FROM argos_trend_collection_v1 WHERE collection_day=?)",
            Boolean.class,
            date));
  }

  /** Mantém a primeira leitura confirmada inclusive diante de callbacks simultâneos. */
  public void save(LocalDate date, String report) {
    jdbc.update(
        """
        INSERT INTO argos_trend_collection_v1(collection_day, report_json) VALUES (?, ?)
        ON DUPLICATE KEY UPDATE collection_day=VALUES(collection_day)
        """,
        date,
        report);
  }

  /** Limita a consulta aos quatorze dias de coleta mais recentes, preservando a base histórica. */
  public List<String> recent() {
    return jdbc.queryForList(
        "SELECT report_json FROM argos_trend_collection_v1 ORDER BY collection_day DESC LIMIT 14",
        String.class);
  }
}
