# Radar Design de Experiência — 04/12/2026

Triagem: [listagem cs.HC de 04/12](https://arxiv.org/list/cs.HC/new), 33 entradas, 14 novas submissões; seleção de seis trabalhos ainda não discutidos nesta série. Preprints, salvo informação explícita. As aplicações abaixo são hipóteses, não resultados comerciais.

## 1. Whose Taste Is It Anyway? — aprender gosto visual sem confundir a pessoa com o perfil

[Dursun et al., 03/12/2026](https://arxiv.org/html/2612.05377v1), seções 4.1–4.3 e 5.4. No PAMELA (152 pessoas), previsão individual de escolhas entre pares: ganho médio de 5,2 p.p. (IC95% 4,5–5,9), positivo para 145 pessoas. No TASTE, 10 designers e 45 unidades designer–critério: 56,5% para 58,8% (ganho 2,3 p.p.). Em 87 participantes, reagrupamento dos mesmos 240 julgamentos em conjuntos visualmente próximos reduziu a acurácia em 1,35 p.p. no mesmo teste de 60 imagens. O piloto retrospectivo de 40 avaliações não permitiu prever de modo útil o benefício individual fora da amostra de ajuste.

Mecanismo hipotético: contrastes variados podem informar dimensões do gosto que comparações próximas deixam ocultas. Aplicação: Psique e LookGen poderiam aprender preferências por feedback voluntário e comparar o perfil pessoal com uma referência coletiva. Experimento prospectivo: conjuntos diversos versus semelhantes, orçamento igual de julgamentos, escolhas inéditas, esforço e satisfação. Limites: análise retrospectiva, referência PAMELA usa avaliações alheias das imagens de teste, reagrupamento não mudou o estímulo humano, não mede vendas nem prazer neural.

## 2. Persuading Metrics — os indicadores mudam o que os designers aprovam

[Sandhaus, Rhomberg e Nissenbaum, preprint de 01/12, listado em 04/12](https://arxiv.org/html/2612.04421v1), seções 3, 4.2 e 5.8. Experimento randomizado com 141 profissionais, usando avaliações prévias de 126 usuários para 15 interfaces de redes sociais com padrões manipulativos. Rejeição: 30,0% sem dados, 43,9% com UEQ convencional e 56,2% com UEQ mais medidas de persuasão problemática; diferenças entre os três grupos significativas. Confiança dos profissionais permaneceu alta. As medidas adicionais abordavam pressão, caráter viciante, influência encoberta e engano.

Mecanismo possível: tornar consequências percebidas visíveis muda a saliência dos critérios de aprovação. Aplicação: inserir autonomia, clareza e pressão percebida na revisão humana de interfaces e anúncios, junto a usabilidade e resultados comerciais. Experimento: revisão de peças benignas e problemáticas, medir rejeições corretas e falsas, compreensão e satisfação; não expor consumidores a engano real. Limites: todas as interfaces experimentais continham dark patterns, aprovação simulada, domínio de redes sociais; não isolou o conteúdo da saliência visual do painel, não testou agentes nem vendas. Mantido no relatório: não forçar coleção comercial ou neuromarketing para um estudo de governança de UX.

## 3. COMICA — preservar relações implícitas durante edições multimodais

[Wu et al., listado em 04/12/2026](https://arxiv.org/html/2612.05143v1), seções 2–4. A análise de 2.415 turnos de design colaborativo identificou que em 88,2% as instruções explicitavam apenas parte da mudança, presumindo a preservação de relações geométricas. O agente representa primitivas, hierarquia e restrições, gera patches e aplica um solucionador. Dois estudos com 80 participantes no total: tempo humano médio por tarefa caiu de 520 para 425 s e de 416 para 327 s. No benchmark offline, falhas de GPT-6 Astra caíram de 31,7% para 19,3%; Claude Opus 5.5, de 23,7% para 12,2%.

Mecanismo: comunicação humana pressupõe continuidade; restrições executáveis evitam repetir instruções. Aplicação: Faszlo e AI Hub poderiam conservar invariantes de negócio, contratos e requisitos entre alterações; editores generativos poderiam preservar componentes já aprovados. Experimento: mesmo modelo, edição direta versus patches + validação determinística, medir regressões, tempo e retrabalho. Limites: CAD 2D, tarefas delimitadas, parte da avaliação estrutural por VLM; não demonstra transferência a software ou publicidade.

## 4. marimo-lens — vincular intenção, cálculo e resultado

[Gyarmati et al., listado em 04/12](https://arxiv.org/html/2612.05904v1), seções 3–6. Análise de 7.293 históricos de notebooks; grafo liga elementos visuais, células computacionais e solicitações anteriores. Nos testes, detectou 287 de 301 reversões em edições roteirizadas e preservou 754 de 757 mudanças mantidas. Em históricos reais, identificou 2/2 reversões e 7/13 mudanças mantidas; reformulação de prosa gerou falsos alertas. Experimentos com agentes encontraram melhor localização da computação e menos reversões indevidas.

Mecanismo: rastrear origem e propósito reduz necessidade de reconstruir contexto. Aplicação: Faszlo poderia ligar cada RTC a requisitos, arquivos, testes e decisões anteriores; Marketing Hub poderia vincular elementos de criativos ao briefing. Experimento: medir regressões e intervenções corretas em revisões conflitantes, com e sem grafo. Limites: poucos históricos reais na validação, dependência de instrumentação e dificuldade com equivalência semântica de prosa.

## 5. Decidir antes da IA não garantiu aprendizado duradouro

[Trattner et al., 03/12/2026](https://arxiv.org/html/2612.05758v1), seções 3–6. Experimento de verificação de alegações de saúde com 552 participantes e 474 no retorno, cerca de oito dias depois. Acurácia sem IA em novas alegações: 70,0% quando a resposta da IA aparecia primeiro no treino; 67,2% quando o usuário julgava antes; 68,4% após prática sem IA. Contraste principal OR 0,791, IC95% 0,624–1,002, p=0,052. Julgar primeiro aumentou autoria percebida, mas também a concordância autorrelatada com a IA quando havia dúvida.

Mecanismo possível: fazer uma escolha e depois receber correção não exige compreender a origem do erro. Aplicação: ferramentas educacionais e revisores humanos deveriam separar autonomia percebida de competência verificável. Experimento: comparar correção pronta com explicação ativa do erro e teste posterior sem assistência. Limites: IA roteirizada sempre correta, treino breve, domínio específico; não conclui que decidir antes prejudique de modo geral.

## 6. AreaCatcher — microgestos e olhar para selecionar objetos

[Kim et al., 03/12/2026, aceito para IEEE VR 2027](https://arxiv.org/html/2612.05181v1), seções 3–7. Trinta participantes, 5.400 tentativas, 5.056 analisadas. Semipinça foi rápida, mas suscetível a acionamentos falsos; delimitação da área pelo olhar reduziu movimento manual, erros e esforço em comparação com delimitação manual. Mecanismo possível: distribuir a tarefa entre modalidades aproveita a velocidade do olhar sem exigir grandes movimentos. Aplicação: interfaces de edição imersiva e seleção múltipla. Experimento: comparar velocidade, falsas ativações, fadiga e acessibilidade em sessões longas. Limites: amostra universitária destra, tarefa laboratorial e exclusões de tentativas; não mede emoções nem resultados comerciais.

## Síntese e candidatos a DRAFT

Prioridade técnica: COMICA e marimo-lens combinam restrições executáveis e proveniência de intenções. Para personalização, Whose Taste acrescenta evidência de que a representação do feedback muda a qualidade preditiva.

Um card escolhido: `perfil-preferencia-visual-validacao-comparacoes`, coleção `neuromarketing` por aderência à revisão de percepção e preferências visuais (não por evidência neural). [Fonte revisada](cards/fontes/2026-12-04-perfil-preferencia-visual.md), [JSON](cards/2026-12-04-perfil-preferencia-visual.json). Guia consultado na main (blob 2d38df09cdb01ad604c3edc88a57a22011c092d1); SHA-256 da fonte recuperada: d201c1ea075acbd0e663fa7df9298237f32048a01bf98bb646a2d349e90872f5. Validade de 45 dias conforme exemplo do guia. Demais trabalhos não viraram cards: governança ética de UX, restrições CAD, proveniência, aprendizagem e microgestos não possuem coleção suficientemente aderente. Nenhuma submissão editorial, ativação ou arquivamento.
