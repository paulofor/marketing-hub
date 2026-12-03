# Radar científico — Prazer audiovisual — 2026-12-03

## Resumo executivo
Dois estudos publicados e um aceito foram selecionados. O primeiro oferece evidência comportamental sobre percepção da espontaneidade de expressões de riso; o segundo investiga o valor incremental de sinais eletrodérmicos na previsão de emoção musical; o terceiro apresenta uma arquitetura de IA para composição musical guiada por movimento contínuo de vídeo. Nenhum demonstra diretamente liberação de dopamina ou efeito em vendas.

## 1. A intensidade não é um indicador universal de autenticidade emocional
De Negri B, Basile C, Stimoli G, Caruana F, Gerbella M. *Beyond a universal code of authenticity: multimodal signatures of laughter and disgust*. Frontiers in Psychology, 26/11/2026. https://doi.org/10.3389/fpsyg.2026.1954691

Método: 31 pessoas produziram 947 clipes de riso e nojo, eliciados ou reproduzidos voluntariamente. 116 observadores avaliaram vídeos; outra amostra de 30 comparou áudio, vídeo e apresentação conjunta de um subconjunto selecionado de risos.

Achado: diferença padronizada de espontaneidade percebida maior para riso audiovisual (d=2,45) do que para vídeo (1,93) ou áudio (1,87). A classificação do nojo voluntário ficou em 45,1%, abaixo do acaso. A expressão mais intensa não foi universalmente mais autêntica. A apresentação conjunta ajudou particularmente a identificar o riso voluntário.

Mecanismo: pistas faciais e vocais complementares, dependentes da dinâmica da expressão, podem orientar a percepção de espontaneidade. Não implica acesso direto à emoção real. Evidência moderada para esses estímulos; limitações incluem seleção prévia de clipes discrimináveis, segunda amostra pequena, produção laboratorial, codificação facial automatizada sem validação manual e apenas dois tipos de expressão.

Aplicação: Apolo pode testar coordenação facial e vocal em personagens fictícios explicitamente sintéticos; Psique mede naturalidade, estranheza e agrado independentemente. Não usar para fabricar depoimentos ou detectar sinceridade individual.

## 2. Adicionar um sensor fisiológico nem sempre melhora a previsão emocional
Liu S, Tian W. *Predicting Dynamic Music Emotion from Acoustic Features and Group-Aggregated Electrodermal Activity: A Bounded Comparison Using PMEmo*. Frontiers in Psychology, aceito em 30/11/2026, resumo de artigo aceito; versão integral final não consultada. https://doi.org/10.3389/fpsyg.2026.2002439

Método: reanálise de 767 músicas, 36.434 intervalos anotados e 401 identificadores de participantes, com validação agrupada por música. Comparou descritores acústicos e atividade eletrodérmica (EDA), isolados e combinados.

Achado: R² para ativação: acústica 0,540; fusão 0,545; EDA −0,048. Para valência: 0,404; 0,405; −0,050. A redução do erro com fusão não foi estatisticamente confiável. A maior parte da variação global era entre músicas; correlação mediana dentro de cada música foi apenas 0,128 para ativação e 0,051 para valência.

Mecanismo: EDA reflete alterações na condutância cutânea relacionadas à ativação autonômica, não diretamente ao agrado. Agregação por grupo e alinhamento temporal podem ocultar diferenças individuais. Evidência moderada-baixa, provisória e restrita a essas representações, sem conjunto externo nem avaliações dinâmicas individuais. Não prova inutilidade geral de EDA.

Aplicação: Psique deve comparar modelos acústicos simples com modelos multimodais e exigir ganhos fora da amostra, separados para diferenças entre músicas e alterações durante a música. Não gerar card adicional: artigo integral não revisado e sobreposição metodológica com o candidato EEG/pupila de 30/11.

## 3. FlowHarmony: movimento contínuo como referência para geração musical
Dang H, Yu L. *Optical flow-guided video-to-music generation with semantic and temporal alignment*. Scientific Reports 16, 41166, publicado em 03/12/2026. https://doi.org/10.1038/s41598-026-69191-1

Método: modelo de difusão latente condicionado por características semânticas, descrições, fluxo óptico (RAFT), tempo e transições. Comparação com seis sistemas e avaliação subjetiva com 40 pessoas (20 especialistas), em 30 vídeos selecionados aleatoriamente. A comparação de preferência ocorreu em duas etapas.

Achado: autores relatam preferência de 80% em comparação pareada com VeM, além de melhorias modestas em métricas de qualidade e alinhamento. Não comparar diretamente os 80% com a preferência Top-1 de VeM entre seis alternativas. Há inconsistência interna: métodos descrevem escala de cinco pontos, enquanto resultados apresentam médias superiores a cinco. Por isso não usar os valores MOS como evidência quantitativa confiável sem esclarecimento.

Mecanismo técnico: fluxo óptico informa deslocamento entre quadros e permite condicionar a música a movimentos dentro da cena, além de cortes. Não é mecanismo neural demonstrado. Evidência moderada-baixa para viabilidade técnica, baixa para preferência generalizável e causalidade perceptiva; comparação entre modelos não isola fluxo óptico, amostra limitada, inconsistência de escala, sem medidas de prazer, memória ou vendas.

Aplicação: testar alinhamento de batidas a movimentos relevantes em uma mesma trilha e vídeo, controlando volume, estilo, andamento e número de acentos. Comparar cortes apenas versus cortes e movimento contínuo. Separar coerência, agrado, compreensão e desconforto. Código indicado pelos autores: https://github.com/DangHongying/FlowHarmony ; dados: https://huggingface.co/datasets/HKUSTAudio/VidMuse-V2M-Dataset ; Zenodo: https://doi.org/10.5281/zenodo.21875191. Não gerar card antes de esclarecer inconsistências e verificar benefício isolado.

## Controle de duplicidade e escopo
Busca dos três DOIs e de FlowHarmony no índice GitHub não retornou correspondências. Controle não exaustivo. Excluídos 10.1038/s41593-026-02496-6 (já registrado em 06/11, destaque de 02/12 não é novo experimento) e 10.1162/JOCN.a.2722 (22/09, também excluído ontem). Não selecionada nova evidência direta de dopamina, cores, groove, entrainment, memória ou surpresa que justificasse atualizar os resultados prévios.

## Card candidato DRAFT
- `riso-coerencia-expressiva`: testar coordenação facial/vocal em riso de personagens fictícios identificados como sintéticos, medindo naturalidade, estranheza e agrado. Fonte: `pesquisas/prazer-audio-visual/cards/fontes/2026-12-03-riso-coerencia-expressiva-v1.md`. Payload: `pesquisas/prazer-audio-visual/cards/2026-12-03-riso-coerencia-expressiva.json`. SHA-256: `081fa0f355dc7899ffd5063613c18bf9e3842e6765dd862b1f442a3913b1d302`. Validade editorial: 17/01/2027 (45 dias). Sem revisão editorial, ativação ou arquivamento solicitados.

## Síntese operacional
Investigar coerência temporal em dois níveis distintos: eventos físicos do vídeo e dinâmica expressiva humana. Não presumir que sincronização ou aumento de sensores produzam prazer. Usar baselines simples, testes controlados e respostas humanas independentes; nenhum achado constitui prova de resultado comercial.
