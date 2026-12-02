import { useQuery } from "@tanstack/react-query";
import { buildApiUrl } from "../../utils/buildApiUrl";

export interface TrendSignal {
  topic: string;
  headline: string;
  publisher: string;
  url: string;
  publishedAt: string;
  searchTraffic: string | null;
}

export interface TrendSource {
  key: string;
  kind: "SEARCH_TREND" | "NEWS_COVERAGE";
  label: string;
  url: string;
  status: "OBSERVED" | "EMPTY" | "UNAVAILABLE";
  detail: string | null;
  signals: TrendSignal[];
}

interface TrendRadarReport {
  agentKey: string;
  automaticExecutionEnabled: boolean;
  collections: {
    collectionDate: string;
    observedAt: string;
    sources: TrendSource[];
  }[];
}

export function useTrendRadar() {
  return useQuery({
    queryKey: ["product-discovery", "trend-radar", "v1"],
    queryFn: async ({ signal }): Promise<TrendRadarReport> => {
      const response = await fetch(
        buildApiUrl("/api/product-discovery/v1/trends"),
        { signal },
      );
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      return response.json();
    },
    refetchInterval: 60_000,
  });
}
