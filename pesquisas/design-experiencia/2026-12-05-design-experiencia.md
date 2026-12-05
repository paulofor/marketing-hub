# Radar Design de Experiência — 05/12/2026

Triagem da [listagem cs.HC](https://arxiv.org/list/cs.HC/recent) de 04/12 (23 entradas na consulta de hoje), buscas complementares em artigos de marketing e relatórios de mercado. Seleção de achados não discutidos nas rodadas recentes. Estudos de arXiv são preprints; aplicações e mecanismos propostos não constituem evidência de vendas.

## 1. CamAct — memória que conduz a ações verificadas

[Yang et al., 03/12/2026](https://arxiv.org/html/2612.05205v1), tabelas 2–4 e seção 5.3. Em 400 tarefas de uso de álbuns pessoais, o mesmo modelo DeepSeek-V4.1-Flash obteve 69,25% de sucesso no CAMACT-CLAR, 58,5% no Codex, 52,25% no CamRoll e 48,75% no Mem0. CAMACT-CLAR consumiu 167,70 milhões de tokens agregados do agente contra 494,23 milhões do Codex. Com GPT-6.1-Terra, 80,75% contra 67,5% no Codex; tokens 66,23 contra 376,72 milhões. Em 233 tarefas com operação de escrita e leitura correspondente, conferiu o objeto persistido em 209, contra 134 no Codex e 29 no CamRoll. Sem feedback de execução, o método caiu para 63% de sucesso.

Mecanismo de interação: registrar evidências, requisitos e recibos de ações permite conferir o estado produzido e identificar dúvidas antes de executar. Aplicação: AI Hub/Faszlo podem registrar objetivo, evidência, operação, ID persistido e validação subsequente. Experimento: mesmo LLM com/sem controlador de ações, medir conclusão integral, retrabalho, custo e operações indevidas. Limites: benchmark específico de fotografias, usuário e juiz simulados, custos em tokens não representam custo financeiro total; não implica superioridade geral dos harnesses.

## 2. TraceMetis — compreender agentes por objetivos

[Zhang et al., 03/12/2026](https://arxiv.org/html/2612.05953v1), seção 6. Estudo de campo com 14 usuários, 142 sessões e 474 comparações de pares. Entre 948 árvores avaliadas, 78,7% foram consideradas úteis para entender a execução em relação ao transcript; 74,2% nas sessões de até 220 ações e 86,8% acima de 450. Um participante produziu 52,3% dos votos; excluindo-o, 77,2% das árvores foram consideradas úteis.

Mecanismo hipotético: hierarquia de objetivos organiza ações dispersas e reduz a reconstrução mental do trabalho. Aplicação: AI Hub pode exibir objetivos, tentativas, falhas, desvios e entregas com links para os logs. Experimento: comparação controlada entre logs, resumo cronológico e árvore, medir identificação objetiva de erros, tempo e falsas interpretações. Limites: utilidade autorrelatada, não teste randomizado de compreensão objetiva; árvore reconstruída pode omitir ou inventar justificativas.

## 3. StressTalk — sensor não substitui a interpretação humana

[Fu et al., 30/11/2026](https://arxiv.org/html/2612.00283v1), seções 4–5. Estudo cruzado de seis semanas com 21 participantes analisados. Relatos de estresse ou incerteza ocorreram em 21% dos períodos fisiologicamente quietos e 22% dos episódios sinalizados pelo sistema. O diálogo capturou mais descrições de emoções (24% versus 7,3% dos eventos estressantes, média por participante), mas exigiu 6,3 versus 1,2 minutos diários. Quinze de 21 preferiram o diálogo para acompanhamento prolongado.

Mecanismo hipotético: contexto e perguntas permitem recordar episódios e explicar interpretações subjetivas, mas também podem induzir respostas. Aplicação: UX adaptativa consentida deve tratar sinais como hipóteses e permitir correção, resposta breve ou silêncio; não inferir emoções para publicidade. Experimento: feedback contextual neutro versus formulário, com mesmo número de oportunidades e teste de perguntas indutivas. Limites: amostra jovem, pequena, protocolos distintos em frequência, duração e formato; ausência de referência independente de estresse subjetivo. Sem card: saúde/auto-observação não é coleção comercial nem evidência de prazer audiovisual.

## 4. Credibilidade de influenciadores — síntese quantitativa

[Wang, Xu e Lin, 03/11/2026, Social Sciences](https://doi.org/10.3390/socsci15110762), seções 3–5. Complemento de novembro ainda não localizado nas buscas por duplicação no repositório. Meta-análise de 50 estudos e 117 tamanhos de efeito: associação com intenção de compra de r=0,38 para credibilidade geral (IC95% 0,30–0,47), 0,38 para expertise, 0,30 para confiabilidade e 0,26 para atratividade. Associação global mais forte para influenciadores virtuais (0,52) que humanos (0,32; p=0,02), mas sem diferenças significativas para as três dimensões isoladas. Não é comparação de médias de credibilidade nem de vendas.

Mecanismo hipotético: informação competente e verificável reduz incerteza. Aplicação: testar apresentadores humanos e virtuais identificados, com demonstração real; não inventar testemunhos. Experimento: desenho fatorial tipo de apresentador x demonstração verificável, mesma oferta, medir compreensão, confiança, intenção e pagamento. Limites: heterogeneidade I²=92–96,8%, coeficientes harmonizados, sem avaliação formal de risco de viés, poucos efeitos virtuais; moderador sensível à exclusão de estudos. Card escolhido: momentos-de-compra-b2c.

## 5. O realismo do avatar depende do restante da mensagem

[Pan et al., 02/12/2026, Journal of Research in Interactive Marketing](https://doi.org/10.1108/JRIM-06-2026-0569), [resumo indexado](https://www.scilit.com/publications/eff4d37035aade7d3a4368ccbf0df356). Um estudo de campo e três experimentos (156, 152 e 220 participantes) sugerem que avatares humanizados obtiveram maior intenção de compra em condições estáticas, não nostálgicas e emocionais, enquanto animados foram favorecidos com apelos nostálgicos e racionais. A vantagem do aspecto humano diminuiu no formato dinâmico.

Mecanismo proposto pelos autores: congruência entre pistas da mensagem e simulação mental do uso do produto. Aplicação: testar o conjunto narrador, formato e mensagem em vez de otimizar fotorrealismo isoladamente. Experimento: avatar realista versus estilizado, apelo informativo versus emocional, mesmo texto factual e duração, medir compreensão, estranheza e pagamento. Limites: somente resumo acessível; magnitudes e dados do campo não auditados. Sem card até acesso integral, apesar de aderência a momentos-de-compra-b2c.

## 6. A jornada de compra pode começar fora do site

[IAB/Advertiser Perceptions, 03/12/2026](https://www.iab.com/news/iab-releases-ai-impact-on-attribution-study/): pesquisa online de 30/07 a 19/08 com 350 decisores de medição de marcas e agências dos EUA (orçamento anual >= US$1 milhão). 78% reportaram perturbação da atribuição por descoberta via chat; 39% reportaram perda de termos de busca e 63% menor confiabilidade de métricas como tempo e páginas vistas. [WPP/ViewersLogic, 01/12/2026](https://www.wppmedia.com/thought-leadership/nextm-uk-key-takeaways-and-content-2026/disruption-demystified-how-consumers-are-changing): painel consentido de 10 mil pessoas, comunicado relata descoberta de marcas por IA e associação entre exposição publicitária prévia e visita posterior à marca. Não foram auditadas magnitudes nem ajuste de confundidores.

Mecanismo hipotético: parte da avaliação e comparação ocorre antes da chegada à página; visita curta pode refletir decisão já formada, ou desinteresse. Aplicação: página rápida para compradores informados e informações verificáveis para quem explora; pergunta voluntária de origem e eventos reconciliados. Experimento: comparar trajetórias com origem declarada e desfechos reais, randomizar apresentação da página, sem atribuir efeito causal à origem autodeclarada. Limites: relatório IAB declarativo de empresas grandes dos EUA; WPP é resumo comercial observacional. Sem card: evidência de medição ainda indireta e sobreposição com descoberta por agentes em 29/11.

## Síntese e cards

Prioridades: controlador de confirmação pós-ação (CamAct), árvore de objetivos (TraceMetis), validação de credibilidade e adequação do avatar (Íris/Têmis). A arquitetura proposta para o AI Hub combina contexto, intenção, restrições, proveniência e verificação de estado persistido. Ainda é uma hipótese de integração.

Um card: [JSON](cards/2026-12-05-credibilidade-influenciadores.json), [fonte](cards/fontes/2026-12-05-credibilidade-influenciadores.md). Chave credibilidade-influenciador-virtual-intencao-compra; coleção momentos-de-compra-b2c por aderência a intenção e avaliação de ofertas, não por evidência neural. Guia da API consultado na main; validade de 45 dias conforme exemplo. SHA-256 b65bf254698b2af35d82b5c9535818f634f06b0c980f6bd2fe96a8934ede0491. CamAct e TraceMetis também permanecem apenas no relatório por ausência de coleção aderente. Nenhuma submissão editorial, ativação ou arquivamento.
