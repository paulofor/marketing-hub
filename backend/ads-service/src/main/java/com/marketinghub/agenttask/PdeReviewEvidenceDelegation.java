package com.marketinghub.agenttask;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Responsabilidade: encaminhar lacunas do parecer PDE às mesas que podem comprová-las. */
final class PdeReviewEvidenceDelegation {
  /** Impede instanciar a política de encaminhamento. */
  private PdeReviewEvidenceDelegation() {}

  /** Vincula as tarefas ao parecer original, preservando o gate e as provas aceitas. */
  static AgentTaskBlockerGuidanceRequest route(
      AgentTask review,
      JsonNode result,
      AgentTaskBlockerGuidanceRequest guidance,
      Function<CreateAgentTaskByAgentRequest, AgentTaskResponse> delegate) {
    if (guidance == null
        || !"MISSING_EVIDENCE".equals(guidance.category())
        || review.getProcessDefinition() == null
        || !"pde-construction-approval".equals(review.getProcessDefinition().getProcessCode())
        || !"meta-ad-approver".equals(review.getAssignedAgent().getAgentKey())
        || !"commercialIntegrityReview".equals(review.getProcessActivityId())
        || !"PDE_TEMIS_AGENT_VALIDATION_V1".equals(result.path("contractVersion").asText())
        || !"BLOCKED".equals(result.path("decision").asText())
        || !"EVIDENCE_SUPPLEMENT".equals(result.path("remediationKind").asText())
        || !review.getSourceReference().equals(result.path("sourceReference").asText())
        || result.path("prototypeVersion").asText().isBlank()) return guidance;

    Map<String, List<String>> gapsByOwner = new LinkedHashMap<>();
    for (JsonNode gap : result.path("evidenceGaps")) {
      String agent =
          switch (gap.path("check").asText()) {
            case "technicalHarnessPassed" -> "landing-generator";
            case "strategyFidelity" -> "customer-agent";
            default -> null;
          };
      if (agent == null) return guidance;
      gapsByOwner.computeIfAbsent(agent, key -> new ArrayList<>()).add(describe(gap));
    }
    if (gapsByOwner.isEmpty()) return guidance;

    List<AgentTaskHelpLinkRequest> links = new ArrayList<>();
    List<String> assignments = new ArrayList<>();
    gapsByOwner.forEach(
        (agent, gaps) -> {
          String owner = "landing-generator".equals(agent) ? "Dédalo" : "Psique";
          var task =
              delegate.apply(
                  new CreateAgentTaskByAgentRequest(
                      "meta-ad-approver",
                      agent,
                      "Complementar provas da revisão #" + review.getId(),
                      "Parecer #"
                          + review.getId()
                          + " · "
                          + review.getSourceReference()
                          + " · candidata "
                          + result.path("prototypeVersion").asText()
                          + ". Preserve as provas aceitas. Registre a evidência executada para cada item, com versão, especialidade e referência imutável.\n\n"
                          + String.join("\n\n", gaps)
                          + "\n\nTêmis reavalia de forma independente após o complemento.",
                      "NORMAL",
                      "pde-review-evidence:" + review.getId(),
                      null,
                      null,
                      true,
                      "Complemento de prova da revisão independente, sem repetir atividade aceita."));
          String label = owner + " · tarefa #" + task.id();
          assignments.add(label + " — " + String.join(" ", gaps));
          links.add(new AgentTaskHelpLinkRequest(label, "/agents/" + task.assignedAgentId()));
        });
    links.addAll(guidance.helpLinks());
    String summary = guidance.recommendedAction() + " " + String.join(" ", assignments);
    if (summary.length() > 8000) {
      summary =
          guidance.recommendedAction()
              + " "
              + String.join(
                  " · ",
                  links.stream()
                      .limit(gapsByOwner.size())
                      .map(AgentTaskHelpLinkRequest::label)
                      .toList())
              + ". Os critérios e as provas exigidas estão nas tarefas.";
    }
    return new AgentTaskBlockerGuidanceRequest(guidance.category(), summary, List.copyOf(links));
  }

