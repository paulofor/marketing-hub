package com.marketinghub.landinggeneratoragent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Responsabilidade: materializar as atividades de construção do PDE atribuídas a Dédalo. */
@Component
public class PdeConstructionBpmTaskConsumer {
  private static final List<String> PRIVATE_VALIDATION_SIGNALS =
      List.of(
          "EXPERIENCE_STARTED",
          "VALUE_MOMENT",
          "READY_RESULT_USED",
          "PREFERRED_OVER_FREE",
          "CHECKOUT_STARTED");
  private static final Logger log = LoggerFactory.getLogger(PdeConstructionBpmTaskConsumer.class);
  private static final String AGENT_KEY = "landing-generator";
  private static final List<BpmContract> CONTRACTS =
      List.of(
          new BpmContract(
              "venda-entrega-satisfacao-cliente",
              "materialization",
              "prompts/pde-delivery/v1/personalization.md",
              "prompts/pde-delivery/v1/personalization-schema.json",
              "pde-delivery-v1",
              "READY"),
          new BpmContract(
              "opala-commercial-preparation-v1",
              "entry",
              "catalogo-vivo:opala/entry",
              "prompts/opala-commercial/v1/preparation-schema.json",
              "opala-commercial-v1",
              "READY"),
          new BpmContract(
              "opala-commercial-preparation-v1",
              "creative",
              "catalogo-vivo:opala/creative",
              "prompts/opala-commercial/v1/preparation-schema.json",
              "opala-commercial-v1",
              "READY"),
          new BpmContract(
              "opala-commercial-preparation-v1",
              "checkout",
              "catalogo-vivo:opala/checkout",
              "prompts/opala-commercial/v1/preparation-schema.json",
              "opala-commercial-v1",
              "READY"),
          new BpmContract(
              "opala-commercial-preparation-v1",
              "targeting",
              "catalogo-vivo:opala/targeting",
              "prompts/opala-commercial/v1/preparation-schema.json",
              "opala-commercial-v1",
              "READY"),
          new BpmContract(
              "pde-construction-approval",
              "prototypeCorrection",
              "prompts/pde-construction/v3/prototype-correction.md",
              "prompts/pde-construction/v3/prototype-correction-schema.json",
              "pde-construction-v3",
              "READY"),
          new BpmContract(
              "pde-construction-approval",
              "journey",
              "prompts/pde-construction/v2/journey.md",
              "prompts/pde-construction/v2/journey-schema.json",
              "pde-construction-v2",
              "READY"),
          new BpmContract(
              "pde-construction-approval",
              "deliverables",
              "prompts/pde-construction/v2/deliverables.md",
              "prompts/pde-construction/v2/deliverables-schema.json",
              "pde-construction-v2",
              "READY"),
          new BpmContract(
              "pde-construction-approval",
              "access",
              "prompts/pde-construction/v2/access.md",
              "prompts/pde-construction/v2/access-schema.json",
              "pde-construction-v2",
              "READY"),
          new BpmContract(
              "pde-commercial-plan-offer",
              "productArchitecture",
              "prompts/pde-commercial-plan/v7/product-architecture.md",
              "prompts/pde-commercial-plan/v7/product-architecture-schema.json",
              "pde-commercial-plan-v6",
              "APPROVE"),
          new BpmContract(
              "turmalina-software-development-v1",
              "implementSoftware",
              "prompts/turmalina-development/v1/software.md",
              "prompts/turmalina-development/v1/software-schema.json",
              "turmalina-development-v1",
              "READY"),
          new BpmContract(
              "pde-review-evidence-v1",
              "collectControls",
              null,
              null,
              "pde-controls-v1",
              "OBSERVED"),
          new BpmContract(
              "pde-tasting-proof-of-value",
              "materialization",
              "prompts/pde-tasting/v1/materialization.md",
              "prompts/pde-tasting/v1/materialization-schema.json",
              "pde-tasting-v1",
              "READY"));

  private final RestClient backend;
  private final ObjectMapper json;
  private final LandingGeneratorAgentProperties properties;
  private final AutomaticExecutionControl automaticExecution;
  private final CodexTelemetryReporter telemetry;
  private final PdeConstructionOutbox outbox;

  /** Configura a fila canônica, o Codex somente leitura e os contratos versionados do PDE. */
  public PdeConstructionBpmTaskConsumer(
      LandingGeneratorAgentProperties properties,
      ObjectMapper json,
      AutomaticExecutionControl automaticExecution,
      CodexTelemetryReporter telemetry) {
    this.backend = LandingGeneratorBackendRestClientFactory.create(properties.getBackendUrl());
    this.properties = properties;
    this.json = json;
    this.automaticExecution = automaticExecution;
    this.telemetry = telemetry;
    this.outbox = new PdeConstructionOutbox(Path.of(properties.getBpmStateDirectory()), json);
  }

  /** Recupera entregas antes de reservar nova atividade, preservando o controle do backend. */
  @Scheduled(cron = "20 */1 * * * *")
  public synchronized void processOne() {
    try (var lock = outbox.lock()) {
      if (lock == null) return;
      try (var heartbeat = new DedaloClaimHeartbeat(backend, outbox)) {
        var pending = outbox.read();
        if (pending != null && pending.callback() != null) {
          deliver(pending);
          return;
        }
        if (pending != null && pending.modelStarted()) {
          if (outbox.originalProcessAlive()
              || (pending.task().get("executionClaimId") != null && !outbox.hasProcessIdentity())) {
            log.warn(
                "Dédalo preservou execução ativa ou início incerto; sem reinferência ou callback fabricado. taskId={}",
                taskId(pending.task()));
            return;
          }
          recoverInterrupted(pending);
          return;
        }
        if (outbox.publicationPaused() || !automaticExecution.allowsAutomaticExecution()) return;
        Map<String, Object> task = pending == null ? claimNext() : pending.task();
        if (task == null) return;
        if (pending == null) {
          // Conserva o recibo confirmado ao persistir a entrada integral desta tarefa.
          outbox.save(new PdeConstructionOutbox.Pending(task, null, false, null, null));
        }
        BpmExecution execution = null;
        try {
          BpmContract contract = contractFor(task);
          if (ReviewControlProof.supports(task)) {
            enqueue(task, "result", ReviewControlProof.collect(task, json));
            return;
          }
          PreservedCallback callback = preservedCallback(json, task, contract);
          if (callback != null) {
            replay(task, contract, callback);
            return;
          }
          validateTaskContext(task, contract, json);
          var reused = TurmalinaSoftwareBuild.reuse(task, json);
          if (reused != null) {
            enqueue(task, "result", reused);
            return;
          }
          var capture = new OpalaCommercialUiProofCapture(backend, json);
          JsonNode proofInput = capture.input(task);
          if (proofInput != null) {
            capture.complete(task, proofInput);
            outbox.acknowledge();
            return;
          }
          execution = execute(task);
          finish(task, execution);
        } catch (Exception ex) {
          log.error(
              "Falha na construção BPM do PDE. taskId={} activityId={}",
              taskId(task),
              activityId(task),
              ex);
          // Uma falha de transporte nunca substitui o parecer já preservado por outra resposta.
          var saved = outbox.read();
          if (saved != null
              && saved.modelStarted()
              && task.get("executionClaimId") != null
              && !outbox.hasProcessIdentity()) {
            log.warn(
                "Dédalo manteve início incerto sem callback substituto. taskId={}", taskId(task));
            return;
          }
          if (saved == null || saved.callback() == null) fail(task, ex, execution);
        }
      }
    } catch (Exception ex) {
      log.error(
          "Dédalo interrompeu transporte ou preparação; conferir recibo e outbox antes de afirmar entrega preservada. backend={}",
          properties.getBackendUrl(),
          ex);
    }
  }

  /** Valida o resultado antes de encaminhar o parecer ao callback canônico. */
  private void finish(Map<String, Object> task, BpmExecution execution) throws IOException {
    BpmContract contract = contractFor(task);
    validate(execution.result(), contract);
    validateCorrectionContext(task, execution.result(), contract, json);
    if (contract.successDecision().equals(execution.result().path("decision").asText())) {
      report(task, execution);
    } else {
      block(task, execution);
    }
  }

