# Product Discovery Worker

Worker operacional da Descoberta de Produtos PDE v1.

## Responsabilidade

- consumir pendências do backend em `/api/internal/product-discovery/productdiscovery/v1/research/stage-executions/pending`;
- pesquisar sinais públicos sem coletar dados pessoais;
- operar em `DISCOVER_MARKETS` para organizar até três candidatas factuais ou em
  `VALIDATE_MARKET` para aprofundar um mercado informado;
- solicitar ao backend a cobertura persistida da categoria no Instagram, sem receber a credencial Meta;
- cruzar busca pública, fontes editoriais fornecidas, artigos versionados de `/pesquisas`,
  ofertas e cobertura Meta;
- sintetizar candidatas vinculadas aos identificadores das evidências, sem assumir a estratégia da Atena;
- reportar sucesso ou falha ao backend.

Cada pendência chega com lease exclusivo. O worker processa uma execução por vez,
renova o lease ao registrar o plano e o repete nos callbacks. Se o processo cair, o
backend recupera o ciclo após vinte minutos; uma tentativa antiga não pode sobrescrever
a retomada.

O worker não cria produto, hipótese, landing, campanha ou gasto de mídia.

Argos usa duas chamadas separadas e auditáveis quando o Codex está habilitado: uma planeja as
consultas e outra organiza somente os fatos coletados. Prompt, resposta bruta, modelo, tokens
disponíveis e URLs ficam ligados ao ciclo. Se o modelo estiver desligado, o modo determinístico
preserva a coleta, mas retorna zero candidatas em vez de repetir sugestões genéricas.

A biblioteca interna declara `/pesquisas` como fonte de verdade em
`research-library/source-manifest.json` e é gerada deterministicamente por
`npm run build:research-library`. O índice
materializado na imagem preserva caminho, hash e trechos dos Markdown versionados de `/pesquisas`;
esses artigos inspiram lentes de investigação, mas nunca substituem confirmação pública de demanda.

Testes locais, pull requests e a construção da imagem materializam a biblioteca a partir do checkout
vigente. O índice é um artefato ignorado pelo Git para não disputar merge com sua fonte; a imagem
imutável ligada ao SHA preserva exatamente o conteúdo usado por Argos.

Em ciclos B2C para Instagram, Argos registra no plano uma consulta Meta com país,
plataforma e termos específicos. O backend cria ou reutiliza o acompanhamento canônico e
retorna status, modo de coleta, anúncios aderentes, anúncios ativos, anunciantes e
atualidade. A evidência Meta fica separada das ofertas comparáveis: anúncio ativo indica
presença e investimento aparente, nunca venda comprovada.

O mesmo plano pesquisa afeto e pertencimento, reconhecimento e alívio de esforço como territórios
de valor que precisam de evidência. A candidata deve entregar um resultado pronto com entrada
mínima, sem transferir prompting, configuração, montagem ou conhecimento de IA ao consumidor. O
gate privado observa `READY_RESULT_USED` antes de permitir priorização final.

## Variáveis

- `BACKEND_BASE_URL`: URL do backend principal. Padrão: `http://191.252.181.168`.
- `PRODUCT_DISCOVERY_POLL_INTERVAL_MS`: intervalo de polling. Padrão: `60000`.
- `PRODUCT_DISCOVERY_MAX_SEARCH_RESULTS`: máximo total de resultados públicos usados no ciclo. Padrão: `30`.
- `PRODUCT_DISCOVERY_MIN_SEARCH_QUERIES`: mínimo de consultas diferentes por ciclo antes de encerrar a busca. Padrão: `10`.
- `PRODUCT_DISCOVERY_MAX_SEARCH_QUERIES`: teto de consultas diferentes por ciclo. Padrão: `24`.
- `PRODUCT_DISCOVERY_MAX_RESULTS_PER_QUERY`: máximo de resultados aproveitados por consulta, para evitar que uma única frase domine a evidência. Padrão: `5`.
- `PRODUCT_DISCOVERY_HEALTH_HOST`: host do servidor HTTP de health. Padrão: `0.0.0.0`.
- `PRODUCT_DISCOVERY_HEALTH_PORT`: porta interna do servidor HTTP de health. Padrão: `8080`.
- `PRODUCT_DISCOVERY_HEALTH_PUBLISHED_PORT`: porta publicada no host pelo Compose. Padrão: `18081`.
- `PRODUCT_DISCOVERY_HEALTH_BIND_ADDRESS`: endereço publicado para health e observabilidade. Padrão: `0.0.0.0`.
- `PRODUCT_DISCOVERY_SEARCH_PROVIDER`: provedor dedicado de busca. Aceita `brave`,
  `tavily`, `serpapi` ou `duckduckgo`. Quando vazio, o worker escolhe pela primeira
  chave disponível nesta ordem: Brave, Tavily, SerpAPI e DuckDuckGo.
