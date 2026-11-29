# Retomada do deploy da aplicação — v1

## Contrato operacional

### Retirada do host de vídeo — decisão de 23/10/2026

O host `177.153.62.107` deixa de receber publicações. Apolo passa a `163.245.200.7`,
com limite de 2 CPUs e 1,5 GiB, sessão Codex própria e segredos em
`/root/infra/apollo-secrets`, sem sobrescrever credenciais dos produtos.
Meta Library e Hotmart ficam preservados suspensos nesse destino; Hotmart usa porta
18096 para não colidir com o backend PDE. Suas publicações manuais usam `prepare`
por padrão, criando containers parados; `activate` é escolha operacional explícita,
após conferir fila, credenciais e autorização da coleta. Um push nunca os reativa.
MDS, MOIS e OPRM legados continuam suspensos; não reativar publicadores já desativados.

As publicações no destino compartilham `deploy-vps-163-245-200-7`, sem cancelamento
de transações e sem prune global. Cópia de dados e segredos ocorre sob o coordenador,
sem imprimir valores e com comprovação de integridade; publicação de código ocorre
somente pelo pipeline após PR. Retomar os publicadores com `prepare-resume` depois
da homologação local e da preparação de dados, sem iniciar duas cópias do executor.
O cadastro do monitor precisa distinguir suspensão de falha e preservar o histórico.
Matriz: [retirada do VPS](../homologacao/retirada-vps-video-2026-10-23.md).

Na rotação explícita da credencial própria de Apolo, preparar o arquivo de forma atômica
sob o coordenador, preservando backup restrito e conferindo autenticação sem imprimir
valores. O publicador recria somente `video-management`, inclusive com a mesma imagem:
um bind mount de arquivo pode continuar ligado ao inode anterior após a troca atômica.
Não reiniciar serviços dos produtos nem copiar a chave de Psique como fallback automático.
A comprovação final exige a chave carregada no container, além da fonte no host.

### TLS do MCP — decisão e recuperação de 20/10/2026

A renovação de `mcpserverdigi.shop` é mantida pelo workflow versionado do MCP,
duas vezes ao dia e após deploy. A operação manual `renew` renova a linhagem existente
sem publicar imagem nova. A recarga do proxy acontece pelo host, nunca por um hook
que presume Docker CLI/socket dentro do Certbot. Certbot não recebe socket Docker.
A confirmação exige HTTPS público confiável nos dois nomes, validade mínima de
14 dias e sucesso funcional de consultas MCP; nenhum `insecure` é aceito.

O escopo `mcp` do coordenador cobre esse publicador e sua agenda. A fila não cancela
operações em curso. Intervenções preservam Worker IA e Meta no mesmo host. O cron legado
só é removido após homologação HTTPS, preservando backup restrito e entradas alheias.
Falhas de emissão, recarga ou consulta ficam no workflow e não são tratadas como sucesso.
Os logs da autoridade certificadora são persistidos no volume do MCP, sem versionar chaves.

Matriz e causas: [renovação TLS MCP](../homologacao/mcp-tls-renovacao-2026-10-20.md).

### TLS de Clube MUSA/Vega — prevenção de 28/10/2026

O pipeline de pagamentos mantém a renovação da linhagem `clubemusa.com.br`
duas vezes ao dia e pela operação `renew_tls` na main. Essa operação não publica
imagens nem recria pagamentos ou proxy; reutiliza volumes e instalador existentes,
restringe a cópia à linhagem conferida e recarrega Nginx. Compartilha a fila do VPS
`163.245.200.7`, sem cancelar publicações. Os escopos do coordenador que cobrem
esse workflow também cobrem sua agenda; nenhuma pausa anterior é revogada.

