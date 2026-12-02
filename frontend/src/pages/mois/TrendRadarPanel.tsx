import { useState } from "react";
import { Link } from "react-router-dom";
import {
  type TrendSignal,
  type TrendSource,
  useTrendRadar,
} from "../../api/productDiscovery/useTrendRadar";

function dateTime(value: string) {
  return new Date(value).toLocaleString("pt-BR", {
    dateStyle: "short",
    timeStyle: "short",
  });
}

function SignalRow({
  signal,
  source,
  date,
}: {
  signal: TrendSignal;
  source: TrendSource;
  date: string;
}) {
  const dateLabel =
    source.kind === "SEARCH_TREND" ? "Em alta em" : "Publicação em";
  return (
    <li className="border-top py-2">
      {source.kind === "SEARCH_TREND" && signal.topic !== signal.headline && (
        <strong className="d-block">{signal.topic}</strong>
      )}
      <a href={signal.url} target="_blank" rel="noopener noreferrer">
        {signal.headline}
      </a>
      <div className="small text-body-secondary">
        {signal.publisher} · {dateLabel} {dateTime(signal.publishedAt)}
      </div>
      {signal.searchTraffic && (
        <div className="small">
          Volume aproximado de buscas: {signal.searchTraffic}
        </div>
      )}
      <Link
        className="small"
        to="/product-discovery#novo-ciclo"
        state={{
          trendBrief: {
            theme: signal.topic,
            reference: `${signal.headline}\n${signal.publisher} · ${dateLabel} ${signal.publishedAt}\n${signal.url}\nRadar de Argos · coleta ${date} (UTC)\n${source.url}`,
          },
        }}
        aria-label={`Preparar pesquisa sobre ${signal.topic} a partir de ${signal.publisher}`}
      >
        Preparar pesquisa
      </Link>
    </li>
  );
}

export default function TrendRadarPanel() {
  const query = useTrendRadar();
  const [selected, setSelected] = useState("");
  const collections = query.data?.collections ?? [];
  const collection =
    collections.find((item) => item.collectionDate === selected) ??
    collections[0];
  return (
    <section className="card" aria-labelledby="argos-trends-title">
      <div className="card-body">
        <h2 className="h5" id="argos-trends-title">
          Tendências acompanhadas por Argos
        </h2>
        <p className="text-body-secondary small">
          Sinais diários de busca e cobertura jornalística para investigar
          pautas e necessidades de produto. Interesse público, por si só, não
          comprova demanda paga.
        </p>
        {query.isLoading && <p role="status">Carregando coletas...</p>}
        {query.isError && (
          <p className="alert alert-warning" role="alert">
            A consulta das coletas falhou.
          </p>
        )}
        {query.data && !query.data.automaticExecutionEnabled && (
          <p role="status">
            Argos está em STOP. As coletas anteriores continuam disponíveis.
          </p>
        )}
        {query.data && !collection && (
          <p role="status">Ainda não há coleta registrada.</p>
        )}
        {collection && (
          <>
            <div className="d-flex flex-wrap align-items-end gap-3 mb-3">
              <label className="form-label mb-0">
                Dia da coleta (UTC)
                <select
                  className="form-select form-select-sm"
                  value={collection.collectionDate}
                  onChange={(event) => setSelected(event.target.value)}
                >
                  {collections.map(({ collectionDate }) => (
                    <option key={collectionDate}>{collectionDate}</option>
                  ))}
                </select>
              </label>
              <span className="text-body-secondary small">
                Leitura em {dateTime(collection.observedAt)}
              </span>
            </div>
            <div className="row g-3">
              {collection.sources.map((source) => (
                <article className="col-12 col-lg-6" key={source.key}>
                  <h3 className="h6 mb-1">{source.label}</h3>
                  <a
                    className="small"
                    href={source.url}
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    Consultar fonte da coleta
                  </a>
                  {source.status !== "OBSERVED" && (
                    <p className="small mt-2" role="status">
                      <strong>
                        {source.status === "UNAVAILABLE"
                          ? "Fonte indisponível."
                          : "Sem sinais aderentes."}
                      </strong>{" "}
                      {source.detail}
                    </p>
                  )}
                  <ul className="list-unstyled my-2">
                    {source.signals.slice(0, 3).map((signal) => (
                      <SignalRow
                        key={signal.url + signal.topic}
                        signal={signal}
                        source={source}
                        date={collection.collectionDate}
                      />
                    ))}
                  </ul>
                  {source.signals.length > 3 && (
                    <details>
                      <summary>
                        Outros {source.signals.length - 3} sinais
                      </summary>
                      <ul className="list-unstyled">
                        {source.signals.slice(3).map((signal) => (
                          <SignalRow
                            key={signal.url + signal.topic}
                            signal={signal}
                            source={source}
                            date={collection.collectionDate}
                          />
                        ))}
                      </ul>
                    </details>
                  )}
                </article>
              ))}
            </div>
          </>
        )}
      </div>
    </section>
  );
}