  /** Recupera resposta e tokens do mesmo processo interrompido, sem executar novamente o modelo. */
  private void recoverInterrupted(PdeConstructionOutbox.Pending pending) throws IOException {
    BpmExecution execution = null;
    try {
      if (pending.audit() == null)
        throw new IOException("Execução sem auditoria local preservada.");
      execution =
          new BpmExecution(
              json.readTree(Files.readString(outbox.output())),
              readTokenUsage(json, outbox.events()),
              String.valueOf(pending.audit().get("promptSent")),
              (String) pending.audit().get("agentPromptPart"),
              (String) pending.audit().get("activityPromptPart"));
      finish(pending.task(), execution);
    } catch (Exception ex) {
      log.error("Dédalo recuperou execução interrompida. taskId={}", taskId(pending.task()), ex);
      var saved = outbox.read();
      if (saved != null && saved.callback() != null) return;
      var body = failureBody(pending.task(), ex, execution);
      if (pending.audit() != null) body.put("executionAudit", pending.audit());
      if (Files.exists(outbox.output())) body.put("resultJson", Files.readString(outbox.output()));
      putModelUsage(body, readTokenUsage(json, outbox.events()), pending.task());
      body.put(
          "error",
          "DEDALO_INTERRUPTED_OUTPUT|Execução interrompida; saída e consumo preservados, sem nova inferência.");
      enqueue(pending.task(), "failure", body);
    }
  }

  /** Persiste o envelope integral antes de qualquer envio ao backend. */
  private void enqueue(Map<String, Object> task, String operation, Map<String, Object> body)
      throws IOException {
    var previous = outbox.read();
    if (previous != null && previous.modelStarted() && previous.audit() != null) {
      body.put("executionAudit", previous.audit());
      if (body.get("modelUsages") instanceof List<?> usages && !usages.isEmpty()) {
        @SuppressWarnings("unchecked")
        var usage = new HashMap<>((Map<String, Object>) usages.getFirst());
        usage.put("modelCode", previous.audit().get("modelCode"));
        body.put("modelUsages", List.of(usage));
      }
    }
    var pending =
        new PdeConstructionOutbox.Pending(
            task,
            previous == null ? null : previous.audit(),
            previous != null && previous.modelStarted(),
            operation,
            body);
    outbox.save(pending);
    deliver(pending);
  }

  /** Reenvia falhas transitórias e consulta recibo sem repetir callback semântico recusado. */
  private void deliver(PdeConstructionOutbox.Pending pending) throws IOException {
    if (pending.deliveryRefusals() >= 2) {
      if (acknowledgeRecovered(pending)) return;
      log.warn(
          "Callback de Dédalo preservado após duas recusas de contrato. taskId={} operation={}",
          taskId(pending.task()),
          pending.operation());
      return;
    }
    log.info(
        "Dédalo reenviando retorno preservado. taskId={} operation={}",
        taskId(pending.task()),
        pending.operation());
    try {
      backend
          .post()
          .uri(
              "/api/internal/agent-tasks/{agent}/stage-executions/{taskId}/{operation}",
              AGENT_KEY,
              taskId(pending.task()),
              pending.operation())
          .header(
              "X-Dedalo-Claim", String.valueOf(pending.task().getOrDefault("executionClaimId", "")))
          .body(pending.callback())
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientResponseException ex) {
      log.error(
          "Backend não confirmou callback de Dédalo. taskId={} operation={} status={}",
          taskId(pending.task()),
          pending.operation(),
          ex.getStatusCode(),
          ex);
      if (ex.getStatusCode().is4xxClientError() && ex.getStatusCode().value() != 429) {
        boolean semantic = semanticRejection(ex);
        outbox.save(semantic ? pending.refused().refused() : pending.refused());
      }
      throw ex;
    }
    outbox.acknowledge();
  }

  /** Identifica apenas o código semântico governado; corpo inválido mantém o limite genérico. */
  private boolean semanticRejection(RestClientResponseException ex) {
    if (ex.getStatusCode().value() != 422) return false;
    try {
      JsonNode body = json.readTree(ex.getResponseBodyAsString());
      return body != null && "AGENT_RESULT_CONTRACT_REJECTED".equals(body.path("code").asText());
    } catch (IOException invalid) {
      log.warn(
          "Recusa sem corpo JSON válido; preservar limite de reenvio. status={}",
          ex.getStatusCode(),
          invalid);
      return false;
    }
  }

  /** Libera a outbox recusada somente quando o backend confirma os mesmos bytes aceitos. */
  private boolean acknowledgeRecovered(PdeConstructionOutbox.Pending pending) {
    if (!"result".equals(pending.operation())) return false;
    try {
      JsonNode receipt =
          backend
              .get()
              .uri(
                  "/api/internal/agent-tasks/{agent}/stage-executions/{taskId}/result-receipt",
                  AGENT_KEY,
                  taskId(pending.task()))
              .header(
                  "X-Dedalo-Claim",
                  String.valueOf(pending.task().getOrDefault("executionClaimId", "")))
              .retrieve()
              .body(JsonNode.class);
      if (receipt != null
          && receipt.path("taskId").asLong() == taskId(pending.task())
          && "COMPLETED".equals(receipt.path("status").asText())
          && CatalogPromptInput.sha256((String) pending.callback().get("resultJson"))
              .equals(receipt.path("resultSha256").asText())
          && CatalogPromptInput.sha256((String) pending.callback().get("evidenceJson"))
              .equals(receipt.path("evidenceSha256").asText())) {
        outbox.acknowledge();
        log.info("Retorno original recuperado e confirmado. taskId={}", taskId(pending.task()));
        return true;
      }
    } catch (Exception ex) {
      log.warn(
          "Recibo de recuperação ainda não confirmado; outbox preservada. taskId={}",
          taskId(pending.task()),
          ex);
    }
    return false;
  }

  /** Prioriza entrega paga e percorre somente os contratos de produto pertencentes a Dédalo. */
  private Map<String, Object> claimNext() throws IOException {
    var saved = outbox.readClaim();
    for (BpmContract contract : CONTRACTS) {
      if (saved != null
          && (!contract.processCode().equals(saved.get("processCode"))
              || !contract.activityId().equals(saved.get("activityId")))) continue;
      Map<String, Object> claim =
          saved == null
              ? new HashMap<>(
                  Map.of(
                      "claimId",
                      java.util.UUID.randomUUID().toString(),
                      "processCode",
                      contract.processCode(),
                      "activityId",
                      contract.activityId()))
              : new HashMap<>(saved);
      outbox.saveClaim(claim);
      if (claim.get("taskId") == null) {
        List<Map<String, Object>> receipts =
            backend
                .get()
                .uri(
                    "/api/internal/agent-tasks/{agent}/stage-executions/pending/receipt?processCode={process}&activityId={activity}&claimId={claim}",
                    AGENT_KEY,
                    contract.processCode(),
                    contract.activityId(),
                    claim.get("claimId"))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        if (receipts == null)
          throw new IOException("Resposta de reserva ausente; preservar identidade.");
        if (receipts.isEmpty()) {
          outbox.clearClaim();
          saved = null;
          continue;
        }
        var receipt = receipts.getFirst();
        if (!claim.get("claimId").equals(receipt.get("claimId")) || receipt.get("taskId") == null)
          throw new IOException("Recibo divergente; inferência recusada.");
        claim.put("taskId", receipt.get("taskId"));
        outbox.saveClaim(claim);
        if (!"IN_PROGRESS".equals(receipt.get("status"))
            || "START_AUTHORIZED".equals(receipt.get("phase")))
          throw new IOException("Reserva encerrada ou início incerto; não repetir inferência.");
      }
      Map<String, Object> task =
          backend
              .get()
              .uri(
                  "/api/internal/agent-tasks/{agent}/stage-executions/{id}/claim-context",
                  AGENT_KEY,
                  claim.get("taskId"))
              .header("X-Dedalo-Claim", String.valueOf(claim.get("claimId")))
              .retrieve()
              .body(new ParameterizedTypeReference<>() {});
      if (task == null
          || !String.valueOf(task.get("taskId")).equals(String.valueOf(claim.get("taskId"))))
        throw new IOException("Contexto não corresponde ao recibo preservado.");
      task = new HashMap<>(task);
      task.put("executionClaimId", claim.get("claimId"));
      log.info("Dédalo confirmou recebimento efetivo. taskId={}", taskId(task));
      return task;
    }
    return null;
  }