Validar nomes, desafio HTTP, montagem efetiva, validade mínima de 14 dias e TLS
externo confiável. Erros de emissão, cópia, reload ou confiança bloqueiam o resultado.
Não remover hosts históricos do monitor para ocultar certificado vencido. A emissão
manual opcional durante deploy não substitui manutenção periódica. Logs Certbot
permanecem no volume existente, sem expor chaves.
Matriz e causa: [TLS observado na entrega #3783](../homologacao/chatgpt-ads-3783-tls-vega.md).

### TLS compartilhado de Vega e Kit WhatsApp — prevenção de 24/11/2026

O gate de preservação da publicação PDE também exige HTTPS confiável do Kit
WhatsApp. A manutenção `renew_tls` do pipeline existente renova sequencialmente as
linhagens já cadastradas `clubemusa` e `kit_whatsapp`, na mesma fila do VPS. Cada
perfil mantém seus nomes, prazo mínimo, volumes, histórico Certbot e cópia restrita;
não emite domínios novos nem recria aplicações. A verificação externa cobre ambos.

As fixtures da CA local usam datas explícitas, seguindo o padrão já validado do
MCP. Elas são obrigatórias no CI; a manutenção da main conserva validação estática
e preflight operacional real, sem depender de gerar certificados de teste. Duração negativa passada a `openssl x509 -days` não pode impedir a manutenção
antes de ela chegar ao host. Falha da CA, desafio, instalação ou reload continua
bloqueando o resultado; nenhum erro permite ignorar a confiança TLS.
Evidência: [recuperação do gate compartilhado](../homologacao/vega-tls-shared-gate-20261124.md).

O acesso ao kit privado usa também a linhagem existente de `pagamentopalf.site`.
O mesmo agendamento mantém os dois destinos. A operação `renew_tls` com destino
`public_payments` atua somente na linhagem do host de pagamentos, preserva o nome
`www` e verifica externamente a página privada. A manutenção usa a fila do
publicador e apenas recarrega o TLS. [Matriz](../homologacao/continuidade-kit-privado-capella-4057.md).

### Intervenções autorizadas e versão em homologação

Antes de uma intervenção autorizada em um serviço publicado, usar o coordenador
`scripts/coordinate-deploy-intervention.py`. Ele pausa somente os workflows dos componentes
selecionados e suas continuações dependentes, preserva os estados anteriores e espera todas
as execuções já iniciadas terminarem. O escopo `app` inclui o publicador central, Argos e
todos os sete workers Java que consomem sua conclusão; o inventário deve acompanhar
qualquer nova continuação. Uma intervenção só pode começar no estado `ACTIVE`,
com os publicadores desativados e a fila vazia. Pausar um workflow sozinho não prova esse estado.
O Facebook Ads Worker usa o escopo dedicado `facebook-ads`, sem acoplá-lo ao publicador central
da aplicação. Seu workflow deve aceitar a recuperação automática do SHA integrado e comprovar o
job `Deploy worker`; teste ou build verde sem esse job não prova publicação.
O Worker IA usa o escopo independente `ai-worker`, associado a `ai-worker.yml` e ao
job produtivo `deploy`. Sua configuração resolve o token OpenAI na inicialização:
atualizar o arquivo montado não comprova atualização da chave já carregada pela JVM.
Após rotação, verificar autenticação sem imprimir credenciais, concluir a atualização
pelo pipeline versionado e conferir o início do container e a execução funcional.
O reconciliador deve exigir o job `deploy` aceito; teste e imagem aprovados sozinhos
não comprovam que o processo carregou a nova configuração.
O comando versionado de publicação recria o serviço explicitamente, inclusive
quando a imagem e o SHA são os mesmos. Assim, uma rotação posterior pode usar
o pipeline vigente sem commit vazio ou troca de imagem para provocar a recarga.

Desde 19/10/2026, `ai-worker-validation.yml` é a validação reutilizável sem publicação:
executa no PR e é chamada pelo publicador. Ela não pertence aos escopos pausáveis.
A pausa de `ai-worker.yml` protege o runtime sem impedir os testes do PR. O publicador
continua dependendo do JAR aprovado nessa mesma validação; não duplicar os comandos de teste.

O proxy público e o certificado de Alcyone usam o escopo dedicado `alcyone-proxy`. A retomada deve
despachar `lead-portal-payments-ci.yml` na revisão integrada, somente para o destino PDE e somente
com o certificado de Alcyone selecionado; build da imagem sem o job `deploy` não prova a troca do
proxy nem a emissão TLS.

O registro e a exclusão entre operadores ficam no host administrativo, fora de diretórios de
rsync/deploy. Motivo, autorização, responsável, versão protegida, escopo, SHA inicial, execuções
observadas e decisões de retomada permanecem auditáveis. A perda da conexão, erro da API ou
fim da sessão não libera automaticamente a pausa. Não cancelar uma transação remota em curso.
Não usar PR, push, dispatch ou deploy para testar este controle.

Quando uma fila selecionada contiver revisões antigas que sequer iniciaram jobs, o comando
explícito `discard-unstarted` pode removê-las: exige todos os publicadores do registro pausados,
status `pending` ou `queued`, zero jobs e nova leitura do estado antes do pedido de cancelamento.
Runs iniciados e filas fora dos escopos selecionados continuam intocados e em drenagem.
`--keep-run` preserva uma publicação existente da `main` atual em qualquer publicador selecionado,
permitindo terminar a revisão já enfileirada antes de iniciar a intervenção. O aceite do
cancelamento não libera a proteção; a fila é reconsultada.

Comandos operacionais passam por `execute`, que mantém o lock e registra `OPERATING` antes
de iniciar o processo. Se houver desconexão sem resultado, `protect` e `resume` recusam a
liberação. Conferir o término no host e registrar a evidência por `reconcile-command` antes
de prosseguir; liberar o lock de transporte sozinho não comprova o término de um subprocesso.

A retomada exige o identificador da intervenção, evidência da validação e um commit completo
com a correção. Após encerrar a homologação, `prepare-resume` registra esses dados e encerra
as intervenções operacionais naquele registro. O reconciliador automático aguarda comprovação
de integração à `main`, usa `resume` e recupera os eventos de publicação perdidos pelos
workflows versionados. A decisão do usuário de 12/09/2026 torna essa retomada automática;
não é necessário outro pedido para reativar cada publicador após o merge.

Uma revisão ainda indisponível na comparação do GitHub (HTTP 404) permanece em `WAITING`,
com o SHA e o motivo persistidos, sem liberar a pausa nem alterar a revisão homologada.
O reconciliador tenta comprovar a integração nas passagens posteriores. Esse tratamento
vale somente para a comparação de commits; erros de autenticação, indisponibilidade da
API, ausência da main e respostas inválidas continuam sendo falhas de consulta. Nunca
presumir equivalência com outro commit ou substituir a evidência para obter retomada.
Quando o método de merge for squash e, por isso, a revisão validada divergir na ancestralidade,
o reconciliador pode reconhecer como commit efetivo somente uma revisão alcançável na linha
principal entre a base protegida e a `main` atual cuja árvore Git completa seja exatamente igual
à `validated_tree` persistida por `prepare-resume`. A base protegida deve continuar ancestral da
`main`; a busca percorre apenas o primeiro pai, tem limite finito e a identidade de cada commit,
árvore e ancestralidade deve vir da API do GitHub. Ausência, resposta inválida ou nenhuma árvore
idêntica mantém a pausa. A equivalência exata deve registrar o commit homologado, o commit
efetivo, a árvore e o evento de decisão antes de chamar `resume`. Comparação de diff, mensagem,
autor, data ou conteúdo parcial jamais substitui essa igualdade criptográfica da árvore completa.

Se outra alteração entrar na `main` antes do squash, a árvore completa pode diferir mesmo com
o PR integrado. Nesse caso, preservar a pausa e homologar localmente a nova `main` completa,
incluindo a alteração concorrente e os testes pertinentes. O comando explícito
`revalidate-resume --id <id> --validated-commit <sha-main> --integrated-pr <numero> --evidence <prova>`
registra essa **nova homologação**, sem declarar equivalência com a anterior. Ele exige registro
já preparado, fila vazia, publicadores pausados, PR efetivamente integrado neste repositório e
na `main` com o HEAD originalmente homologado, além de ancestralidade da base protegida e do
merge. A API deve confirmar SHA e árvore completos e a `main` não pode mudar durante a conferência.
A evidência original permanece em `validation_history`; não há liberação nem intervenção adicional
nesse comando. O reconciliador continua responsável por comprovar a nova revisão e retomar os
publicadores. Essa recuperação não autoriza registros antigos sem `prepare-resume`, não presume
equivalência parcial e não dispensa a validação local nem o fluxo de PR da correção.
Se o detalhe REST do PR omitir `merge_commit_sha`, a comprovação usa seu evento `merged`
na timeline oficial, com SHA e URL canônica do commit no mesmo repositório. A consulta é paginada
e limitada; ausência, ambiguidade ou resposta inválida mantêm a pausa. Contrato verificado em
11/10/2026 com REST `2026-03-10` e a [referência oficial de eventos](https://docs.github.com/en/rest/using-the-rest-api/issue-event-types#merged).

Para homologação ainda em curso, manter a pausa. Registros antigos sem preparação de retomada
continuam protegidos. Restaurar somente workflows anteriormente ativos; não reativar os que já
estavam desativados. Falta de evidência, comando interrompido, erro de consulta ou passagem do
tempo nunca autorizam liberação. Recuperação usa a `main`, com revisão conferida no próprio
workflow, sem reexecutar runs antigos, duplicar solicitações incertas ou repetir builds com falha.
Agentes dependentes exigem publicação bem-sucedida da aplicação na mesma revisão. Comandos
emergenciais como recuperação de proxy não são publicadores automáticos de código.

Quando um publicador possui alvos independentes, como as superfícies e componentes PDE, a
retomada não pode usar um alvo global `all`, fixar o produto corrente nem republicar todos os
runtimes. O reconciliador envia o SHA inicial protegido como `recovery_base_sha`; o workflow
comprova que essa base pertence ao histórico da revisão recuperada e reconstrói o diff entre
ambos. Durante essa recuperação, os defaults de seleção manual são ignorados. Assim, somente a
superfície explicitamente atestada e os componentes compartilhados realmente alterados entram
na publicação, preservando contratos, rollback e isolamento por produto.

Uma resposta HTTP 422 do endpoint de dispatch confirma que o GitHub recusou o pedido e não criou
run. O reconciliador deve persistir essa rejeição, remover a intenção pendente e bloquear nova
tentativa na mesma revisão; uma correção posterior integrada à `main` autoriza reconciliar o novo
SHA. Timeout, desconexão ou falha sem resposta conclusiva continuam sendo aceitação incerta e
nunca autorizam um segundo dispatch. A política versionada precisa ser conferida por teste contra
os nomes, tipos e choices reais de `workflow_dispatch` antes do merge.
Para workflows que podem terminar verdes sem mutação, o catálogo deve declarar o nome do job
produtivo. Somente esse job concluído com sucesso comprova a publicação; testes, builds ou um
deploy pulado não encerram a recuperação.

Esta coordenação é um comando operacional, não uma autorização adicional para publicar código.
O fluxo normal continua passando por PR; exceções exigem a autorização explícita do usuário.
O histórico do Vega (run `34592882916`) confirmou que filas exclusivas dos Actions não coordenam
uma publicação externa. A pausa atua sobre os workflows já existentes, inclusive revisões antigas.

Procedimento e matriz: [coordenação de intervenções](../homologacao/deploy-intervencao-coordenada-v1.md).

O workflow `Build & Deploy containers` publica backend e frontend administrativos a partir
de código integrado em `main`. Deve aceitar `push` e `workflow_dispatch`; a detecção de
módulos só executa para `refs/heads/main`. Todos os jobs de publicação dependem dessa detecção,
inclusive os que usam `always()`. Selecionar outra branch ou uma tag não libera o deploy.

Reativar um workflow não recupera o evento perdido durante a pausa. Após a reativação,
o reconciliador consulta a revisão atual e procura uma execução correspondente; se ela não
existir, solicita automaticamente a publicação de `main`. O checkout e as imagens continuam vinculados ao SHA congelado
pelo evento, com testes, fila, rollback, retenção e confirmação das revisões publicadas.
A detecção compara o histórico com a revisão efetivamente publicada, recuperando módulos
pendentes mesmo quando o evento manual não contém `github.event.before`.

Os arquivos `.deployed-*` pertencem ao estado operacional do destino, assim como `.env` e
`volumes/`. Toda sincronização de descritores com `rsync --delete` deve excluí-los da origem e
protegê-los da exclusão no receptor. Sincronizar arquivos sem publicar imagem não pode apagar ou
substituir a prova da versão em execução. Somente o job que comprovou a publicação e a saúde
da superfície correspondente atualiza seu marcador; é proibido copiar o SHA da `main` para
simular essa confirmação. O teste transacional executa os três comandos reais de rsync com
fixtures locais, cobrindo exclusão, tentativa de sobrescrita e atualização normal dos descritores.

Como a fila `queue: max` preserva cada revisão, o Watchdog mede a ausência de progresso do
publicador, e não apenas a idade original do run que contém a `main` atual. Uma revisão pode
permanecer aguardando além da janela enquanto execuções anteriores da mesma fila continuam
terminando; nesse caso o estado é `DEPLOYING`. O estado passa a `STALE` quando não existe run que
cubra a mudança pendente ou quando a fila deixa de registrar progresso dentro da janela máxima.
Runs posteriores, de outra branch ou de outro workflow não renovam essa prova.

O Watchdog é iniciado manualmente, a cada cinco minutos e exclusivamente ao terminar o workflow
central `Build & Deploy containers` da `main`. Ele não pode ser disparado pelo `push` original, por
workflows de agentes, pelo PDE ou pelo reconciliador: essas conclusões pertencem ao mesmo ciclo de
publicação e gerariam verificações concorrentes que se cancelam sem ampliar a cobertura. A execução
central concluída fornece a leitura imediata pós-publicação; o agendamento preserva a detecção de
atrasos ou falhas posteriores.

O reconciliador de publicadores segue a mesma origem única: dispara manualmente, a cada cinco
minutos e ao término de `Build & Deploy containers` na `main`. A primeira passagem pode retomar ou
solicitar publicações autorizadas; a agenda observa seus resultados posteriores. Ele não é acionado
pelo `push` nem pela conclusão de cada agente, PDE ou outro publicador, pois essas notificações
repetem a mesma conciliação, abrem conexões de controle e disputam a fila sem liberar uma nova
autorização.

Como Watchdog e reconciliador iniciam pela mesma conclusão do deploy central, o Watchdog deve
reconhecer um run vivo de `Reconcile automatic publishers` no mesmo SHA como estado transitório
`DEPLOYING` para os targets recuperados. Essa prova termina junto com o run: reconciliação concluída,
falha, cancelada, antiga, de outra branch ou sem cobrir a mudança pendente não mascara atraso real.
O Watchdog não ganha um novo gatilho nem espera bloqueante; a agenda seguinte confirma o deploy
concreto ou abre o incidente se o publicador não tiver sido registrado.

Argos e os sete workers Java de agentes devem reconhecer tanto `push` quanto `workflow_dispatch` da aplicação,
sempre na branch `main` e no mesmo SHA. Uma execução de outro commit, branch, tag ou PR não
libera os agentes. O push de origem testa e empacota a imagem imutável do agente e confirma, em
até dois minutos, que o workflow central da mesma revisão foi registrado. Essa confirmação não
aguarda a fila terminar e não acessa nenhum VPS.

A publicação automática do agente começa somente pelo evento `workflow_run: completed` de
`Build & Deploy containers`. A continuação localiza a execução `push` do próprio agente no mesmo
SHA, exige sucesso tanto dela quanto da aplicação, faz checkout dessa revisão e, quando houver
artefato, baixa-o pelo ID exato do run de origem. Ausência de execução de origem torna a
continuação não aplicável; falha da aplicação ou do teste mantém o agente na versão anterior.
É proibido liberar por ancestralidade presumida, usar o SHA corrente da branch no lugar do SHA do
evento ou manter um runner fazendo polling durante toda a fila central.

Documentação isolada — incluindo arquivos em `docs/canonical/**`, `docs/homologacao/**` e
`docs/registros/**` — não aciona teste, empacotamento ou publicação de agentes nem superfícies PDE.
Quando uma evidência documental precisa alterar o runtime, a mesma mudança deve atualizar um
contrato versionado em `pde-platform/contracts/**`; esse contrato é o gatilho auditável da
validação e da publicação. Assim, relatórios operacionais como a retirada de um coletor não
reiniciam componentes comerciais sem relação com a mudança. Scripts destinados somente a teste
também permanecem no CI de Pull Request, mas não recompilam ou reiniciam runtimes na `main`.

A resolução do run de origem ocorre antes da fila compartilhada do VPS e não contém SSH, SCP ou
rsync. Somente depois dessas provas o job remoto entra em `deploy-vps-163-245-202-80`. As imagens
empacotadas dos sete workers Java têm retenção de sete dias para sobreviver à fila central ampliada.
Uma execução manual do próprio agente continua sendo uma recuperação operacional explícita e não
substitui a validação normal do push.

Uma nova execução manual não substitui os testes locais nem autoriza código fora do PR.
Não reexecutar um run histórico esperando que ele publique o HEAD atual: o GitHub preserva
o SHA e a referência do evento original.

Na retomada automática, todo worker cujo startup ou relatório de saúde consulta o backend central
deve declarar `requires_app` e o job exato de publicação no catálogo versionado. O reconciliador
somente solicita esse worker depois que `Build & Deploy containers` da mesma revisão terminou com
sucesso; um run verde sem o job de publicação também não comprova entrega. Essa barreira vale para
Dédalo, Atena, Plutus, Têmis e Hermes, além dos agentes de aplicação já protegidos, e não pode ser
substituída por retries longos de saúde: durante a troca transacional do backend, a indisponibilidade
é esperada e o worker deve continuar na versão anterior até a aplicação estar saudável.

## Parada temporária de executores ociosos — 18/10/2026

A parada autorizada de um executor preserva container, imagem, volumes e histórico;
utiliza `docker stop` e desabilita sua política de reinício automático. Não inclui
limpeza de logs, imagens, cache ou dados. A reativação exige trabalho pendente ou
homologação programada e a correção da falha que motivou a parada, quando existir.

MDS e Scientific Research possuem os escopos dedicados `mds` e `scientific-research`.
Quando a autorização inclui mantê-los desativados, desabilitar seus publicadores
como decisão operacional explícita, registrar o estado anterior e somente então
abrir a intervenção. O coordenador registra esse estado intencionalmente desativado;
`resume` encerra a intervenção sem reativar esses workflows. Não manter o lock global
ocupado indefinidamente para representar a suspensão de um módulo.

O escopo `feo-legado` não possui publicador associado: identifica exclusivamente a
cópia antiga de `feo` em `191.252.181.168`, que nenhum workflow atual publica. A FEO
canônica em `191.252.120.96` e seu workflow ficam fora dessa intervenção. Esse escopo
não autoriza qualquer alteração no runtime canônico. A confirmação do host, nome e
identificador completo do container continua obrigatória antes da operação.

Registrar filas, consumo, identidade, política anterior e posterior, comandos, saída
e saúde dos consumidores que permanecem ativos. A retomada dos publicadores não
significa reativação dos containers suspensos. Acesso negado pela sandbox é bloqueio
operacional: não contornar allowlist nem desabilitar a verificação da identidade SSH.

## Validação do backend antes da integração

O workflow `Backend CI` deve executar a suíte completa de `backend/ads-service` em Pull Requests
que alterem o backend, seus recursos empacotados ou seu contrato de CI. O comando integral
`mvn -B test` cobre também `ArquiteturaTest`; uma seleção por módulo pode ajudar no diagnóstico,
mas não substitui essa validação. Empacotamento e verificação dos recursos ocorrem após os testes.
Falhas interrompem o job e os relatórios Surefire são preservados inclusive quando houver erro.
O workflow de PR tem permissão somente de leitura do código e não publica aplicação ou biblioteca.

Bancos H2 de testes Spring precisam ter identidade própria por contexto. Nas anotações de
testes com preparação e limpeza próprias, a URL inclui também a identidade da classe, para
que o cache Spring não reutilize um contexto com dados deixados por outra classe.
O fechamento de um contexto não pode apagar tabelas de outro nem
permitir que seus registros se misturem. A análise arquitetural produtiva usa a origem do
bytecode para excluir classes de teste, preservando todas as classes produtivas e suas internas.
Fixtures de homologação não autorizam novas dependências entre módulos produtivos.

Para a JVM de testes com limite de 3 GB, `src/test/resources/spring.properties` limita o
cache Spring a oito contextos. O H2 em memória é descartado ao fechar a última conexão
(`DB_CLOSE_DELAY=0`), liberando também o banco após encerrar o pool do contexto.

Antes de solicitar publicação, executar localmente os testes relevantes, revisar o diff e,
após correções de defeitos, concluir as duas rodadas consecutivas previstas na matriz local.
Referência: [isolamento dos testes do backend](../homologacao/actions-backend-isolamento-testes-2026-09-08.md).

## Recuperação de 08/09/2026

- PR #5140 mergeado em `3c7e537f04c82733e44690d9071aa83f63ff1385`.
- Workflow `243638963` observado como `disabled_manually` e reativado com autorização do usuário.
- Tentativa real de `workflow_dispatch` em `main` recusada com HTTP 422:
  `Workflow does not have 'workflow_dispatch' trigger`.
- Último run disponível, `34186720906`, pertence a `ad2929c6`, anterior ao merge solicitado.
- O consumidor `wait-for-app-deployment.mjs` também filtrava somente `push`; adicionar apenas
  o gatilho ao publicador manteria a espera dos agentes bloqueada.

## Correção da espera incompatível com a fila em 09/09/2026

Os runs `34356522474` de Argos, `34356522469` de Íris, `34361476862` do Argos seguinte e
`34356522612` de Psique aprovaram seus jobs de teste e imagem, mas falharam após 2.400 segundos
aguardando os deploys centrais correspondentes, que continuavam `pending`. Na mesma janela, um run
central criado às 11:56 UTC só iniciou seus jobs às 16:08 UTC. A fila estava saudável e
processando em ordem; o timeout fixo era menor que o atraso legítimo que o próprio `queue: max`
permite.

Três alternativas foram comparadas:

| Alternativa | Benefício | Risco/custo | Decisão |
| --- | --- | --- | --- |
| Aumentar o polling para seis horas | Mudança pequena | Ainda incompatível com até cem itens e ocupa runner | Rejeitada |
| Aceitar deploy verde de commit posterior | Reduz espera | Presume compatibilidade entre revisões | Rejeitada |
| Continuar pelo evento de conclusão do mesmo SHA | Não ocupa runner na fila e preserva revisão | Exige coordenar run e artefato de origem | Adotada |

O contrato executável é `scripts/coordinate-agent-deployment.mjs`, protegido por
`scripts/coordinate-agent-deployment.test.mjs`. A espera antiga por conclusão foi removida.
Matriz e evidências: [coordenação sem polling](../homologacao/actions-dependencia-aplicacao-sem-polling-2026-09-09.md).

Alternativas avaliadas:

| Alternativa | Benefício | Risco e esforço | Decisão |
| --- | --- | --- | --- |
| Aguardar outro merge funcional | Usa o gatilho já publicado | Prazo indefinido; não resolve a recuperação manual | Não atende à retomada solicitada |
| Commit vazio para provocar push | Aciona o workflow existente | Altera o histórico só para operar e mantém a lacuna de recuperação | Não adotada |
| Gatilho manual em main e coordenação dos agentes | Recuperação explícita, repetível e auditável | Correção pequena, exige PR antes de publicar | Adotada |

## Matriz local da correção

Definida antes da validação final. As dependências GitHub e VPS dos testes são locais/simuladas;
não há campanhas, vídeos pagos, envio de mensagens ou métricas comerciais de teste em produção.

| Controle | Evidência exigida |
| --- | --- |
| Coordenação dos agentes | Push e retomada manual do mesmo SHA; espera, sucesso, falha e timeout; rejeição de branch/tag/PR/commit diferente |
| Fronteira do workflow | Gatilho manual presente; detecção restrita a main; todos os publicadores dependem dela |
| Recuperação do diff | Backend, frontend e vídeo pendentes identificados pelas respectivas revisões publicadas |
| Segurança operacional | Contratos de deploy transacional, saúde, fila e resiliência do host preservados |
| Sintaxe e integração | Actionlint com suporte a `queue: max`, Node e revisão do diff |

O teste de regressão reproduziu quatro falhas antes da correção: seleção do run manual,
consulta restrita a push, falha manual ignorada e ausência de gatilho/limite a main.
Depois da última correção, executar duas rodadas consecutivas de toda a matriz sem falhas.

Resultado desta recuperação: duas rodadas completas e consecutivas com **8/8 controles**
aprovados em cada uma, incluindo **16 testes Node** por rodada. O teste de integração executa
o bloco Bash real de detecção do workflow contra histórico Git isolado e SSH simulado,
com `EVENT_BEFORE` vazio e um commit posterior somente de documentação. Backend/frontend
pendentes foram reconhecidos; o módulo de vídeo sem alterações não foi selecionado.
As assinaturas SHA-256 dos três arquivos de implementação/teste permaneceram iguais entre
as rodadas. Actionlint validou todos os workflows com a revisão fixada pelo repositório.

Na conferência externa final, o workflow está `active`, mas o SHA `3c7e537f` continua com
zero execuções desse publicador. O frontend reporta `489d57e1` em `/healthz`; a página de Ciclos
não aparece em Chromium desktop/iPhone emulado, e o endpoint
`/api/business-process-chains/learning-cycles/v1/products/3` retorna HTTP 404. A navegação
de diagnóstico bloqueou requisições de escrita. **A correção permanece local, sem PR ou
publicação; esses resultados não são homologação da funcionalidade em produção.**

## Confirmação após o PR

1. Conferir que o workflow está `active`; o merge da correção gera um novo `push`.
2. Acompanhar a execução desse SHA; usar o gatilho manual em `main` somente se for necessário
   recuperar uma execução ausente. Não enfileirar publicação duplicada de um run em andamento.
3. Confirmar sucesso dos jobs aplicáveis, saúde e commit do backend/frontend publicados.
4. Validar **Cadeias de Valor → Ciclos de aprendizado e vendas** pela interface, incluindo
   as atividades de vídeo, em desktop e celular. Não criar artefatos comerciais para um smoke.
5. Conferir os agentes dependentes no SHA correspondente. Runs antigos com timeout preservam
   o histórico; não comprovam o deploy atual.

Referências: [API de workflows do GitHub](https://docs.github.com/en/rest/actions/workflows#create-a-workflow-dispatch-event)
e [semântica de reexecução](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/re-run-workflows-and-jobs).


### Correspondência entre compilação testada, JAR e imagem

O backend usa uma imagem de runtime que incorpora `backend/ads-service/target/app-exec.jar`.
`mvn test` não substitui `mvn package`. Antes de construir ou aplicar uma imagem, empacote a
revisão testada e execute `scripts/verify-backend-packaged-resources.py`: as classes no JAR devem
coincidir em presença e bytes com `target/classes`, além da integridade dos recursos e do catálogo.
Na homologação local, confira também que `/app/app.jar` dentro da imagem é exatamente o pacote
verificado. Tag, revisão declarada, saúde e digest de transporte não substituem essa correspondência.
A matriz `infra/testing/vega-process-recovery/run-round.sh` incorpora essa conferência sem iniciar
containers de produção e sem usar publicação para descobrir omissões de empacotamento.

### Prompts dos executores e catálogo do backend — 15/10/2026

Os recursos externos declarados no `pom.xml` do backend também são dependências de publicação.
Uma alteração ou remoção de prompt/schema empacotado deve reconstruir o backend, além do executor
aplicável, para que o catálogo dos agentes exiba os mesmos contratos. O detector de mudanças e o
monitor de atualização reutilizam a lista Maven da revisão analisada pelo verificador de recursos;
não mantenha uma segunda lista manual de agentes. Testes isolados e documentação fora desses
recursos não exigem reconstrução do backend. A conferência final compara o conteúdo/hash do
catálogo publicado com os arquivos da revisão, além da saúde dos executores.
