# Radar de Design de Experiência — 2026-12-03

Escopo: listagem cs.HC de 03/12 (19 entradas), com seis trabalhos selecionados, todos depositados em 02/12/2026. https://arxiv.org/list/cs.HC/recent. Estudos externos não constituem prova de resultado comercial.

## 1. Shell or Screen? — contexto compartilhado de agentes
Zhao et al. https://arxiv.org/html/2612.04217v1 (seções 3–4).
- Descoberta/evidência: benchmark de 207 tarefas e 15 modelos. Em 61 tarefas com sete modelos, lembrar o agente de verificar a situação resultou em sucesso médio de 44%; fornecer fatos relevantes elevou a 67,9%; explicitar também a intenção levou a 82,2%. Opus 5.5 passou 59,9% do conjunto completo, GPT-6 Astra 52,2% e GPT-6.1 Sol 48,8%, nas configurações testadas. Todos ficaram abaixo de 40% nas tarefas de atividades em andamento.
- Mecanismo interpretativo: o significado da solicitação depende de conhecimento compartilhado, estado do ambiente e atividades concorrentes.
- Produto: AI Hub/Faszlo: camada de observação do ambiente, resolução de referências, proteção de trabalho em andamento, verificação da intenção e comunicação de impedimentos.
- Experimento: mesmo modelo, prompt simples versus inventário relevante do estado, versus estado mais interpretação; medir sucesso, intervenções, efeitos colaterais e tokens. Usar tarefas inéditas.
- Limites: benchmark controlado, fatos e intenções fornecidos pelos pesquisadores não são uma solução automática de recuperação; não mede experiência humana diretamente nem compara GPT-6.2.

## 2. CCDIP — inferência de perfis cognitivos por planejamento inverso
Banerjee et al. https://arxiv.org/html/2612.04336v1 (seções 4–6).
- Descoberta/evidência: 40 participantes inicialmente, 230 episódios válidos de 240 em simulador 2D de direção. Modelo com custos de atenção e heurísticas ajustou melhor 212/230 episódios segundo critério BIC. Correlação entre colisões simuladas e humanas r=0,57 em episódios usados no ajuste. ICC do custo de atenção 0,71; penalidade de colisão 0,82.
- Mecanismo interpretativo: decisões são condicionadas por custos de processamento e risco, não apenas objetivo final; planejamento inverso estima parâmetros a partir de ações.
- Produto: Psique poderia testar um modelo explícito de custo de atenção e valor de ações antes de recorrer a um LLM para interpretação semântica.
- Experimento: ajustar parâmetros com navegações consentidas e prever novos percursos e escolhas; comparar com personas por prompt e modelo sem custos cognitivos.
- Limites: ajuste dentro da amostra, sem comprovação de transferência à compra ou inferência confiável de emoções; parâmetros não devem ser tratados como diagnósticos pessoais.

## 3. When the Count Becomes the Goal — metas quantitativas mudam as escolhas
Chen e Gao. https://arxiv.org/html/2612.03133v1 (resumo e seção 6).
- Evidência: análise histórica de 37,8 milhões de registros de livros concluídos por 610.464 leitores Goodreads. Livros de dezembro eram 2,1% mais curtos que os demais do mesmo leitor-ano antes do desafio anual e 5,3% mais curtos depois. A diferença aumentava perto de 31/12; contagem de livros concluídos cresceu em relação às páginas.
- Mecanismo interpretativo: proximidade do prazo pode incentivar a escolha de unidades fáceis, em vez de maior esforço.
- Produto: dashboards de cursos e agentes devem medir realização do objetivo e qualidade, além de contagem de tarefas.
- Experimento: metas por quantidade versus metas por domínio de habilidades com feedback de qualidade; medir aprendizagem, satisfação e desistência.
- Limites: dados encerrados em 2016, lançamento simultâneo, registros não equivalem a tempo efetivo; não isola efeito causal da gamificação nem comprova efeito comercial.

