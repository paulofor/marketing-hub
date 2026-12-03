package com.marketinghub.partner;

import com.marketinghub.partner.controller.PartnerDirectoryController;
import com.marketinghub.partner.service.PartnerDirectoryService;
import com.marketinghub.repository.jdbc.partner.PartnerDirectoryRepository;
import com.marketinghub.web.ApiExceptionHandler;
import java.util.Set;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;

/** Inicializa o cadastro real e seu changelog com referências sintéticas no MySQL da sandbox. */
@TestConfiguration
@Profile("partner-fixture")
@EnableAutoConfiguration(
    exclude = {JpaRepositoriesAutoConfiguration.class, HibernateJpaAutoConfiguration.class})
@Import({
  PartnerDirectoryController.class,
  PartnerDirectoryService.class,
  PartnerDirectoryRepository.class,
  ApiExceptionHandler.class
})
public class PartnerLocalApplication {
  /** Restringe a homologação ao banco isolado e expõe a API somente em loopback. */
  public static void main(String[] args) {
    String host = System.getenv().getOrDefault("PARTNER_TEST_DB_HOST", "127.0.0.1");
    if (!Set.of("127.0.0.1", "sandbox-docker").contains(host))
      throw new IllegalArgumentException("Banco fora da homologação");
    new SpringApplication(PartnerLocalApplication.class)
        .run(
            "--spring.config.location=optional:classpath:/partner/no-production.properties",
            "--spring.profiles.active=partner-fixture",
            "--spring.datasource.url=jdbc:mysql://"
                + host
                + ":18342/partner_qa?useSSL=false&serverTimezone=UTC",
            "--spring.datasource.username=partner_fixture",
            "--spring.datasource.password=partner-local-only",
            "--spring.liquibase.change-log=classpath:partner/fixture.yaml",
            "--server.address=127.0.0.1",
            "--server.port=18343");
  }
}
