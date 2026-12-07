package com.marketinghub.turmalina.development.v1.service;

import static org.assertj.core.api.Assertions.*;

import java.nio.file.*;
import java.sql.*;
import java.util.UUID;
import liquibase.Liquibase;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Confere no MySQL 5.7 o vínculo do subprocesso e a preservação da execução e das tarefas já
 * aceitas.
 */
@EnabledIfEnvironmentVariable(named = "TURMALINA_MYSQL_TEST", matches = "1")
class SoftwareDevelopmentMysql57Test {
  /**
   * Executa a migração duas vezes no banco efêmero e comprova isolamento e unicidade da construção.
   */
  @Test
  void migratesProcessInPlaceAndKeepsAcceptedEvidence() throws Exception {
    String host = System.getenv().getOrDefault("TURMALINA_TEST_DB_HOST", "127.0.0.1");
    assertThat(host).isIn("127.0.0.1", "sandbox-docker");
    String name = "test_turmalina_" + UUID.randomUUID().toString().replace("-", "");
    boolean principles = "principles".equals(System.getenv("TURMALINA_MYSQL_FIXTURE"));
    String jdbc = "jdbc:mysql://" + host + (principles ? ":33418/" : ":18326/");
    String fixturePassword = principles ? "principles-local-only" : "root-local-only";
    String options = "?useSSL=false&characterEncoding=UTF-8";
    try (var admin =
            DriverManager.getConnection(jdbc + "mysql" + options, "root", fixturePassword);
        var create = admin.createStatement()) {
      assertThat(admin.getMetaData().getDatabaseProductVersion()).startsWith("5.7.");
      create.execute("CREATE DATABASE " + name + " CHARACTER SET utf8mb4");
    }
    try (var db = DriverManager.getConnection(jdbc + name + options, "root", fixturePassword);
        var sql = db.createStatement()) {
      assertThat(value(sql, "SELECT DATABASE()")).isEqualTo(name);
      for (String statement :
          Files.readString(Path.of("../../infra/testing/pde-commercial-principles/baseline.sql"))
              .split(";")) if (!statement.isBlank()) sql.execute(statement);
      sql.execute("CREATE TABLE product_process_run_v1 (id BIGINT PRIMARY KEY) ENGINE=InnoDB");
      sql.execute(
          "INSERT INTO business_process_definition(id,process_code,name,purpose,owner_name,trigger_description,outcome_description,version_number,status,process_type,execution_scope,diagram_json,created_at) VALUES(127,'pde-construction-approval','P3','teste','Dédalo','teste','teste',12,'PUBLISHED','PROCESS','PRODUCT','{\"nodes\":[{\"id\":\"journey\",\"type\":\"TASK\"}]}',NOW())");
      sql.execute(
          "INSERT INTO business_process_activity_definition(process_definition_id,activity_id,name,definition_json,created_at) VALUES (127,'journey','Especificação','{\"id\":\"journey\"}',NOW())");
      sql.execute("INSERT INTO product_process_run_v1 VALUES (103),(1103)");
      sql.execute(
          "INSERT INTO agent_task VALUES (924,127,'experiment:115','COMPLETED',NULL,'especificação aceita'),(931,127,'experiment:115','COMPLETED',NULL,'homologação aceita')");
      var database =
          DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(db));
      try (var migration =
          new Liquibase(
              "db/changelog/changesets/2026-12-04-turmalina-software-development-v1.yaml",
              new ClassLoaderResourceAccessor(),
              database)) {
        migration.update("");
        migration.update("");
        assertThat(
                value(
                    sql,
                    "SELECT JSON_UNQUOTE(JSON_EXTRACT(diagram_json,'$.nodes[0].subprocessRoutes[0].trigger')) FROM business_process_definition WHERE id=127"))
            .isEqualTo("AFTER_SPECIFICATION_ACCEPTED");
        assertThat(
                value(
                    sql,
                    "SELECT COUNT(*) FROM business_process_activity_definition d JOIN business_process_definition p ON p.id=d.process_definition_id WHERE p.process_code='turmalina-software-development-v1'"))
            .isEqualTo("2");
        String insert =
            "INSERT INTO turmalina_software_development_v1(child_run_id,parent_run_id,specification_task_id,specification_sha256,development_mode,stage,reason,created_at) VALUES(1103,103,924,REPEAT('a',64),'PROTOTYPE','QUEUED','teste',NOW())";
        sql.execute(insert);
        assertThatThrownBy(() -> sql.execute(insert)).isInstanceOf(SQLException.class);
        assertThat(value(sql, "SELECT result_json FROM agent_task WHERE id=931"))
            .isEqualTo("homologação aceita");
      }
    }
  }

  /** Lê apenas o resultado esperado no banco sintético do teste. */
  private String value(Statement sql, String query) throws SQLException {
    try (var rows = sql.executeQuery(query)) {
      assertThat(rows.next()).isTrue();
      return rows.getString(1);
    }
  }
}
