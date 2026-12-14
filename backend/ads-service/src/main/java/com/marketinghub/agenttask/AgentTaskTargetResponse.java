package com.marketinghub.agenttask;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;

/**
 * Responsabilidade: identificar o produto, a versão e o contrato PDE que um executor deve avaliar.
 */
public record AgentTaskTargetResponse(
    String sourceReference,
    Long experimentId,
    Long productId,
    String productSlug,
    String productName,
    String productInternalName,
    String experienceVersion,
    String publicUrl,
    String commercialCheckoutProvider,
    String commercialCheckoutReference,
    String commercialCheckoutUrl,
    BigDecimal unitPriceBrl,
    JsonNode pdeContext) {

  /** Anexa prova privada da mesma execução sem modificar o alvo compartilhado em memória. */
  public AgentTaskTargetResponse withEvidence(String key, JsonNode evidence) {
    if (!(pdeContext instanceof com.fasterxml.jackson.databind.node.ObjectNode original))
      throw new IllegalArgumentException("O complemento exige o contexto PDE da candidata.");
    var context = original.deepCopy();
    context.set(key, evidence);
    return new AgentTaskTargetResponse(
        sourceReference,
        experimentId,
        productId,
        productSlug,
        productName,
        productInternalName,
        experienceVersion,
        publicUrl,
        commercialCheckoutProvider,
        commercialCheckoutReference,
        commercialCheckoutUrl,
        unitPriceBrl,
        context);
  }

  /** Preserva consumidores que precisam somente da identidade e do contrato comercial mínimo. */
  public AgentTaskTargetResponse(
      String sourceReference,
      Long experimentId,
      Long productId,
      String productSlug,
      String productName,
      String productInternalName,
      String experienceVersion,
      String publicUrl,
      String commercialCheckoutProvider,
      String commercialCheckoutReference,
      String commercialCheckoutUrl,
      BigDecimal unitPriceBrl) {
    this(
        sourceReference,
        experimentId,
        productId,
        productSlug,
        productName,
        productInternalName,
        experienceVersion,
        publicUrl,
        commercialCheckoutProvider,
        commercialCheckoutReference,
        commercialCheckoutUrl,
        unitPriceBrl,
        null);
  }
}
