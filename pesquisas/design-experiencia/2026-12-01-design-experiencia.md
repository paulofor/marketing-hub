# Radar Design de Experiência — 01/12/2026

Triagem da listagem [cs.HC de 01/12](https://arxiv.org/list/cs.HC/recent), com 51 entradas naquele dia. Seleção de sete trabalhos, todos preliminares ou de caráter exploratório. Datas de listagem não equivalem a publicação revisada por pares. Comparação com os assuntos das rodadas de 21–30/11. Os mecanismos a seguir são interpretações, não resultados neurais demonstrados.

## 1. FRAME VR — a adaptação entregue precisa ser medida
[Sribabu et al., arXiv:2611.41597v1](https://arxiv.org/html/2611.41597v1), listado em 01/12.
- Descoberta e evidência: 36 mulheres assistiram a três filmes em VR, em condições fixa, adaptativa e replay. Das 108 escolhas adaptativas, 36 seguiram a direção requerida pela regra (36/51 com sinal utilizável), 57 recorreram à ordem de reserva e 15 não corresponderam à direção apesar de sinal utilizável. A adequação exata da intensidade foi 23/36 no adaptativo e 13/36 em cada controle; diferença ajustada adaptativo–replay +23,8 pp (IC95% −2,8 a +50,3), inconclusiva. Nenhuma das 36 comparações amplas passou a correção Holm. Quatro de 35 respondentes perceberam possível resposta do filme.
- Mecanismo hipotético: movimento facial, emoção sentida e intensidade desejada não são equivalentes; o estoque de cenas e a janela de leitura limitam a entrega.
- Produto: criar alternativas narrativas e registrar a sequência realmente entregue; oferecer controle explícito de intensidade.
- Experimento: sequência fixa versus escolha explícita versus adaptação opcional, medir adequação, compreensão, abandono e retorno voluntário.
- Limites: conteúdo de nojo, amostra pequena específica, um headset, dificuldades de escala e reprodução. Não demonstra prazer, leitura de emoções, vendas ou conversão; evitar sensoriamento biométrico sem consentimento e alternativa funcional.
- Card: video-adaptativo-expressao-facial-preferencia-intensidade, coleção video.

## 2. Simuladores de clientes pequenos e especializados
[Veyret et al., Orange Research, 30/11](https://arxiv.org/html/2611.41302v1).
- Descoberta e evidência: modelos abertos de até 1B ajustados sobre diálogos reais de suporte de telecomunicações. Qwen2.5-0.5B-Instruct ajustado obteve Elo de realismo 1103 frente a humanos 1111 e GPT-4o-mini por prompt 845, em 333 votos. Classificadores C2ST e avaliação humana coincidiram nos extremos, mas juízes LLM divergiram. Elo próximo não prova equivalência de distribuições.
- Mecanismo hipotético: especialização reproduz padrões conversacionais locais, enquanto a orientação para ajudar pode fazer o modelo genérico falar como assistente, não cliente.
- Produto: Psique com simulador especializado opcional para atendimento; separar realismo individual, representatividade coletiva e validade preditiva.
- Experimento: treino e teste separados por cliente, comparação com LLM grande e arquitetura cognitiva; avaliações cegas por especialistas, distribuição de objeções e curvas de resolução.
- Limites: dados pseudonimizados, domínio específico, avaliadores nem todos especialistas, modelos em condições de treinamento distintas; não comprova previsão de compras ou superioridade geral de modelos pequenos. Sem card: avaliação de simuladores de suporte não tem coleção diretamente aderente.

## 3. Memoro 2 — proatividade alinhada à rotina
[Zulfikar et al., arXiv:2611.41402v1](https://arxiv.org/html/2611.41402v1), listado em 01/12, aceito para IUI 2027.
- Evidência: estudo de campo de dez dias com dez idosos. 235 consultas retrospectivas e 229 lembretes proativos; lembretes concentrados pela manhã e consultas à noite. 94% das 365 interações avaliadas por oito participantes foram positivas. Relatos incluíram alterações na fala ao serem gravados e desejo de controles discretos.
- Mecanismo hipotético: memória prospectiva ajuda a cumprir compromissos; o valor da interrupção varia conforme o momento e o contexto social.
- Produto: AI Hub com lembretes configuráveis por horário, controles claros de captura, edição e exclusão; sem gravação indiscriminada.
- Experimento: proatividade por horário fixo versus janela escolhida pelo usuário; medir utilidade, interrupções, correções e tarefas concluídas.
- Limites: amostra selecionada, período curto, incentivo de uso, ausência de controle e avaliações incompletas; não prova benefício cognitivo causal. Sem card: memória e rotina fora das coleções; privacidade complementa registro anterior.

## 4. SocialWeave — comentários ajudam a reconsiderar a próxima escolha
[Liao et al., arXiv:2611.38232v1](https://arxiv.org/html/2611.38232v1), listado em 01/12.
- Evidência: 60 participantes, três interfaces de navegação de vídeos educativos. Trocas da opção inicialmente preferida em 12,5% das decisões por pessoa com comentários estruturados contra 5,3% no protótipo centrado no conteúdo (p=0,031). Cobertura de conceitos semelhante, sem diferença significativa em NASA-TLX. 80% dos participantes SocialWeave fizeram primeira seleção por comentários após 15 min.
- Mecanismo hipotético: uma moldura inicial do assunto pode tornar sinais sociais mais interpretáveis e apoiar a reorientação.
- Produto: apresentar dúvidas e comentários autênticos como recurso opcional após orientação inicial, não como pressão social.
- Experimento: catálogo com comentários desde o início versus após explicação do conteúdo, medir descoberta, precisão, esforço e escolha.
- Limites: dois temas educativos, sessão de uma hora, universitários, não houve randomização do momento de exibição dos comentários nem avaliação de compras. Sem card: experiência de navegação, não produção audiovisual; transferência comercial ainda especulativa.

## 5. IA intermediária pode ajudar após o acordo
[Yang e Nyarko, Stanford, 29/11](https://arxiv.org/html/2611.39295v1).
- Evidência: 344 negociadores em tarefa de venda de domínio, 319 chegaram a acordo e avaliaram satisfação. Após o acordo, entrevistas privadas por IA permitiram propor alternativas sujeitas à aceitação bilateral. 65/75 duplas aceitaram a alternativa (86,7%); satisfação 4,90 versus 5,64/7, diferença +0,74 (IC95% 0,38–1,11). Preço foi mantido em 73/75 propostas, com inclusão de condições não monetárias.
- Mecanismo hipotético: conhecer prioridades privadas pode revelar termos complementares sem exigir concessões de preço.
- Produto: explorar assistência para clarificar condições de contratos e escopo com consentimento bilateral, sem envio automático.
- Experimento: comparação de acordo original e revisão opcional com aprovação de ambos; medir satisfação, conflitos e cumprimento posterior.
- Limites: negociação experimental, não comércio B2C efetivo; aceitação não prova melhoria objetiva de Pareto nem cumprimento real. Privacidade e conflitos de interesse requerem proteção. Sem card por falta de aderência B2C.

## 6. Controle percebido versus controle efetivo em agentes de programação
[Yan, arXiv:2611.40089v1](https://arxiv.org/html/2611.40089v1), listado em 01/12.
- Evidência: reconstrução de 30 episódios públicos; em 17 o controle funcionava como implementado, mas seu escopo não estava visível ao usuário; em três houve quebra clara de proteção bem fundamentada.
- Mecanismo hipotético: diferença entre modelo mental da autorização e alcance real do mecanismo de controle.
- Produto: AI Hub/Faszlo deve verificar permissões na execução real, mostrar o escopo por ferramenta e oferecer recuperação.
- Experimento: injetar cenários de autorização ambígua e comparar interface convencional com mapa de permissões efetivas; medir ações fora do escopo e recuperação.
- Limites: relatos públicos selecionados, análise qualitativa, sem denominador de todas as execuções. Sem card: segurança de agentes de software fora das coleções.

## 7. Intenção de design vai além de requisitos
[Luz et al., University of Waterloo e Autodesk, 30/11](https://arxiv.org/html/2611.41806v1).
- Evidência: estudo exploratório com dez profissionais; cinco temas sobre definição, influências, comunicação, técnicas e artefatos da intenção criativa.
- Mecanismo hipotético: registrar racional de decisões ajuda a preservar objetivos ao iterar.
- Produto: briefings versionados com objetivo, justificativa, restrições, experiência desejada e evidências de validação.
- Experimento: geração iterativa com e sem registro de racional; medir perda de requisitos e retrabalho.
- Limites: qualitativo, sem demonstração causal; complementa Waypoint e estudos anteriores sobre intenções. Sem card: design genérico fora das coleções.

## Síntese
Prioridade para Psique: experimentar SLM especializado com dados consentidos e calibrar separadamente realismo e capacidade preditiva. Para Apolo: verificar entrega e adequação em vídeo adaptativo antes de inferir benefício. Para AI Hub/Faszlo: controles reais por ferramenta e proatividade que respeita a rotina.
Guia consultado na main: https://github.com/paulofor/marketing-hub/blob/main/harness-library-api/docs/guia-uso-api-cards.md (blob 2d38df09cdb01ad604c3edc88a57a22011c092d1). Um card candidato a DRAFT; não realizar revisão editorial, ativação ou arquivamento. Fonte revisada: cards/fontes/2026-12-01-frame-vr-adaptacao-intensidade.md; SHA-256 41c68360cc7d269d26a6ef857f8499b71f9224fb3b251b0ade2c6838d5fd1170.
