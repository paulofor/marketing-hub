# Registro de evolução do catálogo de produtos

## 2026-10-01 — Alcyone conclui homologação e expõe pendência de comunicação

- Evidência: produto #11 em `COMUNICACAO_E_JORNADA`, Processo 3 #84 concluído no percurso vigente
  da cadeia #24. Gate #470 aprovado, com homologação #583, cenários de Psique #584–#586 e Têmis #587
  na mesma `alcyone-private-v3`; 9/9 combinações de cenário e dispositivo.
- Limite: os resultados são fixtures determinísticas segregadas. A superfície permanece reservada
  à homologação, sem cobrança; não há experimento ou pagamento conciliado de Alcyone. R$ 79 por
  oferta e R$ 24 de custo variável máximo são hipóteses, sem CAC ou mídia autorizados.
- Gargalo: a entrada de Íris exige correspondência entre os pareceres da descoberta #491–#493 e
  os contratos atuais do produto, que divergem. A ausência de estratégia nesse contexto de bloqueio
  provocava HTTP 500 na ficha do Processo 4, em vez de apresentar a pendência.
- Correção do harness: a verificação trata campo ausente como bloqueio funcional e preserva o
  motivo, com regressões de contratos incompletos e V3/V4 válidos. Não modifica parecer, gate,
  produto, orçamento ou autorização.
- Próximo movimento comercial: reconciliar os contratos atuais com suas aprovações pelo fluxo
  oficial, preparar comunicação e entrega comercial, homologar cobrança e personalização e medir
  compra, entrega e contribuição no mercado. Não recrutar pessoas nem solicitar opiniões.

## 2026-09-30 — Alcyone migra para homologação multiagente executável

- Evidência: o produto #11 ainda carregava `PDE_PRIVATE_VALIDATION_V1`, duas leituras humanas e a
  referência `product:11@private-validation-v1`, embora o cânone já proibisse esse gate. A tarefa
  #534 estava `PENDING`; métricas do Actuator mostraram o consumidor de Dédalo preso por dias antes
  da reserva da fila, enquanto os clientes HTTP desse fluxo não possuíam timeout.
- Alternativas: encerrar o produto evita trabalho mas não testa a oferta; alterar somente o registro
  volta a criar o defeito no próximo produto; migrar Alcyone, corrigir a materialização na origem e
  limitar o polling fecha o estado atual e a recorrência. Foi escolhida a terceira alternativa.
- Decisão: Processo 2 v10 e o worker de Atena passam a emitir `MARKET_STRATEGY_V4` com
  `PDE_AGENT_VALIDATION_V1`. Alcyone usa `product:11@agent-validation-v1`, três cenários
  (`ADHERENT`, `RECOVERY`, `SAFETY`) e desktop, iPhone 15 Pro e Pixel 7, sem recrutamento, convite,
  leitura privada, opinião solicitada, cobrança, publicação, campanha ou gasto.
- Fontes: apenas as alternativas oficiais necessárias foram reconfirmadas em 30/09/2026 — Resolva,
  Style DNA e Dressly. Elas comprovam ofertas concorrentes ativas, não compra nem demanda de Alcyone.
- Métrica: agentes comprovam prontidão e custo técnico de até R$ 24 por pacote; somente pagamento
  reconciliado e contribuição positiva poderão comprovar venda e condição de escala.
- Continuidade operacional: a primeira publicação confirmou uma corrida entre claim e troca de
  container. A referência multiagente agora é reconciliada mesmo com #534 em execução, e Dédalo
  usa heartbeat por tarefa com uma única retomada sem saída/custo; output observado bloqueia nova
  inferência para proteger a margem.
- Fronteira visual: três imagens estáticas sintéticas de 1024x1024 continuam obrigatórias no
  harness de homologação, mas não constituem áudio/vídeo de Apolo. O contrato dispensa o Estúdio e
  mantém adaptador determinístico, zero provider, zero gasto e inelegibilidade comercial.

## 2026-09-28 — Validação passa a depender somente de agentes ou do mercado

