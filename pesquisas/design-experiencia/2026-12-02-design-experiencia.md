# Radar de Design de Experiência — 02/12/2026

## Síntese
A [listagem cs.HC de 02/12](https://arxiv.org/list/cs.HC/recent) contém 29 entradas. Seis estudos novos em relação às rodadas imediatamente anteriores foram selecionados, depositados em 30/11 ou 01/12. São principalmente preprints ou relatórios técnicos; as propostas de aplicação abaixo são hipóteses, não resultados comerciais.

## 1. Preferências declaradas não garantem personalização
**Fonte:** Florian A. D. Burnat, Does Eliciting Preferences Personalize?, 01/12/2026, aceito para IUI 2027. https://arxiv.org/html/2612.01609v1

**Evidência:** reanálise do PRISM (1.500 participantes, 8.011 conversas com 21 LLMs); 1.330 pessoas na análise principal de preferências. Na validação aninhada com participantes reservados (1.235 elegíveis; 1.178 para ranking declarado sem empates totais), a correlação média de Spearman com prioridades estimadas a partir de avaliações foi 0,20 para o ranking declarado, 0,52 para o padrão populacional e 0,52 ao incorporar as respostas individuais. O histórico individual acrescentou pouco além do nível geral de avaliação; mediana de seis conversas por pessoa.
**Mecanismo possível:** a preferência abstrata e a avaliação contextual podem divergir; pouca informação por pessoa e ruído de medição também explicam parte do resultado.
**Produto:** AI Hub e Psique: manter requisitos explícitos como restrições, tratar preferências inferidas como hipóteses corrigíveis e validar a utilidade incremental da personalização contra um padrão forte.
**Experimento:** comparar padrão, questionário inicial e feedback contextual voluntário, em tarefas inéditas; medir acerto de preferências, correções, satisfação e custo.
**Limites:** avaliações de conversas, não escolhas de compra; baixa confiabilidade do alvo individual; não autoriza ignorar escolhas explícitas ou coletar dados sem consentimento. Sem card: nenhuma coleção aderente diretamente a personalização genérica de LLM.

## 2. PARSE: supervisão baseada no estado semântico do trabalho
**Fonte:** Zheng, Zheng e Ma, From Traces to Work Representations, 01/12/2026. https://arxiv.org/html/2612.01143v1

**Evidência:** estudo intraparticipantes com 34 pessoas, mesmas informações subjacentes em duas representações. PARSE organizou resultados e justificativas versionados, dependências e evidências, em vez de atividades periódicas. Taxa de identificação correta: 73% vs 64% (p=0,014); falsos alarmes: 16% vs 17% (não significativo); tempo total por visita: 149,2 vs 189,6 segundos (p=0,002). Não houve diferença significativa na carga percebida ou confiança.
**Mecanismo possível:** externalizar a estrutura do trabalho diminui a reconstrução mental ao retornar a uma tarefa.
**Produto:** AI Hub/Faszlo: painel com resultado, decisão, evidência, dependências e revisão, além de visão temporal; não apenas logs de ferramentas. Complementa Waypoint e Calm Agent com evidência de compreensão objetiva.
**Experimento:** comparar resumos com estado estruturado em execuções reais; medir identificação de erros, tempo de retomada e intervenções corretas.
**Limites:** replays de duas tarefas, sem intervenção real; abstrações extraídas por LLM podem omitir ou distorcer evidência. Sem card: supervisão de agentes não é uma coleção comercial vigente.

## 3. VLMs não verificam enquadramento cinematográfico com precisão absoluta
**Fonte:** David Ledo e Frederik Brudy, Autodesk Research, A Framing Problem, 30/11/2026. https://arxiv.org/html/2612.00116v1

**Evidência:** 24 VLMs, 990 fotogramas ShotDeck, sete classes. Melhor concordância exata de 70,5%, ou 96,8% com tolerância de uma classe adjacente. Melhores condições observadas: GPT-6 Astra 70,5%, Claude Opus 5 64,6%, GPT-5.5 63,0%, Qwen 3.8 Flash Next 125B 61,0%. Inversão da ordem das classes mudou até 34,3% das previsões nos dois modelos testados. Em Qwen 3 VL 32B, trocar instruções mudou 606 classificações, mas a concordância apenas de 50,6% para 51,2%.
**Mecanismo possível:** ambiguidade de sujeito e de fronteiras conceituais; não foi isolado o mecanismo causal. Para o criador, um termo aparentemente preciso pode ocultar interpretações divergentes.
**Produto:** Apolo/Têmis: preservar intenção original, sujeito e referência visual; usar triagem e revisão humana; versionar configurações.
**Experimento:** comparar inspeção convencional com triagem visual assistida em peças anotadas por humanos; medir falsos aceites, tempo e retrabalho.
**Limites:** imagens estáticas de uma biblioteca, rótulos não validados sistematicamente por especialistas, melhor configuração escolhida no conjunto e configurações heterogêneas. Não demonstra efeito em geração, prazer ou vendas. Card criado na coleção video, com fonte revisada independente.

## 4. RECAL-Bench: reações do interlocutor não são uma única métrica
**Fonte:** Sookha et al., RECAL-Bench, 01/12/2026. https://arxiv.org/html/2612.00873v1

**Evidência:** protocolo técnico unificado para geração de movimentos faciais de ouvintes em múltiplos conjuntos de conversação. ListenFormer teve bons resultados de adequação e diversidade; RLHG e PCHG frequentemente tiveram vantagens em sincronização. ListenFormer exige referência de ouvinte, gera resposta determinística e apresenta tremulação em renderizações. ViCo-X foi especialmente difícil.
**Mecanismo possível:** sinais não verbais oportunos podem apoiar a percepção de presença social, mas sincronização e diversidade não são equivalentes a empatia.
**Produto:** avatares de atendimento ou apresentadores digitais: separar adequação contextual, sincronização, estabilidade e diversidade em critérios de avaliação.
**Experimento:** comparar avatar estático, reações genéricas e reações condicionadas ao diálogo; medir naturalidade, compreensão e desconforto com humanos.
**Limites:** métricas computacionais não estabelecem prazer, confiança, emoção interna ou resultado comercial; transferência cultural a testar. Sem novo card: evidência ainda técnica e sobreposição com radar de coordenação multimodal de 29/11.

## 5. Gvoice-Turn: reconhecer quando a pessoa realmente terminou de falar
**Fonte:** Shao et al., Tencent, Gvoice-Turn, 01/12/2026. https://arxiv.org/html/2612.01745v1

**Evidência:** arquitetura conjunta de transcrição e detecção de turno, backbone Qwen3-0.6B, aproximadamente 800M parâmetros no total. No Easy-Turn, acurácias de 97% para turno completo, 98,33% para incompleto, 91% para sinais breves de acompanhamento e 96% para espera. No benchmark por palavra, com janela de 320 ms, CTC-prefill e decisão retrospectiva em conjunto reduziram WSER de 15,16% para 9,00%. O atraso adicional típico da revisão é cerca de 160 ms.
**Mecanismo possível:** pausas, sinais de acompanhamento e fim de fala têm funções distintas; esperar contexto mínimo pode evitar interrupções indevidas.
**Produto:** agente de voz com estados explícitos de escuta, espera e resposta e política de latência ajustável.
**Experimento:** medir interrupções indevidas, tempo até resposta, repetições e satisfação em português brasileiro.
**Limites:** treinamento majoritariamente chinês, rótulos parcialmente gerados por LLM; benchmark técnico não mede UX humana nem latência ponta a ponta. Sem card: infraestrutura conversacional genérica, sem coleção adequada.

## 6. Setting the Tone: a IA também determina o estilo da comunicação
**Fonte:** Hsueh et al., Microsoft, 30/11/2026. https://arxiv.org/html/2612.00474v1

**Evidência:** estudo observacional de 355.844 conversas em inglês com Copilot e 510.511 artefatos de escrita identificados. Cerca de um quarto dos artefatos continha orientação explícita de estilo humana; sugestões de estilo da IA foram 4,2 vezes mais frequentes. Sugestões delimitadas foram seguidas de mais interação sobre estilo do que sugestões abertas.
**Mecanismo possível:** opções propostas pelo sistema podem servir de âncora e reduzir o esforço de formular alternativas; a associação pode refletir diferenças entre tarefas e usuários.
**Produto:** Marketing Hub: manter identidade e intenção de comunicação explícitas; permitir alternativas independentes e não assumir que a próxima interação significa satisfação.
**Experimento:** randomizar sugestões abertas, opções delimitadas e ausência de sugestão; medir fidelidade à marca, diversidade, esforço e qualidade humana.
**Limites:** observacional, inglês, uma plataforma, anotação por LLM, sem desfecho de compra. Sem card: não há evidência direta de percepção do consumidor ou de eficácia publicitária.

## Cards e publicação
Guia consultado na main: https://github.com/paulofor/marketing-hub/blob/main/harness-library-api/docs/guia-uso-api-cards.md (blob 2d38df09cdb01ad604c3edc88a57a22011c092d1). Coleções permitidas: video, prazer-audio-visual, neuromarketing e momentos-de-compra-b2c. Um candidato DRAFT, sem revisão, ativação ou arquivamento editorial:
- cardKey: enquadramento-vlm-verificacao-referencia-visual; coleção video; JSON: cards/2026-12-02-enquadramento-vlm-verificacao.json; fonte: cards/fontes/2026-12-02-enquadramento-vlm-verificacao.md; SHA-256: 533be1372186e987f925bbaea094acad1462296db26c8112f792a36cb7df9d85. Fonte criada primeiro e blob conferido com hash Git dos mesmos bytes locais. Validade até 16/01/2027.

## Prioridade
PARSE e a análise de preferências são complementares: explicitar o estado do agente e o estado da preferência do usuário, ambos sujeitos a revisão e evidência. Para produção audiovisual, preservar o sujeito pretendido e avaliar transições de classificações quando prompts ou modelos mudam, não só métricas agregadas.