  /**
   * Reenvia o resultado já pago para o endpoint terminal correto sem executar o modelo novamente.
   */
  private void replay(Map<String, Object> task, BpmContract contract, PreservedCallback callback)
      throws IOException {
    JsonNode result = callback.result();
    boolean completed = contract.successDecision().equals(result.path("decision").asText());
    Map<String, Object> body = new HashMap<>();
    body.put("resultJson", callback.resultJson());
    body.put("evidenceJson", callback.evidenceJson());
    if (!completed) {
      body.put("error", "Dédalo bloqueou a construção: " + result.path("rationale").asText());
      body.put("blockerGuidance", functionalGuidance(result));
    }
    log.info(
        "Reenviando callback preservado de Dédalo sem nova chamada ao modelo. taskId={} operation={}",
        taskId(task),
        completed ? "result" : "failure");
    enqueue(task, completed ? "result" : "failure", body);
  }

  /** Lê o callback preservado e falha fechado quando apenas metade do envelope foi recebida. */
  static PreservedCallback preservedCallback(
      ObjectMapper json, Map<String, Object> task, BpmContract contract) throws IOException {
    String resultJson = normalizedText(task.get("retryResultJson"));
    String evidenceJson = normalizedText(task.get("retryEvidenceJson"));
    if (resultJson == null && evidenceJson == null) return null;
    if (resultJson == null || evidenceJson == null) {
      throw new IllegalArgumentException(
          "Callback preservado incompleto; nova inferência de Dédalo foi recusada.");
    }
    JsonNode result = json.readTree(resultJson);
    validate(result, contract);
    return new PreservedCallback(result, resultJson, evidenceJson);
  }

  /** Normaliza texto opcional recebido no envelope interno. */
  private static String normalizedText(Object value) {
    if (value == null) return null;
    String original = String.valueOf(value);
    return original.isBlank() ? null : original;
  }

  /** Preserva entrada, saída e eventos até o backend confirmar a entrega da mesma execução. */
  BpmExecution execute(Map<String, Object> task) throws IOException, InterruptedException {
    BpmContract contract = contractFor(task);
    PdeContextBudget budget = new PdeContextBudget(json);
    Map<String, Object> projected = budget.project(task);
    PromptComposition prompt = promptComposition(projected);
    budget.preflight(prompt.fullPrompt(), read(specificationSchema(task, contract)));
    Path contextFile =
        outbox
            .output()
            .resolveSibling(
                "task-context-"
                    + taskId(task)
                    + "-"
                    + CatalogPromptInput.sha256(json.writeValueAsString(task))
                    + ".json");
    budget.save(contextFile, taskId(task));
    Path output = outbox.output();
    Path processLog = outbox.events();
    Path schema = materialize(specificationSchema(task, contract), ".json");
    var preparedCommand =
        budget.hasReferences()
            ? contextCommand(output, schema, contract, contextFile)
            : command(output, schema, contract);
    var audit =
        executionAudit(
            task, prompt.fullPrompt(), prompt.agentPromptPart(), prompt.activityPromptPart());
    outbox.save(new PdeConstructionOutbox.Pending(task, audit, false, null, null));
    Process process = null;
    try {
      // Marca incerteza antes da autorização remota; reinício não repete início.
      outbox.save(new PdeConstructionOutbox.Pending(task, audit, true, null, null));
      recordExecutionStart(
          task, prompt.fullPrompt(), prompt.agentPromptPart(), prompt.activityPromptPart());
      outbox.save(new PdeConstructionOutbox.Pending(task, audit, true, null, null));
      process =
          new ProcessBuilder(preparedCommand)
              .redirectErrorStream(true)
              .redirectOutput(processLog.toFile())
              .start();
      outbox.recordProcess(process);
      try (CodexTelemetryReporter.Session session =
          telemetry.monitorBpmTask(taskId(task), process, processLog)) {
        process.getOutputStream().write(prompt.fullPrompt().getBytes(StandardCharsets.UTF_8));
        process.getOutputStream().close();
        if (!process.waitFor(properties.getCodexTimeout().toMillis(), TimeUnit.MILLISECONDS)) {
          terminateTree(process);
          throw new BpmExecutionException(
              "Timeout da atividade de construção do PDE.",
              readTokenUsage(json, processLog),
              prompt.fullPrompt(),
              prompt.agentPromptPart(),
              prompt.activityPromptPart());
        }
        TokenUsage usage = readTokenUsage(json, processLog);
        if (process.exitValue() != 0) {
          throw new BpmExecutionException(
              "Codex encerrou a construção do PDE com falha: " + Files.readString(processLog),
              usage,
              prompt.fullPrompt(),
              prompt.agentPromptPart(),
              prompt.activityPromptPart());
        }
        try {
          BpmExecution execution =
              new BpmExecution(
                  json.readTree(Files.readString(output)),
                  usage,
                  prompt.fullPrompt(),
                  prompt.agentPromptPart(),
                  prompt.activityPromptPart());
          session.success();
          return execution;
        } catch (IOException ex) {
          log.error(
              "Resposta inválida na construção do PDE. taskId={} activityId={} output={}",
              taskId(task),
              contract.activityId(),
              output,
              ex);
          throw new BpmExecutionException(
              "Resposta de Dédalo não contém JSON válido.",
              usage,
              prompt.fullPrompt(),
              prompt.agentPromptPart(),
              prompt.activityPromptPart(),
              ex);
        }
      }
    } finally {
      if (process != null && process.isAlive()) terminateTree(process);
      Files.deleteIfExists(schema);
    }
  }

  /** Persiste modelo e prompt antes da chamada para distinguir claim de inferência iniciada. */
  void recordExecutionStart(
      Map<String, Object> task,
      String fullPrompt,
      String agentPromptPart,
      String activityPromptPart) {
    String claimId = normalizedText(task.get("executionClaimId"));
    backend
        .put()
        .uri(
            "/api/internal/agent-tasks/{agent}/stage-executions/{taskId}/"
                + (claimId == null ? "execution-audit" : "claim-start"),
            AGENT_KEY,
            taskId(task))
        .header("X-Dedalo-Claim", claimId == null ? "" : claimId)
        .body(executionAudit(task, fullPrompt, agentPromptPart, activityPromptPart))
        .retrieve()
        .toBodilessEntity();
  }

  /** Mantém sandbox somente leitura e desabilita shell nas etapas de contratos estruturados. */
  private List<String> command(Path output, Path schema, BpmContract contract) {
    List<String> command =
        new ArrayList<>(
            List.of(
                properties.getCodexCommand(),
                "--search",
                "exec",
                "-",
                "--skip-git-repo-check",
                "--sandbox",
                "read-only",
                "--cd",
                properties.getRepositoryPath(),
                "--output-schema",
                schema.toString(),
                "--output-last-message",
                output.toString(),
                "--json",
                "--color",
                "never",
                "--config",
                "approval_policy=\"never\""));
    if (specificationActivity(contract)) {
      command.addAll(List.of("--config", "features.shell_tool=false"));
    }
    command.addAll(
        List.of(
            "--config", "model_reasoning_effort=\"" + properties.requiredReasoningEffort() + "\""));
    command.addAll(
        List.of(
            "--model", properties.modelForActivity(contract.processCode(), contract.activityId())));
    return command;
  }