- Causa: a orientação de Alcyone voltou a propor duas leituras com mulheres, apesar de o sistema não
  possuir capacidade operacional para entrevistar, recrutar participantes, solicitar testes ou
  coletar opiniões.
- Alternativas: recrutamento traria relato qualitativo, mas não é executável nem escalável; somente
  agentes automatizaria tudo, mas não provaria demanda; foi escolhida homologação por agentes antes
  do mercado e validação comercial por comportamento, vendas e contribuição reais.
- Decisão: a regra tornou-se constitucional em `system-governance-canon.v3.md` para todos os projetos,
  produtos e evoluções. Cânones de descoberta, validação e ciclos foram alinhados; referências
  históricas continuam auditáveis, mas não podem originar tarefa, gate ou próximo passo.
- Métrica: agentes comprovam prontidão; pagamento reconciliado comprova venda; contribuição positiva
  comprova condição de escala. Cliques, opiniões e cenários sintéticos não substituem esses fatos.

## 2026-09-26 — Processo 2 passa a decidir identidade; produto 11 recebe Alcyone/Safira

- Evidência: a execução independente #32 concluiu Atena, Plutus e Dédalo, mas o produto #11 nasceu
  com o título provisório repetido em `internal_name` e com `PDE`/Opala fixo, apesar de a
  personalização por IA ser seu mecanismo de valor. O mesmo defeito já havia exigido a correção
  manual de Mira em 03/09.
- Alternativas: corrigir apenas o registro preservaria a recorrência; fechar tipos e nomes em código
  reduziria a exploração; foi escolhido um contrato versionado que entrega a Atena nomes ocupados e
  o catálogo ativo, enquanto o backend valida e materializa a escolha.
- Decisão: no Processo 2 v9, Atena registra `PRODUCT_IDENTITY_V1` antes de Plutus e Dédalo. Para o
  produto #11, Maia era curta mas ambígua, Bellatrix era distinta mas carregava associação cultural
  forte e **Alcyone** foi escolhida por ser estrela inequívoca, livre e separada da comunicação
  pública. Opala descrevia apenas a categoria genérica, Turmalina confundiria formato web com tipo e
  **Safira (`AI_PRODUCT`)** corresponde ao mecanismo de personalização por IA.
- Correção auditável: o produto #11 mantém seu título comercial e slug, recebe `internal_name`
  Alcyone e tipo Safira, com snapshot da decisão nos contratos de validação e experiência. A tela da
  execução passa a exibir as duas identidades.
- Métrica: identidade correta reduz retrabalho e alinha economia, construção e comunicação; não
  constitui compra, receita nem margem comprovada.

## 2026-09-07 — Mira e Vega passam a ter superfícies operacionais isoladas

- Evidência produtiva: a rota privada de Mira era entregue pelo mesmo bundle, imagem e container
  `pde-platform-frontend-v7` usados pelo Vega/Método MUSA; o smoke de Mira também apontava para o
  domínio v7 do MUSA.
- Decisão: cada produto PDE passa a ter imagem, container, porta, identidade de diagnóstico, proxy,
  smoke, deploy e rollback próprios. Mira usa `pde-platform-frontend-mira`; as versões v5, v6 e v7
  permanecem exclusivas do produto Vega.
- Limite: backend, banco, edge e workers podem continuar compartilhados somente como infraestrutura
  neutra, com isolamento por `productId`, segredos, eventos e estado. Compartilhamento neutro não
  autoriza misturar interfaces ou ciclos de publicação.
- Critério: alterar, reiniciar ou reverter Mira não pode construir, remover, reiniciar nem trocar a
  imagem de qualquer superfície Vega, e o contrato automatizado deve reprovar toda colisão futura.
- Verdade comercial: a separação reduz risco operacional; não constitui publicação, campanha,
  visitante ou venda.

## 2026-09-03 — Produto 10 recebe identidade e inicia construção privada

- Estado confirmado: o produto planejado do dossiê #36 entrou no processo 3 de 6, ainda sem
  publicação, campanha, cobrança ou venda.