- `BRAVE_SEARCH_API_KEY`: chave da Brave Search API.
- `BRAVE_SEARCH_API_KEY_FILE`: arquivo com a chave da Brave Search API. Use em
  produção para não expor segredo em variável direta.
- `TAVILY_API_KEY`: chave da Tavily Search API.
- `SERPAPI_API_KEY`: chave da SerpAPI.
- `PRODUCT_DISCOVERY_SEARCH_COUNTRY`: país usado na busca. Padrão: `br`.
- `PRODUCT_DISCOVERY_SEARCH_LANGUAGE`: idioma usado na busca. Padrão: `pt-br`.
- `ARGOS_CODEX_ENABLED`: habilita planejamento e síntese factual pelo Codex. Padrão operacional: `true`.
- `ARGOS_CODEX_MODEL`: modelo das duas fases. Padrão: `gpt-6.1-sol`.
- `ARGOS_CODEX_REASONING_EFFORT`: esforço comum das duas fases. Padrão: `medium`, suficiente para
  o contrato estruturado sem ocupar o executor com raciocínio excessivo.
- `ARGOS_CODEX_PLAN_REASONING_EFFORT` e `ARGOS_CODEX_SYNTHESIS_REASONING_EFFORT`: sobrescrevem o
  esforço de uma fase específica quando houver evidência operacional para isso.
- `ARGOS_CODEX_TIMEOUT_MS`: timeout individual comum das duas fases. Padrão: `600000`.
- `ARGOS_CODEX_PLAN_TIMEOUT_MS` e `ARGOS_CODEX_SYNTHESIS_TIMEOUT_MS`: sobrescrevem o timeout da fase
  correspondente e preservam no erro qual etapa realmente excedeu o limite.
- `ARGOS_MARKET_EXPANSION_MAX_ATTEMPTS`: rodadas totais na mesma execução `DISCOVER_MARKETS`,
  limitadas entre `1` e `3`. Padrão: `3`; a primeira usa o escopo inicial e as demais exigem lente
  adjacente e evidência nova.

Na descoberta ampla, as consultas são intercaladas por finalidade. O worker reserva resultados para
alternativas públicas pagas, ciência e Instagram antes de preencher o relatório com relatos gerais;
o volume total e o número de consultas continuam limitados pelas variáveis acima. Briefings no
formato “público foco em tema” preservam o público para a síntese, mas usam somente o tema amplo nas
consultas comerciais auxiliares. O encerramento antecipado exige as mesmas dez ofertas únicas do
gate do backend, deduplicadas pela identidade canônica de marketplace, título e produtor.

## Deploy

O workflow `Product Discovery Worker CI` publica o container no host operacional de
agentes `163.245.202.80`. O host legado `191.252.120.96`, com 957 MB de RAM, não
deve voltar a receber Argos.

No deploy de produção, o provider padrão é Brave, com busca direcionada ao Brasil
(`PRODUCT_DISCOVERY_SEARCH_COUNTRY=br`, `PRODUCT_DISCOVERY_SEARCH_LANGUAGE=pt-br`).
A chave deve existir no servidor em:

```bash
/root/infra/brave-token/brave_api_key
```

O workflow preserva esse arquivo operacional sob controle de `root`, reutiliza o
UID/GID `1000:1000` fixado no contrato da imagem e cria uma cópia modo `0400` em
`/root/infra/argos/secrets/brave_search_api_key`. Antes de substituir o serviço,
ele monta essa cópia como Docker secret em `/run/secrets/brave_search_api_key` e
executa o mesmo carregamento usado pelo worker. Ausência, arquivo vazio ou falta
de permissão bloqueiam o deploy sem imprimir a credencial. Preflights, recriação
e limpeza possuem limites próprios para não monopolizar a fila do VPS.

Antes de autenticar no registry ou substituir o container, o deploy exige duas
leituras consecutivas de capacidade segura do VPS, incluindo carga, memória,
pressão de I/O e resposta do Docker. O login no GHCR repete somente falhas
transitórias conhecidas e rejeita imediatamente credenciais inválidas. Se a
recriação exceder o prazo, a segunda tentativa apenas reconcilia o projeto sem
forçar outra recriação completa.

## Health operacional

O worker expõe `GET /healthz` e `GET /health` na porta interna `8080`. Em
produção, o Compose publica o endpoint em `0.0.0.0:18081` para leitura pelo MCP.

