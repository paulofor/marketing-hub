package com.marketinghub.productdiscovery.v1.trends.service.report;

import com.marketinghub.productdiscovery.v1.trends.service.collect.TrendCollection;
import java.util.List;

/** Apresenta o controle de Argos e as últimas coletas persistidas em ordem de data. */
public record TrendRadarReport(
    String agentKey, boolean automaticExecutionEnabled, List<TrendCollection> collections) {}
