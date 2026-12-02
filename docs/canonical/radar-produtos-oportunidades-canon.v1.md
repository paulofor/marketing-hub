# Radar de Produtos e Oportunidades — cânone v1

> Estado arquitetural: `TEST`. Argos usa o executor versionado de descoberta de produtos para
> consumir ciclos de pesquisa originados por dossiês. A promoção para autonomia premium continua
> condicionada a Codex, sandbox, MCP e telemetria completos conforme
> `premium-ai-agent-architecture-canon.v1.md`.

## Objetivo

Transformar evidências públicas e auditáveis de mercado em uma fila diária de pesquisa e validação comercial. O Radar reduz dispersão, mas não substitui experimento próprio, venda confirmada ou decisão humana.

## Responsabilidades

- A pesquisa Hotmart é executada exclusivamente pelo Agente Radar em navegador isolado, com acesso somente de leitura. Usuário, senha, cookies e tokens não podem ser persistidos no Marketing Hub, em código ou em logs.
- ClickBank permanece como capacidade isolada, mas seu runtime está suspenso até haver consumo
  comprovado de snapshots pelo Product Discovery; credenciais válidas, por si só, não autorizam coleta.
- A Biblioteca de Anúncios da Meta usa investigação supervisionada; nenhum agente pode raspar a interface, contornar autenticação, CAPTCHA, região ou limite de acesso.
- O backend persiste fontes, sinais, datas, scores, lacunas e recomendações.
- O Agente Radar interpreta somente evidências persistidas e oferece prioridade, hipótese de demanda, saturação, risco, lacunas e próxima ação.
- O Orquestrador pode solicitar análise, mas não transforma recomendação em produto, experimento, publicação ou gasto automaticamente.

## Cadência

- Hotmart: as rotinas automáticas do Marketing Hub ficam desativadas. O Agente Radar executa a pesquisa diária pelo navegador do próprio ambiente e registra fontes, data, evidências e lacunas no Radar.
- ClickBank: sem ciclos automáticos no estado vigente. A reativação exige consumidor validado,
  persistência sem duplicidades e comprovação de uso em decisão comercial antes de definir cadência.
- Meta Ads: observações supervisionadas entram quando cadastradas e são consolidadas no ranking diário.
- Falha ou ausência de credencial deve aparecer como lacuna; nunca deve ser convertida em sinal negativo do mercado.

## Critérios de priorização

Cada oportunidade deve preservar fonte e data. O ranking combina qualidade da página, aquecimento público, recência e saturação. Popularidade, temperatura, gravity, quantidade de anúncios ou longevidade são sinais; nenhum deles comprova vendas.

Saídas permitidas: `PRIORITIZE`, `OBSERVE`, `RESEARCH_MORE`, `SATURATED_REQUIRES_ANGLE` e `DO_NOT_PRIORITIZE`. Toda saída deve explicar evidências, lacunas e próxima ação.

## Limites de autoridade

O Radar não copia marca, texto, criativo ou produto; não cria produto ou experimento; não altera preço; não publica; não envia comunicação; não ativa mídia; não gasta. Uma oportunidade só se torna comercialmente validada por vendas reais, entrega satisfatória e métricas próprias do Marketing Hub.

## Observabilidade

Pesquisas e coletas devem registrar fonte, URL, evidência bruta relevante, status, volume, falha e correlação do job sem expor credenciais. A tela deve mostrar fonte indisponível e ausência de evidência explicitamente. O agente Hotmart não pode escrever, afiliar, comprar, alterar produto, conta ou configuração na plataforma.

## Monitor diário de tendências de Argos v1

Argos também acompanha sinais anteriores à existência de uma oferta. Em PLAY, seu executor lê diariamente o RSS de buscas em alta do Google Trends no Brasil e a cobertura dos termos acompanhados no Google Notícias. A busca aberta descobre termos sem lista prévia. O primeiro assunto editorial acompanhado é *slopaganda*. A amostra registra até dez sinais por fonte e preserva título, origem, URL, data e estimativa de buscas quando disponível.

O backend conserva uma leitura imutável por dia UTC, inclusive fontes indisponíveis ou sem resultados. A tela **Radar de oportunidades** permite escolher a coleta e preparar uma pesquisa de descoberta com a evidência original. Atena mantém a decisão estratégica. A preparação do rascunho não inicia tarefa, mídia, publicação ou inferência.

A utilidade a medir é a parcela de sinais com procedência que leva a pesquisas e hipóteses aproveitadas. Viabilidade de um novo mercado requer validação própria. A recorrência de manchetes ou o volume de buscas não estima vendas nem ausência de concorrência.
