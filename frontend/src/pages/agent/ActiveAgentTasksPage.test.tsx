import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";
import ActiveAgentTasksPage from "./ActiveAgentTasksPage";

const activeReference = vi.hoisted(() => vi.fn());
const recovery = vi.hoisted(() => ({
  mutate: vi.fn(),
  isPending: false,
  isError: false,
}));
vi.mock("../../api/agentTask/useAgentTasks", () => ({
  useReplayAgentTaskResult: () => recovery,
  useActiveAgentTasks: (reference?: string) => {
    activeReference(reference);
    return {
      isLoading: false,
      isError: false,
      data: [
        {
          id: 18,
          assignedAgentId: 7,
          assignedAgentKey: "landing-generator",
          assignedAgentNickname: "Dédalo",
          requestedByType: "AGENT",
          requestedByName: "Têmis",
          title: "Corrigir landing do experimento 88",
          description: "Demonstrar o produto digital na página.",
          priority: "URGENT",
          status: "BLOCKED",
          preservedResultRecoveryAvailable: true,
          sourceReference: "experiment:88",
          taskKind: "WORK",
          inputTokens: 1234,
          cachedInputTokens: 900,
          outputTokens: 321,
          estimatedCostUsd: 0.01234567,
          costEstimationStatus: "ESTIMATED",
          receivedAt: "2026-08-12T10:00:00Z",
          createdAt: "2026-08-12T10:00:00Z",
          updatedAt: "2026-08-12T10:05:00Z",
        },
      ],
    };
  },
}));

describe("ActiveAgentTasksPage", () => {
  afterEach(cleanup);
  it("consulta apenas a origem indicada pelo link do parecer", () => {
    render(
      <MemoryRouter
        initialEntries={["/agent-tasks?sourceReference=pde-review-evidence%3A940"]}
      >
        <ActiveAgentTasksPage />
      </MemoryRouter>,
    );
    expect(activeReference).toHaveBeenLastCalledWith("pde-review-evidence:940");
    expect(screen.getByText(/Provas solicitadas no parecer #940/)).toBeInTheDocument();
    expect(screen.getByText(/1 tarefa vinculada/)).toBeInTheDocument();
  });

  it("mostra a tarefa ativa, o executor e o motivo operacional", () => {
    render(
      <MemoryRouter>
        <ActiveAgentTasksPage />
      </MemoryRouter>,
    );

    expect(
      screen.getByText(/Corrigir landing do experimento 88/),
    ).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Dédalo" })).toHaveAttribute(
      "href",
      "/agents/7",
    );
    expect(screen.getByText("Bloqueada")).toBeInTheDocument();
    expect(
      screen.getByText("Demonstrar o produto digital na página."),
    ).toBeInTheDocument();
    expect(screen.getByText("Têmis")).toBeInTheDocument();
    expect(screen.getByText(/Recebida:/)).toBeInTheDocument();
    expect(screen.getByText("Entregue: —")).toBeInTheDocument();
    expect(
      screen.getByText("Tokens: entrada 1.234 · saída 321 · cache 900"),
    ).toBeInTheDocument();
    expect(
      screen.getByText(/Custo estimado: US\$ 0,01234567/),
    ).toBeInTheDocument();
  });
  it("revalida apenas o retorno preservado e bloqueia clique concorrente", () => {
    const view = render(
      <MemoryRouter>
        <ActiveAgentTasksPage />
      </MemoryRouter>,
    );
    fireEvent.click(
      screen.getByRole("button", { name: "Revalidar retorno original" }),
    );
    expect(recovery.mutate).toHaveBeenCalledWith(18);
    expect(
      screen.getByText(/Isso não comprova implementação/),
    ).toBeInTheDocument();
    recovery.isPending = true;
    view.rerender(
      <MemoryRouter>
        <ActiveAgentTasksPage />
      </MemoryRouter>,
    );
    expect(screen.getByRole("button", { name: /Revalidando/ })).toBeDisabled();
    recovery.isPending = false;
  });
});
