package com.marketinghub.pde.kit.privateprototype.v1.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketinghub.agenttask.AgentTaskFunctionalSnapshot;
import com.marketinghub.businessprocess.automation.v1.service.continuity.ProcessVersionContinuityLookup;
import com.marketinghub.businessprocesschain.learningcycle.v1.LearningSalesCycle;
import com.marketinghub.businessprocesschain.learningcycle.v1.service.LearningCycleRules;
import com.marketinghub.pde.kit.privateprototype.v1.service.contract.KitPrivateContract.Capability;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import com.marketinghub.repository.jpa.businessprocesschain.BusinessProcessChainDefinitionRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Responsabilidade: reconhecer composições realmente implementadas a partir de contratos aprovados.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KitPrototypeCapabilities {
  private final AgentTaskRepository tasks;
  private final BusinessProcessChainDefinitionRepository chains;
  private final ObjectMapper json;
  private final ProcessVersionContinuityLookup continuity;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private KitImplementationBinding implementationBinding;

  @Value(
      "${pde.kit.private-prototype-url:https://pagamentopalf.site/mh-api/pde/kit/private/v1/prototype}")
  private String prototypeUrl;

  /** Reconhece contratos da construção adotada no ciclo, sem alterar a cadeia histórica. */
  public Capability resolve(LearningSalesCycle cycle) {
    if (cycle.isBaseline()
        || !"OPEN".equals(cycle.getStatus())
        || !(Set.of("ADJUSTMENT", "VALIDATION").contains(cycle.getStage())
            || LearningCycleRules.VIDEO_STAGES.contains(cycle.getStage())))
      return unavailable(
          "A implementação privada exige o mesmo ciclo aberto em ajuste, produção audiovisual ou"
              + " validação.");
    try {
      var chain = chains.findById(cycle.getChainDefinitionId()).orElseThrow();
      var planning =
          chain.getItems().stream()
              .map(i -> i.getProcessDefinition())
              .filter(p -> "pde-commercial-plan-offer".equals(p.getProcessCode()))
              .findFirst()
              .orElseThrow();
      var construction =
          chain.getItems().stream()
              .map(i -> i.getProcessDefinition())
              .filter(p -> "pde-construction-approval".equals(p.getProcessCode()))
              .findFirst()
              .orElseThrow();
      var reference = "experiment:" + cycle.getExperimentId();
      var constructionId =
          continuity.effective(
              cycle.getProductId(), cycle.getId(), reference, construction.getId());
      var designed =
          tasks.findFunctionalSnapshotsByProcessSince(
              constructionId, reference, cycle.getCreatedAt());
      for (String stage : List.of("journey", "deliverables", "access")) {
        var task = latest(designed, stage);
        if (task == null
            || !"COMPLETED".equals(task.status())
            || !"READY".equals(json.readTree(task.resultJson()).path("decision").asText()))
          return unavailable(
              "Dédalo ainda precisa concluir o contrato de " + stage + " desta versão.");
      }
      var architecture =
          latest(
              tasks.findFunctionalSnapshotsByProcessSince(
                  planning.getId(), reference, cycle.getCreatedAt()),
              "productArchitecture");
      if (architecture == null || !"COMPLETED".equals(architecture.status()))
        return unavailable("Arquitetura aprovada indisponível.");
      JsonNode result = json.readTree(architecture.resultJson());
      if (!"APPROVE".equals(result.path("decision").asText()))
        return unavailable("A arquitetura não aprovou esta implementação.");
      var definition = result.path("productArchitecture");
      var profile = KitSpecialties.declaredProfile(definition);
      if (profile.isEmpty()
          && definition.path("kitProfileCode").asText("").isBlank()
          && implementationBinding != null)
        profile = implementationBinding.resolved(cycle, architecture);
      if (profile.isEmpty())
        return new Capability(
            false,
            null,
            "O contrato não identifica um perfil de kit suportado e inequívoco; não será inferido"
                + " por nome ou ID.",
            null,
            Set.of("ADJUSTMENT", "VALIDATION").contains(cycle.getStage())
                && definition.path("kitProfileCode").asText("").isBlank()
                && KitSpecialties.privateAdapterSupported(definition));
      return new Capability(
          true,
          profile.orElseThrow(),
          KitSpecialties.isReference(profile.orElseThrow())
              ? "Demonstração com referências fotográficas licenciadas e rastreáveis; não comprova"
                  + " trabalho do profissional nem aprovação comercial. Sem chamadas pagas."
              : "O compositor registrado pode materializar este contrato com fixtures de QA, sem"
                  + " chamadas pagas.",
          prototypeUrl);
    } catch (Exception ex) {
      log.error(
          "Falha ao resolver capacidade de kit productId={} cycleId={} experimentId={}",
          cycle.getProductId(),
          cycle.getId(),
          cycle.getExperimentId(),
          ex);
      return unavailable(
          "O contrato de implementação não pôde ser conferido. Preserve a versão e corrija a"
              + " entrada.");
    }
  }

  /** Usa a última tentativa da atividade, sem recuperar aprovação anterior a um bloqueio novo. */
  private AgentTaskFunctionalSnapshot latest(
      List<AgentTaskFunctionalSnapshot> values, String stage) {
    return values.stream()
        .filter(t -> stage.equals(t.processActivityId()))
        .max(Comparator.comparing(AgentTaskFunctionalSnapshot::id))
        .orElse(null);
  }

  /** Expõe ausência de capacidade sem fabricar entrega ou autorização. */
  private Capability unavailable(String reason) {
    return new Capability(false, null, reason, null);
  }
}
