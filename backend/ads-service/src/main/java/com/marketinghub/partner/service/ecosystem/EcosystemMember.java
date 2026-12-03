package com.marketinghub.partner.service.ecosystem;

import com.marketinghub.partner.PartnerRole;
import com.marketinghub.partner.service.catalog.PartnerDetails;

/** Associa a ficha reutilizável à função prevista no tipo ou produto consultado. */
public record EcosystemMember(PartnerDetails partner, PartnerRole role) {}
