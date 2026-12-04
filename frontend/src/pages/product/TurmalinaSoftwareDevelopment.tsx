import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import axios from "axios";

interface Build {
  id: number;
  childRunId: number;
  mode: "PROTOTYPE" | "FINAL";
  stage: string;
  reason: string;
  specificationTaskId: number;
  developmentTaskId?: number;
  prototypeBuildId?: number;
  proof?: {
    privateUrl?: string;
    prototypeVersion?: string;
    deployedCommit?: string;
    scenarios?: { device: string; scenario: string; status: string }[];
    openRequirements?: string[];
  };
}
interface Development {
  applicable: boolean;
  specificationTaskId?: number;
  subprocessId?: number;
  builds: Build[];
  canPrepareFinal: boolean;
}

export default function TurmalinaSoftwareDevelopment({
  productId,
  runId,
}: {
  productId: number;
  runId: number;
}) {
  const cache = useQueryClient();
  const key = ["turmalina-development", productId, runId];
  const root = `/api/products/${productId}/process-runs/${runId}/turmalina-development/v1`;
  const status = useQuery({
    queryKey: key,
    queryFn: async () => (await axios.get<Development>(root)).data,
    refetchInterval: (query) => {
      const current = query.state.data;
      if (!current?.applicable || current.canPrepareFinal) return false;
      return current.builds.some(
        (b) => b.mode === "FINAL" && b.stage === "DELIVERED",
      )
        ? false
        : 10000;
    },
  });
  const command = useMutation({
    mutationFn: async (path: string) =>
      (await axios.post<Development>(root + path)).data,
    onSuccess: (next) => cache.setQueryData(key, next),
  });
  if (status.isError)
    return (
      <p role="alert">
        Falha ao consultar o desenvolvimento privado.{" "}
        <button className="btn btn-link" onClick={() => void status.refetch()}>
          Tentar novamente
        </button>
      </p>
    );
  const data = status.data;
  if (!data?.applicable) return null;
  const current = data.builds.find(
    (b) => b.specificationTaskId === data.specificationTaskId,
  );
  return (
    <section
      className="card card-body my-3"
      aria-label="Desenvolvimento de software"
    >
      <h2 className="h5">Desenvolvimento de software</h2>
      {data.builds.map((b) => (
        <article key={b.id} className="mb-3">
          <h3 className="h6">
            {b.mode === "FINAL" ? "Versão final" : "Protótipo privado"} ·
            construção #{b.id}
          </h3>
          <p>
            Subprocesso #{b.childRunId} · Especificação #{b.specificationTaskId}
            {b.developmentTaskId &&
              ` · Tarefa de Dédalo #${b.developmentTaskId}`}
            {b.prototypeBuildId &&
              ` · Protótipo de origem #${b.prototypeBuildId}`}
          </p>
          <p>{b.reason}</p>
          {["AWAITING_RELEASE", "DELIVERED"].includes(b.stage) && (
            <p>
              <a
                href={root + "/builds/" + b.id + "/sources"}
                target="_blank"
                rel="noreferrer"
              >
                Consultar fontes de Dédalo
              </a>
            </p>
          )}
          {b.proof?.privateUrl && (
            <>
              <a href={b.proof.privateUrl} target="_blank" rel="noreferrer">
                Abrir versão privada {b.proof.prototypeVersion}
              </a>
              <details>
                <summary>Provas de uso e limites da entrega</summary>
                <p>
                  Revisão publicada <code>{b.proof.deployedCommit}</code>
                </p>
                <ul>
                  {b.proof.scenarios?.map((s) => (
                    <li key={s.device + s.scenario}>
                      {s.scenario} · {s.device} · {s.status}
                    </li>
                  ))}
                </ul>
                {!!b.proof.openRequirements?.length && (
                  <p>
                    Requisitos em aberto ·{" "}
                    {b.proof.openRequirements.join(" · ")}
                  </p>
                )}
              </details>
            </>
          )}
        </article>
      ))}
      {!current &&
        (data.specificationTaskId ? (
          <button
            type="button"
            className="btn btn-outline-primary align-self-start"
            disabled={command.isPending}
            onClick={() => command.mutate("/prototype")}
          >
            Construir protótipo da especificação #{data.specificationTaskId}
          </button>
        ) : (
          <p>Dédalo aguarda o aceite da especificação desta execução.</p>
        ))}
      {data.canPrepareFinal && current && (
        <button
          type="button"
          className="btn btn-outline-primary align-self-start"
          disabled={command.isPending}
          onClick={() => command.mutate(`/final/from/${current.id}`)}
        >
          Preparar versão final a partir do protótipo #{current.id}
        </button>
      )}
      {command.isError && (
        <p role="alert">
          {(axios.isAxiosError(command.error) &&
            (command.error.response?.data?.detail ||
              command.error.response?.data?.message)) ||
            "O comando não foi aceito. Consulte o estado da execução."}
        </p>
      )}
    </section>
  );
}
