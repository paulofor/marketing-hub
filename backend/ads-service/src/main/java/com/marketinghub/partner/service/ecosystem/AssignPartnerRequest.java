package com.marketinghub.partner.service.ecosystem;

import com.marketinghub.partner.PartnerRole;
import jakarta.validation.constraints.NotNull;

/** Define a função de um único parceiro no ecossistema escolhido. */
public record AssignPartnerRequest(@NotNull PartnerRole role) {}
