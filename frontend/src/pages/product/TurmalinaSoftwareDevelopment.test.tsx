import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
} from "@testing-library/react";
import axios from "axios";
import { afterEach, describe, expect, it, vi } from "vitest";
import TurmalinaSoftwareDevelopment from "./TurmalinaSoftwareDevelopment";

vi.mock("axios");
const root = "/api/products/4/process-runs/103/turmalina-development/v1";
const base = {
  applicable: true,
  specificationTaskId: 924,
  builds: [],
  canPrepareFinal: false,
};
const delivered = {
  id: 100,
  childRunId: 1103,
  stage: "DELIVERED",
  mode: "PROTOTYPE",
  specificationTaskId: 924,
  developmentTaskId: 2000,
  reason: "Disponível para Psique.",
  proof: {
    privateUrl: "https://private.test/app",
    prototypeVersion: "v1",
    scenarios: [{ device: "PIXEL_7", scenario: "ADHERENT", status: "PASS" }],
  },
};
function open(data: unknown) {
  vi.mocked(axios.get).mockResolvedValue({ data });
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  render(
    <QueryClientProvider client={client}>
      <TurmalinaSoftwareDevelopment productId={4} runId={103} />
    </QueryClientProvider>,
  );
}
afterEach(() => {
  cleanup();
  vi.resetAllMocks();
});
describe("Construção privada do produto", () => {
  it("retoma a especificação na própria execução e expõe a candidata entregue", async () => {
    open(base);
    vi.mocked(axios.post).mockResolvedValue({
      data: { ...base, builds: [delivered] },
    });
    fireEvent.click(
      await screen.findByRole("button", { name: /Construir protótipo/ }),
    );
    expect(
      (
        await screen.findByRole("link", { name: /Abrir versão privada/ })
      ).getAttribute("href"),
    ).toBe(delivered.proof.privateUrl);
    expect(axios.post).toHaveBeenCalledWith(root + "/prototype");
    expect(
      screen.queryByRole("button", { name: /Preparar versão final/ }),
    ).toBeNull();
  });
  it("só registra a decisão final por comando explícito sobre o protótipo elegível", async () => {
    open({ ...base, builds: [delivered], canPrepareFinal: true });
    vi.mocked(axios.post).mockResolvedValue({
      data: { ...base, builds: [delivered] },
    });
    const button = await screen.findByRole("button", {
      name: /Preparar versão final/,
    });
    expect(axios.post).not.toHaveBeenCalled();
    fireEvent.click(button);
    await waitFor(() =>
      expect(axios.post).toHaveBeenCalledWith(root + "/final/from/100"),
    );
  });
});