  /** Disponibiliza recuperação somente leitura sem habilitar shell para especificações. */
  private List<String> contextCommand(
      Path output, Path schema, BpmContract contract, Path contextFile)
      throws IOException, InterruptedException {
    var command = new ArrayList<>(command(output, schema, contract));
    Path script = Path.of(properties.getMcpScriptPath()).resolveSibling("pde-context.mjs");
    if (!Files.isRegularFile(script))
      throw new IOException("Ferramenta de recuperação do contexto indisponível.");
    var checkBuilder =
        new ProcessBuilder("node", script.toAbsolutePath().toString(), "--check-snapshot")
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD);
    checkBuilder.environment().put("PDE_CONTEXT_FILE", contextFile.toAbsolutePath().toString());
    Process check = checkBuilder.start();
    if (!check.waitFor(15, TimeUnit.SECONDS)) {
      terminateTree(check);
      throw new IOException(
          "Recuperação do contexto indisponível antes da inferência: timeout de verificação.");
    }
    if (check.exitValue() != 0)
      throw new IOException(
          "Recuperação do contexto indisponível antes da inferência: snapshot ou ferramenta inválida.");
    command.addAll(
        List.of(
            "--config",
            "mcp_servers.pde_context.command=\"node\"",
            "--config",
            "mcp_servers.pde_context.args="
                + json.writeValueAsString(List.of(script.toAbsolutePath().toString())),
            "--config",
            "mcp_servers.pde_context.env.PDE_CONTEXT_FILE="
                + json.writeValueAsString(contextFile.toAbsolutePath().toString())));
    return command;
  }

  /** Resolve o prompt da atividade com o snapshot imutável recebido do backend. */
  private String prompt(Map<String, Object> task) throws IOException {
    return promptComposition(task).fullPrompt();
  }

  /** Compõe núcleo, limite da atividade e contexto, preservando catálogo Opala e base Turmalina. */
  private PromptComposition promptComposition(Map<String, Object> task) throws IOException {
    BpmContract contract = contractFor(task);
    String agentPromptPart =
        read("prompts/pde-construction/v1/agent-core.md")
            + "\n\n"
            + read("prompts/pde-construction/v2/context-references.md");
    if (specificationActivity(contract)) {
      agentPromptPart += "\n\n" + read("prompts/pde-construction/v2/specification-boundary.md");
    }
    if (turmalina(task)) {
      agentPromptPart += "\n\n" + read("prompts/pde-construction/v4/turmalina-value-delivery.md");
      if ("deliverables".equals(contract.activityId()))
        agentPromptPart += "\n\n" + read("prompts/pde-construction/v5/deliverables-reference.md");
    }
    String activityPromptPart =
        (CatalogPromptInput.migrated(task)
                ? CatalogPromptInput.text(task, contract.schemaResource())
                : read(contract.promptResource()))
            .replace("{{TASK_CONTEXT}}", json.writeValueAsString(CatalogPromptInput.context(task)));
    return new PromptComposition(
        agentPromptPart + "\n\n" + activityPromptPart, agentPromptPart, activityPromptPart);
  }

  /** Seleciona schemas tipados de Turmalina preservando os contratos dos demais produtos. */
  String specificationSchema(Map<String, Object> task, BpmContract contract) {
    if (turmalina(task) && "deliverables".equals(contract.activityId()))
      return "prompts/pde-construction/v5/deliverables-schema.json";
    return turmalina(task) && "journey".equals(contract.activityId())
        ? "prompts/pde-construction/v4/turmalina-journey-schema.json"
        : contract.schemaResource();
  }

  /** Reconhece a base fixada pelo backend sem inferir tipo pelo nome do produto. */
  boolean turmalina(Map<String, Object> task) {
    return json.valueToTree(task)
        .path("taskTarget")
        .path("pdeContext")
        .path("productValueDelivery")
        .path("baseline")
        .path("applicable")
        .asBoolean(false);
  }

  /** Identifica os contratos prévios à implementação sem afrouxar correção ou homologação. */
  private static boolean specificationActivity(BpmContract contract) {
    return "pde-construction-approval".equals(contract.processCode())
        && List.of("journey", "deliverables", "access").contains(contract.activityId());
  }

  /** Persiste a saída funcional, a evidência e o custo antes de liberar a atividade seguinte. */
  private void report(Map<String, Object> task, BpmExecution execution) throws IOException {
    Map<String, Object> body = new HashMap<>();
    body.put("resultJson", json.writeValueAsString(execution.result()));
    body.put("evidenceJson", evidence(task));
    putModelUsage(body, execution.usage(), task);
    body.put(
        "executionAudit",
        executionAudit(
            task,
            execution.promptSent(),
            execution.agentPromptPart(),
            execution.activityPromptPart()));
    enqueue(task, "result", body);
  }

  /** Bloqueia o processo quando Dédalo identifica contrato incompleto ou dependência oculta. */
  private void block(Map<String, Object> task, BpmExecution execution) throws IOException {
    JsonNode result = execution.result();
    Map<String, Object> body = new HashMap<>();
    body.put("error", "Dédalo bloqueou a construção: " + result.path("rationale").asText());
    body.put("resultJson", json.writeValueAsString(result));
    body.put("evidenceJson", evidence(task));
    putModelUsage(body, execution.usage(), task);
    body.put(
        "executionAudit",
        executionAudit(
            task,
            execution.promptSent(),
            execution.agentPromptPart(),
            execution.activityPromptPart()));
    body.put("blockerGuidance", functionalGuidance(result));
    enqueue(task, "failure", body);
  }

  /** Registra falha técnica preservando contexto e eventual consumo de modelo. */
  private void fail(Map<String, Object> task, Exception ex, BpmExecution execution) {
    if (task == null) return;
    try {
      Map<String, Object> body = failureBody(task, ex, execution);
      enqueue(task, "failure", body);
    } catch (Exception callbackEx) {
      log.error(
          "Falha ao registrar bloqueio da construção do PDE. taskId={}", taskId(task), callbackEx);
    }
  }

  /** Monta bloqueio técnico preservando a saída produzida e o consumo da mesma tentativa. */
  Map<String, Object> failureBody(Map<String, Object> task, Exception ex, BpmExecution execution)
      throws IOException {
    BpmExecutionException bpm = ex instanceof BpmExecutionException value ? value : null;
    TokenUsage usage = execution != null ? execution.usage() : bpm == null ? null : bpm.usage();
    String promptSent =
        execution != null ? execution.promptSent() : bpm == null ? null : bpm.promptSent();
    String agentPromptPart =
        execution != null
            ? execution.agentPromptPart()
            : bpm == null ? null : bpm.agentPromptPart();
    String activityPromptPart =
        execution != null
            ? execution.activityPromptPart()
            : bpm == null ? null : bpm.activityPromptPart();
    Map<String, Object> body = new HashMap<>();
    String retryResult = normalizedText(task.get("retryResultJson"));
    String retryEvidence = normalizedText(task.get("retryEvidenceJson"));
    boolean retryCallback = retryResult != null || retryEvidence != null;
    body.put("error", retryCallback ? "AUTO_RETRY_CALLBACK_ONCE|" + ex : ex.toString());
    if (execution != null) {
      body.put("resultJson", json.writeValueAsString(execution.result()));
      body.put("evidenceJson", evidence(task));
    } else if (retryResult != null && retryEvidence != null) {
      body.put("resultJson", retryResult);
      body.put("evidenceJson", retryEvidence);
    } else {
      body.put("evidenceJson", evidence(task));
    }
    putModelUsage(body, usage, task);
    if (promptSent != null) {
      body.put(
          "executionAudit", executionAudit(task, promptSent, agentPromptPart, activityPromptPart));
    }
    body.put("blockerGuidance", technicalGuidance());
    return body;
  }

  /** Monta a auditoria integral da chamada executada por Dédalo. */
  private Map<String, Object> executionAudit(
      Map<String, Object> task,
      String promptSent,
      String agentPromptPart,
      String activityPromptPart) {
    Map<String, Object> audit = new java.util.LinkedHashMap<>();
    audit.put("executionMode", "MODEL");
    audit.put("modelCode", modelCode(task));
    audit.put("reasoningEffort", properties.requiredReasoningEffort());
    audit.put("promptSent", promptSent);
    audit.put("agentPromptPart", agentPromptPart);
    audit.put("activityPromptPart", activityPromptPart);
    audit.put("accessedUrls", List.of());
    return audit;
  }

  /** Expõe a mudança funcional selecionada antes de permitir nova tentativa. */
  private Map<String, Object> functionalGuidance(JsonNode result) {
    String action = result.path("selectedApproach").asText("").trim();
    if (action.isBlank()) {
      action = "Complete o contrato indicado no parecer de Dédalo e reinicie a tarefa.";
    }
    return Map.of(
        "category",
        "FUNCTIONAL_ADJUSTMENT",
        "recommendedAction",
        action,
        "helpLinks",
        List.of(taskAuditLink()));
  }

  /** Orienta a recuperação da integração sem esconder a causa técnica. */
  private Map<String, Object> technicalGuidance() {
    return Map.of(
        "category", "TECHNICAL_FAILURE",
        "recommendedAction",
            "Verifique a causa técnica registrada, corrija a integração e reinicie a tarefa de Dédalo.",
        "helpLinks", List.of(taskAuditLink()));
  }

  /** Cria o atalho interno comum para a auditoria da tarefa. */
  private Map<String, String> taskAuditLink() {
    return Map.of("label", "Abrir tarefas dos agentes", "url", "/agent-tasks");
  }

  /** Declara o contexto acessado e comprova ausência de publicação ou gasto. */
  private String evidence(Map<String, Object> task) throws IOException {
    var result = (com.fasterxml.jackson.databind.node.ObjectNode) json.readTree(baseEvidence(task));
    var pending = outbox.read();
    if (pending != null && taskId(pending.task()) == taskId(task) && pending.audit() != null) {
      result.put("model", String.valueOf(pending.audit().get("modelCode")));
    }
    if ("opala-commercial-preparation-v1".equals(processCode(task)))
      result.set(
          "opalaScope",
          json.readTree(String.valueOf(task.get("processContextJson"))).path("opalaCommercial"));
    return result.toString();
  }

  /** Preserva a auditoria comum e identifica o contrato efetivamente usado na nova resposta. */
  private String baseEvidence(Map<String, Object> task) throws IOException {
    String promptVersion =
        turmalina(task) && "deliverables".equals(activityId(task))
            ? "pde-construction-v5"
            : contractFor(task).promptVersion();
    return json.writeValueAsString(
        Map.of(
            "agent",
            "Dédalo",
            "model",
            modelCode(task),
            "promptVersion",
            promptVersion,
            "sourceReference",
            String.valueOf(task.get("sourceReference")),
            "processCode",
            processCode(task),
            "activityId",
            activityId(task),
            "accessMode",
            "READ_ONLY",
            "externalSideEffects",
            false));
  }

  /** Valida a saída funcional e o pedido de retorno, preservando callbacks históricos. */
  static void validate(JsonNode result, BpmContract contract) {
    String decision = result.path("decision").asText();
    if ("turmalina-software-development-v1".equals(contract.processCode())
        && "REUSE_TESTED_RELEASE".equals(result.path("kind").asText())) {
      if (!"READY".equals(decision)
          || !result.path("buildId").isIntegralNumber()
          || result.path("buildId").asLong() <= 0
          || !result.path("receiptSha256").asText().matches("[a-f0-9]{64}")
          || !result.path("specificationSha256").asText().matches("[a-f0-9]{64}"))
        throw new IllegalArgumentException("Recibo preservado de construção privada incompleto.");
      return;
    }
    boolean productArchitecture = "productArchitecture".equals(contract.activityId());
    List<String> allowedDecisions =
        productArchitecture ? List.of("APPROVE", "ADJUST", "REJECT") : List.of("READY", "BLOCKED");
    if (!allowedDecisions.contains(decision)
        || result.path("rationale").asText().isBlank()
        || result.path("alternatives").size() != 3
        || result.path("selectedApproach").asText().length() < 20
        || (!productArchitecture && result.path("acceptanceCriteria").isEmpty())) {
      throw new IllegalArgumentException("Construção do PDE sem decisão comparada e verificável");
    }
    if (productArchitecture && !result.path("productArchitecture").isObject()) {
      throw new IllegalArgumentException("Arquitetura do PDE incompleta");
    }
    if ("prototypeCorrection".equals(contract.activityId())) {
      JsonNode plan = result.path("correctionPlan");
      JsonNode verification = plan.path("verification");
      if (!plan.isObject()
          || plan.path("sourceTaskId").asLong(0) < 1
          || plan.path("rejectedActivityId").asText().isBlank()
          || plan.path("previousPrototypeVersion").asText().isBlank()
          || plan.path("correctedPrototypeVersion").asText().isBlank()
          || plan.path("rootCause").asText().isBlank()
          || plan.path("userInstructions").isEmpty()
          || plan.path("changes").isEmpty()
          || !"technicalHomologation".equals(plan.path("nextActivityId").asText())
          || !verification.isObject()
          || !verification.path("technicalRevalidationRequired").asBoolean(false)
          || !verification.path("noExternalSideEffects").asBoolean(false)) {
        throw new IllegalArgumentException("Plano de correção do PDE incompleto");
      }
      return;
    }
    JsonNode privatePrototype = result.path("productArchitecture").path("privatePrototype");
    int maxValueTimeMinutes = privatePrototype.path("maxValueTimeMinutes").asInt(0);
    if (productArchitecture
        && (!privatePrototype.isObject()
            || privatePrototype.path("scope").asText().isBlank()
            || privatePrototype.path("simpleInput").asText().isBlank()
            || privatePrototype.path("readyResult").asText().isBlank()
            || maxValueTimeMinutes < 1
            || maxValueTimeMinutes > 10
            || !hasExactPrivateSignals(privatePrototype.path("instrumentationEvents"))
            || !"SIMULATED_NO_CHARGE".equals(privatePrototype.path("checkoutMode").asText())
            || !privatePrototype.path("excludedFromPrototype").isArray())) {
      throw new IllegalArgumentException(
          "Protótipo privado do PDE incompleto ou não instrumentado");
    }
    if (productArchitecture) {
      PdeUpstreamCorrectionContract.validate(result);
      validateStaticResultFixtures(result.path("productArchitecture"));
    }
    if ("pde-construction-approval".equals(contract.processCode())
        && "journey".equals(contract.activityId())
        && (result.path("experienceContract").isMissingNode()
            || result.path("experienceContract").path("stages").size() < 3
            || result.path("experienceContract").path("maxValueTimeMinutes").asInt(0) < 1
            || result.path("experienceContract").path("maxValueTimeMinutes").asInt(0) > 10
            || !hasExactPrivateSignals(
                result.path("experienceContract").path("instrumentationEvents"))
            || !"SIMULATED_NO_CHARGE"
                .equals(result.path("experienceContract").path("checkoutMode").asText()))) {
      throw new IllegalArgumentException("Jornada do PDE incompleta");
    }
    if ("pde-construction-approval".equals(contract.processCode())
        && "deliverables".equals(contract.activityId())
        && (result.path("deliveryPackage").isMissingNode()
            || result.path("deliveryPackage").path("assets").size() < 3
            || !"pde-private-prototype-v1"
                .equals(result.path("deliveryPackage").path("version").asText())
            || !hasExactPrivateSignals(
                result.path("deliveryPackage").path("instrumentationEvents")))) {
      throw new IllegalArgumentException("Pacote do PDE incompleto");
    }
    if ("pde-construction-approval".equals(contract.processCode())
        && "access".equals(contract.activityId())
        && (result.path("accessContract").isMissingNode()
            || result.path("accessContract").path("errorStates").isEmpty()
            || !hasExactPrivateSignals(result.path("accessContract").path("observability")))) {
      throw new IllegalArgumentException("Contrato de acesso do PDE incompleto");
    }
    if ("pde-tasting-proof-of-value".equals(contract.processCode())
        && (result.path("tastingExperience").path("steps").size() < 3
            || result.path("functionalArtifact").path("content").asText().isBlank()
            || result.path("instrumentationEvents").isEmpty()
            || result.path("testIsolation").asText().isBlank())) {
      throw new IllegalArgumentException("Microexperiência de degustação incompleta");
    }
    if ("venda-entrega-satisfacao-cliente".equals(contract.processCode())
        && (result.path("personalizationPackage").path("contractReference").asText().isBlank()
            || result.path("personalizationPackage").path("deliverables").isEmpty()
            || result.path("qualityChecks").isEmpty()
            || !result.path("accessHandoff").isObject())) {
      throw new IllegalArgumentException("Personalização contratada incompleta");
    }
  }

  /** Garante que fixtures estáticas não criem provider, efeito externo ou evidência comercial. */
  private static void validateStaticResultFixtures(JsonNode architecture) {
    JsonNode fixtures = architecture.path("staticResultFixtures");
    boolean required = fixtures.path("required").asBoolean(false);
    boolean commonContract =
        fixtures.isObject()
            && fixtures.has("required")
            && "PDE_STATIC_RESULT_FIXTURES_V1".equals(fixtures.path("contractVersion").asText())
            && fixtures.path("providerCallsAuthorized").asInt(-1) == 0
            && !fixtures.path("externalSideEffects").asBoolean(true)
            && !fixtures.path("commercialEvidenceEligible").asBoolean(true)
            && !fixtures.path("purpose").asText().isBlank();
    boolean validConfiguration =
        required
            ? "DETERMINISTIC_HOMOLOGATION_ONLY".equals(fixtures.path("mode").asText())
                && "STATIC_IMAGE".equals(fixtures.path("artifactType").asText())
                && fixtures.path("count").asInt(0) >= 1
                && fixtures.path("width").asInt(0) >= 1
                && fixtures.path("height").asInt(0) >= 1
                && "DETERMINISTIC_TEST_ADAPTER".equals(fixtures.path("generator").asText())
            : "NOT_REQUIRED".equals(fixtures.path("mode").asText())
                && "NONE".equals(fixtures.path("artifactType").asText())
                && fixtures.path("count").asInt(-1) == 0
                && fixtures.path("width").asInt(-1) == 0
                && fixtures.path("height").asInt(-1) == 0
                && "NONE".equals(fixtures.path("generator").asText());
    if (!commonContract || !validConfiguration) {
      throw new IllegalArgumentException(
          "Contrato de fixtures estáticas do PDE incompleto ou inconsistente");
    }
  }

  /**
   * Bloqueia antes do modelo quando a construção não recebe o contrato PDE completo e governado.
   */
  static void validateTaskContext(
      Map<String, Object> task, BpmContract contract, ObjectMapper json) {
    if ("turmalina-software-development-v1".equals(contract.processCode())) {
      TurmalinaSoftwareBuild.input(task, json);
      return;
    }
    if ("opala-commercial-preparation-v1".equals(contract.processCode())) {
      validateOpalaTaskContext(task, json);
      return;
    }
    if (!"pde-construction-approval".equals(contract.processCode())) return;
    JsonNode target = json.valueToTree(task).path("taskTarget");
    JsonNode context = target.path("pdeContext");
    JsonNode typedBaseline = context.path("productValueDelivery").path("baseline");
    if (typedBaseline.path("applicable").asBoolean(false)) {
      if (typedBaseline.path("bigIdea").path("id").asLong() <= 0
          || typedBaseline.path("blueprintVersion").asText().isBlank()
          || typedBaseline.path("requirements").size() != 12) {
        throw new IllegalArgumentException(
            "Base Turmalina ou Big Idea incompleta; inferência recusada.");
      }
      for (JsonNode requirement : typedBaseline.path("requirements")) {
        if (!requirement.isTextual() || requirement.asText().isBlank()) {
          throw new IllegalArgumentException(
              "Requisito Turmalina ausente; corrigir a fonte antes do modelo.");
        }
      }
    }
    JsonNode identity = context.path("product");
    if (identity.isObject()
        && (identity.path("id").asLong(0) < 1
            || identity.path("id").asLong() != target.path("productId").asLong(0))) {
      throw new IllegalArgumentException(
          "Identidade do catálogo diverge do produto da tarefa; inferência recusada");
    }
    JsonNode market = context.path("marketStrategy");
    JsonNode economics = context.path("economics");
    JsonNode harness = context.path("harness");
    JsonNode prototype = harness.path("privatePrototype");
    JsonNode validation = validationPlan(context);
    JsonNode valueDelivery = valueDelivery(validation);
    boolean complete =
        context.isObject()
            && !context.path("contractVersion").asText().isBlank()
            && !context.path("experienceVersion").asText().isBlank()
            && context
                .path("experienceVersion")
                .asText()
                .equals(target.path("experienceVersion").asText())
            && market.isObject()
            && !market.path("buyer").asText().isBlank()
            && !market.path("problem").asText().isBlank()
            && !market.path("desiredOutcome").asText().isBlank()
            && !market.path("valueMechanism").asText().isBlank()
            && economics.isObject()
            && !economics.path("commercialSpendAuthorized").asBoolean(true)
            && harness.isObject()
            && prototype.isObject()
            && !prototype.path("simpleInput").asText().isBlank()
            && !prototype.path("readyResult").asText().isBlank()
            && prototype.path("maxValueTimeMinutes").asInt(0) >= 1
            && prototype.path("maxValueTimeMinutes").asInt(0) <= 10
            && hasExactPrivateSignals(prototype.path("instrumentationEvents"))
            && "SIMULATED_NO_CHARGE".equals(prototype.path("checkoutMode").asText())
            && validation.path("purchaseScene").isObject()
            && !validation.path("purchaseScene").path("trigger").asText().isBlank()
            && !valueDelivery.path("minimumCustomerInput").asText().isBlank()
            && !valueDelivery.path("readyMadeOutcome").asText().isBlank()
            && !context.path("publicationBoundary").asText().isBlank();
    if (!complete) {
      throw new IllegalArgumentException(
          "Contrato PDE de homologação ausente ou incompleto no contexto enviado pelo backend");
    }
  }

  /**
   * Prefere o plano multiagente vigente e preserva apenas a compatibilidade de tarefas históricas.
   */
  private static JsonNode validationPlan(JsonNode context) {
    JsonNode agentPlan = context.path("agentValidationPlan");
    return agentPlan.isObject() ? agentPlan : context.path("privateValidationPlan");
  }

  /** Lê a entrega ao cliente pelo nome vigente ou pelo alias imutável do contrato histórico. */
  private static JsonNode valueDelivery(JsonNode validation) {
    JsonNode current = validation.path("customerValueDelivery");
    return current.isObject() ? current : validation.path("humanValueDelivery");
  }

  /**
   * Recusa misturas de versão antes do modelo e permite materializar o checkout canônico ainda
   * ausente no experimento, sem aceitar um vínculo persistido divergente.
   */
  private static void validateOpalaTaskContext(Map<String, Object> task, ObjectMapper json) {
    try {
      JsonNode target = json.valueToTree(task).path("taskTarget");
      JsonNode context = json.readTree(String.valueOf(task.get("processContextJson")));
      JsonNode opala = context.path("opalaCommercial");
      JsonNode cycle = context.path("learningSalesCycle");
      JsonNode contract = target.path("pdeContext");
      JsonNode opalaContract = opala.path("productContract");
      JsonNode binding = contract.path("commercialBinding");
      JsonNode checkout = contract.path("commercialCheckout");
      JsonNode access = contract.path("commercialAccess");
      String version = target.path("experienceVersion").asText("").trim();
      long productId = target.path("productId").asLong(0);
      long experimentId = target.path("experimentId").asLong(0);
      boolean complete =
          target.isObject()
              && productId > 0
              && experimentId > 0
              && !version.isBlank()
              && contract.isObject()
              && version.equals(contract.path("experienceVersion").asText())
              && opala.isObject()
              && opala.path("productId").asLong() == productId
              && opala.path("experimentId").asLong() == experimentId
              && version.equals(opala.path("productVersion").asText())
              && Objects.equals(
                  target.path("publicUrl").asText(), opala.path("destinationUrl").asText())
              && opalaContract.isObject()
              && opalaContract.equals(contract)
              && binding.isObject()
              && binding.path("experimentId").asLong() == experimentId
              && "ONE_TIME".equals(binding.path("billingModel").asText())
              && checkout.isObject()
              && Objects.equals(
                  target.path("commercialCheckoutProvider").asText(),
                  checkout.path("provider").asText())
              && Objects.equals(
                  target.path("commercialCheckoutReference").asText(),
                  checkout.path("offerReference").asText())
              && Objects.equals(
                  target.path("commercialCheckoutUrl").asText(),
                  checkout.path("checkoutUrl").asText())
              && compatiblePreparedCheckout(opala.path("checkoutUrl"), checkout.path("checkoutUrl"))
              && sameAmount(target.path("unitPriceBrl"), checkout.path("priceBrl"))
              && sameAmount(opala.path("priceBrl"), checkout.path("priceBrl"))
              && sameAmount(binding.path("priceBrl"), checkout.path("priceBrl"))
              && access.isObject()
              && version.equals(access.path("experienceVersion").asText())
              && access.path("accessDays").asInt(0) > 0
              && !access.path("renewal").asBoolean(true)
              && "PAYMENT_APPROVED".equals(access.path("activationTrigger").asText())
              && !access.path("scope").asText().isBlank();
      if (cycle.isObject()) {
        complete =
            complete
                && cycle.path("productId").asLong() == productId
                && cycle.path("experimentId").asLong() == experimentId
                && version.equals(cycle.path("productVersion").asText());
      }
      if (!complete) {
        throw new IllegalArgumentException(
            "Contrato Opala mistura produto, experimento, versão, checkout ou acesso.");
      }
    } catch (IOException ex) {
      log.error("Contexto Opala ilegível antes da execução de Dédalo. taskId={}", taskId(task), ex);
      throw new IllegalArgumentException(
          "Contexto Opala ilegível antes da execução de Dédalo.", ex);
    }
  }

  /** Distingue uma preparação ainda ausente de um checkout conflitante com a candidata validada. */
  private static boolean compatiblePreparedCheckout(JsonNode prepared, JsonNode canonical) {
    if (!canonical.isTextual() || canonical.asText().isBlank()) return false;
    return prepared.isNull()
        || prepared.isMissingNode()
        || (prepared.isTextual()
            && (prepared.asText().isBlank() || prepared.asText().equals(canonical.asText())));
  }

  /** Compara valores monetários sem depender da escala decimal serializada. */
  private static boolean sameAmount(JsonNode first, JsonNode second) {
    if (!first.isNumber() || !second.isNumber()) return false;
    return new BigDecimal(first.asText()).compareTo(new BigDecimal(second.asText())) == 0;
  }

  /** Vincula a correção ao bloqueio real e exige versão executável antes de declarar prontidão. */
  static void validateCorrectionContext(
      Map<String, Object> task, JsonNode result, BpmContract contract, ObjectMapper json) {
    if (!"prototypeCorrection".equals(contract.activityId())) return;
    try {
      JsonNode context = json.readTree(String.valueOf(task.get("processContextJson")));
      JsonNode plan = result.path("correctionPlan");
      JsonNode matchingBlock = null;
      long latestRecoverableBlockId = 0;
      long completedTechnicalId = 0;
      for (JsonNode completed : context.path("completedActivities")) {
        if ("technicalHomologation".equals(completed.path("activityId").asText())) {
          completedTechnicalId = Math.max(completedTechnicalId, completed.path("taskId").asLong());
        }
      }
      for (JsonNode blocked : context.path("blockedActivities")) {
        if ("FUNCTIONAL_ADJUSTMENT".equals(blocked.path("category").asText())
            || ("TECHNICAL_FAILURE".equals(blocked.path("category").asText())
                && "technicalHomologation".equals(blocked.path("activityId").asText())
                && blocked.path("taskId").asLong() > completedTechnicalId)) {
          long blockedTaskId = blocked.path("taskId").asLong();
          if (blockedTaskId > latestRecoverableBlockId) latestRecoverableBlockId = blockedTaskId;
          if (blockedTaskId == plan.path("sourceTaskId").asLong()) matchingBlock = blocked;
        }
      }
      String currentVersion =
          json.valueToTree(task).path("taskTarget").path("experienceVersion").asText();
      if (matchingBlock == null
          || plan.path("sourceTaskId").asLong() != latestRecoverableBlockId
          || !matchingBlock
              .path("activityId")
              .asText()
              .equals(plan.path("rejectedActivityId").asText())) {
        throw new IllegalArgumentException(
            "Correção não referencia a rejeição funcional vigente ou a falha técnica de homologação");
      }
      String rejectedVersion = matchingBlock.path("result").path("prototypeVersion").asText();
      if (!rejectedVersion.isBlank()
          && !rejectedVersion.equals(plan.path("previousPrototypeVersion").asText())) {
        throw new IllegalArgumentException("Correção não referencia a versão funcional rejeitada");
      }
      if ("READY".equals(result.path("decision").asText())
          && (currentVersion.isBlank()
              || !currentVersion.equals(plan.path("correctedPrototypeVersion").asText())
              || currentVersion.equals(plan.path("previousPrototypeVersion").asText())
              || !plan.path("verification").path("routineRemainsVisible").asBoolean(false)
              || !plan.path("verification").path("valueAndLimitsRemainVisible").asBoolean(false)
              || !plan.path("verification").path("nextActionVisible").asBoolean(false)
              || !plan.path("verification").path("newVersionPublished").asBoolean(false))) {
        throw new IllegalArgumentException(
            "Correção pronta exige versão nova e critérios funcionais comprovados");
      }
      if ("READY".equals(result.path("decision").asText())
          && "TECHNICAL_FAILURE".equals(matchingBlock.path("category").asText())) {
        JsonNode target = json.valueToTree(task).path("taskTarget");
        JsonNode acceptance = target.path("pdeContext").path("privatePrototypeAcceptance");
        if (!target.path("publicUrl").isTextual()
            || target.path("publicUrl").asText().isBlank()
            || !"READY".equals(acceptance.path("status").asText())
            || !currentVersion.equals(acceptance.path("prototypeVersion").asText())
            || !target
                .path("publicUrl")
                .asText()
                .equals(acceptance.path("privateAccessUrl").asText())) {
          throw new IllegalArgumentException(
              "Correção técnica pronta exige protótipo executável aceito da mesma versão");
        }
      }
    } catch (IllegalArgumentException ex) {
      log.error(
          "Falha no contrato da correção PDE. taskId={} activityId={}",
          taskId(task),
          activityId(task),
          ex);
      throw ex;
    } catch (Exception ex) {
      log.error(
          "Falha ao validar contexto da correção PDE. taskId={} activityId={}",
          taskId(task),
          activityId(task),
          ex);
      throw new IllegalArgumentException("Contexto da correção do PDE inválido", ex);
    }
  }

  /** Exige os cinco eventos canônicos sem duplicação ou substituição silenciosa. */
  private static boolean hasExactPrivateSignals(JsonNode signals) {
    if (!signals.isArray() || signals.size() != PRIVATE_VALIDATION_SIGNALS.size()) return false;
    List<String> values = new ArrayList<>();
    signals.forEach(signal -> values.add(signal.asText()));
    return values.stream().distinct().count() == PRIVATE_VALIDATION_SIGNALS.size()
        && values.containsAll(PRIVATE_VALIDATION_SIGNALS);
  }

  /** Valida uma saída de teste usando o mesmo par processo/atividade consumido em produção. */
  static void validate(JsonNode result, String processCode, String activityId) {
    validate(result, contractFor(processCode, activityId));
  }

  /** Informa se o worker possui implementação explícita para o par processo/atividade. */
  static boolean supportsContract(String processCode, String activityId) {
    return CONTRACTS.stream()
        .anyMatch(
            contract ->
                contract.processCode().equals(processCode)
                    && contract.activityId().equals(activityId));
  }

  /** Expõe a ordem de polling para comprovar que venda paga precede trabalho de aquisição. */
  static List<String> contractKeysInPollingOrder() {
    return CONTRACTS.stream()
        .map(contract -> contract.processCode() + "/" + contract.activityId())
        .toList();
  }

  /** Seleciona o prompt imutável pelo contrato completo, inclusive atividades homônimas. */
  static String promptResourceFor(String processCode, String activityId) {
    return contractFor(processCode, activityId).promptResource();
  }

  /** Seleciona o schema imutável pelo contrato completo, inclusive atividades homônimas. */
  static String schemaResourceFor(String processCode, String activityId) {
    return contractFor(processCode, activityId).schemaResource();
  }

  /** Lê a última medição cumulativa de tokens informada pelo Codex. */
  static TokenUsage readTokenUsage(ObjectMapper json, Path output) {
    if (!Files.exists(output)) return TokenUsage.empty();
    long input = 0;
    long cached = 0;
    long outputTokens = 0;
    boolean informed = false;
    try {
      for (String line : Files.readAllLines(output)) {
        if (line.isBlank()) continue;
        JsonNode event;
        try {
          event = json.readTree(line);
        } catch (IOException ex) {
          log.debug("Linha não JSON ignorada na telemetria do PDE. output={}", output, ex);
          continue;
        }
        JsonNode usage = event.path("usage");
        if (!usage.isObject()) continue;
        Long measuredInput = tokenValue(usage, "input_tokens", "inputTokens");
        Long measuredOutput = tokenValue(usage, "output_tokens", "outputTokens");
        Long measuredCache = tokenValue(usage, "cached_input_tokens", "cachedInputTokens");
        if (measuredCache == null) {
          measuredCache =
              tokenValue(usage.path("input_tokens_details"), "cached_tokens", "cachedTokens");
        }
        if (measuredInput != null || measuredOutput != null || measuredCache != null) {
          informed = true;
          input = Math.max(input, measuredInput == null ? 0 : measuredInput);
          cached = Math.max(cached, measuredCache == null ? 0 : measuredCache);
          outputTokens = Math.max(outputTokens, measuredOutput == null ? 0 : measuredOutput);
        }
      }
    } catch (IOException ex) {
      log.warn("Falha ao ler tokens da construção do PDE. output={}", output, ex);
      return TokenUsage.empty();
    }
    return informed ? new TokenUsage(input, cached, outputTokens) : TokenUsage.empty();
  }

  /** Lê um contador oficial ou seu alias sem criar valor ausente. */
  private static Long tokenValue(JsonNode usage, String officialName, String alias) {
    JsonNode value = usage.hasNonNull(officialName) ? usage.get(officialName) : usage.get(alias);
    return value != null && value.isNumber() ? value.longValue() : null;
  }

  /** Acrescenta ao callback apenas uma medição real da execução. */
  private void putModelUsage(Map<String, Object> body, TokenUsage usage, Map<String, Object> task) {
    if (usage == null || !usage.informed()) return;
    body.put(
        "modelUsages",
        List.of(
            Map.of(
                "modelCode", modelCode(task),
                "serviceTier", "STANDARD",
                "inputTokens", usage.inputTokens(),
                "cachedInputTokens", usage.cachedInputTokens(),
                "outputTokens", usage.outputTokens())));
  }

  /** Resolve arquitetura estratégica sem elevar as atividades de produção e entrega. */
  String modelCode(Map<String, Object> task) {
    return properties.modelForActivity(processCode(task), activityId(task));
  }

  /** Extrai o identificador estável da tarefa reservada. */
  private static long taskId(Map<String, Object> task) {
    return task == null ? -1L : ((Number) task.get("taskId")).longValue();
  }

  /** Extrai a atividade declarada no contrato recebido. */
  private static String activityId(Map<String, Object> task) {
    return task == null || task.get("activityId") == null ? "" : task.get("activityId").toString();
  }

  /** Extrai o processo declarado pelo backend sem inferir pela origem da tarefa. */
  private static String processCode(Map<String, Object> task) {
    return task == null || task.get("processCode") == null
        ? ""
        : task.get("processCode").toString();
  }

  /** Resolve o contrato recebido e recusa qualquer atividade não registrada no worker. */
  private static BpmContract contractFor(Map<String, Object> task) {
    return contractFor(processCode(task), activityId(task));
  }

  /** Resolve o contrato exato para impedir colisão entre atividades chamadas materialization. */
  private static BpmContract contractFor(String processCode, String activityId) {
    return CONTRACTS.stream()
        .filter(
            contract ->
                contract.processCode().equals(processCode)
                    && contract.activityId().equals(activityId))
        .findFirst()
        .orElseThrow(
            () ->
                new IllegalArgumentException(
                    "Contrato de Dédalo não suportado: " + processCode + "/" + activityId));
  }

  /** Materializa temporariamente um schema do classpath. */
  private Path materialize(String resource, String suffix) throws IOException {
    Path path = Files.createTempFile("dedalo-pde-schema-", suffix);
    Files.writeString(path, read(resource));
    return path;
  }

  /** Lê integralmente um recurso versionado do classpath. */
  private String read(String resource) throws IOException {
    try (var input = new ClassPathResource(resource).getInputStream()) {
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  /** Encerra descendentes antes do lançador para impedir processo Codex órfão após timeout. */
  static void terminateTree(Process process) {
    process.descendants().forEach(ProcessHandle::destroyForcibly);
    process.destroyForcibly();
  }

  /** Preserva resultado e consumo da mesma execução. */
  record BpmExecution(
      JsonNode result,
      TokenUsage usage,
      String promptSent,
      String agentPromptPart,
      String activityPromptPart) {}

  /** Preserva o envelope terminal que deve ser reenviado sem inferência. */
  record PreservedCallback(JsonNode result, String resultJson, String evidenceJson) {}

  /** Representa as duas partes e a composição exata enviada ao modelo. */
  private record PromptComposition(
      String fullPrompt, String agentPromptPart, String activityPromptPart) {}

  /** Define o par BPM e os recursos versionados que Dédalo pode executar. */
  record BpmContract(
      String processCode,
      String activityId,
      String promptResource,
      String schemaResource,
      String promptVersion,
      String successDecision) {}

  /** Representa os contadores reais cumulativos informados pelo Codex. */
  record TokenUsage(Long inputTokens, Long cachedInputTokens, Long outputTokens) {
    /** Indica se ao menos um contador foi efetivamente informado. */
    boolean informed() {
      return inputTokens != null || cachedInputTokens != null || outputTokens != null;
    }

    /** Representa execução sem medição disponível. */
    static TokenUsage empty() {
      return new TokenUsage(null, null, null);
    }
  }

  /** Preserva tokens mesmo quando a execução termina em falha. */
  private static final class BpmExecutionException extends IllegalStateException {
    private final TokenUsage usage;
    private final String promptSent;
    private final String agentPromptPart;
    private final String activityPromptPart;

    /** Cria a falha com a última medição conhecida. */
    private BpmExecutionException(
        String message,
        TokenUsage usage,
        String promptSent,
        String agentPromptPart,
        String activityPromptPart) {
      super(message);
      this.usage = usage;
      this.promptSent = promptSent;
      this.agentPromptPart = agentPromptPart;
      this.activityPromptPart = activityPromptPart;
    }

    /** Cria a falha preservando também a causa original. */
    private BpmExecutionException(
        String message,
        TokenUsage usage,
        String promptSent,
        String agentPromptPart,
        String activityPromptPart,
        Throwable cause) {
      super(message, cause);
      this.usage = usage;
      this.promptSent = promptSent;
      this.agentPromptPart = agentPromptPart;
      this.activityPromptPart = activityPromptPart;
    }

    /** Retorna a medição preservada para o callback. */
    private TokenUsage usage() {
      return usage;
    }

    /** Retorna o prompt exato preservado para o callback de falha. */
    private String promptSent() {
      return promptSent;
    }

    /** Retorna o núcleo de Dédalo preservado para o callback de falha. */
    private String agentPromptPart() {
      return agentPromptPart;
    }

    /** Retorna a missão da atividade preservada para o callback de falha. */
    private String activityPromptPart() {
      return activityPromptPart;
    }
  }
}