## 4. Synthetic Reference Audio — planejamento sonoro antes da escolha do áudio
Weber et al. https://arxiv.org/html/2612.03517v1 (seções 5–8, tabela 2).
- Evidência: 13 profissionais, desenho contrabalanceado, cena de 44 segundos. Autoria percebida 0–10: sem assistência 8,69; recomendação 5,00; geração 5,23; spotting 8,21. Fornecimento de sons reduziu autoria, propriedade e orgulho significativamente; spotting não apresentou diferença significativa, sem provar equivalência.
- Mecanismo interpretativo: guiar a estrutura do trabalho pode preservar controle; qualidade do material também pode explicar efeitos.
- Produto: Apolo marca onde e por que inserir sons, permite edição e aprovação, e seleciona acervo licenciado ou geração. Áudio sintético como consulta para busca de gravações reais é uma extensão experimental.
- Experimento: comparar montagem automática com spotting editável, avaliando retrabalho, tempo, autoria e qualidade cega; medir retenção e pagamentos em teste separado.
- Limites: spotting simulado por especialista, amostra pequena, cenas curtas, apenas cinco participantes viram demonstração do híbrido (quatro avaliaram como melhoria); sem teste prático do híbrido, sem medida de prazer do espectador ou vendas.
- Card: video, design-sonoro-spotting-antes-selecao-audio.

## 5. Boring Killer — estranhamento narrativo estruturado
Zhang et al. https://arxiv.org/html/2612.03574v1 (conferência UbiComp Companion, 11–15/10/2026; depósito 02/12).
- Evidência: 93 narrativas produzidas em 96 tentativas, seis backends, oito clipes. Regime com três fases e quatro lentes de estranhamento melhorou nota literária atribuída por LLMs em cinco backends; diferenças de +0,23 a +0,36 em escala 1–5, quatro intervalos bootstrap excluíram zero. Gemma 4 E4B: -0,04.
- Mecanismo hipotético: reinterpretar objetos familiares por perspectivas distintas pode criar novidade compreensível.
- Produto: roteiros do Marketing Hub que mantêm o produto reconhecível e variam a perspectiva narrativa.
- Experimento: narrativa literal versus metáfora contextual versus mudança progressiva de perspectiva; medir surpresa positiva, compreensão, estranheza e retenção com pessoas reais.
- Limites: avaliação por LLMs, concordância moderada/baixa (rho=0,44 no composto); não mediu tédio, surpresa, prazer ou comportamento humano. Sem card por evidência indireta.

## 6. Assistência bilateral no compartilhamento
Wang et al. https://arxiv.org/html/2612.03478v1 (resumo, seções 6–7).
- Evidência: entrevistas com 19 participantes; protótipos Slack (11 pessoas, seis dias) e mobile (cinco duplas, quatro dias). Receptores mostraram maior aceitação de mensagens de compartilhamento elaboradas com IA do que de respostas produzidas com IA.
- Mecanismo interpretativo: compartilhar algo pode sinalizar interesse, enquanto responder pessoalmente sinaliza atenção e reciprocidade.
- Produto: assistentes de relacionamento ajudam a organizar e propor mensagens, mas preservam a contribuição pessoal nas respostas sensíveis; identificação verdadeira da automação.
- Experimento: comparar rascunho editável, resposta humana e mensagem automatizada identificada; medir qualidade percebida, confiança e continuidade voluntária.
- Limites: estudo qualitativo pequeno e breve, não demonstra causalidade nem eficácia em vendas.

## Seleção editorial e integridade
Guia consultado na main: https://github.com/paulofor/marketing-hub/blob/main/harness-library-api/docs/guia-uso-api-cards.md (blob 2d38df09cdb01ad604c3edc88a57a22011c092d1). Coleções válidas: video, prazer-audio-visual, neuromarketing, momentos-de-compra-b2c.
Um candidato a DRAFT: cards/2026-12-03-spotting-design-sonoro.json; fonte cards/fontes/2026-12-03-spotting-design-sonoro.md; SHA-256 2684776c6c39313f4b7a52d3ef04c458f5709054a18d7a40e63db65919f02f09, calculado sobre cópia local com blob Git idêntico ao recuperado da branch. Validade de 45 dias conforme exemplo do guia.
Shell or Screen, CCDIP, gamificação e compartilhamento ficaram apenas no relatório por não se enquadrarem diretamente nas coleções ou por exigirem transferência não validada para marketing. Boring Killer tem aderência criativa, mas não evidência humana suficiente. Nenhuma revisão editorial, ativação ou arquivamento solicitado.

## Prioridades
1. Contexto compartilhado como componente do harness: identificar fatos necessários e intenção antes de executar.
2. Psique: testar inferência comportamental quantitativa e generalização fora da amostra.
3. Apolo: separar planejamento sonoro, escolha de material e montagem, medindo qualidade e retrabalho.
4. Evitar otimização de contagem que sacrifique o objetivo real do usuário.
