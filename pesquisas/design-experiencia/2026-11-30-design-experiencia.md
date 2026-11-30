# Radar de Design de Experiência — 30/11/2026

## Síntese
A [lista cs.HC do arXiv de 30/11](https://arxiv.org/list/cs.HC/new) contém 46 entradas (17 novas submissões). Seis achados selecionados, com prioridade para publicações de 26–27/11 e um artigo comercial de 20/11. O destaque técnico é tornar planos de agentes objetos estruturados de autorização; o destaque comercial é separar a percepção da autoria de IA da utilidade e da intenção de uso. O relatório evita repetir COGENT, RecField, EIP e demais trabalhos das rodadas anteriores.

## 1. Disclosure de IA: autenticidade não equivale à intenção de usar
**Fonte:** Park et al., [AI Disclosure Penalizes Source Authenticity More Than Intended Use](https://arxiv.org/html/2611.37021v1), preprint 27/11/2026.
**Evidência:** dois experimentos randomizados com 1.732 pessoas; respostas geradas por IA receberam rótulos distintos. Efeitos padronizados IA versus humano: autenticidade do autor -0,99; ressonância pessoal -0,45; qualidade informacional -0,24; legibilidade -0,21; intenção de uso -0,44. Qualidade informacional teve associação condicional de 0,406 com intenção de uso, contra 0,090 para autenticidade.
**Mecanismo hipotético:** avaliar quem fala é diferente de avaliar o que é dito.
**Produto/experimento:** comparar conteúdo igualmente transparente com diferentes níveis de evidência verificável; medir compreensão, autenticidade, intenção e uso observado separadamente. Em publicidade, testar rótulo claro versus rótulo com explicação factual adicional.
**Limites:** todos os textos foram gerados por IA; trata-se de conselhos, não compras; associações entre percepções e intenção não identificam causalidade.
**Complemento comercial, não novidade:** Schreiner et al., [Made with AI but why?](https://doi.org/10.1057/s41270-026-00534-7), 27/08/2026, já referenciado no radar neuromarketing de agosto. Três estudos (339, 359 e 359 participantes) não encontraram vantagem sistemática de acrescentar justificativas ao rótulo. No estudo 2B, atitude frente ao anúncio caiu 0,27 ponto; intenção de engajamento apresentou diferença equivalente a zero dentro dos limites predefinidos. Mediações exploratórias sugerem suspeita de persuasão, sem demonstrar mecanismo causal. Não ocultar origem de IA. O novo achado de novembro justifica um card específico de separação entre métricas de percepção e uso, distinto dos cards de saturação de conteúdo sintético.

## 2. Waypoint: planos estruturados como autorização
**Fonte:** Felder, Cena e Chen, TUM, [Waypoint](https://arxiv.org/html/2611.36197v1), preprint 26/11.
**Evidência:** estudo formativo N=10 e comparação intraparticipante N=16. Com interface de planos editáveis, revisão e ajuste duraram 18,0 min versus 8,2 no modo nativo (p=0,001). Intervenções sobre testes/evidências: 20 versus 6; requisitos comportamentais: 15 versus 7. Compromissos avaliáveis cumpridos: 31/33 versus 11/18, contagens descritivas com conjuntos distintos. Média de testes adicionados: 7,6 versus 3,3; custo médio da execução: US$4,15 versus US$3,29. Não houve diferença significativa no questionário de compreensão. Quatorze de 16 preferiram Waypoint para alterações grandes ou arriscadas.
**Mecanismo:** feedback ligado a uma hipótese, decisão ou critério reduz esforço de localizar o trecho relevante; não elimina a revisão seletiva.
**Produto/experimento:** AI Hub/Faszlo: plano versionado com IDs de requisitos, premissas, evidências, autorização e critérios de aceitação. Comparar modo rápido e modo estruturado por risco; medir defeitos escapados, retrabalho, custo e tempo total.
**Limites:** amostra pequena, duas tarefas em um repositório; mais testes não garantem melhor software. Sem coleção aderente, apenas relatório.

## 3. Sinergia humano-IA não é apenas capacidade isolada
**Fonte:** Riedl e Weidmann, [Quantifying Human-AI Synergy](https://arxiv.org/html/2611.36154v1), listagem de 30/11.
**Evidência:** análise de 667 pessoas, 396 questões e 11.008 respostas. Modelo bayesiano estimou ganhos médios de 16 pontos percentuais com Llama-3.1-8B e 24 com GPT-4o sobre humano sozinho; intervalos de credibilidade sobrepostos. Outra base de aconselhamento unidirecional (1.621 pessoas, 65.840 respostas) apresentou ganhos quando a IA acertava e perdas quando errava. Habilidade colaborativa estimada foi distinta da habilidade individual e associada à capacidade de inferir o conhecimento da IA.
**Mecanismo:** coordenação, reparo de mal-entendidos e seleção de contribuições complementares.
**Produto/experimento:** avaliar modelo + harness + operador em tarefas inéditas, comparando agente sozinho, humano sozinho, conselho estático e colaboração iterativa. Medir qualidade, custo e capacidade de corrigir erros.
**Limites:** análise de bases existentes e traços latentes; não demonstra que treinamento de teoria da mente cause ganhos ou que modelos menores igualem maiores em outras tarefas. Sem coleção aderente.

## 4. AtoMix: criar por componentes e recombinar
**Fonte:** Kim et al., [AtoMix](https://arxiv.org/html/2611.35588v1), depositado no arXiv em 26/11; evento Creativity and Cognition de julho/2026, DOI 10.1145/3803784.3807530.
**Evidência:** estudo formativo N=18, comparação N=24. Imagens por canvas 9,5 versus 4,42; prompts 3,26 versus 10,93 palavras; canvases vazios 17,1% versus 28,7%. Resultados significativos conforme artigo. Não equivalem a originalidade comercial ou qualidade do resultado.
**Mecanismo:** externalizar elementos e reutilizá-los permite exploração modular em vez de regeneração integral, reduzindo a necessidade de formular um prompt monolítico.
**Produto/experimento:** banco de elementos criativos no Marketing Hub; explorar conceitos de modo independente, depois recombinar fragmentos mantendo procedência. Comparar qualidade por avaliadores cegos, diversidade, tempo e custo.
**Limites:** tarefa colaborativa de ideação e amostra pequena; métricas de atividade não são conversão. Sem coleção adequada para ideação visual genérica.

## 5. Uma imagem pode deslocar silenciosamente prioridades do projeto
**Fonte:** Kubota et al., [Negotiating Future Visions with AI-Generated Images](https://arxiv.org/html/2611.36135v1), listagem de 30/11.
**Evidência:** análise qualitativa de workshop sobre tecnologias e cidades futuras. Revisões sucessivas tornaram aspectos visuais mais salientes, enquanto finalidades, contexto de uso e infraestrutura perderam atenção; algumas preocupações desapareceram sem rejeição explícita.
**Mecanismo hipotético:** saliência visual e ancoragem na representação disponível.
**Produto/experimento:** registrar requisitos independentemente de mockups; após cada revisão, mostrar quais foram preservados, omitidos ou alterados. Comparar perdas de requisitos em grupos com e sem rastreabilidade.
**Limites:** estudo qualitativo contextual; não estima frequência geral nem impacto comercial. Sem coleção válida.

## 6. Publicidade com IA: heterogeneidade de consumidores
**Fonte:** Frank, Hu e Tanaka, [Implicit Algorithm Aversion](https://doi.org/10.1080/00913367.2026.2741824), Journal of Advertising, publicado online em 20/11/2026; somente resumo disponível nesta rodada.
**Evidência:** pré-teste e seis experimentos, 6.579 avaliações de consumidores no Japão. Anúncios de IA com autoria não revelada frequentemente receberam avaliações favoráveis de criatividade, clareza, credibilidade, imagem mental e intenção de compra; vantagem variou conforme experiência com IA, educação e envolvimento com a categoria.
**Mecanismo proposto:** detecção implícita de sinais artificiais e aversão, evidência indireta.
**Produto/experimento:** testar variações com transparência adequada por categoria e familiaridade com o produto, em vez de assumir superioridade universal de criativos humanos ou sintéticos. Medir pagamentos e compreensão.
**Limites:** resumo não permite auditar magnitudes, desenho e análises completas; intenção não é venda. Não usar o estudo para justificar ocultação de IA. Sem novo card, por falta de acesso integral e sobreposição com autenticidade.

## Cards
Um candidato DRAFT, coleção neuromarketing, cardKey transparencia-ia-autenticidade-intencao-uso-distintas. Aderência: percepção e avaliação de informação comercial, não medição cerebral. Fonte revisada: cards/fontes/2026-11-30-transparencia-ia-autenticidade-uso.md. JSON: cards/2026-11-30-transparencia-ia-autenticidade-uso.json. SHA-256 9af0a403133e0f79cd77d523098000526ad56547f8d205964490ef1466e80e2c. Publicação 30/11/2026, validade 14/01/2027. Guia da API consultado na main; quatro coleções permitidas. Nenhuma revisão editorial, ativação ou arquivamento solicitado.

## Prioridade sugerida
Implementar um experimento de autorização por risco com critérios rastreáveis no AI Hub/Faszlo e separar qualidade informacional, autenticidade e uso real na avaliação de criativos pelo Psique. Testar antes de transformar em política de produção.
