package com.marketinghub.productdiscovery.v1.trends;

import static org.mockito.Mockito.*;

import com.marketinghub.agentmonitor.AgentAutomaticExecutionControlResponse;
import com.marketinghub.agentmonitor.AgentAutomaticExecutionControlService;
import com.marketinghub.productdiscovery.v1.trends.controller.TrendRadarController;
import com.marketinghub.productdiscovery.v1.trends.service.TrendRadarService;
import com.marketinghub.repository.jdbc.productdiscovery.TrendCollectionRepository;
import java.util.Set;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;

/** Inicia somente o radar e seu changelog em um banco de homologação sem módulos comerciais. */
@TestConfiguration
@Profile("trend-radar-fixture")
@EnableAutoConfiguration(
    exclude = {JpaRepositoriesAutoConfiguration.class, HibernateJpaAutoConfiguration.class})
@Import({TrendRadarController.class, TrendRadarService.class, TrendCollectionRepository.class})
public class TrendRadarLocalApplication {
  /** Simula exclusivamente a permissão de execução de Argos. */
  @Bean
  AgentAutomaticExecutionControlService automation() {
    var control = mock(AgentAutomaticExecutionControlService.class);
    when(control.current("market-radar"))
        .thenReturn(
            new AgentAutomaticExecutionControlResponse(
                1L, "market-radar", true, "PLAY", null, null));
    return control;
  }

  /** Restringe os destinos ao MySQL de teste e ao executor HTTP local. */
  public static void main(String[] args) {
    String host = System.getenv().getOrDefault("TREND_TEST_DB_HOST", "127.0.0.1");
    if (!Set.of("127.0.0.1", "sandbox-docker").contains(host))
      throw new IllegalArgumentException("Banco fora da homologação");
    new SpringApplication(TrendRadarLocalApplication.class)
        .run(
            "--spring.config.location=optional:classpath:/trend-radar/no-production.properties",
            "--spring.profiles.active=trend-radar-fixture",
            "--spring.datasource.url=jdbc:mysql://"
                + host
                + ":18480/argos_trends_local?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
            "--spring.datasource.username=trend_fixture",
            "--spring.datasource.password=trend_fixture",
            "--spring.liquibase.change-log=classpath:db/changelog/changesets/2026-12-02-argos-trend-collection-v1.yaml",
            "--server.address=127.0.0.1",
            "--server.port=18481",
            "--argos.trends.executor-url=http://127.0.0.1:18482");
  }
}
