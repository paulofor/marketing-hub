# Radar científico — Prazer audiovisual
Data: 2026-12-05

## Resumo executivo
Três publicações de 04/12/2026 selecionadas. Destaque: representações afetivas aprendidas de julgamentos comparativos de vídeos por LLMs multimodais se aproximam de avaliações humanas e de padrões corticais; isso não prova que a IA sinta emoções ou consiga prever prazer individual. Outros estudos examinam a relação entre novidade e recuperação de memória e as associações entre estratégias de regulação emocional e uso de música. Um card candidato DRAFT. Busca por DOI e título principal no índice GitHub não retornou correspondências; isso não exclui duplicatas fora do índice. Não foram selecionadas novas medições diretas de dopamina, cores, groove, entrainment ou sincronização.

## 1. Geometria afetiva de LLMs multimodais
Du, Lu et al. Multimodal large language models converge towards the human-like geometry of abstract emotion. Nature Machine Intelligence, 04/12/2026. https://doi.org/10.1038/s42256-026-01338-1
Método: 2.180 vídeos e mais de 12 milhões de julgamentos de trios (qual vídeo difere emocionalmente), usados para aprender embeddings SPoSE de 30 dimensões. Comparação com 34 categorias e 14 dimensões afetivas humanas, avaliações de similaridade e fMRI de cinco pessoas. A página do projeto informa 100 participantes e 30.000 julgamentos humanos novos.
Achado: estrutura híbrida de categorias e dimensões contínuas; correlações entre matrizes previstas e observadas em 66 vídeos de validação de 0,83 (LLM) e 0,85 (MLLM). Acurácia de prever escolhas dos próprios modelos em trios retidos de 62,1% e 77,1%, respectivamente, não acurácia de prever prazer humano. Representações multimodais se alinharam a regiões corticais socioemocionais, incluindo junção temporoparietal. Edição de componentes afetivos foi demonstrada.
Mecanismo proposto: aprendizagem de relações semânticas e perceptivas de similaridade afetiva, não mecanismo neural causal nem emoção sentida pela IA.
Evidência moderada para a estrutura representacional no conjunto estudado; baixa para generalização de respostas individuais, prazer ou causalidade neural. Cinco sujeitos na fMRI; desempenho subcortical geralmente baixo; exemplos de edição avaliados também pelo próprio modelo. Resumo, figuras, dados e página do projeto consultados; texto integral final não recuperado, portanto sem card desta fonte nesta rodada.
Aplicação: Psique pode comparar trios de vídeos, aprender representações afetivas e testar em adultos independentes contra notas diretas, valência/ativação e modelos sem vídeo. Apolo pode usar componentes como alvos de edição, com avaliação humana cega e medidas distintas de agrado, compreensão e desconforto.
Código: https://github.com/ReedOnePeck/MLLM_Emotion/tree/main ; dados de julgamentos e embeddings: https://osf.io/wtp98/overview ; fMRI: https://doi.org/10.6084/m9.figshare.26633035 ; página: https://reedonepeck.github.io/ai-emotion.github.io/ . Os vídeos originais têm acesso condicionado e incluem conteúdo sensível; verificar licenças e usar material seguro para pesquisa própria.

## 2. Novidade antes da recuperação de memória
Ramirez Butavand, Barbuzza et al. A novel event improves memory retrieval and divergent thinking in a naturalistic school environment. Scientific Reports, 04/12/2026, versão antecipada revisada. https://doi.org/10.1038/s41598-026-77840-8
Método: quatro experimentos em ambiente escolar, com uma aula nova de neurociência antes de tarefas de recuperação de memória e pensamento divergente.
Achado: a novidade imediatamente antes da recuperação favoreceu a memória, ao contrário de uma hora antes no primeiro experimento; houve benefício no pensamento divergente. A sequência das tarefas também alterou o benefício de memória.
Mecanismo hipotético: novidade pode modular temporariamente processos de recuperação e criatividade por vias parcialmente distintas. Não houve confirmação de dopamina nesta consulta.
Evidência moderada-baixa e provisória; resumo acessível, sem verificação de amostra, tamanho de efeito ou controles completos. Estudantes, aula complexa, não simples estímulo audiovisual. Não demonstrou prazer nem efeito em vendas.
Aplicação: em adultos, comparar uma breve introdução nova com uma familiar, imediatamente antes ou mais cedo que uma tarefa de recordação; controlar duração, conteúdo e esforço. Medir memória e agrado separadamente. Sem card enquanto texto completo não revisado.

## 3. Música e finalidade de regulação emocional
Lei Feng. Music-based emotion regulation and flourishing among Chinese university students: opposing indirect associations through reappraisal and suppression. Frontiers in Psychology, 04/12/2026. https://doi.org/10.3389/fpsyg.2026.1994713
Método: questionários de 852 universitários chineses; correlações, mediação paralela e modelo XGBoost exploratório. 
Achado: uso habitual de música para regulação correlacionado com florescimento (r=0,533). Associação indireta padronizada via reavaliação cognitiva positiva (0,199; IC95% 0,163–0,238), via supressão expressiva negativa (-0,038; IC95% -0,056 a -0,022). R² de teste interno do XGBoost=0,385.
Mecanismo hipotético: a finalidade e estratégia de regulação associadas à escuta podem importar, não só a música escolhida. A mediação não estabelece causalidade.
Evidência moderada-baixa para associações; baixa para intervenção. Uma universidade, autorrelato transversal, sem covariáveis no modelo principal, sem dados de gênero ou contexto de escuta, sem validação externa. Não mediu prazer imediato ou dopamina.
Aplicação: recomendar música voluntariamente segundo objetivo não clínico declarado (relaxar, energizar, refletir), comparando com recomendação por preferência apenas. Medir adequação, agrado, desconforto e escolha de repetir; não inferir saúde mental ou prometer efeitos terapêuticos.

## Card candidato
- musica-objetivo-regulacao — hipótese de recomendação por finalidade voluntária, sem pretensão clínica, comparada a recomendação por preferência. Validade editorial: 2027-01-19 (45 dias). Fonte revisada v1: cards/fontes/2026-12-05-musica-objetivo-regulacao-v1.md. SHA-256: aca30c00c274d1f4de58dbda34494f48129f90d382dc480150775e7fdf2d2c5a. JSON: cards/2026-12-05-musica-objetivo-regulacao.json. Sem solicitação de revisão, ativação ou arquivamento.

## Direção de pesquisa
Um avaliador afetivo pode aprender distâncias entre experiências em vez de emitir uma nota isolada de emoção. Avaliar triplet judgments em vídeos novos, calibrar dimensões com participantes adultos, separar emoção comunicada, emoção sentida, prazer e intenção voluntária. O estudo de IA oferece código e dados para começar, mas não substitui testes humanos nem demonstra vendas. Não utilizar emoções inferidas para exploração de vulnerabilidades.