- Identidade: o codinome interno passa a ser `Mira`; o tipo passa de `PDE` genérico para
  `AI_PRODUCT`, internamente Safira, porque geração e personalização por IA constituem o mecanismo
  de valor e a aplicação web de sessão única é apenas o formato.
- Execução: a tela abriu a tarefa #333 de Dédalo para construir a jornada privada. A tentativa
  bloqueou porque o backend enviou identidade e preço, mas omitiu o contrato PDE já persistido.
- Correção: o contrato versionado passa a acompanhar somente as tarefas privadas do mesmo produto;
  o worker o valida antes de consumir modelo e não exige as duas leituras antes da construção.
- Métrica: concluir a jornada, os componentes e o acesso antes de duas leituras consentidas; nenhum
  desses marcos substitui pagamento aprovado ou receita.

## 2026-09-01 — Argos amplia o mercado de forma controlada dentro da mesma execução

- Evidência: a execução #11 encontrou três dores potenciais, mas somente uma de dez ofertas e nenhum
  anúncio Meta comprovado; todas ficaram em `RESEARCH_MORE` e nenhuma receita foi gerada.
- Alternativas: ampliar tudo em uma única busca diluiria aderência; abrir execuções independentes
  perderia contexto e elevaria consumo; foi escolhida a reavaliação acumulativa e limitada.
- Decisão: em `DISCOVER_MARKETS`, Argos pode testar até três lentes adjacentes, uma por vez, mantendo
  público, canal, país, segurança e autoridade estratégica de Atena.
- Métrica: continuar somente com evidência incremental; liberar a cadeia ao encontrar candidata
  `DOSSIER_READY`; parar sem mascarar a lacuna quando não houver progresso ou o limite terminar.
- Verdade comercial: ampliação, oferta observada, anúncio e dossiê não são vendas; receita continua
  sendo somente pagamento aprovado e reconciliado.

## 2026-08-31 — Handoff autônomo da descoberta até produto planejado

- Evidência: ciclos independentes de Argos concluíam sem candidatas estruturais, dossiê ou fila para
  Atena; a maturidade devolvida pelo worker permanecia apenas dentro do JSON de evidências.
- Alternativas: transferência manual mantinha a perda de contexto; um pipeline paralelo duplicaria
  filas e responsabilidades; foi escolhida a conexão com os contratos BPM já publicados.
- Decisão: tema amplo inicia descoberta B2C/Instagram com Web, Meta e `/pesquisas`; o backend cria um
  dossiê por candidata e libera sequencialmente Atena, Plutus e Dédalo apenas para `DOSSIER_READY`.
- Segurança: alto risco e rejeição prevalecem sobre prontidão declarada pelo modelo; o worker e o
  backend bloqueiam combinações contraditórias antes do handoff.
- Materialização: três gates aprovados criam um produto `PLANNED` e preservam plano, harness,
  evidências e custos, sem publicar, gastar ou registrar venda.
- Relatório: a tela independente deve explicar candidatas, fontes, dossiês, decisões, bloqueios,
  próxima ação e produto sem obrigar leitura de JSON técnico.

## 2026-08-30 — Argos amplia a descoberta factual para aquisição pelo Instagram

- Evidência histórica: os ciclos 40 a 44 operaram em fallback determinístico, com pouca cobertura e
  sugestões genéricas, apesar de existirem artigos e fontes editoriais úteis para abrir novas lentes.
- Decisão: manter Argos como investigador factual e Atena como estrategista; criar outro agente
  duplicaria coleta, custo e autoridade sem resolver a falta de evidência.
- Evolução: a tela passa a declarar descoberta ou validação, B2C/B2B, Instagram e fontes editoriais;
  o worker cruza web, `/pesquisas`, ofertas e cobertura Meta antes de organizar candidatas distintas.
- Gate comercial: candidata imatura pode permanecer visível como `RESEARCH_MORE`; aprovação continua
  exigindo dez ofertas comparáveis e os gates canônicos. Sugestão, anúncio e intenção não são venda.
- Métrica de liberação: toda candidata deve ligar público, situação, dor, alternativa, esforço,
  potencial visual e risco apenas a evidências identificadas e auditáveis.