O endpoint `GET /ops-product-discovery-observability-v1/logfile` expõe as linhas
operacionais recentes sem incluir chaves de API. Quando todas as consultas externas
falham, o ciclo falha e bloqueia a tarefa; resposta vazia não mascara o provider.

O payload informa o provider ativo, status da chave Brave sem revelar o segredo,
último polling, último ciclo processado e o desfecho mais recente do navegador
público da Meta:

```json
{
  "service": "product-discovery-worker",
  "status": "UP",
  "activeSearchProvider": "brave",
  "braveSearch": {
    "keyStatus": "CONFIGURED",
    "keySource": "file"
  },
  "metaPublicBrowser": {
    "enabled": true,
    "engine": "chromium",
    "lastCollection": null
  },
  "lastCycleProcessed": null
}
```

## Biblioteca pública da Meta

Em ciclos B2C orientados ao Instagram, o backend prepara e congela uma consulta
oficial da Biblioteca de Anúncios. Argos abre essa URL em uma sessão Chromium
efêmera, sem login, cookies persistentes ou credenciais, confirma os filtros
Brasil, Instagram e anúncios ativos e observa no máximo 12 cards já carregados.
Antes de enviar a solicitação, o worker compila a frase livre planejada para o
contrato de dois a cinco termos específicos aceito pelo backend. Uma rejeição
HTTP 4xx desse contrato encerra a tentativa como falha interna corrigível; ela
nunca pode ser relatada como indisponibilidade da Meta ou ausência de mercado.

`OBSERVED` e `EMPTY` só são registrados quando a interface confirma os filtros.
CAPTCHA, login, bloqueio, timeout ou mudança de layout geram
`FALLBACK_REQUIRED`; a tela administrativa então oferece a sessão humana
supervisionada. Presença e longevidade de anúncios são sinais de investimento e
nunca são contabilizadas como vendas.

Variáveis operacionais:

- `ARGOS_META_BROWSER_ENABLED` — habilita a tentativa pública, padrão `true`;
- `ARGOS_META_BROWSER_MAX_ADS` — limite de cards, padrão `12` e teto `25`;
- `ARGOS_META_BROWSER_TIMEOUT_MS` — timeout da sessão, padrão `45000`;
- `ARGOS_META_BROWSER_EXECUTABLE_PATH` — sobrescreve o Chromium empacotado somente
  quando uma topologia controlada exigir.

## Provedor recomendado

Use Brave como primeiro provedor dedicado (`PRODUCT_DISCOVERY_SEARCH_PROVIDER=brave`)
porque entrega resultados web estruturados a partir de índice próprio e preserva melhor
o sinal bruto de dor, lacuna e concorrência. Tavily é útil quando a pesquisa precisar
de conteúdo mais pronto para agente. SerpAPI é útil quando a validação depender
especificamente do que aparece no Google.

DuckDuckGo fica apenas como fallback sem chave e não deve ser considerado evidência de
escala suficiente para decisões comerciais fortes.

## Execução local

```bash
PRODUCT_DISCOVERY_SEARCH_PROVIDER=brave \
BRAVE_SEARCH_API_KEY=... \
ARGOS_CODEX_ENABLED=true \
npm test
npm start
```

## Monitor de tendências de Argos v1

Em PLAY, o executor coleta uma vez por dia UTC, mesmo sem um ciclo de produto aberto. O Google Trends fornece temas em alta no Brasil. O Google Notícias fornece cobertura dos últimos 30 dias para até cinco termos configurados em `ARGOS_TREND_TOPICS`, separados por vírgula (padrão `slopaganda`). Uma lista vazia mantém apenas a descoberta aberta. A coleta usa RSS público sem chaves ou inferência paga.

Cada fonte registra até dez sinais, estado e eventual falha. Uma falha na fonte volta a ser consultada na próxima coleta diária. O executor disponibiliza a fotografia no seu servidor operacional em `/trend-radar/v1/collection` e envia ao backend apenas a data. A origem da leitura pelo backend é fixa por implantação (`argos.trends.executor-url`). Antes do aviso, a fotografia é gravada por troca atômica de arquivo no volume dedicado. Se o aviso falhar ou o executor reiniciar, ele reapresenta a mesma fotografia e o backend reconhece o recibo pela data. O volume conserva somente a última fotografia e permite retomar a entrega mesmo em STOP. STOP impede novas coletas. O backend conserva o histórico e a tela mostra as últimas quatorze coletas.

O botão **Preparar pesquisa** leva o tema e a fonte ao formulário de descoberta. A pesquisa só começa ao enviar esse formulário. O monitor observa a circulação pública dos termos, com uso editorial e factual. O exemplo *slopaganda* pode motivar uma pauta de educação midiática ou investigação de ferramentas de verificação de origem.
