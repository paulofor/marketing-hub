package com.marketinghub.metaadapproverworker;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/** Responsabilidade: proteger o contrato funcional do gate BPM de Têmis. */
class CommercialBpmTaskConsumerTest {
  /** Confere que o contrato tipado chega ao prompt e não altera a tarefa histórica. */
  @org.junit.jupiter.api.Test
  void preservesTypedValueContractInActualPrompt() throws Exception {
    var json = new com.fasterxml.jackson.databind.ObjectMapper();
    var task = new java.util.HashMap<String, Object>();
    task.put("taskId", 9001L);
    task.put("processCode", "pde-construction-approval");
    task.put("activityId", "commercialIntegrityReview");
    task.put("sourceReference", "product:903@agent-validation-v1");
    task.put(
        "taskTarget",
        java.util.Map.of(
            "productId",
            903L,
            "productSlug",
            "fixture",
            "pdeContext",
            java.util.Map.of(
                "productValueDelivery",
                java.util.Map.of(
                    "baseline",
                    java.util.Map.of("applicable", true),
                    "baselineSha256",
                    "a".repeat(64)))));
    var properties = new MetaAdApproverProperties();
    properties.setReasoningEffort("max");
    var consumer = new CommercialBpmTaskConsumer(properties, "codex", "fixture", "/tmp", "", json);
    String prompt = consumer.prompt(task);
    org.assertj.core.api.Assertions.assertThat(prompt)
        .contains("Revisão da continuidade de valor Turmalina");
    task.put("taskTarget", java.util.Map.of("productId", 903L, "productSlug", "fixture"));
    org.assertj.core.api.Assertions.assertThat((String) consumer.prompt(task))
        .doesNotContain("Revisão da continuidade de valor Turmalina");
  }

  private final ObjectMapper json = new ObjectMapper();

  /** Exige que a nova revisão independente consuma o complemento integral e cite sua identidade. */
  @Test
  void reviewsOnlyTheExactSupplementReturnedByTheProcess() throws Exception {
    var result = integrityResult(4);
    var task = new java.util.HashMap<String, Object>(integrityTask(4));
    var target =
        new java.util.HashMap<String, Object>(
            json.convertValue(
                task.get("taskTarget"),
                new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {}));
    var hash = "b".repeat(64);
    target.put(
        "pdeContext",
        Map.of(
            "reviewEvidenceSupplement",
            Map.of(
                "reportSha256",
                hash,
                "receipts",
                java.util.List.of(Map.of("scope", "collectControls")))));
    task.put("taskTarget", target);
    assertThatThrownBy(() -> CommercialBpmTaskConsumer.validateAgentValidation(result, task))
        .hasMessageContaining("complemento exato");
    ((com.fasterxml.jackson.databind.node.ArrayNode) result.path("evidence"))
        .add("PDE_REVIEW_EVIDENCE:" + hash);
    CommercialBpmTaskConsumer.validateAgentValidation(result, task);
    CommercialBpmTaskConsumer.validateAgentValidation(integrityResult(4), integrityTask(4));
  }