## 2026-08-29 — Consultores enriquecidos pelos comentários e artigos da pesquisa

- Evidência recorrente: pessoas procuram ajuda em momentos concretos, pagam por trabalho
  operacional que reduz esforço e precisam conferir a evidência e a próxima ação; chat genérico não
  cria vantagem suficiente sobre alternativas gratuitas.
- Decisão: Turmalina e Fluorita avançam para bases v2 nos mesmos nove cards editáveis, sem ampliar o
  schema antes de uso e vendas reais.
- Fluorita: a primeira resposta explicita marca, origem, motivo, escopo e controle; microvalor,
  permissão, ajuda humana e continuidade passam a fazer parte do contrato.
- Turmalina: link e microvalor antecedem instalação ou cadastro pesado; instalação só é sugerida
  depois de valor e a recorrência é medida em D1, D7 e D30.
- Proteção: personalização usa dados declarados/autorizados, inferências continuam revisáveis e
  nenhuma ação de alto impacto acontece sem confirmação.
- Verdade comercial: artigo, comentário, utilidade ou intenção não são venda; somente pagamento
  reconciliado entra na métrica de receita.

## 2026-08-26 — Transição de processo libera o período aberto antes do próximo

- Evidência produtiva: a ativação autorizada da Vega pelo experimento 90 retornou HTTP 500 e foi
  integralmente revertida; o MySQL registrou `Duplicate entry '4-1'` na restrição
  `uk_product_process_period_open`.
- Causa-raiz confirmada: o serviço marcava o período vigente como fechado e criava o seguinte na
  mesma transação, mas o Hibernate ordenava o `INSERT` antes do `UPDATE` ainda não efetivado.
- Decisão: efetivar o fechamento do período antes de inserir o próximo, preservando a transação
  atômica e a restrição que impede dois períodos abertos para o mesmo produto.
- Prevenção: o teste do serviço exige explicitamente `saveAndFlush` do período fechado antes do
  `save` do período seguinte. Falha na ativação não pode deixar experimento, run, produto ou janela
  comercial em estado parcial.

## 2026-08-25 — Tela dedicada do histórico da cadeia

- Evidência produtiva: o backend já entregava períodos e custos por etapa, mas o catálogo expunha o
  histórico somente dentro do card e não possuía o botão ou a rota individual solicitados.
- Decisão: adicionar consulta backend por produto e uma tela cronológica navegável pelo card, sem
  filtrar todo o catálogo no navegador.
- Verdade operacional: datas ausentes, saídas não comprovadas e cobertura financeira parcial ou não
  reportada ficam explícitas; processo e subprocesso não são somados para evitar dupla contagem.
- Critério: botão, endpoint individual, histórico e estados de falha devem funcionar em desktop,
  iPhone 15 Pro e Pixel 7 sem alterar dados produtivos.

## 2026-08-25 — Permanência e custo por processo e subprocesso

- Gargalo: os cards indicavam posição e próximo objetivo, mas não mostravam há quanto tempo o produto
  estava parado nem quanto custo conhecido havia acumulado na etapa.
- Alternativas descartadas: commits do Git medem código, não movimento do produto; `product.updated_at`
  muda em qualquer edição e não constitui histórico de transição.
- Decisão: o backend preserva períodos dos macroprocessos e consolida subprocessos pela trilha de
  `agent_task`; a saída preferencial é a entrada comprovada na etapa seguinte.
- Custos: uso de modelo nas tarefas e ledger do Estúdio são agregados por intervalo. Cobertura parcial
  ou ausente permanece explícita, sem transformar subtotal conhecido em total exato.
- Compatibilidade histórica: a posição vigente recebe backfill identificado como estimado; novas
  transições são registradas no instante da alteração do estado comercial.

## 2026-08-24 — Descoberta encerrada sem novo produto aprovado

- Processo executado: `pde-opportunity-discovery` v4, com Rigel 82/100 como benchmark fixo.
- Resultado: `PESQUISAR MAIS`; Pedido no Azul liderou duas rodadas finais com 73 e 70, sem alcançar
  o benchmark e com valor percebido de 72 nas duas execuções.
