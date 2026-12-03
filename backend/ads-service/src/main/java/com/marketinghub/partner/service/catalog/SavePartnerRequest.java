package com.marketinghub.partner.service.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Recebe a identidade, os serviços oferecidos e a referência de contato do parceiro. */
public record SavePartnerRequest(
    @NotBlank @Size(max = 191) String name,
    @NotBlank @Size(max = 1000) String services,
    @Size(max = 512) String contact) {}
