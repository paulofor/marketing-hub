package com.marketinghub.product.service.agentvalidation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketinghub.businessprocess.BusinessProcessActivityDefinition;
import com.marketinghub.businessprocess.BusinessProcessDefinition;
import com.marketinghub.businessprocess.execution.service.agentactivity.AgentProductProcessActivityReadiness;
import com.marketinghub.businessprocess.execution.service.agentactivity.AgentProductProcessActivityReadinessProvider;
import com.marketinghub.businessprocess.execution.service.predecessor.ProductProcessActivityPredecessorReadiness;
import com.marketinghub.businessprocess.execution.service.predecessor.ProductProcessActivityPredecessorService;
import com.marketinghub.product.Product;
import com.marketinghub.repository.jpa.agenttask.AgentTaskRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Responsabilidade: orientar o retrabalho de rejeições funcionais e falhas de homologação do PDE.
 */
@Service
@Slf4j
public class PdeAgentValidationReworkReadinessProvider
    implements AgentProductProcessActivityReadinessProvider {
  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.businessprocess.automation.v1.service.continuity
          .ProcessVersionContinuityLookup
      versionContinuity;

  static final String CORRECTION_ACTIVITY = "prototypeCorrection";
  private static final String TECHNICAL_HOMOLOGATION_ACTIVITY = "technicalHomologation";
  private static final Set<String> REVIEW_ACTIVITIES =
      Set.of(
          "technicalHomologation",
          "psiqueAdherent",
          "psiqueRecovery",
          "psiqueSafety",
          "commercialIntegrityReview");
  private static final Map<String, String> REQUIRED_APPROVAL =
      Map.of(
          "psiqueAdherent", "technicalHomologation",
          "psiqueRecovery", "psiqueAdherent",
          "psiqueSafety", "psiqueRecovery",
          "commercialIntegrityReview", "psiqueSafety");
  private static final Map<String, String> EXPECTED_DECISION =
      Map.of(
          "technicalHomologation", "APPROVED",
          "psiqueAdherent", "APPROVED",
          "psiqueRecovery", "APPROVED",
          "psiqueSafety", "APPROVED",
          "commercialIntegrityReview", "APPROVED");

  private final ProductProcessActivityPredecessorService predecessors;
  private final AgentTaskRepository tasks;
  private final ObjectMapper json;
  private final PdeAgentValidationCorrectionPolicy correctionPolicy;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.agenttask.AgentTaskTargetContextProvider taskTargets;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private PdeOperationalControlEvidence operationalEvidence;

  @org.springframework.beans.factory.annotation.Autowired(required = false)
  private com.marketinghub.agenttask.PdeReviewEvidenceProofs reviewProofs;

  /** Configura a ordem do grafo, as tentativas auditadas e o leitor dos contratos. */
  public PdeAgentValidationReworkReadinessProvider(
      ProductProcessActivityPredecessorService predecessors,
      AgentTaskRepository tasks,
      ObjectMapper json) {
    this.predecessors = predecessors;
    this.tasks = tasks;
    this.json = json;
    this.correctionPolicy = new PdeAgentValidationCorrectionPolicy(json);
  }

  /** Reconhece atividades de revisões que preservam o contrato de retrabalho explícito. */
  @Override
  public boolean supports(
      BusinessProcessDefinition process, BusinessProcessActivityDefinition activityDefinition) {
    return activityDefinition != null
        && PdeAgentValidationProcessContract.supports(process, json)
        && (REVIEW_ACTIVITIES.contains(activityDefinition.getActivityId())
            || CORRECTION_ACTIVITY.equals(activityDefinition.getActivityId()));
  }

  /** Explica a nova revisão com prova complementar e preserva aprovações da versão corrente. */
  @Override
  public AgentProductProcessActivityReadiness readiness(
      BusinessProcessDefinition process,
      BusinessProcessActivityDefinition activityDefinition,
      Product product,
      String sourceReference) {
    if (!supports(process, activityDefinition)) {
      return blocked("A atividade não pertence ao contrato de retrabalho da validação PDE.");
    }
    List<PdeValidationTaskSnapshot> history = processHistory(sourceReference);
    String expectedVersion = expectedPrototypeVersion(product, sourceReference);
    if (reviewProofs != null
        && "commercialIntegrityReview".equals(activityDefinition.getActivityId())
        && latestCurrentProcessTask(history, process, "commercialIntegrityReview")
            .filter(
                t ->
                    "BLOCKED".equals(t.status())
                        && t.resultJson() != null
                        && expectedVersion != null
                        && !belongsToAnotherVersion(t, expectedVersion)
                        && reviewProofs.pending(t.id(), t.resultJson(), sourceReference))
            .isPresent())
      return blocked(
          "Dédalo e Psique estão complementando as provas da revisão. O BPM libera Têmis após a entrega dos critérios.");
    Optional<PdeValidationTaskSnapshot> rejection =
        unresolvedFunctionalRejection(history, expectedVersion, product, sourceReference);
    if (CORRECTION_ACTIVITY.equals(activityDefinition.getActivityId())) {
      return correctionReadiness(
          correctionSource(history, expectedVersion, product, sourceReference));
    }
    if (rejection.isPresent()) {
      return blocked(correctionRequiredReason(rejection.orElseThrow()));
    }
    ProductProcessActivityPredecessorReadiness predecessor =
        predecessors.readiness(process, activityDefinition, sourceReference);
    if (!predecessor.ready()) {
      return blocked(predecessor.reason());
    }
    String requiredActivity = REQUIRED_APPROVAL.get(activityDefinition.getActivityId());
    if (requiredActivity == null) {
      return ready("A correção está resolvida e a homologação técnica pode validar a nova versão.");
    }
    if (expectedVersion == null) {
      return blocked("A versão aceita do protótipo ainda não foi persistida no produto.");
    }
    if (!hasCurrentApproval(
        history, process, requiredActivity, expectedVersion, product, sourceReference)) {
      return blocked(
          "Conclua primeiro "
              + activityLabel(requiredActivity)
              + " para a versão "
              + expectedVersion
              + ".");
    }
    if (latestCurrentProcessTask(history, process, activityDefinition.getActivityId())
        .filter(task -> "BLOCKED".equals(task.status()))
        .filter(task -> freshReviewEvidence(task, product, expectedVersion, sourceReference))
        .isPresent())
      return ready(
          "As provas adicionais estão disponíveis. Falta uma nova revisão do responsável; o parecer anterior continua no histórico. A execução depende da retomada e dos limites do processo.");
    return ready(
        activityLabel(requiredActivity)
            + " aprovou a mesma versão; esta atividade pode ser executada.");
  }

  /** Reconhece uma recusa de outra versão para que ela não segure a candidata vigente. */
  private boolean belongsToAnotherVersion(PdeValidationTaskSnapshot task, String version) {
    try {
      return !version.equals(json.readTree(task.resultJson()).path("prototypeVersion").asText());
    } catch (java.io.IOException ex) {
      log.warn("Parecer persistido inválido taskId={}", task.id(), ex);
      return false;
    }
  }

  /**
   * Reabre somente parecer com prova nova ou SAFETY explicitamente afetado por controle privado;
   * bloqueios posteriores não repetem automaticamente a mesma revalidação.
   */
  @Override
  public boolean requiresFreshExecution(
      BusinessProcessDefinition process,
      BusinessProcessActivityDefinition activityDefinition,
      Product product,
      String sourceReference) {
    if (!supports(process, activityDefinition)) return false;
    List<PdeValidationTaskSnapshot> history = processHistory(sourceReference);
    String version = expectedPrototypeVersion(product, sourceReference);
    String activityId = activityDefinition.getActivityId();
    Optional<PdeValidationTaskSnapshot> latest =
        latestCurrentProcessTask(history, process, activityId);
    if ("psiqueSafety".equals(activityId)) {
      var state = scopedSafetyState(history, process, product, version, sourceReference);
      if (state != SafetyState.NOT_REQUIRED) return state == SafetyState.PENDING;
    }
    if (TECHNICAL_HOMOLOGATION_ACTIVITY.equals(activityId)
        && latest.filter(this::retryableExecutorFailure).isPresent()) {
      return true;
    }
    boolean currentBlock =
        latest
            .filter(task -> "BLOCKED".equals(task.status()))
            .filter(
                task ->
                    CORRECTION_ACTIVITY.equals(activityId)
                        || task.id() > latestCorrectionId(history, version))
            .isPresent();
    if (currentBlock)
      return latest
          .filter(task -> freshReviewEvidence(task, product, version, sourceReference))
          .isPresent();
    if (CORRECTION_ACTIVITY.equals(activityId)) {
      return correctionSource(history, version, product, sourceReference).isPresent();
    }
    return version == null
        || !hasCurrentApproval(
            history,
            process,
            activityDefinition.getActivityId(),
            version,
            product,
            sourceReference);
  }

  /** Exige prova atual após a correção, a matriz do kit e a revalidação seletiva aplicável. */
  private boolean hasCurrentApproval(
      List<PdeValidationTaskSnapshot> history,
      BusinessProcessDefinition process,
      String activityId,
      String version,
      Product product,
      String reference) {
    if ("psiqueSafety".equals(activityId)) {
      var state = scopedSafetyState(history, process, product, version, reference);
      if (state != SafetyState.NOT_REQUIRED && state != SafetyState.REVIEWED) return false;
    }
    long correctionId = latestCorrectionId(history, version);
    long currentKitMatrix =
        TECHNICAL_HOMOLOGATION_ACTIVITY.equals(activityId)
            ? 0L
            : latestCurrentProcessTask(history, process, TECHNICAL_HOMOLOGATION_ACTIVITY)
                .filter(task -> "COMPLETED".equals(task.status()))
                .filter(task -> approvedForVersion(task, TECHNICAL_HOMOLOGATION_ACTIVITY, version))
                .filter(this::kitTechnicalProof)
                .map(PdeValidationTaskSnapshot::id)
                .orElse(0L);
    return latestCurrentProcessTask(history, process, activityId)
        .filter(task -> "COMPLETED".equals(task.status()))
        .filter(task -> task.id() > correctionId)
        .filter(task -> task.id() > currentKitMatrix)
        .filter(task -> approvedForVersion(task, activityId, version))
        .isPresent();
  }

  /** Estados internos da revalidação; nenhuma condição concede parecer em nome de Psique. */
  private enum SafetyState {
    NOT_REQUIRED,
    INVALID,
    PENDING,
    REVIEWED
  }

  /**
   * Vincula o pedido ao bloqueio e parecer originais. Somente um novo parecer aprovado, posterior e
   * que cite o suplemento resolve a pendência; falhas posteriores não repetem a mesma chamada.
   */
  private SafetyState scopedSafetyState(
      List<PdeValidationTaskSnapshot> history,
      BusinessProcessDefinition process,
      Product product,
      String version,
      String reference) {
    if (operationalEvidence == null || product == null || reference == null || version == null)
      return SafetyState.NOT_REQUIRED;
    var proof = operationalEvidence.resolve(product.getSlug(), version);
    if (proof.isEmpty()
        || !proof
            .get()
            .path("implementationChange")
            .path("closedContextProtectionChanged")
            .asBoolean(false)) return SafetyState.NOT_REQUIRED;
    var report = proof.get();
    var scope = report.path("scopedRevalidation");
    if (scope.isObject()
        && scope.has("sourceReference")
        && scope.has("productId")
        && (!reference.equals(scope.path("sourceReference").asText())
            || product.getId() != scope.path("productId").asLong()))
      return SafetyState.NOT_REQUIRED;
    var rejectedSnapshot =
        history.stream()
            .filter(task -> process.getId().equals(task.processDefinitionId()))
            .filter(task -> task.id() == scope.path("blockedTaskId").asLong(-1))
            .findFirst();
    var previousSnapshot =
        history.stream()
            .filter(task -> process.getId().equals(task.processDefinitionId()))
            .filter(task -> task.id() == scope.path("previousSafetyTaskId").asLong(-1))
            .findFirst();
    var current = latestCurrentProcessTask(history, process, "psiqueSafety");
    if (rejectedSnapshot.isEmpty()
        || previousSnapshot.isEmpty()
        || current.isEmpty()
        || !approvedForVersion(previousSnapshot.get(), "psiqueSafety", version))
      return SafetyState.INVALID;
    var rejected = rejectedSnapshot.get().reviewProof(reference);
    var previous = previousSnapshot.get().reviewProof(reference);
    try {
      if (!PdeScopedSafetyRevalidation.matches(
          report, rejected, previous, product.getId(), reference, version))
        return SafetyState.INVALID;
      if (current.get().id().equals(previous.getId())) return SafetyState.PENDING;
      if (current.get().id() <= previous.getId()
          || !"COMPLETED".equals(current.get().status())
          || !approvedForVersion(current.get(), "psiqueSafety", version))
        return SafetyState.INVALID;
      var actual = current.get().reviewProof(reference);
      return PdeScopedSafetyRevalidation.reviewed(report, actual, json)
          ? SafetyState.REVIEWED
          : SafetyState.INVALID;
    } catch (Exception ex) {
      log.warn(
          "Revalidação seletiva indisponível productId={} sourceReference={} taskId={}",
          product.getId(),
          reference,
          rejectedSnapshot.get().id(),
          ex);
      return SafetyState.INVALID;
    }
  }

  /** Identifica o contrato estruturado de kit sem inferir identidade pelo texto do parecer. */
  private boolean kitTechnicalProof(PdeValidationTaskSnapshot task) {
    try {
      return "PDE_PRIVATE_KIT_FIXTURES_V1"
          .equals(json.readTree(task.resultJson()).path("fixtureContract").asText());
    } catch (Exception ex) {
      log.error("Falha ao ler contrato da matriz de kit. taskId={}", task.id(), ex);
      return false;
    }
  }

  /** Identifica a última correção válida para separar pendências atuais de pareceres superados. */
  private long latestCorrectionId(List<PdeValidationTaskSnapshot> history, String version) {
    return correctionPolicy
        .latestValidCompletedAttempt(correctionAttempts(history), version)
        .map(PdeAgentValidationCorrectionPolicy.CorrectionAttempt::id)
        .orElse(0L);
  }

  /** Expõe o diagnóstico funcional ou técnico que originará a tarefa condicional de correção. */
  private AgentProductProcessActivityReadiness correctionReadiness(
      Optional<PdeValidationTaskSnapshot> rejection) {
    if (rejection.isEmpty()) {
      return blocked(
          "Nenhuma rejeição funcional ou falha de homologação pendente exige correção do protótipo.");
    }
    PdeValidationTaskSnapshot task = rejection.orElseThrow();
    if ("MISSING_EVIDENCE".equals(task.blockerCategory()))
      return blocked(correctionRequiredReason(task));
    return ready(correctionRequiredReason(task));
  }

  /** Preserva causa e ação do parecer sem impor mudança de versão a uma lacuna de evidência. */
  private String correctionRequiredReason(PdeValidationTaskSnapshot rejection) {
    String rootCause = rootCause(rejection);
    String action = text(rejection.blockerAction());
    if (action == null) action = "Aplique a menor correção funcional descrita no parecer.";
    return limit(
        "A tarefa #"
            + rejection.id()
            + " ("
            + activityLabel(rejection.processActivityId())
            + ("MISSING_EVIDENCE".equals(rejection.blockerCategory())
                ? ") aguarda complemento de prova. Lacuna registrada: "
                : "TECHNICAL_FAILURE".equals(rejection.blockerCategory())
                    ? ") não conseguiu homologar o protótipo. Causa registrada: "
                    : ") rejeitou a versão. Causa-raiz: ")
            + rootCause
            + " Próxima ação: "
            + action
            + ("FUNCTIONAL_ADJUSTMENT".equals(rejection.blockerCategory())
                ? " Depois da correção funcional, publique uma nova versão e execute novamente a homologação técnica."
                : ""),
        1800);
  }

  /** Seleciona a origem mais recente sem confundir falha técnica com reprovação funcional. */
  private Optional<PdeValidationTaskSnapshot> correctionSource(
      List<PdeValidationTaskSnapshot> history, String version, Product product, String reference) {
    Optional<PdeValidationTaskSnapshot> functional =
        unresolvedFunctionalRejection(history, version, product, reference);
    long correctionId = latestCorrectionId(history, version);
    Optional<PdeValidationTaskSnapshot> technical =
        history.stream()
            .filter(task -> TECHNICAL_HOMOLOGATION_ACTIVITY.equals(task.processActivityId()))
            .max(Comparator.comparing(PdeValidationTaskSnapshot::id))
            .filter(task -> "BLOCKED".equals(task.status()))
            .filter(task -> "TECHNICAL_FAILURE".equals(task.blockerCategory()))
            .filter(task -> !retryableExecutorFailure(task))
            .filter(task -> task.id() > correctionId);
    return java.util.stream.Stream.concat(functional.stream(), technical.stream())
        .max(Comparator.comparing(PdeValidationTaskSnapshot::id));
  }

  /**
   * Preserva rejeições, mas permite novo parecer diante de prova adicional da mesma implementação.
   */
  private Optional<PdeValidationTaskSnapshot> unresolvedFunctionalRejection(
      List<PdeValidationTaskSnapshot> history,
      String expectedVersion,
      Product product,
      String reference) {
    Optional<PdeValidationTaskSnapshot> rejection =
        history.stream()
            .filter(task -> REVIEW_ACTIVITIES.contains(task.processActivityId()))
            .filter(task -> "BLOCKED".equals(task.status()))
            .filter(
                task ->
                    "FUNCTIONAL_ADJUSTMENT".equals(task.blockerCategory())
                        || "MISSING_EVIDENCE".equals(task.blockerCategory()))
            .max(Comparator.comparing(PdeValidationTaskSnapshot::id));
    if (rejection.isEmpty()) return Optional.empty();
    var rejected = rejection.orElseThrow();
    boolean reviewedAgain =
        history.stream()
            .filter(task -> task.id() > rejected.id())
            .filter(
                task ->
                    java.util.Objects.equals(
                        task.processDefinitionId(), rejected.processDefinitionId()))
            .filter(task -> rejected.processActivityId().equals(task.processActivityId()))
            .filter(task -> "COMPLETED".equals(task.status()))
            .anyMatch(task -> approvedForVersion(task, task.processActivityId(), expectedVersion));
    if (reviewedAgain || freshReviewEvidence(rejected, product, expectedVersion, reference))
      return Optional.empty();
    long correctionId = latestCorrectionId(history, expectedVersion);
    return correctionId > rejection.orElseThrow().id() ? Optional.empty() : rejection;
  }

  /**
   * Abre somente novo parecer com prova posterior: cenários exigem vínculo ao bloqueio exato;
   * preserva o contrato anterior dos suplementos de integridade e todas as aprovações
   * independentes.
   */
  private boolean freshReviewEvidence(
      PdeValidationTaskSnapshot rejected, Product product, String version, String reference) {
    if (reviewProofs != null
        && product != null
        && "commercialIntegrityReview".equals(rejected.processActivityId())
        && reviewProofs
            .assemble(rejected.id(), rejected.resultJson(), reference)
            .filter(
                r ->
                    r.path("productId").asLong() == product.getId()
                        && java.util.Objects.equals(version, r.path("prototypeVersion").asText()))
            .isPresent()) return true;
    if (operationalEvidence == null
        || product == null
        || version == null
        || !("FUNCTIONAL_ADJUSTMENT".equals(rejected.blockerCategory())
            || "MISSING_EVIDENCE".equals(rejected.blockerCategory()))) return false;
    var evidence = operationalEvidence.resolve(product.getSlug(), version);
    if (evidence.isEmpty()) return false;
    var scope = evidence.get().path("scopedRevalidation");
    if (scope.isObject()
        && (!reference.equals(scope.path("sourceReference").asText())
            || product.getId() != scope.path("productId").asLong(-1))) return false;
    var task = rejected.reviewProof(reference);
    if (task == null
        || task.getUpdatedAt() == null
        || !java.util.Objects.equals(reference, task.getSourceReference())) return false;
    try {
      boolean eligible =
          evidence.get().has("reviewReevaluation")
              ? PdeReviewEvidenceReevaluation.matches(
                  evidence.get(), task, product.getId(), reference)
              : "commercialIntegrityReview".equals(rejected.processActivityId())
                  || PdeReviewEvidenceReevaluation.matches(
                      evidence.get(), task, product.getId(), reference);
      return eligible
          && !approvedForVersion(rejected, rejected.processActivityId(), version)
          && version.equals(json.readTree(rejected.resultJson()).path("prototypeVersion").asText())
          && java.time.Instant.parse(evidence.get().path("generatedAt").asText())
              .isAfter(task.getUpdatedAt());
    } catch (Exception ex) {
      log.warn(
          "Reavaliação de provas indisponível taskId={} productId={} sourceReference={}",
          rejected.id(),
          product.getId(),
          reference,
          ex);
      return false;
    }
  }

  /**
   * Separa indisponibilidade do executor de defeito observado e reconhece catálogo/timeout legados
   * sem reescrever o histórico nem exigir uma versão nova do produto.
   */
  private boolean retryableExecutorFailure(PdeValidationTaskSnapshot task) {
    return PdeAgentValidationCorrectionPolicy.retryableExecutorFailure(task);
  }

  /** Projeta as tentativas de correção para a política única de vigência e contrato. */
  private List<PdeAgentValidationCorrectionPolicy.CorrectionAttempt> correctionAttempts(
      List<PdeValidationTaskSnapshot> history) {
    return history.stream()
        .filter(task -> CORRECTION_ACTIVITY.equals(task.processActivityId()))
        .map(
            task ->
                new PdeAgentValidationCorrectionPolicy.CorrectionAttempt(
                    task.id(), task.status(), task.resultJson(), null))
        .toList();
  }

  /** Localiza a tentativa mais recente da versão do processo, inclusive falhas ainda atuais. */
  private Optional<PdeValidationTaskSnapshot> latestCurrentProcessTask(
      List<PdeValidationTaskSnapshot> history,
      BusinessProcessDefinition process,
      String activityId) {
    return history.stream()
        .filter(task -> process.getId().equals(task.processDefinitionId()))
        .filter(task -> activityId.equals(task.processActivityId()))
        .max(Comparator.comparing(PdeValidationTaskSnapshot::id));
  }

  /** Valida decisão e versão da prova predecessora sem confiar somente no status técnico. */
  private boolean approvedForVersion(
      PdeValidationTaskSnapshot task, String activityId, String expectedPrototypeVersion) {
    try {
      JsonNode result = json.readTree(task.resultJson());
      return expectedPrototypeVersion.equals(result.path("prototypeVersion").asText())
          && com.marketinghub.pde.kit.privateprototype.v1.service.PrivateKitProofCompatibility
              .current(result)
          && EXPECTED_DECISION.get(activityId).equals(result.path("decision").asText());
    } catch (Exception ex) {
      log.error(
          "Falha ao ler prova predecessora PDE. taskId={} activityId={}",
          task.id(),
          activityId,
          ex);
      return false;
    }
  }

  /**
   * Consulta decisões e bloqueios de todas as versões do processo, sem retransmitir auditorias
   * extensas.
   */
  private List<PdeValidationTaskSnapshot> processHistory(String sourceReference) {
    if (sourceReference == null || sourceReference.isBlank()) return List.of();
    var history =
        tasks.findPdeValidationTaskSnapshots(
            sourceReference, PdeAgentValidationGateActivityExecutor.PROCESS_CODE);
    return versionContinuity == null
        ? history
        : versionContinuity.project(sourceReference, history);
  }

  /** Lê a versão do ciclo explícito ou a aceitação privada original sem misturar passagens. */
  private String expectedPrototypeVersion(Product product, String sourceReference) {
    if (product == null) return null;
    if (taskTargets != null
        && sourceReference != null
        && sourceReference.startsWith("experiment:")) {
      return taskTargets
          .resolve(sourceReference, "pde-construction-approval")
          .filter(target -> java.util.Objects.equals(product.getId(), target.productId()))
          .map(com.marketinghub.agenttask.AgentTaskTargetResponse::experienceVersion)
          .orElse(null);
    }
    if (product == null || product.getValidationDefinitionJson() == null) return null;
    try {
      return text(
          json.readTree(product.getValidationDefinitionJson())
              .path("privatePrototypeAcceptance")
              .path("prototypeVersion")
              .asText(null));
    } catch (Exception ex) {
      log.error("Falha ao ler versão aceita do protótipo. productId={}", product.getId(), ex);
      return null;
    }
  }

  /** Usa primeiro a causa funcional estruturada e mantém o erro auditado como fallback. */
  private String rootCause(PdeValidationTaskSnapshot task) {
    if (task.resultJson() != null) {
      try {
        String value = text(json.readTree(task.resultJson()).path("rootCause").asText(null));
        if (value != null) return value;
      } catch (Exception ex) {
        log.error("Falha ao ler causa-raiz do parecer PDE. taskId={}", task.id(), ex);
      }
    }
    String error = text(task.executionError());
    return error == null ? "O parecer funcional não atingiu os critérios publicados." : error;
  }

  /** Traduz identificadores estáveis para orientação operacional legível. */
  private String activityLabel(String activityId) {
    return switch (activityId) {
      case "technicalHomologation" -> "a homologação técnica";
      case "psiqueAdherent" -> "Psique · cenário aderente";
      case "psiqueRecovery" -> "Psique · fricção e recuperação";
      case "psiqueSafety" -> "Psique · limite e segurança";
      case "commercialIntegrityReview" -> "a revisão de integridade de Têmis";
      default -> activityId == null ? "a validação" : activityId;
    };
  }

  /** Cria uma resposta liberada com motivo persistível e legível. */
  private AgentProductProcessActivityReadiness ready(String reason) {
    return new AgentProductProcessActivityReadiness(true, reason);
  }

  /** Cria uma resposta bloqueada sem depender de exceção ou log técnico. */
  private AgentProductProcessActivityReadiness blocked(String reason) {
    return new AgentProductProcessActivityReadiness(false, reason);
  }

  /** Normaliza texto opcional sem promover valor vazio a evidência. */
  private String text(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  /** Limita orientação trazida do modelo para manter o contrato de tela controlado. */
  private String limit(String value, int maxLength) {
    return value.length() <= maxLength ? value : value.substring(0, maxLength - 1) + "…";
  }
}
