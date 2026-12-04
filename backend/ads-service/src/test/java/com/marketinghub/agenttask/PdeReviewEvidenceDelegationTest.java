package com.marketinghub.agenttask;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.marketinghub.agent.Agent;
import com.marketinghub.businessprocess.BusinessProcessDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Responsabilidade: proteger a passagem de lacunas para Dédalo e Psique sem liberar o gate. */
class PdeReviewEvidenceDelegationTest {
  private final ObjectMapper json = new ObjectMapper();

  /** Confere as lacunas da #940, isolamento de outra execução e preservação do parecer original. */
  @ParameterizedTest
  @ValueSource(longs = {7L, 97004L})
  void routesPreservedEvidenceGapsWithoutApproval(long productId) {
    long taskId = productId == 7 ? 940 : 97005;
    String reference = productId == 7 ? "experiment:113" : "experiment:97006";
    String version = productId == 7 ? "capella-beleza-v4" : "outra-candidata-v1";
    var result = historicalVerdict(productId, reference, version);
    var original = result.deepCopy();
    var technical =
        json.createObjectNode()
            .put("fixtureContract", "PDE_PRIVATE_KIT_FIXTURES_V1")
            .put("productId", productId)
            .put("sourceReference", reference)
            .put("prototypeVersion", version)
            .put("profileCode", "beauty-v3");
    var recovered =
        PdeReviewEvidenceDelegation.recoverLegacyKitReport(result, technical, Set.of("nails-v3"));
    assertThat(recovered).isNotNull();
    assertThat(recovered.path("evidenceGaps")).hasSize(7);
    assertThat(result).isEqualTo(original);
    assertThat(recovered.path("decision").asText()).isEqualTo("BLOCKED");

    var requests = new ArrayList<CreateAgentTaskByAgentRequest>();
    var review = review(taskId, reference);
    var guidance =
        new AgentTaskBlockerGuidanceRequest(
            "MISSING_EVIDENCE",
            "Aguardando complemento.",
            List.of(new AgentTaskHelpLinkRequest("Tarefas", "/agent-tasks")));
    var routed =
        PdeReviewEvidenceDelegation.route(
            review,
            recovered,
            guidance,
            request -> {
              requests.add(request);
              var response = mock(AgentTaskResponse.class);
              when(response.id()).thenReturn(taskId + requests.size());
              when(response.assignedAgentId()).thenReturn((long) requests.size());
              return response;
            });
    assertThat(requests)
        .extracting(CreateAgentTaskByAgentRequest::assignedAgentKey)
        .containsExactly("landing-generator", "customer-agent");
    assertThat(requests)
        .allSatisfy(
            request ->
                assertThat(request.sourceReference()).isEqualTo("pde-review-evidence:" + taskId));
    assertThat(requests.get(0).description()).contains(version, "Limites de uso", "Encerramento");
    assertThat(requests.get(1).description())
        .contains(version, "barber-v3", "hair-v3", "makeup-v3", "brows-v3", "aesthetics-v3", "4/5")
        .doesNotContain("nails-v3");
    assertThat(routed.recommendedAction()).contains("Dédalo · tarefa #", "Psique · tarefa #");
    assertThat(routed.category()).isEqualTo("MISSING_EVIDENCE");

    technical.put("prototypeVersion", "versao-incompativel");
    assertThat(PdeReviewEvidenceDelegation.recoverLegacyKitReport(result, technical, Set.of()))
        .isNull();
    technical.put("prototypeVersion", version);
    ((ObjectNode) result.path("agentValidationChecks")).put("privacyPreserved", false);
    assertThat(PdeReviewEvidenceDelegation.recoverLegacyKitReport(result, technical, Set.of()))
        .isNull();
  }

  /** Representa as decisões e os checks historicamente guardados pelo executor. */
  private ObjectNode historicalVerdict(long productId, String reference, String version) {
    var node =
        json.createObjectNode()
            .put("contractVersion", "PDE_TEMIS_AGENT_VALIDATION_V1")
            .put("decision", "BLOCKED")
            .put("remediationKind", "EVIDENCE_SUPPLEMENT")
            .put("productId", productId)
            .put("sourceReference", reference)
            .put("prototypeVersion", version)
            .put("humanEvidenceClaimed", false)
            .put("commercialEvidenceClaimed", false);
    var checks = node.putObject("agentValidationChecks");
    for (String check :
        List.of(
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
            "noHumanOrCommercialClaim")) checks.put(check, true);
    checks.put("technicalHarnessPassed", false).put("strategyFidelity", false);
    return node;
  }

  /** Vincula o gate ao BPM e ao agente canônico sem criar dependência por nome de produto. */
  private AgentTask review(long taskId, String reference) {
    var task = new AgentTask();
    task.setId(taskId);
    task.setSourceReference(reference);
    task.setProcessActivityId("commercialIntegrityReview");
    var process = new BusinessProcessDefinition();
    process.setProcessCode("pde-construction-approval");
    task.setProcessDefinition(process);
    var agent = new Agent();
    agent.setAgentKey("meta-ad-approver");
    task.setAssignedAgent(agent);
    return task;
  }
}
