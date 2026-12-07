package com.marketinghub.businessprocess.automation.v1.service.status;

/** Responsabilidade: explicar a condição ou decisão pendente e seu destino oficial. */
public record ProcessRunUserAction(
    String code,
    String title,
    String reason,
    String responsible,
    String actionLabel,
    String actionUrl,
    String afterAction,
    String evidenceReference) {
  /** Preserva o bloqueio por prova e distingue insumos operacionais de uma decisão humana. */
  public String waitingStatus() {
    return switch (code) {
      case "PDE_EVIDENCE_IN_PROGRESS" -> "WAITING_ACTIVITY";
      case "PDE_REVIEW_EVIDENCE" -> "BLOCKED";
      case "PREPARE_CYCLE_COMMERCIAL" -> "WAITING_INPUT";
      case null, default -> "WAITING_HUMAN";
    };
  }
}
