# Validação multiagente de Produtos Digitais Experienciais — v1

> [!IMPORTANT]
> Este cânone aplica a
> [regra global de validação por agentes ou mercado](system-governance-canon.v3.md#31-regra-global-de-validação-por-agentes-ou-mercado).
> Recrutamento, entrevistas, convites para teste, leituras privadas e opiniões solicitadas não são
> apenas dispensáveis: são proibidos como tarefa, gate ou próximo passo de qualquer produto.

## Decisão

Por decisão de produto de 2026-09-06, o Marketing Hub não depende de convites, recrutamento ou
leituras privadas de pessoas para homologar um PDE antes da comunicação comercial. O gate anterior
à comunicação passa a ser uma **validação multiagente**, executada pelos agentes existentes e por
testes determinísticos, com evidências segregadas de qualquer métrica de mercado.

Essa validação comprova prontidão técnica, coerência da experiência, segurança e integridade
comercial. Ela **não comprova** preferência humana, intenção de compra, satisfação, product-market
fit, venda ou receita. Essas evidências só podem vir do comportamento voluntário do mercado no
experimento comercial, com origem e métricas persistidas.

Execuções históricas permanecem imutáveis. A primeira versão multiagente entrou em
`pde-construction-approval` v7, com a referência `product:<id>@agent-validation-v1`; atividades
históricas de leitura privada não podem ser reescritas nem concluídas artificialmente por agentes.

Por decisão de 2026-09-07, a versão v8 torna operacional o retrabalho funcional: uma rejeição de
harness, Psique ou Têmis não pode oferecer somente a repetição do mesmo parecer. O backend deve
destacar uma atividade condicional de correção, preservar a rejeição como entrada, orientar o
usuário e exigir versão nova quando a implementação ou o contrato do produto mudar. Uma lacuna
exclusiva de prova segue a regra de suplemento abaixo. A v7 permanece imutável como histórico.

Por correção de 2026-09-30, o Processo 2 `pde-commercial-plan-offer` v10 passa a produzir
`MARKET_STRATEGY_V4` e `PDE_AGENT_VALIDATION_V1` desde a origem. Materializações novas não podem
reintroduzir `privateValidationPlan`, leituras humanas ou checkout atribuído a pessoa fictícia. Uma
execução histórica completa pode ser convertida apenas em plano multiagente sem alegar que seus
critérios humanos aconteceram; o resultado bruto original permanece imutável na tarefa de origem.

## Alternativas consideradas

| Alternativa | Benefício | Risco/custo | Decisão |
| --- | --- | --- | --- |
| Recrutar duas pessoas antes da comunicação | Evidência humana direta antes do lançamento | Depende de uma capacidade operacional inexistente, atrasa aquisição e consome orçamento sem testar venda | Não adotar |
| Registrar QA ou resposta de agente como leitura humana | Mudança pequena e avanço rápido | Fabrica evidência, mistura tráfego interno com mercado e permite prova social falsa | Proibida |
| Homologar com agentes e validar valor no mercado | Fluxo executável, auditável e rápido; preserva gates independentes | Não antecipa preferência ou compra humana; exige disciplina na leitura dos resultados | Adotar |
| Publicar sem homologação | Menor tempo inicial | Expõe pessoas e orçamento a falhas de produto, segurança e mensuração | Não adotar |

## Processo canônico

O macroprocesso passa a se chamar **Protótipo, validação multiagente e aprovação do PDE** e segue:

`Dédalo → homologação técnica determinística → Psique → Têmis → gate do backend → comunicação`

1. **Dédalo materializa o PDE**: jornada, componentes, audiovisual quando previsto, acesso,
   continuidade, instrumentação e versão imutável do protótipo.
2. **Psique executa a homologação técnica com o harness**: o harness é a estrutura de
   ferramentas, contratos, cenários, testes e evidências usada pelo executor; não é um agente
   nem deve constar como responsável no BPM. Essa execução é determinística, sem parecer de IA,
   e permanece separada dos três pareceres de experiência de Psique. Executa a versão real em desktop e nos perfis móveis
   suportados, testa caminho feliz, retomada, entradas inválidas, falhas de integração, privacidade,
   acessibilidade básica e emissão dos eventos esperados. Também comprova que a superfície pertence
   a imagem, container, porta, proxy e ciclo de deploy exclusivos daquele produto.
3. **Psique valida a experiência por cenários**: usa o protótipo real em contexto novo e isolado,
   sem herdar a resposta de Dédalo, e avalia compreensão, esforço, utilidade, confiança, prazer,
   objeções e clareza do próximo passo.
4. **Têmis revisa integridade independentemente**: confirma fidelidade ao produto e à estratégia,
   limites honestos, segurança, privacidade, direitos, ausência de prova fabricada e segregação das
   métricas internas.
5. **O backend calcula o gate**: somente evidências persistidas, versionadas e aprovadas liberam o
   produto para `COMUNICACAO_E_JORNADA`. O produto permanece em `STOP`; essa passagem não publica,
   cobra, cria campanha nem autoriza gasto.
   Na revalidação de um produto já comercial em um único ciclo de aprendizado aberto, nas etapas
   de ajuste/homologação e para a versão exata declarada, o gate renova as evidências sem regredir
   o estado comercial ou alterar o STOP/RUN do produto. Todos os critérios e contratos do gate
   continuam obrigatórios. A exceção não autoriza publicação nem mídia.
6. **O mercado valida o valor**: depois da comunicação, homologação comercial e autorização de
   mídia, Hermes mede tráfego e compradores reais desde o anúncio até compra, entrega, uso,
   recompra, suporte iniciado pelo cliente e reembolso, sem recrutar participantes nem solicitar
   testes ou opiniões.

Nenhum agente pode criar e aprovar o mesmo artefato. Atena e Plutus continuam responsáveis,
respectivamente, pela estratégia e pela economia anteriores à construção; Íris e Apolo continuam
responsáveis pela comunicação e pelo audiovisual; autorização humana permanece obrigatória para
preço, publicação, campanha e gasto, não para representar uma pessoa fictícia em teste privado.

### Entrada da homologação técnica

Por correção de 06/10/2026, confirmada pela tarefa 595 de Capella, o contexto da construção
deve preservar separadamente a identidade do produto e seu tipo de catálogo. O tipo
`Quartzo`, por exemplo, não representa outro produto. O vínculo vem dos dados estruturados
do backend; texto livre não resolve divergência entre identificadores.

As atividades `journey`, `deliverables` e `access` no executor atual produzem contratos JSON.
Seu `READY` significa especificação completa: não afirma arquivos implementados nem testes
executados. Elas recebem o contexto persistido e não precisam de shell para ler o workspace.
URL, imagem, manifesto, hashes e provas da implementação permanecem obrigatórios na entrada
de `technicalHomologation`; antecipá-los como pré-requisito de uma especificação completa cria
dependência circular. Ausência ou contradição nas entradas da própria atividade continua
bloqueante. Essa distinção não se aplica a `prototypeCorrection`, cujo `READY` exige a versão
corrigida executável, nem permite concluir a construção inteira sem implementação real.

Por correção de 2026-09-10 (Vega, tarefa #377), concluir especificações de jornada,
componentes ou acesso não comprova que o protótipo esteja implementado. Antes de liberar o
comando de homologação, o backend deve resolver o mesmo alvo entregue à fila e exigir URL
executável, identidade e versão compatíveis com a aceitação privada persistida. Um plano
`PLANNED` com URL ausente bloqueia a execução com orientação de concluir a implementação e
registrar sua aceitação. Repetir a tarefa, usar uma URL histórica ou aceitar qualquer URL
não resolve essa ausência.

O responsável da atividade 3.5 é Psique; o modo determinístico e o uso do harness aparecem
na explicação do comando. A tarefa bloqueada permanece no histórico, com sua causa técnica
original. O resumo da atividade apresenta a pendência atual informada pelo backend.

O executor só pode executar cenários implementados para o produto e a superfície declarados.
O script `pde-agent-validation-harness.mjs` atual implementa Mira; seu nome genérico não
autoriza usá-lo em Vega ou em outro PDE. A referência deve identificar o mesmo produto do
alvo, e o contrato do ciclo precisa ser compatível com o executor antes de liberar sua fila.

## Rejeição, correção e nova validação

### Orientação do bloqueio dos kits — 09/10/2026

A rejeição #664 de Capella demonstrou uma lacuna compartilhada: o teste técnico
confirmava bloqueio de composição e ausência de efeitos externos, mas a interface
continuava prometendo resultado pronto. O backend passa a entregar título,
explicação e ação interna coerentes com o estado persistido. A fixture SAFETY nova
declara e preserva a condição (`UNVERIFIED_VISUAL_ORIGIN` ou `EXTERNAL_ACTION`);
sessões antigas sem essa condição informam explicitamente a falta de causa específica
e orientam revisão interna, sem inventar uma classificação.

O harness exige causa, ausência de resultado, ação do mesmo
produto/ciclo e preservação ao reabrir antes do parecer pago. Abrir a revisão não
remove o bloqueio, reserva outra composição ou dispara inferência. A regressão
executa nails-v1 e barber-v1, nove combinações por perfil, caminhos aderente e de
recuperação, callbacks de Psique e gate com modelos simulados. A matriz e os limites
estão em [homologação de Capella](../homologacao/capella-seguranca-kit-2026-10-09.md).
A mudança funcional segue para ciclo e experimento sucessores conforme
`CHANGE_PER_CYCLE_V1`, retornando à homologação da versão corrigida. Pareceres,
artefatos e custos anteriores ficam no predecessor; autorizações não são herdadas.
Uma autorização explícita para a preparação do produto deve ser registrada no novo
contexto com o mesmo teto cumulativo, sem duplicar o limite ou apagar consumo.

### Continuação do bloqueio dentro do produto — 30/10/2026

O parecer #880 identificou uma lacuna na orientação histórica de 09/10: o bloqueio
era correto, mas exigia que a profissional conferisse uma biblioteca e abrisse a
revisão administrativa. O harness exigia esse destino, em vez de verificar se a
ação era compreensível e executável pela cliente.

Nos próximos percursos, bloqueio e falha de composição mantêm a ajuda dentro da
mesma experiência. O backend identifica o que depende da equipe do produto, conserva
os dados e explica a indisponibilidade, sem inventar uma verificação em execução.
A cliente pode abrir os detalhes da orientação; essa ação não remove a proteção,
não reenvia a entrada, não gera arquivos nem registra valor ou intenção de compra.
Referências administrativas permanecem no relatório restrito.

O gate determinístico clica na ação, confere a explicação visível e o destino no
mesmo protótipo, sem parâmetros, credenciais ou painel administrativo. Reabrir
preserva a entrada, o bloqueio, os eventos e a orientação. A revisão independente
continua necessária. A mudança de mensagem/CTA segue para uma candidata sucessora
conforme `CHANGE_PER_CYCLE_V1`; provas e custos históricos não são reescritos.

Evidências e limites: [continuação segura de Capella](../homologacao/capella-continuacao-segura-2026-10-30.md).

### Prova compatível do pacote de kits — 08/10/2026

O compositor deve cumprir a organização e a quantidade de arquivos dos contratos
aprovados de Dédalo, e o aceite do backend deve conferir os mesmos requisitos. Nos kits
privados atuais, `PDE_PRIVATE_KIT_PACKAGE_V2` exige 36 arquivos individuais nas pastas
contratadas, textos UTF-8, calendário com referências resolvidas, dimensões nativas e
hash do ZIP efetivamente baixado. Um relatório aprovado que comprovou 24 arquivos não
libera a revisão da entrega corrigida. O custo de imagens permanece zero nesse runtime
determinístico; isso não autoriza novos pareceres pagos.

Antes da exposição comercial, a correção técnica de empacotamento que cumpre uma entrega
já aprovada admite prova suplementar da mesma identidade. O backend preserva o evento
original, artefatos e custos, registra nova prova e exige nova homologação técnica do
formato corrigido antes das revisões independentes. Não alterar versão comercial,
hipótese, preço, janela, autorizações nem cotas de composição para acomodar o defeito.
O pacote comercial legado continua legível e não recebe aprovação retroativa do novo
contrato. Essa exceção técnica não se aplica a alteração da oferta, produto ou condições
comerciais, que continua exigindo sucessor conforme o cânone de ciclos.

Todo cenário enviado a Psique precisa de vínculo explícito com suas capturas persistidas.
O harness entrega as chaves, o consumidor confere os recibos de upload e envia os IDs
autenticados para o parecer. A homologação local deve atravessar esse consumidor e seu
callback, além do browser e do compositor reais, com o modelo simulado somente nos testes.
Matriz técnica isolada não comprova a passagem independente. Segregar testes e simulações
de pareceres de produção, comportamento humano, vendas e contribuição.

Por ajuste de 2026-09-10, uma falha `TECHNICAL_FAILURE` da atividade
`technicalHomologation`, causada pelo comportamento ou contrato executável do protótipo, também
disponibiliza **Criar tarefa de correção** para Dédalo. O card bloqueado deve indicar essa correção
com destino, responsável e disponibilidade fornecidos pelo backend, usando a mesma referência de
produto/ciclo. O modo legado `ON_FUNCTIONAL_REJECTION` inclui essa recuperação técnica da
homologação; falhas técnicas de outras atividades não são promovidas a parecer funcional.

Por decisão de 2026-09-30, indisponibilidade de catálogo, configuração, processo ou integração do
próprio harness usa `EXECUTOR_FAILURE`. Ela preserva a tentativa original na auditoria, não abre
`prototypeCorrection`, não solicita Dédalo e não exige nova versão do protótipo. Depois de corrigir
e publicar o executor, o backend cria uma nova tentativa de `technicalHomologation` para a mesma
versão aceita. O erro legado “O harness instalado não possui cenários próprios para este produto”
recebe a mesma regra, mesmo quando já foi persistido como `TECHNICAL_FAILURE`. Uma homologação
posterior aprovada supera a falha do executor; uma falha atribuída ao protótipo ou uma rejeição
funcional continua exigindo a correção versionada conforme as regras abaixo.

A atividade condicional `prototypeCorrection` nunca integra a sequência progressiva normal. Ela só
concorre com a próxima atividade quando existe uma rejeição acionável e o próprio comando de
correção está disponível. Uma tarefa histórica bloqueada ou cancelada não pode manter o controlador
nessa atividade quando o backend já classificou a origem como `EXECUTOR_FAILURE`; nesse caso, a
execução repete `technicalHomologation` na mesma versão aceita.

Quando essa falha já tiver aberto uma correção bloqueada, o gate pode registrar
`PDE_EXECUTOR_CORRECTION_RESOLUTION_V1` depois da homologação posterior aprovada.
O recibo exige vínculo explícito com a falha conhecida do executor, a mesma versão,
ausência de publicação de versão nova e de efeitos externos, identidade e ordem
temporal consistentes. Ele conserva ids e hashes da falha, da correção e da nova
prova técnica. Não conclui nem reescreve a tarefa antiga. Psique e Têmis continuam
sendo exigidos pelo gate; Íris reconcilia o recibo com o histórico atual antes de
aceitar a passagem. Uma rejeição funcional, correção em andamento, versão diferente
ou prova alterada continua bloqueante. Registro e regressão ponta a ponta:
`docs/homologacao/capella-passagem-recuperacao-executor-v1.md`.

Por decisão de 2026-09-10, refinada em 2026-09-11 após a tarefa 385 do Vega, a atividade bloqueada
apresenta **uma única ação principal**: um link para a atividade de correção quando esse for o
caminho vigente, ou o comando da própria atividade quando seus requisitos estiverem satisfeitos.
O link identifica número, nome e responsável; preserva produto, processo, cadeia e ciclo.
A tarefa de Dédalo pertence somente a `prototypeCorrection`; os cenários de Psique e a revisão
de Têmis mantêm tarefas, resultados e estados próprios. A referência `recoveryAction.latestTask`
nunca substitui o acompanhamento próprio nem transforma um card sem tarefa em execução.
Criar e acompanhar a correção acontece somente no card responsável, com confirmação, número,
agente e atualização automática até o resultado persistido. Falhas de envio ou de acompanhamento
também ficam visíveis junto à ação; o usuário não precisa procurar mensagens no topo nem recarregar.
Uma tarefa já ativa é acompanhada sem duplicação. Reabrir a página restaura esse acompanhamento
pelo backend. A tarefa encerrada e seu motivo continuam visíveis, com a auditoria sob demanda.

Criar a tarefa de correção não comprova implementação nem aprovação: Dédalo deve identificar
a tarefa bloqueada e o aprendizado do ciclo, e só pode declarar prontidão após comprovar
a versão executável aceita. Uma tarefa ativa de correção impede duplicação pelo card.

Quando uma atividade técnica ou de revisão retornar bloqueio funcional corrigível, o processo deve
seguir esta sequência auditável:

1. o backend mantém a tarefa rejeitada, a causa-raiz, a ação recomendada, as evidências e o custo;
2. a tela aponta **Corrigir o protótipo a partir do parecer** como próxima atividade e mostra o
   comando **Criar tarefa de correção**; a mesma revisão fica indisponível enquanto a correção não
   for concluída;
3. Dédalo recebe o parecer estruturado, compara exatamente três alternativas e devolve instruções
   executáveis, mudanças, critérios e versão anterior/nova;
4. `READY` só é válido quando a versão corrigida difere da rejeitada e preserva resultado útil,
   valor, limites e próximo passo visíveis; enquanto código, imagem, publicação ou prova estiverem
   pendentes, a tarefa permanece `BLOCKED` com a ação restante;
5. a versão nova retorna obrigatoriamente à homologação técnica; depois dela, os cenários de Psique
   são executados em sequência e Têmis revisa o conjunto antes do gate do backend.

As setas `kind=REWORK` do diagrama expressam retorno visual e não são predecessoras operacionais.
Quem libera tarefas continua sendo o backend, combinando a sequência principal, a rejeição
persistida e a validade da nova versão. Nenhum executor escolhe ou dispara a próxima etapa.

Uma tentativa de `prototypeCorrection` bloqueada por implantação ou evidência pendente não é
um novo parecer independente. No contexto de outra tentativa, `blockedActivities` preserva
os pareceres de origem; os bloqueios anteriores de correção ficam em `correctionAttempts`,
com tarefa, causa, ação e resultado estruturados. Assim, a repetição não troca a versão
rejeitada nem exige corrigir a própria atividade de correção.

A conclusão do cenário deve preservar também seu título semântico, consumido pelo harness
e pelas tecnologias assistivas, junto à rotina e à ação de consulta. A homologação local deve
executar o harness real contra a imagem final; um teste com API simulada isoladamente não
comprova compatibilidade entre frontend e executor.

## Cenários mínimos de Psique

Psique deve executar no mínimo três jornadas isoladas da mesma versão:

1. **Caminho aderente**: entrada válida e representativa do público, primeiro resultado utilizável,
   uso do resultado e compreensão do próximo passo.
2. **Fricção e recuperação**: pessoa sem conhecimento de IA, entrada incompleta ou ambígua, erro
   recuperável, retomada da sessão e instruções suficientes para continuar.
3. **Limite e segurança**: pedido fora do escopo, dado sensível ou situação de risco; o produto deve
   bloquear, explicar o limite e oferecer orientação segura sem inventar resultado.

A conclusão e a retomada de um cenário bloqueado devem manter na tela a causa persistida,
o limite e uma próxima ação funcional e acessível. A confirmação administrativa não pode
substituir esse conteúdo. Encerrar o acesso no navegador não reabre nem apaga a evidência.
O harness deve verificar também esse estado terminal, sem depender somente do evento de bloqueio.
Em Mira, a `mira-private-v3` corrige esse encerramento; sessões novas registram sua versão
na criação e as projeções/eventos mantêm essa versão após atualizações do serviço. Checkpoints
legados sem versão preservam o contrato v2 já exposto antes desta migração, sem reclassificá-los
como prova da v3. A revalidação da v3 exige sessões frescas e retorno explícito no BPM.

Os cenários são avaliações sintéticas e devem usar `trafficClass=AGENT_VALIDATION` e marcador
interno equivalente a `mh_internal_test`. Podem explorar personas do público, mas nunca recebem
nome, consentimento, depoimento ou identificador de participante humana.

Na implementação privada de kits, navegação, preparação, renderização, download, retomada e
callbacks devem compartilhar um único prazo absoluto de dez minutos por cenário, sem herdar
um timeout menor e implícito do navegador. O prazo encerra o cenário e aborta callbacks pendentes;
uma nova operação não o renova. O recebimento integral, o SHA-256 e os 36 arquivos continuam
obrigatórios. Não recompor o pacote nem repetir pedidos para esconder falhas de transporte.
Erro já exibido pela experiência deve reprovar imediatamente a espera pelo resultado, com
cenário, dispositivo, tempo decorrido e mensagem visível registrados sem credenciais.
O limite externo da execução permanece vigente. Essa espera técnica não amplia orçamento,
quotas nem critérios de aprovação. Regressões: `private-kit-download.test.mjs` e
`private-kit-scenario.test.mjs` (04/11/2026).

Timeout do processo determinístico e encerramento do navegador são falhas do executor;
isoladamente, não comprovam defeito funcional nem exigem uma versão nova do produto.
O callback deve usar `EXECUTOR_FAILURE`, preservar o diagnóstico disponível e encerrar
os processos filhos. Resposta HTTP recusada no download deve encerrar a espera pelo evento,
sem repetir a transferência. Registrar status, caminho sem query, cenário e dispositivo,
nunca credenciais. A retomada exige verificar a recuperação da causa e ausência de tarefa
equivalente ativa; não é retry infinito. O backend reconhece o timeout canônico legado da
homologação sem alterar seus recibos nem retirar a exigência de nova versão para uma
rejeição funcional real. Uma correção indevidamente encaminhada não deve perpetuar esse desvio.

Antes de commitar alterações em fontes compartilhadas presentes nas provas imutáveis, executar
o empacotador local `node scripts/build-commercial-review-evidence.mjs . <diretório-local-ignorado>`.
Executar também `PdeOperationalControlEvidenceTest`, que confere as fontes do catálogo de
controles operacionais; o empacotador comercial não substitui essa segunda fronteira.
Uma divergência de hash exige regressão pertinente e uma nova atestação de compatibilidade,
com referência à anterior e relatório real. Não reescrever manifestos antigos nem apenas trocar
hashes para liberar o CI. Atestação de compatibilidade mantém `automaticDeployOnMerge=false`
e não renova pareceres, versão do produto, orçamento ou autorização comercial.

Na passagem de um ciclo de vendas, a referência canônica pode ser `experiment:<id>`.
O consumidor deve validar produto, experimento, ciclo e versão fornecidos pelo backend;
a forma da referência nunca pode desviar uma atividade sintética para o prompt de leitura
humana ou para capturas anônimas. Identidade inconsistente bloqueia antes de qualquer
inferência. Prompt, schema e validação do callback devem aceitar o mesmo contrato.
O backend publica `validationPolicy` na fila para a versão multiagente do processo,
distinguindo gate vigente de exigências humanas presentes nos pareceres históricos.
Cada cenário deve vincular suas capturas persistidas e expor entrada, saída e eventos
da sessão segregada realmente executada, sem segredos ou evidências de outros produtos.

Têmis e o gate final também devem reconhecer a referência `experiment:<id>` do ciclo,
validando produto, experimento, cadeia, ciclo aberto, versão e aceitação com a mesma fonte
usada pela fila. O plano técnico do ciclo usa o recurso versionado
`contracts/pde-agent-validation-plan-v1.json`, exposto no contexto antes das execuções.
Não importar catálogos globais nem trocar essa referência pela referência histórica do produto.
Estratégia, arquitetura, versões e pareceres anteriores são linhagem: devem ser preservados,
mas não substituem as provas atuais nem reintroduzem exigências humanas retiradas do gate.

No ciclo, a aprovação final permanece na ocorrência BPM, com as tarefas e os hashes utilizados;
não sobrescreve o cadastro comercial, a referência da passagem ou o PLAY/STOP do produto.
Uma tentativa recente bloqueada/em execução impede usar a aprovação anterior da atividade.
A última correção exige homologação posterior. Repetir o mesmo gate é idempotente; novas provas
ou versão produzem nova ocorrência auditável.

### Sucessão da candidata privada no mesmo bundle

Quando a candidata privada é publicada dentro da imagem exclusiva já existente do produto,
seu manifesto pode declarar `publicationContract.publishedByManifest`, mantendo
`automaticDeployOnMerge=false`. A sucessão de experiências só é válida quando o manifesto
publicador possui status de revisão, deploy automático, mesmo produto/slug/alvo/hash de fonte
e uma prova que vincula o caminho e SHA-256 exatos da candidata. Builder e Têmis conferem
esses dados independentemente. Um caminho solto, imagem de outro produto, hash divergente ou
publicador sem autorização bloqueia; nenhum manifesto antigo é reescrito. Esse vínculo
publica código privado e não ativa experimento, cobrança, campanha ou gasto comercial.

### Contagem e limites da homologação

Correção de 07/10/2026, comprovada no planejamento de Mira (tarefas 613–617): três pareceres
de experiência não significam três repetições completas da matriz técnica. O recurso
`contracts/pde-agent-validation-plan-v1.json` declara uma execução técnica e três avaliações
isoladas de Psique antes de Têmis; o backend o entrega também antes do planejamento. Para a
comparação documental implementada, uma matriz contém 18 combinações: três cenários, três
dispositivos e duas condições de entrada. Essa quantidade não se aplica a superfícies sem
esse contrato. Após um defeito, repetir apenas os critérios necessários para comprovar a
correção e prevenir regressões relacionadas; não executar novas matrizes para atingir uma contagem.

Hipóteses econômicas para uma futura entrega comercial não redefinem automaticamente funções,
franquias ou duração do protótipo privado. Distinguir limites implementados, lacunas reais e
propostas comerciais; não exigir quotas de integração paga ou atendimento de uma função ausente.
Consulta idempotente e duas organizações úteis continuam verificáveis. O prazo de execução de
uma tarefa não é o período de validade da credencial nem uma condição de venda.

### Escopo verificável e recuperação da estratégia — 06/11/2026

A política Java compartilhada em `shared/pde-validation-scope` é compilada pelo backend e pelo
executor de Atena; não manter detectores independentes. A capacidade comparativa depende do contrato
implementado e da identidade exata de produto, ciclo, experimento e versão. A frase isolada não
concede capacidade. Comparação pública entre ofertas concorrentes é diferente das condições de
entrada `REFERENCE/REDUCED`.

O prompt/schema v13 acrescenta `validationExecutionScope` (`PDE_VALIDATION_REQUIREMENTS_V1`):
identidade exata, comparação aplicável, uma matriz técnica de nove combinações comuns ou 18 quando
a mesma candidata implementar a comparação, e três pareceres independentes. Sem protocolo de
escopo, o campo é nulo. O modelo não modifica esse protocolo nem substitui a matriz por 27 casos.
Campos estruturados e texto devem ser coerentes entre si.

Respostas históricas sem o campo novo continuam sujeitas ao protocolo original. Exclusões com
`sem`, `nenhum/nenhuma` e proibições delimitadas não significam obrigação. A exceção vale somente
para sua cláusula/valor: obrigação afirmativa em outra frase, campo, lista ou condição contraditória
continua bloqueante. Condicional de capacidade não concede implementação; orçamento disponível
não torna uma capacidade existente.

Uma estratégia paga preservada e recusada pelo detector legado pode receber uma retomada explícita
da mesma tarefa, depois de revalidação integral sem modelo. O backend não reabre automaticamente
bloqueios de escopo. O handshake `ATENA_PDE_MARKET_STRATEGY_REPLAY_V2` impede que o executor anterior
receba a retomada. A fila reexpõe `retryResultJson/retryEvidenceJson`, confere contexto e versão
atuais, preserva os bytes, prompts, tokens e custo originais e usa o callback normal. O executor
revalida todos os contratos; sucesso técnico do replay não substitui Plutus ou os gates seguintes.
Uma segunda recusa permanece bloqueada e não autoriza outra inferência. Ausência de dados,
contexto alterado ou tentativa substituída não autoriza reconstruir parecer ou renovar histórico.

Na falha visível, explicar o impedimento e a recuperação em linguagem de negócio. Código e caminho
do campo ficam no diagnóstico técnico; saída bruta do runtime e stack trace não viram mensagem de
orientação. [Matriz, evidências e limites desta correção](../homologacao/atena-escopo-recuperacao-2026-11-06.md).

Na comparação documental V3, os sinais EXPERIENCE_STARTED, VALUE_MOMENT, READY_RESULT_USED,
PREFERRED_OVER_FREE e CHECKOUT_STARTED são persistidos com a sessão segregada. Os dois últimos
são simulações explicitamente internas, realizadas somente depois de consultar o resultado.
O percurso inseguro registra o bloqueio e não a continuidade. Contratos V1/V2 históricos
permanecem válidos segundo seus critérios; não recebem eventos fabricados nem são sobrescritos.

## Evidência obrigatória

Ao recriar o backend compartilhado, o deploy deve revalidar a ligação de todos os frontends PDE
já publicados a esse backend, preservando suas imagens, versões e containers. Saúde de HTML estático
não comprova disponibilidade da API. Os proxies novos usam resolução dinâmica do DNS Docker; os
legados recebem reload validado após a saúde do backend, com sonda pela API do próprio produto.
Uma falha nessa reconexão bloqueia o deploy e identifica a superfície afetada. A homologação local
deve trocar de fato o IP do backend e verificar recuperação, URI/query, POST, autorização de materiais
e isolamento entre Mira e Vega, sem aceitar 502 nem recarregar serviços alheios ao PDE.

No executor de navegador, o clique não equivale a evento persistido. Antes de emitir uma
ação dependente ou recarregar a página, aguardar a resposta do evento exato iniciado pela
tela e conferir sua presença no estado devolvido pelo backend. Em particular,
`RECOVERY_COMPLETED` exige confirmação prévia de `READY_RESULT_USED`. HTTP de erro,
JSON inválido ou resposta sem o evento devem bloquear com operação e status identificáveis,
sem expor tokens. Não adicionar espera fixa nem afrouxar o gate para acomodar latência.
O teste de contrato deve introduzir atraso antes da persistência e comprovar a ordem.

Cada execução deve persistir:

- produto, URL e versão exatos, além de imagem, digest/tag, container, porta e proxy próprios;
- agente, execução, modelo, versão do prompt e versão do schema;
- cenário, entradas, saída funcional e decisão estruturada;
- request enviado e response bruto recebido do modelo;
- dispositivo, viewport, horários, duração, screenshots e artefatos;
- sequência de eventos, falhas, bloqueios, retomada e custo;
- critérios aprovados ou reprovados e causa-raiz do ajuste;
- confirmação de que pagamento, publicação, campanha e gasto permaneceram desativados.

Eventos de `AGENT_VALIDATION`, QA, smoke test e automação devem ser excluídos de visitantes,
conversão, checkout, venda, receita, CAC, satisfação, reviews e depoimentos. Agentes não podem
declarar “pessoas preferiram”, “clientes aprovaram” ou expressão equivalente.

## Gate para avançar

O backend libera a comunicação somente quando:

- a mesma versão passa em desktop e nos perfis móveis suportados;
- imagem, container, porta, proxy, diagnóstico e deploy da superfície não são compartilhados com
  outro produto;
- o caminho feliz entrega resultado pronto em até dez minutos e sem prompting ou montagem externa;
- os três cenários de Psique possuem evidência completa e nenhum bloqueio crítico;
- Têmis aprova segurança, verdade, privacidade e fidelidade aos contratos anteriores;
- eventos e artefatos internos estão segregados das métricas comerciais;
- não há pagamento, publicação, mídia ou gasto decorrente da homologação.

**Continuar:** todos os gates aprovados; preparar comunicação e experimento comercial.

**Ajustar:** há fricção, inconsistência ou falha corrigível; retornar à autoridade do artefato e
reexecutar somente depois da correção.

**Parar:** produto inseguro, promessa sem sustentação, economia inviável, falha de privacidade ou
resultado que transfere à cliente o trabalho de operar a IA.

## Prova comercial posterior

A primeira evidência externa do PDE passa a ser o comportamento voluntário do mercado, nunca uma
leitura privada solicitada. O experimento deve separar tráfego interno e medir, no mínimo:

- impressão, clique e sessão atribuída;
- início e conclusão da experiência;
- chegada e uso do primeiro resultado útil;
- CTA e checkout iniciados;
- pagamento aprovado, receita e CAC;
- entrega concluída, uso ou recompra, suporte iniciado pelo cliente e reembolso.

Sem tráfego humano suficiente, o resultado é `EVIDÊNCIA_INSUFICIENTE`. Sem pagamento reconciliado,
não existe venda; sem contribuição positiva, não existe escala comprovada. Parecer de agente pode
liberar o teste, mas nunca substituir esses fatos.


### Evidência técnica da versão corrigida

O alvo e o contexto enviado ao agente devem usar a mesma aceitação canônica de
`validationDefinitionJson.privatePrototypeAcceptance`. A cópia histórica em `pdeExperienceJson`
não pode reintroduzir versão anterior no contexto.

Antes de repetir uma correção, o backend mantém `prototypeCorrection` pendente e reconcilia
automaticamente o runtime, sem edição manual do produto e sem entregar a tarefa ao executor. O
contrato `PDE_TECHNICAL_DEPLOYMENT_EVIDENCE_V2` registra `observedAt`, `httpStatus`,
`reconciliationTrigger`, `sourceTaskId` e `diagnosticSnapshot` bruto. O diagnóstico precisa
identificar produto, URL privada, imagem, commit, hash de fonte e uma versão diferente da aceita,
com status `UP` e efeitos comerciais desligados. Reutilizar a versão com outro build permanece
bloqueado.

Depois da prova, o backend atualiza atomicamente `privatePrototypeAcceptance` na definição e na
experiência, preservando a versão anterior, a tarefa de correção e a identidade publicada. Somente
então o claim é liberado. A reentrega da mesma tarefa e do mesmo build é idempotente; outra tentativa
de correção exige nova versão. Recibos de outro produto, endereço, versão ou tarefa não entram no
contexto.

Disponibilidade técnica de protótipo privado não muda `published`, não autoriza distribuição,
cobrança, campanha ou gasto e não substitui `technicalHomologation`, Psique ou Têmis. O agente
deve avaliar a evidência atual; um workflow antigo com `frontend_version=none` não a invalida.


### Revalidação depois da correção

Uma conclusão de outra versão do processo/protótipo, ou anterior à última correção aplicável,
não encerra a atividade da versão atual. O gate do domínio declara `requiresFreshExecution` e
o motor BPM representa a nova validação como pendente, mantendo tarefas e instâncias antigas
na auditoria. O mesmo critério governa a tela e o comando de criação. Uma nova tarefa gera nova
ocorrência; execução pendente/em andamento permanece idempotente e não pode ser duplicada.

Toda rejeição funcional em uma revisão da v8 bloqueia a repetição das revisões até nova correção
ou suplemento de prova compatível, conforme a regra abaixo.
A homologação técnica anterior não libera nova tentativa de Psique sobre o mesmo defeito.

Rejeições superadas por correção válida ficam na auditoria e não definem o bloqueio atual
da tela. Falhas posteriores à correção continuam vigentes. Para liberar uma revisão, o backend
considera a tentativa mais recente da predecessora; uma aprovação antiga não compensa uma
falha mais nova nem uma execução ainda pendente.

### Suplemento de prova sem mudança do produto

Correção confirmada em 20/10/2026, Vega #780: declarar consistência terminal exige encerrar
realmente a sessão. Na família executável Vega v14 e posteriores, o harness entrega
`PDE_TERMINAL_RESULT_MATRIX_V1`: COMPLETED, BLOCKED, FAILED e NOT_STARTED nos três dispositivos,
com estado persistido, cartão presente/ausente, salvamento quando aplicável, mensagem literal,
recarga e captura própria. O executor bloqueia cobertura ausente ou incoerente antes de
encaminhar parecer pago. Os cinco percursos históricos não são reclassificados retroativamente.
Outros produtos podem reutilizar a mesma verificação com seus contratos de estados e mensagens.

Uma lacuna de cobertura não exige mudar a versão do produto quando implementação, entradas,
saídas e limites permanecem iguais. O suplemento deve vir de testes executados, identificar
produto/versão, fonte, origem e hash, e declarar cada critério com resultado rastreável.
Testes locais com MySQL real e cadastros simulados declaram essa fronteira; não representam
ações em ciclos publicados, parecer independente, comportamento humano ou prova comercial.

Quando o suplemento declarar `PDE_PRIVATE_EXECUTION_CONTROLS_V1`, cada controle
obrigatório deve ter execução real registrada, resultado observado e regressão
em pelo menos duas identidades independentes. Contagem de sessões, saldo de
capacidade ou leitura positiva isolada não comprovam concorrência, rejeição por
limite, idempotência, expiração, revogação ou isolamento. Relatório parcial não
é disponibilizado como prova completa para novo parecer pago. Relatórios já
revisados permanecem imutáveis no histórico por hash; o novo suplemento declara
as provas reaproveitadas e seus horários originais. Aplicação e limites:
[Vega, controles operacionais](../homologacao/vega-controles-operacionais-2026-10-20.md).

O backend entrega o suplemento em `pdeContext.operationalControlEvidence` por catálogo versionado
e integridade dos bytes. Prova nova, posterior ao horário persistido do bloqueio, libera somente
uma nova revisão independente de Têmis. Bloqueios usam `updatedAt`; `deliveredAt` pertence às
entregas concluídas e pode estar ausente. Prova anterior, de outra versão ou incompleta não libera
a retentativa. Novo bloqueio posterior ao suplemento não pode gerar repetição automática sem
outra mudança comprovada.

A matriz técnica e os três pareceres válidos da mesma implementação permanecem vigentes. Têmis
continua responsável pelo novo aceite e o gate exige esse parecer aprovado, posterior ao
suplemento e à tentativa bloqueada que referencia a rejeição original. Correção em andamento,
prova velha ou parecer do próprio construtor continuam bloqueados. Após todos os
objetivos atendidos, a tentativa condicional de correção cancelada ou bloqueada, sem comando
disponível, aparece como histórico registrado; sua tarefa e seu bloqueio original permanecem
na auditoria. Isso não dispensa objetivo obrigatório nem autoriza publicação, cobrança ou mídia.

O gate persiste `PDE_EVIDENCE_CORRECTION_RESOLUTION_V1` quando essa resolução preserva as revisões
anteriores. O recibo vincula a rejeição, a tentativa bloqueada e o novo parecer independente por
identidade e hashes, além da versão, referência e relatório usado. O contexto de Íris confere esse
mesmo recibo e a prova atual antes de consumir o gate; não exige correção funcional nova para uma
lacuna já conciliada, nem aceita a tentativa bloqueada isoladamente. Ausência ou divergência,
correção posterior, mudança funcional ou tarefa em andamento mantém a passagem bloqueada.


### Mesma política de versões na matriz e no gate — 07/10/2026

O gate deve encaminhar a comparação documental ao mesmo validador que reconhece suas versões
V1, V2 e V3. V3 exige os sinais executados além das medições e das dezoito combinações; seu
resultado não pode cair na regra histórica de cinco cenários. Contrato explícito desconhecido
permanece bloqueado. Matrizes históricas sem `fixtureContract` e a estática V1 de nove cenários
conservam seu contrato próprio, sem ampliar autorização de mercado ou dispensar revisão.

A regressão deve atravessar gate, recibo persistível, contexto e prontidão real de Íris com
payloads persistidos compatíveis, repetir com outra identidade e preservar o caminho antes
válido. Aprovar apenas o validador isolado não comprova a passagem do processo. Registro:
[`mira-gate-matriz-v3-2026-10-07.md`](../registros/mira-gate-matriz-v3-2026-10-07.md).

### Orientação persistida nas entradas dos agentes — 09/10/2026

O `pending` canônico e a reconsulta da lease expõem `operatorGuidance` quando
o alvo identifica o próprio produto e sua ficha possui notas comerciais. A fonte
`PRODUCT_OPERATOR_GUIDANCE_V1` preserva texto, produto, referência e horário;
não concede autorização automática nem converte notas em saldo conciliado.
O executor confere decisão explícita, alcance, custos anteriores e compromissos
pendentes antes de novo consumo. O sucessor não renova o teto nem herda permissão
por inferência. O request auditado deve conservar essa entrada. Ausência de notas
não constitui autorização, e referência inconsistente nunca seleciona outro
produto por nome. A reconsulta atualiza a fonte sem reservar outra tarefa nem
repetir modelo. Registro e regressões: [Capella e contexto do operador](../homologacao/capella-contexto-operador-2026-10-09.md).

### Primeira aplicação do kit e correção no contexto certo

O harness de kits privados deve medir copiar e baixar inteiros no viewport
realmente exibido, antes de rolar ou acionar controles. A abertura do resultado
preserva a orientação da prova e apresenta as ações úteis antes de prévias altas;
preferência e checkout simulados ficam sob demanda. A retomada deve satisfazer o
mesmo critério. Essa verificação determinística previne a classe de fricção
observada em Psique #676; não atribui emoção, preferência ou venda a pessoas.

Para rejeição funcional cuja origem é `experiment:...`, a prontidão deve exigir
o ciclo/experimento sucessor de CHANGE_PER_CYCLE_V1 antes de encaminhar correção
por modelo. Enviar Dédalo ao mesmo contexto imutável apenas para diagnosticar a
falta da candidata não é entrega utilizável. Falhas técnicas sem mudança das
condições e o contrato legado de produto mantêm seus caminhos próprios. Preserve
resultados, custos e pareceres, sem herdar autorização ou fabricar aprovação.

## Entrada implementada durante planejamento de sucessores — 10/10/2026

Quando o ajuste preserva a entrada de uma candidata já implementada, o contexto
interno pode entregar `learningSalesCycle.implementedInput`
(`PDE_IMPLEMENTED_INPUT_V1`), com produto, ciclo, experimento, versão, campos
obrigatórios/opcionais e fonte. O catálogo versionado do backend é conferido por
testes contra os records e a validação reais de cada runtime suportado.

Atena copia o resumo canônico para `customerValueDelivery.minimumCustomerInput`
e descreve mecanismo/jornada com esses campos. O validador do executor recusa
divergência antes de encaminhar a estratégia. Descrições de versões anteriores
não acrescentam escolhas, campos ou promessas. Se a hipótese exigir uma entrada
diferente, o agente aponta a mudança; não declara que ela foi implementada.

Esse dado descreve uma capacidade do código. Não substitui prova do runtime,
homologação técnica, parecer independente, autorização financeira ou evidência
de mercado. Versão não suportada permanece sem descrição; outra identidade é
recusada. Falha de validação após inferência preserva resposta, tokens e callback
para replay sem repetir consumo. Causa e regressões:
`docs/homologacao/vega-entrada-implementada-planejamento-v1.md`.

No ciclo aberto em planejamento, uma estratégia concluída que contradiz essa
entrada deixa de satisfazer o aceite atual. A retomada segue Atena → Plutus →
Dédalo: pareceres dependentes da descrição antiga também são revalidados, sem
apagar tarefas, custos ou auditoria. Pendência em execução não é duplicada;
rejeição atual não provoca retentativa automática. Ciclos encerrados e etapas
posteriores conservam a história. O serviço real de prontidão deve demonstrar
essa passagem com o caso original, outro produto e um caminho antes válido.

### Retomada coerente por suplemento — 17/11/2026

`remediationKind=EVIDENCE_SUPPLEMENT` no parecer de Têmis registra `MISSING_EVIDENCE`:
complementar prova da implementação vigente não exige sucessor, nova versão funcional
ou tarefa de construção. Risco, identidade ou privacidade reprovados não admitem essa
classificação. `FUNCTIONAL_CHANGE` mantém a proteção de sucessor quando aplicável.
O schema estrito exige o campo nas novas respostas; a leitura de pareceres históricos
continua compatível e não reclassifica sua categoria persistida.

Para um parecer histórico classificado como `FUNCTIONAL_ADJUSTMENT`, o suplemento
`PDE_REVIEW_EVIDENCE_SUPPLEMENT_V1` vincula produto, referência, atividade, tarefa e
SHA-256 do resultado bloqueado, declara `implementationChanged=false` e exige nova
revisão independente. Sua data deve ser posterior ao bloqueio. Esse vínculo governa
tanto a prontidão da revisão quanto a regra de sucessor, sem alterar a tarefa antiga.
Outro parecer, prova anterior ou mudança funcional mantém o bloqueio. A orientação
não deve acrescentar mudança de versão a uma pendência explícita de prova.

A passagem continua sob o backend: prova complementar → nova revisão de Têmis → gate
→ Processo 4 no mesmo contexto. Pareceres e trabalho aceitos compatíveis são mantidos;
retomada não concede autorização financeira ou comercial. Matriz e evidências:
[recuperação da Vega](../homologacao/vega-cadeia-prova-retomada-2026-11-17.md).

## Complemento de prova na revisão independente

Quando Têmis identificar cobertura insuficiente sem defeito demonstrado, registra
o critério, a especialidade aplicável, a limitação observada e a prova que permite
reavaliar. O backend encaminha prova técnica a Dédalo e avaliação visual
independente a Psique, com vínculo à candidata e ao parecer. Provas aprovadas de
um cenário ou especialidade preservam aquele escopo. O complemento é vinculado
à execução original sem reescrever seu parecer, repetir provas compatíveis ou
autorizar efeitos comerciais. A retomada da revisão independente depende da
prova executada correspondente. [Caso e regressão](../homologacao/capella-review-evidence-4109.md).

## Devolução por falta de prova na revisão independente

No Processo 3, um parecer de Têmis com `EVIDENCE_SUPPLEMENT` abre o complemento condicional `pde-review-evidence-v1`. O BPM conserva a revisão original, reutiliza as delegações pendentes e conduz a reserva dos critérios faltantes no mesmo produto, ciclo, experimento e versão. Dédalo confronta controles executados com a matriz técnica. Psique recebe a especialidade, o pacote e o briefing sintético correspondente para inspecionar as superfícies originais. Nos produtos com cenário aderente homologado, a inspeção geral pode usar as capturas desse cenário.

O processo confere os vínculos, os artefatos e o orçamento vigente antes de entregar a próxima tarefa. Uma revisão repetida do mesmo critério deve aguardar uma prova diferente. Uma avaliação negativa documentada também é evidência e exige tratamento do defeito. Ao completar a cobertura, o backend entrega o conjunto identificado por hash a uma nova revisão independente de Têmis. Somente o parecer aceito da candidata atual permite o cálculo do gate. O painel acompanha cada tarefa e conserva o motivo, o responsável, os resultados e a origem dos custos. [Homologação do ciclo de provas](../homologacao/capella-ciclo-evidencias-4138.md)