- Decisão de portfólio: nenhum produto, tipo, estrela, oferta ou experimento foi cadastrado. Pedido
  no Azul permanece somente como sinal prioritário, evitando transformar nota ou parecer em venda.
- Lacunas para reabrir a pesquisa: preferência observada frente à calculadora gratuita, intenção de
  pagar, conclusão sem assistência e rota orgânica atribuível.
- Evidência completa: `docs/marketing/descoberta-oportunidade-pde-2026-08-24.md`.

## 2026-08-23 — Identidade interna separada do nome comercial

- Evidência: o cadastro persistia somente `product.name`; produtos como “PDE Anti-Invisibilidade
  Profissional” e nomes de trabalho versionados disputavam o mesmo campo usado nas ofertas públicas.
- Causa-raiz: identidade de trabalho, nome comercial e nomes históricos não possuíam contratos
  separados, criando risco de duplicação do produto ou exposição de rótulo técnico ao cliente.
- Decisão: manter `id` e `slug` como identidade estável, separar nome interno e nome comercial e
  permitir até 20 apelidos internos únicos e pesquisáveis.
- Proteção comercial: apelidos não entram em definição pública, landing, checkout ou entrega; a
  resolução interna retorna o produto canônico que continua vinculado por `id` e `slug`.
- Critério: uma busca por qualquer nome deve localizar o mesmo cadastro, enquanto a comunicação
  pública usa exclusivamente o nome comercial.

## 2026-08-23 — Catálogo extensível de tipos de produto

- Evidência produtiva: nove registros usavam três rótulos distintos de tipo e três ainda estavam
  sem classificação; `product_type` era texto livre, sem cadastro ou prevenção de duplicidade.
- Alternativas comparadas: manter texto livre, fechar os tipos em enum ou criar catálogo extensível.
- Decisão: catálogo com código estável, nome, descrição, apelidos, estado e contagem de produtos.
- Liberdade de exploração: tipos novos podem nascer como `PROPOSED`; somente `ACTIVE` recebe novos
  produtos, e `RETIRED` preserva histórico.
- Compatibilidade: os três rótulos produtivos atuais são migrados de forma determinística; os dois
  rótulos que descreviam canal/formato viram apelidos dos tipos canônicos e o texto legado permanece
  disponível durante a transição.
- Prevenção: nome, código e apelidos são únicos entre tipos e a tela deixa de aceitar classificação
  livre no cadastro de produtos.

## 2026-08-23 — Universos dos nomes internos

- Decisão: produtos usam estrelas e tipos usam minerais, sem reutilização de codinomes.
- Produtos cadastrados em produção: Vega/Método MUSA, Sirius/Anti-Invisibilidade,
  Capella/Agenda Cheia, Altair/Especialista no WhatsApp e Rigel/Kit WhatsApp Pronto.
- Codinomes reservados para cadastro após publicar a atualização isolada: Polaris/Nexo,
  Antares/rascunho Personal Trainer, Spica/rascunho Manicure e Regulus/rascunho Autoridade e
  negociação.
- Minerais preservados na tela publicada como apelidos pesquisáveis: Opala/PDE, Quartzo/low-ticket,
  Safira/Produto IA, Fluorita/atendimento por sandbox, Ágata/área de membros e
  Labradorita/educação interativa. O cadastro no campo próprio aguarda a publicação da identidade
  interna de tipos e será concluído pela tela.
- Causa-raiz adicional: o formulário integral bloqueava produtos legados sem tipo e regravava todo o
  contrato mesmo quando somente o nome interno mudava; a atualização isolada passa a proteger os
  campos comerciais e permitir governar rascunhos sem inventar classificação.
- Prevenção adicional: o tipo passa a ter `internal_name` próprio; minerais deixam de depender de
  apelidos, aparecem como família interna nos produtos e continuam vedados nas superfícies públicas.

## 21/11/2026 — Aprendizado de construção de Turmalina

