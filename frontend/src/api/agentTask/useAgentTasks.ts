import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import axios from "axios";
import {
  AgentTask,
  AgentTaskStatus,
  CreateAgentTaskPayload,
  ProcessInstance,
} from "./types";

/** Consulta a caixa de entrada segregada pela identidade técnica do agente. */
export function useAgentTasks(agentKey?: string, enabled = true) {
  return useQuery({
    queryKey: ["agent-tasks", agentKey],
    enabled: Boolean(agentKey) && enabled,
    queryFn: async () =>
      (
        await axios.get<AgentTask[]>(
          `/api/agent-tasks/agents/${encodeURIComponent(agentKey!)}`,
        )
      ).data,
  });
}

/** Consulta a fila central com a origem exata quando a navegação fornece uma referência. */
export function useActiveAgentTasks(sourceReference?: string) {
  return useQuery({
    queryKey: ["agent-tasks", "active", sourceReference],
    queryFn: async () =>
      (await axios.get<AgentTask[]>("/api/agent-tasks/active", {
        params: { sourceReference },
      })).data,
    refetchInterval: 15_000,
  });
}

/** Consulta a visão canônica das instâncias BPM de uma entidade. */
export function useProcessInstances(sourceReference?: string) {
  return useQuery({
    queryKey: ["agent-tasks", "process-instances", sourceReference],
    enabled: Boolean(sourceReference),
    queryFn: async () =>
      (
        await axios.get<ProcessInstance[]>(
          "/api/agent-tasks/process-instances",
          { params: { sourceReference } },
        )
      ).data,
    refetchInterval: 15_000,
  });
}

/** Abre uma solicitação humana e atualiza a caixa do destinatário. */
export function useCreateAgentTask(agentKey?: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (payload: CreateAgentTaskPayload) =>
      (await axios.post<AgentTask>("/api/agent-tasks", payload)).data,
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["agent-tasks", agentKey] }),
  });
}

/** Evolui o estado de uma tarefa e recarrega a caixa correspondente. */
export function useUpdateAgentTaskStatus(agentKey?: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async ({
      id,
      status,
    }: {
      id: number;
      status: AgentTaskStatus;
    }) =>
      (
        await axios.patch<AgentTask>(`/api/agent-tasks/${id}/status`, {
          status,
        })
      ).data,
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["agent-tasks", agentKey] }),
  });
}

/** Enfileira nova composição privada a partir da resposta preservada de Íris. */
export function useRecomposeCreative(agentKey?: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (input: { id: number; reason: string }) =>
      (
        await axios.post<AgentTask>(
          `/api/agent-tasks/${input.id}/creative-recomposition`,
          {
            requestedByName: "Operador do Marketing Hub",
            reason: input.reason,
          },
        )
      ).data,
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["agent-tasks", agentKey] }),
  });
}

/** Revalida o retorno preservado sem iniciar agente ou criar outra tarefa. */
export function useReplayAgentTaskResult() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async (id: number) =>
      axios.post(`/api/agent-tasks/${id}/replay-result`),
    onSuccess: () => client.invalidateQueries({ queryKey: ["agent-tasks"] }),
  });
}