  /** Reconstrói as lacunas históricas do kit por escopo persistido, sem editar o parecer. */
  static com.fasterxml.jackson.databind.node.ObjectNode recoverLegacyKitReport(
      JsonNode result, JsonNode technical, java.util.Set<String> reviewedSpecialties) {
    JsonNode checks = result.path("agentValidationChecks");
    if (!"PDE_TEMIS_AGENT_VALIDATION_V1".equals(result.path("contractVersion").asText())
        || !"BLOCKED".equals(result.path("decision").asText())
        || !"EVIDENCE_SUPPLEMENT".equals(result.path("remediationKind").asText())
        || result.has("evidenceGaps")
        || result.path("humanEvidenceClaimed").asBoolean(true)
        || result.path("commercialEvidenceClaimed").asBoolean(true)
        || !checks.isObject()
        || checks.size() != 13
        || !List.of(
                "sameProductAndVersion",
                "criteriaPredeclared",
                "threeScenarioReviewsApproved",
                "syntheticEvidenceLabeled",
                "internalTrafficSegregated",
                "privacyPreserved",
                "paymentDisabled",
                "publicationDisabled",
                "campaignDisabled",
                "zeroMediaSpend",
                "noHumanOrCommercialClaim")
            .stream()
            .allMatch(check -> checks.path(check).isBoolean() && checks.path(check).asBoolean())
        || !"PDE_PRIVATE_KIT_FIXTURES_V1".equals(technical.path("fixtureContract").asText())
        || !technical.path("sourceReference").equals(result.path("sourceReference"))
        || !technical.path("prototypeVersion").equals(result.path("prototypeVersion"))
        || !technical.path("productId").equals(result.path("productId"))) return null;

    var recovered = (com.fasterxml.jackson.databind.node.ObjectNode) result.deepCopy();
    var gaps = recovered.putArray("evidenceGaps");
    if (checks.path("technicalHarnessPassed").isBoolean()
        && !checks.path("technicalHarnessPassed").asBoolean()) {
      addGap(
          gaps,
          "technicalHarnessPassed",
          "ALL",
          "Limites de uso e acesso",
          "A matriz básica passou. A revisão registrou controles de uso e acesso sem resultados específicos.",
          "Entregar testes e resultados dos limites contratados, concorrência, idempotência, inventário, isolamento, expiração e revogação com versão e hash.");
      addGap(
          gaps,
          "technicalHarnessPassed",
          "ALL",
          "Encerramento e recuperação",
          "A prova agregada não registra toda a transição de recuperação e o salvamento.",
          "Vincular estado persistido, mensagem real, identidade do pacote e confirmação de salvamento à versão e aos cenários aplicáveis.");
    }
    if (checks.path("strategyFidelity").isBoolean()
        && !checks.path("strategyFidelity").asBoolean()) {
      var specialties =
          com.marketinghub.pde.kit.privateprototype.v1.service.KitSpecialties.profiles(
              technical.path("profileCode").asText());
      for (var specialty : specialties) {
        if (reviewedSpecialties.contains(specialty.code())) continue;
        addGap(
            gaps,
            "strategyFidelity",
            specialty.code(),
            "Qualidade visual — " + specialty.label(),
            "Os pareceres aceitos inspecionaram outras superfícies. O pacote registrado não comprova sua qualidade visual.",
            "Psique inspeciona originais e leitura móvel da versão aceita, vincula capturas e hashes e comprova nota mínima 4/5 em acabamento, legibilidade e valor percebido.");
      }
      if (specialties.isEmpty()
          || specialties.stream().allMatch(s -> reviewedSpecialties.contains(s.code())))
        return null;
    }
    return gaps.isEmpty() ? null : recovered;
  }

  /** Acrescenta uma pendência recuperável no mesmo formato usado pelos pareceres novos. */
  private static void addGap(
      com.fasterxml.jackson.databind.node.ArrayNode gaps,
      String check,
      String specialty,
      String criterion,
      String reason,
      String acceptance) {
    gaps.addObject()
        .put("check", check)
        .put("specialtyCode", specialty)
        .put("criterion", criterion)
        .put("reason", reason)
        .put("acceptanceCriterion", acceptance);
  }

  /** Apresenta a lacuna com o escopo e a prova que o responsável precisa entregar. */
  private static String describe(JsonNode gap) {
    String specialty = gap.path("specialtyCode").asText();
    return ("ALL".equals(specialty) ? "Controle transversal" : specialty)
        + " · "
        + gap.path("criterion").asText()
        + ". "
        + gap.path("reason").asText()
        + " Aceite: "
        + gap.path("acceptanceCriterion").asText();
  }
}
