import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { expect, test, vi } from "vitest";
import MarketRadarPage from "./MarketRadarPage";

vi.mock("../../api/productDiscovery/useTrendRadar", () => ({
  useTrendRadar: () => ({
    data: {
      agentKey: "market-radar",
      automaticExecutionEnabled: false,
      collections: [
        {
          collectionDate: "2026-12-02",
          observedAt: "2026-12-02T14:00:00Z",
          sources: [
            {
              key: "news",
              kind: "NEWS_COVERAGE",
              label: "Cobertura de slopaganda",
              url: "https://fonte.example/rss",
              status: "UNAVAILABLE",
              detail: "HTTP 503",
              signals: [],
            },
          ],
        },
      ],
    },
  }),
}));

vi.mock("../../api/mois/useMoisSalesLibrary", () => ({
  useMoisSalesLibraryOpportunityRanking: () => ({
    isLoading: false,
    isError: false,
    data: {
      items: [
        {
          pageId: 7,
          title: "Produto observado",
          source: "HOTMART",
          combinedCommercialScore: 82,
          pageScoreTotal: 80,
          warmupScoreTotal: 84,
          marketTemperature: "HOT",
          ecosystemType: "COMPETITORS_HEATED",
          recommendation: "PRIORITIZE",
          evidenceSummary: "Evidência rastreável.",
          suggestedNextAction: "Validar hipótese própria.",
        },
      ],
    },
  }),
}));

test("exibe oportunidade sem tratá-la como venda comprovada", () => {
  render(
    <QueryClientProvider client={new QueryClient()}>
      <MemoryRouter>
        <MarketRadarPage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
  expect(
    screen.getByText("Radar de produtos e oportunidades"),
  ).toBeInTheDocument();
  expect(screen.getByText("Produto observado")).toBeInTheDocument();
  expect(screen.getByText(/Ranking não comprova vendas/i)).toBeInTheDocument();
  expect(screen.getByText("Priorizar validação")).toBeInTheDocument();
  expect(screen.getByText("Cobertura de slopaganda")).toBeInTheDocument();
  expect(screen.getByText("Fonte indisponível.")).toBeInTheDocument();
  expect(screen.getByText(/Argos está em STOP/)).toBeInTheDocument();
  expect(screen.queryByText("Preparar pesquisa")).not.toBeInTheDocument();
});