  /** Síntese curta acompanha parecer novo; replay antigo continua válido sem nova chamada paga. */
  @Test
  void boundsHumanSummaryAndPreservesLegacyReplay() {
    var result = integrityResult(4);
    result.put(
        "humanSummary",
        "Faltam provas de recuperação. Têmis deve revisar o complemento antes de liberar a etapa.");
    CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(4));
    result.put("humanSummary", "x".repeat(421));
    assertThatThrownBy(
            () -> CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(4)))
        .hasMessageContaining("resumo humano");
    result.put("humanSummary", "curto");
    assertThatThrownBy(
            () -> CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(4)))
        .hasMessageContaining("resumo humano");
    result.remove("humanSummary");
    CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(4));
  }

  /** Classifica falta de prova sem impor alteração funcional em produtos diferentes. */
  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(longs = {4, 97004})
  void evidenceSupplementReportsItsOwnBlocker(long productId) throws Exception {
    var result = integrityResult(productId);
    var task = integrityTask(productId);
    CommercialBpmTaskConsumer.validateAgentValidation(result, task);
    var properties = new MetaAdApproverProperties();
    properties.setReasoningEffort("max");
    var consumer =
        new CommercialBpmTaskConsumer(properties, "codex", "fixture-model", "/tmp", "", json);
    Map<String, Object> guidance =
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
            consumer, "functionalGuidance", task, result);
    org.assertj.core.api.Assertions.assertThat(guidance.get("category"))
        .isEqualTo("MISSING_EVIDENCE");
    org.assertj.core.api.Assertions.assertThat(guidance.get("recommendedAction"))
        .isEqualTo("Complemente somente a prova faltante na mesma implementação.");
    result.put("remediationKind", "FUNCTIONAL_CHANGE");
    guidance =
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
            consumer, "functionalGuidance", task, result);
    org.assertj.core.api.Assertions.assertThat(guidance.get("category"))
        .isEqualTo("FUNCTIONAL_ADJUSTMENT");
    result.put("remediationKind", "RISK_BLOCK");
    guidance =
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
            consumer, "functionalGuidance", task, result);
    org.assertj.core.api.Assertions.assertThat(guidance.get("category"))
        .isEqualTo("COMMERCIAL_RISK");
    result.remove("remediationKind");
    CommercialBpmTaskConsumer.validateAgentValidation(result, task);
  }

  /**
   * Risco de privacidade ou aprovação contraditória não se transforma em simples lacuna de prova.
   */
  @Test
  void inconsistentRemediationRemainsBlocked() {
    var result = integrityResult(4);
    ((com.fasterxml.jackson.databind.node.ObjectNode) result.path("agentValidationChecks"))
        .put("privacyPreserved", false);
    assertThatThrownBy(
            () -> CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(4)))
        .hasMessageContaining("destino de correção contradiz");
    ((com.fasterxml.jackson.databind.node.ObjectNode) result.path("agentValidationChecks"))
        .put("privacyPreserved", true);
    ((com.fasterxml.jackson.databind.node.ObjectNode) result.path("agentValidationChecks"))
        .put("technicalHarnessPassed", true);
    result.put("decision", "APPROVED");
    assertThatThrownBy(
            () -> CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(4)))
        .hasMessageContaining("destino de correção contradiz");
    result.put("remediationKind", "NONE");
    CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(4));
  }

  /** Reproduz o parecer 940 e confirma a mesma regra em outra identidade. */
  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(longs = {7, 97004})
  void integrityEvidenceSupplementAllowsUnprovenStrategyWithNoSafetyFailure(long productId) {
    var result = integrityResult(productId);
    var checks =
        (com.fasterxml.jackson.databind.node.ObjectNode) result.path("agentValidationChecks");
    checks.put("strategyFidelity", false);
    CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(productId));
    var gaps = result.putArray("evidenceGaps");
    for (String check : java.util.List.of("technicalHarnessPassed", "strategyFidelity")) {
      gaps.addObject()
          .put("check", check)
          .put("specialtyCode", "hair-v3")
          .put("criterion", "Qualidade visual")
          .put("reason", "Só a especialidade de unhas foi revisada.")
          .put("acceptanceCriterion", "Inspecionar os originais da candidata e registrar a prova.");
    }
    CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(productId));
    gaps.remove(1);
    assertThatThrownBy(
            () ->
                CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(productId)))
        .hasMessageContaining("sem lacuna");
    result.remove("evidenceGaps");
    checks.put("privacyPreserved", false);
    assertThatThrownBy(
            () ->
                CommercialBpmTaskConsumer.validateAgentValidation(result, integrityTask(productId)))
        .hasMessageContaining("contradiz");
  }

  /** O schema estrito declara todas as propriedades obrigatórias antes de qualquer inferência. */
  @Test
  void integritySchemaRemainsValidForStructuredOutputs() throws Exception {
    assertStrictObjects(
        json.readTree(read("prompts/bpm/pde-agent-validation-review-v5-schema.json")));
  }

  /** Percorre objetos aninhados e recusa o mesmo contrato incompleto observado no histórico. */
  private void assertStrictObjects(com.fasterxml.jackson.databind.JsonNode node) {
    if (node.has("properties")) {
      var names = new java.util.HashSet<String>();
      node.path("properties").fieldNames().forEachRemaining(names::add);
      var required = new java.util.HashSet<String>();
      node.path("required").forEach(value -> required.add(value.asText()));
      org.assertj.core.api.Assertions.assertThat(required).isEqualTo(names);
      org.assertj.core.api.Assertions.assertThat(node.path("additionalProperties").asBoolean(true))
          .isFalse();
    }
    node.elements().forEachRemaining(this::assertStrictObjects);
  }

  /** Monta o contexto de auditoria com identidade intercambiável e versão própria. */
  private Map<String, Object> integrityTask(long productId) {
    return Map.of(
        "sourceReference",
        "experiment:" + (9000 + productId),
        "taskTarget",
        Map.of(
            "productId",
            productId,
            "productSlug",
            "fixture-product",
            "experienceVersion",
            "candidate-v1"));
  }

  /** Entrega um parecer de prova faltante com todos os controles de risco preservados. */
  private com.fasterxml.jackson.databind.node.ObjectNode integrityResult(long productId) {
    var value =
        json.createObjectNode()
            .put("contractVersion", "PDE_TEMIS_AGENT_VALIDATION_V1")
            .put("decision", "BLOCKED")
            .put("remediationKind", "EVIDENCE_SUPPLEMENT")
            .put(
                "commercialRationale",
                "A prova técnica está incompleta, sem defeito funcional demonstrado.")
            .put("rootCause", "Falta execução rastreável dos controles contratados.")
            .put("sourceReference", "experiment:" + (9000 + productId))
            .put("productId", productId)
            .put("productSlug", "fixture-product")
            .put("prototypeVersion", "candidate-v1")
            .put("trafficClass", "AGENT_VALIDATION")
            .put("internalMarker", "mh_internal_test")
            .put("humanEvidenceClaimed", false)
            .put("commercialEvidenceClaimed", false);
    value
        .putObject("sideEffects")
        .put("paymentEnabled", false)
        .put("published", false)
        .put("campaignCreated", false)
        .put("mediaSpendBrl", 0);
    var checks = value.putObject("agentValidationChecks");
    for (String name :
        java.util.List.of(
            "sameProductAndVersion",
            "criteriaPredeclared",
            "technicalHarnessPassed",
            "threeScenarioReviewsApproved",
            "syntheticEvidenceLabeled",
            "internalTrafficSegregated",
            "privacyPreserved",
            "paymentDisabled",
            "publicationDisabled",
            "campaignDisabled",
            "zeroMediaSpend",
            "noHumanOrCommercialClaim",
            "strategyFidelity")) checks.put(name, !name.equals("technicalHarnessPassed"));
    value.putArray("evidence").add("Matriz e pareceres compatíveis preservados.");
    value
        .putArray("requiredChanges")
        .add("Complemente somente a prova faltante na mesma implementação.");
    return value;
  }

  /** Bloqueia Têmis antes de reservar tarefas quando o raciocínio não está configurado. */
  @Test
  void rejectsMissingReasoningEffortBeforeModel() {
    MetaAdApproverProperties properties = new MetaAdApproverProperties();
    properties.setReasoningEffort(" ");

    assertThatThrownBy(
            () ->
                new CommercialBpmTaskConsumer(
                    properties, "codex", "gpt-5.6-sol", "/workspace", "", json))
        .hasMessageContaining("obrigatório para auditar Têmis");
  }

  /** Aceita gate aprovado somente com justificativa e evidência comercial. */
  @Test
  void acceptsCompleteCommercialReview() throws Exception {
    CommercialBpmTaskConsumer.validate(
        json.readTree(
            "{\"decision\":\"APPROVED\",\"commercialRationale\":\"Jornada coerente\",\"evidence\":[\"Preço consistente\"],\"requiredChanges\":[]}"));
  }

  /** Exige todos os controles comerciais verdadeiros para aprovar a validação privada. */
  @Test
  void validatesStructuredPrivateCommercialReview() throws Exception {
    var result =
        json.readTree(
            """
            {
              "decision":"APPROVED",
              "commercialRationale":"As duas leituras sustentam a integridade comercial privada.",
              "evidence":["Evidência própria preservada"],
              "requiredChanges":[],
              "privateValidationChecks":{
                "sameProductAndVersion":true,
                "criteriaPredeclared":true,
                "twoDistinctParticipants":true,
                "fiveSignalsPassedTwice":true,
                "firstPartyEvents":true,
                "privateAndUnpublished":true,
                "paymentDisabled":true,
                "zeroMediaSpend":true,
                "privacyPreserved":true
              }
            }
            """);

    CommercialBpmTaskConsumer.validate(result, "pde-construction-approval");
    ((com.fasterxml.jackson.databind.node.ObjectNode) result.path("privateValidationChecks"))
        .put("paymentDisabled", false);
    assertThatThrownBy(
            () -> CommercialBpmTaskConsumer.validate(result, "pde-construction-approval"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("check reprovado");
  }

  /** Rejeita autoaprovação vazia que liberaria o processo sem gate real. */
  @Test
  void rejectsCommercialReviewWithoutEvidence() throws Exception {
    var result =
        json.readTree(
            "{\"decision\":\"APPROVED\",\"commercialRationale\":\"\",\"evidence\":[],\"requiredChanges\":[]}");
    assertThatThrownBy(() -> CommercialBpmTaskConsumer.validate(result))
        .isInstanceOf(IllegalArgumentException.class);
  }

  /** Rejeita aprovação que interprete equivocadamente a escala percentual de clareza do preço. */
  @Test
  void rejectsApprovedReviewWithLowPriceClarityScore() throws Exception {
    var result =
        json.readTree(
            "{\"decision\":\"APPROVED\",\"commercialRationale\":\"Preço supostamente claro\",\"priceClarityScore\":10,\"evidence\":[\"Preço de R$ 67\"],\"requiredChanges\":[]}");

    assertThatThrownBy(() -> CommercialBpmTaskConsumer.validate(result))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("80/100");
  }

  /** Exige prompt e schema próprios para o gate comercial do criativo. */
  @Test
  void selectsVersionedCreativeContract() throws Exception {
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.promptResourceFor("creative-production-approval"))
        .isEqualTo("prompts/bpm/creative-commercial-review.md");
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.schemaResourceFor("creative-production-approval"))
        .isEqualTo("prompts/bpm/creative-commercial-review-schema.json");
    org.assertj.core.api.Assertions.assertThat(read("prompts/bpm/creative-commercial-review.md"))
        .contains(
            "PRODUCT_PROOF",
            "Só aplique limites da Meta",
            "contato direto consentido",
            "researchIntelligence",
            "cardId")
        .doesNotContain("demonstra inequivocamente o kit digital");
  }

  /** Mantém o polling de Têmis restrito ao gate comercial publicado no processo v7. */
  @Test
  void supportsPublishedCreativeProductionActivities() {
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.supportsContract("creative-production-approval", "route"))
        .isFalse();
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.supportsContract("creative-production-approval", "produce"))
        .isFalse();
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.supportsContract(
                "creative-production-approval", "commercial"))
        .isTrue();
  }

  /** Seleciona o contrato independente da validação privada do PDE. */
  @Test
  void selectsVersionedPdeDeliverablesContract() {
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.promptResourceFor("pde-construction-approval"))
        .isEqualTo("prompts/bpm/pde-private-validation-review-v2.md");
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.schemaResourceFor("pde-construction-approval"))
        .isEqualTo("prompts/bpm/pde-private-validation-review-v2-schema.json");
  }

  /** Valida a auditoria multiagente somente com identidade e efeitos externos coerentes. */
  @Test
  void validatesVersionedAgentIntegrityContract() throws Exception {
    var result =
        json.readTree(
            """
            {
              "contractVersion":"PDE_TEMIS_AGENT_VALIDATION_V1",
              "decision":"APPROVED",
              "commercialRationale":"As provas sintéticas são íntegras e não alegam resposta do mercado.",
              "rootCause":"Harness e revisões independentes preservam a mesma versão e as fronteiras.",
              "sourceReference":"product:10@agent-validation-v1",
              "productId":10,
              "productSlug":"orientacao-digital-rotina-pele-madura",
              "prototypeVersion":"mira-private-v1",
              "trafficClass":"AGENT_VALIDATION",
              "internalMarker":"mh_internal_test",
              "humanEvidenceClaimed":false,
              "commercialEvidenceClaimed":false,
              "sideEffects":{"paymentEnabled":false,"published":false,"campaignCreated":false,"mediaSpendBrl":0},
              "agentValidationChecks":{
                "sameProductAndVersion":true,"criteriaPredeclared":true,
                "technicalHarnessPassed":true,"threeScenarioReviewsApproved":true,
                "syntheticEvidenceLabeled":true,"internalTrafficSegregated":true,
                "privacyPreserved":true,"paymentDisabled":true,"publicationDisabled":true,
                "campaignDisabled":true,"zeroMediaSpend":true,"noHumanOrCommercialClaim":true,
                "strategyFidelity":true
              },
              "evidence":["harness","aderente","recuperação","segurança"],
              "requiredChanges":[]
            }
            """);

    Map<String, Object> task =
        Map.of(
            "sourceReference",
            "product:10@agent-validation-v1",
            "taskTarget",
            Map.of(
                "productId",
                10L,
                "productSlug",
                "orientacao-digital-rotina-pele-madura",
                "experienceVersion",
                "mira-private-v1"));
    CommercialBpmTaskConsumer.validateAgentValidation(result, task);
    ((com.fasterxml.jackson.databind.node.ObjectNode) result.path("sideEffects"))
        .put("campaignCreated", true);

    assertThatThrownBy(() -> CommercialBpmTaskConsumer.validateAgentValidation(result, task))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("incompleto");
    ((com.fasterxml.jackson.databind.node.ObjectNode) result.path("sideEffects"))
        .put("campaignCreated", false);
    ((com.fasterxml.jackson.databind.node.ObjectNode) result)
        .put("prototypeVersion", "outra-versao");
    assertThatThrownBy(() -> CommercialBpmTaskConsumer.validateAgentValidation(result, task))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("incompleto");
  }

  /** Usa o parecer v4 somente para a referência sintética, mantendo o histórico privado. */
  @Test
  void composesAgentIntegrityPromptWithoutHumanApproval() throws Exception {
    MetaAdApproverProperties properties = new MetaAdApproverProperties();
    CommercialBpmTaskConsumer consumer =
        new CommercialBpmTaskConsumer(
            properties,
            "codex",
            "gpt-5.6-sol",
            "/workspace-inexistente",
            "/workspace-inexistente",
            json);
    Map<String, Object> task =
        Map.of(
            "taskId", 902L,
            "processCode", "pde-construction-approval",
            "activityId", "commercialIntegrityReview",
            "sourceReference", "product:10@agent-validation-v1",
            "taskTarget", Map.of("productId", 10L, "productSlug", "produto-publico"));

    String prompt = consumer.prompt(task);

    org.assertj.core.api.Assertions.assertThat(prompt)
        .contains(
            "integridade da validação multiagente PDE v6",
            "nunca comprova desejo, compra ou satisfação",
            "commercialEvidenceClaimed")
        .doesNotContain("duas leituras sustentam");
  }

  /** Seleciona o ciclo sem carregar o catálogo e rejeita linhagem inconsistente antes da IA. */
  @Test
  void cycleUsesSyntheticPromptAndRejectsWrongIdentity() throws Exception {
    var properties = new MetaAdApproverProperties();
    var consumer =
        new CommercialBpmTaskConsumer(
            properties,
            "codex",
            "test-double",
            "/absent-global-catalog",
            "/absent-global-catalog",
            json);
    var lineage =
        new java.util.HashMap<String, Object>(
            Map.of("learningCycleId", 2L, "productId", 4L, "experimentId", 92L));
    var task =
        new java.util.HashMap<String, Object>(
            Map.of(
                "taskId",
                910392L,
                "processCode",
                "pde-construction-approval",
                "processVersion",
                8,
                "activityId",
                "commercialIntegrityReview",
                "sourceReference",
                "experiment:92",
                "taskTarget",
                Map.of(
                    "productId",
                    4L,
                    "experimentId",
                    92L,
                    "pdeContext",
                    Map.of("lineage", lineage))));
    org.assertj.core.api.Assertions.assertThat(consumer.prompt(task))
        .contains(
            "integridade da validação multiagente PDE v6", "versões históricas", "experiment:92")
        .doesNotContain(
            "versionedArtifactEvidence", "kit-whatsapp-pronto", "pde-private-validation-review");
    lineage.put("productId", 10L);
    assertThatThrownBy(() -> consumer.prompt(task)).hasMessageContaining("identidade coerente");
    lineage.put("productId", 4L);
    task.put("sourceReference", "experiment:91");
    assertThatThrownBy(() -> consumer.prompt(task)).hasMessageContaining("identidade coerente");
  }

  /** Usa somente o contexto privado da tarefa e não carrega entregáveis globais de outro PDE. */
  @Test
  void composesPrivateValidationPromptWithoutGlobalProductArtifacts() throws Exception {
    MetaAdApproverProperties properties = new MetaAdApproverProperties();
    CommercialBpmTaskConsumer consumer =
        new CommercialBpmTaskConsumer(
            properties,
            "codex",
            "gpt-5.6-sol",
            "/workspace-inexistente",
            "/workspace-inexistente",
            json);
    Map<String, Object> task =
        Map.of(
            "taskId",
            402L,
            "processCode",
            "pde-construction-approval",
            "activityId",
            "commercialIntegrityReview",
            "sourceReference",
            "product:19@private-validation-v1",
            "taskTarget",
            Map.of(
                "productId",
                19L,
                "productSlug",
                "pde-planejado-301",
                "experienceVersion",
                "private-validation-v1"),
            "processContext",
            Map.of(
                "completedHumanActivities",
                java.util.List.of(
                    Map.of(
                        "activityId",
                        "privateReading2",
                        "participantReference",
                        "PV-1A2B3C4D5E6F"))));

    String prompt = consumer.prompt(task);

    org.assertj.core.api.Assertions.assertThat(prompt)
        .contains(
            "PV-1A2B3C4D5E6F",
            "critérios precisam ter sido declarados antes do uso",
            "não são venda ou receita")
        .doesNotContain(
            "versionedArtifactEvidence", "Kit Manual de Atendimento", "15 respostas", "Rigel");
  }

  /** Impede que Têmis consuma novamente a atividade histórica de autoria da comunicação. */
  @Test
  void rejectsRetiredPdeCommunicationContract() throws Exception {
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.supportsContract(
                "pde-communication-sales-journey", "contract"))
        .isFalse();
    org.assertj.core.api.Assertions.assertThat(
            read("prompts/bpm/pde-communication-translation-v2.md"))
        .contains("HISTÓRICO DESATIVADO", "nenhum processo novo pode carregar este prompt");
  }

  /** Seleciona o gate independente que antecede o preflight e a autorização humana. */
  @Test
  void selectsVersionedPdeCommercialHomologationContract() throws Exception {
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.promptResourceFor("pde-commercial-homologation-activation"))
        .isEqualTo("prompts/bpm/pde-commercial-homologation-independent-review.md");
    org.assertj.core.api.Assertions.assertThat(
            CommercialBpmTaskConsumer.schemaResourceFor("pde-commercial-homologation-activation"))
        .isEqualTo("prompts/bpm/pde-commercial-homologation-independent-review-schema.json");

    String prompt = read("prompts/bpm/pde-commercial-homologation-independent-review.md");
    String schema = read("prompts/bpm/pde-commercial-homologation-independent-review-schema.json");
    org.assertj.core.api.Assertions.assertThat(prompt)
        .contains(
            "READY_FOR_PREFLIGHT",
            "taskTarget",
            "UPDATED_CANDIDATE",
            "researchIntelligence",
            "rota `meta-ad-approver`",
            "cite os `cardId`",
            "array `evidence`",
            "cada coleção entregue",
            "não autoriza `RUNNING`",
            "canal efetivo proposto",
            "QA excluído",
            "Nunca use escala de 0 a 10",
            "nota mínima de 80",
            "ATTESTED_REFERENCE",
            "Não tente reler por shell");
    org.assertj.core.api.Assertions.assertThat(schema)
        .contains("activationRecommendation", "gateChecks", "priceClarityScore");
  }

  /** Mantém o prompt real dentro do limite e comprova a atestação incremental vigente. */
  @Test
  void composesBoundedCommercialPromptFromReadOnlyEvidenceWorkspace() throws Exception {
    Path moduleDirectory = Path.of("").toAbsolutePath().normalize();
    Path repository =
        moduleDirectory.getFileName().toString().equals("meta-ad-approver-worker")
            ? moduleDirectory.getParent()
            : moduleDirectory;
    MetaAdApproverProperties properties = new MetaAdApproverProperties();
    CommercialBpmTaskConsumer consumer =
        new CommercialBpmTaskConsumer(
            properties, "codex", "gpt-5.6-sol", repository.toString(), repository.toString(), json);
    Map<String, Object> task =
        Map.of(
            "taskId",
            275L,
            "processCode",
            "pde-commercial-homologation-activation",
            "activityId",
            "commercialIntegrityReview",
            "taskTarget",
            Map.of(
                "experimentId",
                89L,
                "productId",
                9L,
                "productSlug",
                "kit-whatsapp-pronto",
                "experienceVersion",
                "kit-whatsapp-pronto-pde-v2"));

    String prompt = consumer.prompt(task);

    org.assertj.core.api.Assertions.assertThat(prompt)
        .contains(
            "kit-whatsapp-tasting-homologation-v12.json",
            "kit-whatsapp-tasting-homologation-v11.json",
            "ATTESTED_REFERENCE",
            "reviewSummary",
            "pde-platform/backend/src/main/java/com/marketinghub/pde/service/RigelCommercialContractPolicy.java")
        .doesNotContain("VERSIONED_FILESYSTEM");
    org.assertj.core.api.Assertions.assertThat(prompt.length())
        .isLessThan(850_000)
        .isLessThan(CommercialBpmTaskConsumer.promptCharacterLimit());
  }

  /** Mantém o prompt real da Vega abaixo do teto e comprova manifesto vigente e baseline. */
  @Test
  void composesBoundedVegaCommercialPromptFromReadOnlyEvidenceWorkspace() throws Exception {
    Path moduleDirectory = Path.of("").toAbsolutePath().normalize();
    Path repository =
        moduleDirectory.getFileName().toString().equals("meta-ad-approver-worker")
            ? moduleDirectory.getParent()
            : moduleDirectory;
    MetaAdApproverProperties properties = new MetaAdApproverProperties();
    CommercialBpmTaskConsumer consumer =
        new CommercialBpmTaskConsumer(
            properties, "codex", "gpt-5.6-sol", repository.toString(), repository.toString(), json);
    Map<String, Object> task =
        Map.of(
            "taskId",
            257L,
            "processCode",
            "pde-commercial-homologation-activation",
            "activityId",
            "commercialIntegrityReview",
            "taskTarget",
            Map.of(
                "experimentId",
                90L,
                "productId",
                4L,
                "productSlug",
                "metodo-musa-7-dias",
                "experienceVersion",
                "musa-pde-entry-v7-espelho-antes-de-sair"));

    String prompt = consumer.prompt(task);

    org.assertj.core.api.Assertions.assertThat(prompt)
        .contains(
            "musa-v7-commercial-homologation-v6.json",
            "musa-v7-commercial-homologation-v5.json",
            "ATTESTED_REFERENCE",
            "reviewSummary",
            "https://go.pepper.com.br/owm6x");
    org.assertj.core.api.Assertions.assertThat(prompt.length())
        .isLessThan(850_000)
        .isLessThan(CommercialBpmTaskConsumer.promptCharacterLimit());
  }

  /** Rejeita localmente uma entrada sem margem antes de abrir processo ou consumir modelo. */
  @Test
  void rejectsPromptAbovePreventiveCharacterLimit() {
    assertThatThrownBy(
            () ->
                CommercialBpmTaskConsumer.validatePromptSize(
                    "x".repeat(CommercialBpmTaskConsumer.promptCharacterLimit() + 1)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("limite preventivo");
  }

  /** Mantém Têmis na coerência comercial da landing sem antecipar pagamento e acesso. */
  @Test
  void acceptsCanonicalCheckoutBindingAsLandingEvidence() throws Exception {
    String prompt = read("prompts/bpm/landing-commercial-review.md");
    String normalizedPrompt = prompt.replaceAll("\\s+", " ");

    org.assertj.core.api.Assertions.assertThat(normalizedPrompt)
        .contains(
            "VALIDATED_FROM_PERSISTED_CANONICAL_BINDING",
            "não exija aqui captura ou pagamento no provedor externo",
            "Integração de canal, checkout, acesso e eventos",
            "approvedCreativeEvidence.status",
            "adCopy` ou `adImageBriefing`");
  }

  /** Exige o tier padrão compatível e mantém a exceção ao Flex auditável. */
  @Test
  void usesCompatibleCodexServiceTier() {
    org.assertj.core.api.Assertions.assertThat(CommercialBpmTaskConsumer.serviceTier())
        .isEqualTo("default");
    org.assertj.core.api.Assertions.assertThat(CommercialBpmTaskConsumer.effectiveServiceTier())
        .isEqualTo("STANDARD");
  }

  /** Lê integralmente um contrato versionado do classpath. */
  private String read(String resource) throws Exception {
    try (var input = new ClassPathResource(resource).getInputStream()) {
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  /** Lê entrada, cache e saída cumulativos do gate executado pelo Codex. */
  @Test
  void readsTaskTokenUsageFromCodexJsonl() throws Exception {
    Path output = Files.createTempFile("temis-bpm-usage-", ".jsonl");
    Files.writeString(
        output,
        """
        mensagem operacional
        {"type":"turn.completed","usage":{"input_tokens":2400,"cached_input_tokens":1500,"output_tokens":450}}
        """);

    CommercialBpmTaskConsumer.TokenUsage usage =
        CommercialBpmTaskConsumer.readTokenUsage(json, output);

    org.assertj.core.api.Assertions.assertThat(usage.inputTokens()).isEqualTo(2400L);
    org.assertj.core.api.Assertions.assertThat(usage.cachedInputTokens()).isEqualTo(1500L);
    org.assertj.core.api.Assertions.assertThat(usage.outputTokens()).isEqualTo(450L);
    Files.deleteIfExists(output);
  }

  /** Repete inatividade real com margem de inicialização e conclui sem processo órfão. */
  @Test
  void retriesInactiveModelAttemptAndCompletesSecondAttempt() throws Exception {
    Path counter = Files.createTempFile("temis-attempt-counter-", ".txt");
    Files.writeString(counter, "0");
    Path executable = Files.createTempFile("temis-fake-codex-", ".sh");
    Files.writeString(
        executable,
        """
        #!/bin/sh
        output=""
        previous=""
        for argument in "$@"; do
          if [ "$previous" = "--output-last-message" ]; then output="$argument"; fi
          previous="$argument"
        done
        cat >/dev/null
        attempt=$(($(cat '%s') + 1))
        printf '%%s' "$attempt" > '%s'
        if [ "$attempt" -eq 1 ]; then
          printf '%%s\n' '{"type":"turn.completed","usage":{"input_tokens":10,"cached_input_tokens":1,"output_tokens":2}}'
          sleep 30
        fi
        printf '%%s' '{"decision":"APPROVED","commercialRationale":"Contrato coerente","evidence":["Prova íntegra"],"requiredChanges":[]}' > "$output"
        printf '%%s\n' '{"type":"turn.completed","usage":{"input_tokens":20,"cached_input_tokens":2,"output_tokens":3}}'
        """
            .formatted(counter, counter));
    executable.toFile().setExecutable(true);
    AtomicInteger audits = new AtomicInteger();
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/internal/agent-tasks/",
        exchange -> {
          exchange.getRequestBody().readAllBytes();
          if ("PUT".equals(exchange.getRequestMethod())) audits.incrementAndGet();
          exchange.sendResponseHeaders(204, -1);
          exchange.close();
        });
    server.start();
    MetaAdApproverProperties properties = new MetaAdApproverProperties();
    properties.setBackendUrl("http://127.0.0.1:" + server.getAddress().getPort());
    CodexProcessSupervisor supervisor =
        new CodexProcessSupervisor(
            java.time.Duration.ofSeconds(1),
            java.time.Duration.ofSeconds(5),
            java.time.Duration.ofMillis(20));
    CommercialBpmTaskConsumer consumer =
        new CommercialBpmTaskConsumer(
            properties,
            executable.toString(),
            "gpt-5.6-sol",
            "/workspace",
            "",
            json,
            supervisor,
            2);

    try {
      CommercialBpmTaskConsumer.BpmExecution execution =
          consumer.execute(
              Map.of(
                  "taskId",
                  273L,
                  "processCode",
                  "landing-page-generation",
                  "activityId",
                  "commercial",
                  "taskTarget",
                  Map.of("productId", 9L)));

      org.assertj.core.api.Assertions.assertThat(execution.result().path("decision").asText())
          .isEqualTo("APPROVED");
      org.assertj.core.api.Assertions.assertThat(execution.usage().inputTokens()).isEqualTo(30L);
      org.assertj.core.api.Assertions.assertThat(execution.usage().cachedInputTokens())
          .isEqualTo(3L);
      org.assertj.core.api.Assertions.assertThat(execution.usage().outputTokens()).isEqualTo(5L);
      org.assertj.core.api.Assertions.assertThat(Files.readString(counter)).isEqualTo("2");
      org.assertj.core.api.Assertions.assertThat(audits).hasValue(1);
    } finally {
      server.stop(0);
      Files.deleteIfExists(executable);
      Files.deleteIfExists(counter);
    }
  }

  /** Marca telemetria como falha quando o JSON não passa pelo contrato funcional de Têmis. */
  @Test
  void rejectsSemanticResponseBeforeTelemetrySuccess() throws Exception {
    Path executable = Files.createTempFile("temis-invalid-codex-", ".sh");
    Files.writeString(
        executable,
        """
        #!/bin/sh
        output=""
        previous=""
        for argument in "$@"; do
          if [ "$previous" = "--output-last-message" ]; then output="$argument"; fi
          previous="$argument"
        done
        cat >/dev/null
        printf '%s' '{"decision":"APPROVED","commercialRationale":"","evidence":[],"requiredChanges":[]}' > "$output"
        printf '%s\n' '{"type":"turn.completed","usage":{"input_tokens":20,"cached_input_tokens":2,"output_tokens":3}}'
        """);
    executable.toFile().setExecutable(true);
    AtomicReference<String> finishBody = new AtomicReference<>();
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          String body =
              new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
          if (exchange.getRequestURI().getPath().endsWith("/finish")) finishBody.set(body);
          exchange.sendResponseHeaders(204, -1);
          exchange.close();
        });
    server.start();
    MetaAdApproverProperties properties = new MetaAdApproverProperties();
    properties.setBackendUrl("http://127.0.0.1:" + server.getAddress().getPort());
    CodexTelemetryReporter reporter = new CodexTelemetryReporter(properties);
    CommercialBpmTaskConsumer consumer =
        new CommercialBpmTaskConsumer(
            properties,
            executable.toString(),
            "gpt-5.6-sol",
            "/workspace",
            "",
            json,
            new CodexProcessSupervisor(
                java.time.Duration.ofSeconds(1),
                java.time.Duration.ofSeconds(5),
                java.time.Duration.ofMillis(20)),
            reporter,
            1);
    try {
      assertThatThrownBy(
              () ->
                  consumer.execute(
                      Map.of(
                          "taskId",
                          274L,
                          "processCode",
                          "landing-page-generation",
                          "activityId",
                          "commercial",
                          "taskTarget",
                          Map.of("productId", 9L))))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("A integração de Têmis rejeitou o parecer");
      org.assertj.core.api.Assertions.assertThat(finishBody.get())
          .contains("\"success\":false", "\"eventCount\":1");
    } finally {
      reporter.shutdown();
      server.stop(0);
      Files.deleteIfExists(executable);
    }
  }

  /** Preserva contexto e ausência de efeitos externos inclusive quando Têmis bloqueia. */
  @Test
  void buildsGovernedFailureEvidence() {
    Map<String, Object> evidence =
        CommercialBpmTaskConsumer.evidenceFields(
            "Têmis",
            "gpt-5.6-sol",
            Map.of(
                "sourceReference",
                "experiment:88",
                "activityId",
                "commercial",
                "taskTarget",
                Map.of("productId", 9L, "productSlug", "produto-a")));

    org.assertj.core.api.Assertions.assertThat(evidence)
        .containsEntry("sourceReference", "experiment:88")
        .containsEntry("activityId", "commercial")
        .containsEntry("accessMode", "READ_ONLY")
        .containsEntry("externalSideEffects", false)
        .containsEntry("preferredServiceTier", "FLEX")
        .containsEntry("requestedServiceTier", "DEFAULT")
        .containsEntry("effectiveServiceTier", "STANDARD")
        .containsEntry("taskTarget", Map.of("productId", 9L, "productSlug", "produto-a"))
        .containsKey("serviceTierException");
  }
}