Vega demonstrou que Big Idea recebida não significa experiência integralmente materializada.
A base do tipo já estava completa. O contrato reutilizável proposto liga cada requisito a histórias,
estados de tela, testes executados e revisões dos mesmos bytes; distingue protótipo de produto.
Métrica de adoção local: impedir redução silenciosa em dois contextos e preservar caminho legado.
Retenção, contribuição e vendas dependem de medição posterior, sem resultados financeiros inventados.
Fonte, limites, alternativas e validação: `docs/homologacao/turmalina-value-delivery-v1.md`.

## 2026-11-21 — Jaspe: concepção por IA e fabricação sob demanda

Pesquisa de 12 ideias, seleção de três (hospedagens, embalagens e treinamento) e escolha de
coleções de identidade local para pequenas hospedagens. Fontes e comparação em
`docs/pesquisas/ia-concepcao-fabricacao-2026-11-21.md`. Mercado e preço ainda são hipóteses.
Tipo #8 cadastrado pelo frontend como `PROPOSED`; nenhum produto/ciclo/pedido criado.
Base Java de concepção e preflight local impede confundir mockup com arquivo fabricável;
regressões verificam contexto, bytes, hash, DPI e falhas, preservando consultores existentes.
Detalhes e limites em `docs/homologacao/ai-manufactured-product-v1.md`. Código preparado para PR;
merge/deploy dependem da comprovação da recuperação de credenciais. Nenhum resultado comercial.

## 2026-12-02 — Ametista, gestão de redes sociais com IA

O catálogo tinha oito tipos. Acrescentar um apelido a Safira teria pouco custo, mas a geração de
uma peça termina antes da aprovação, da agenda e do retorno da rede. Criar um tipo por rede
permitiria especializar integrações, com o custo de duplicar essa mesma rotina. O tipo Ametista
reúne a rotina editorial e deixa permissões e formatos específicos em cada conector.
[Definição versionada](../../config/product-types/ai-social-media-management-v1.json).

Pelo formulário em uso, foi criado o tipo #9, ativo, com a base v1 e zero produtos vinculados.
Às 11:08 UTC, em uma nova sessão, a busca por Instagram encontrou o cadastro, o detalhe
retornou a base gravada e o seletor de novo produto exibiu o mesmo ID. A consulta ao banco
confirmou o vínculo vazio. A conta de Instagram do titular permaneceu desconectada deste tipo.
[Catálogo](http://191.252.181.168:5173/product-types) · [Ficha #9](http://191.252.181.168/api/product-types/9).

O teste compartilhado do catálogo ainda simulava respostas anteriores à base de construção,
por isso a tela de teste falhava ao ler os campos faltantes. Ele passou a usar o contrato atual
e a reler a inclusão antes de selecionar o tipo. A validação local cobriu base incompleta,
um único envio aceito, busca, seleção e o tipo ativo anterior, em desktop e dois celulares
emulados, com IDs sintéticos distintos. O percurso de Jaspe com conflito e nova tentativa
também passou. A aplicação de gestão continua sendo uma entrega futura de um produto específico.

## 2026-12-03 — Parceiros de fabricação e entrega para Jaspe

O catálogo e o banco confirmaram Jaspe (#8) em avaliação, com zero produtos. Os fabricantes da pesquisa estavam no texto da base. O cadastro agora permite organizar candidatos no tipo e atribuir a mesma ficha a produtos distintos, com responsabilidade própria em cada vínculo. O contrato de leitura pode ser usado no planejamento de Argos, Dédalo e Plutus sem atribuir a um parceiro uma cotação, autorização ou SKU inexistentes.

Na sandbox, um fabricante e um transportador sintéticos compuseram o ecossistema de Jaspe. A perda da confirmação do primeiro vínculo foi recuperada sem duplicidade. A alteração da função e a remoção em um segundo produto preservaram os outros vínculos. O ensaio incluiu concorrência por nome, recarga e navegação em desktop e celular com MySQL 5.7. As hipóteses comerciais continuam sem medição. [Matriz e reprodução](../homologacao/ecossistema-parceiros.md).
