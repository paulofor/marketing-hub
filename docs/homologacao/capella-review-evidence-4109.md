# Continuidade da revisão independente de Capella

Em 03/12/2026, o estado consultado pelo MCP era execução 104, Processo 3 v12
(definição 127), cadeia 27, ciclo 20, experimento 113, candidata
`capella-beleza-v4` (`beauty-v3`), com 8/10 atividades aceitas. O gate final
aguardava Têmis. A continuidade do kit e as provas anteriores constam no
[PR 5902](https://github.com/paulofor/marketing-hub/pull/5902).

A prova de Dédalo registrou seis pacotes. A matriz #936 passou em nove
combinações e seus seis percursos com pacote carregaram `nails-v3`.
As notas visuais de #937 e #938 são desse perfil. O parecer #939 aprovou
a proteção sem gerar pacote. Têmis #940 manteve essas aprovações, declarou
`EVIDENCE_SUPPLEMENT` e marcou `technicalHarnessPassed` e
`strategyFidelity` como falsos. O executor classificou como falha técnica
porque aceitava somente a primeira dessas condições para uma lacuna.
A ausência dos resultados de limites e recuperação e a ausência de
parecer visual sobre as outras cinco especialidades seguem pendentes.

A revisão v6 e seu schema estruturam critério, especialidade, motivo e
condição de aceite. O backend destina os controles a Dédalo e a
avaliação visual a Psique. O comando de retomada pode recuperar o parecer
legado e encaminhar as duas tarefas sem alterar seus bytes ou repetir
a inferência. O vínculo inclui a referência, a versão e o parecer de
origem. Têmis continua responsável pela revisão independente do
complemento e o backend continua responsável pelo gate. Um suplemento
deve corresponder ao parecer e à implementação aceitos para habilitar
nova avaliação. Aprovação de outra especialidade ou reutilização de uma
matriz válida não satisfaz um critério pendente.

## Matriz local

| Percurso | Aceite |
| --- | --- |
| Reconstrução da #940 | Encaminhar dois grupos de provas, identificar as cinco especialidades pendentes, preservar o parecer e manter o gate fechado |
| Outro produto e outra referência | Aplicar a mesma regra sem compartilhar tarefas, capturas, dados ou autorização |
| Aprovação antes válida | Transportar o parecer pelo callback e preservar a exigência dos checks de integridade |
| Risco ou identidade incorreta | Manter bloqueio e recusar classificação como simples lacuna |
| Desktop, iPhone e Android | Exercitar a matriz do kit privado com backend, compositor e armazenamento locais; vincular versão, especialidade e referências executadas |
| Auditoria e economia | Preservar resposta bruta, responsáveis e tarefas rastreáveis, sem provedores pagos, métricas comerciais, campanha ou cobrança |

A métrica operacional proposta é o tempo entre a devolução do gate e o
encaminhamento de uma tarefa acionável, com zero repetições das provas
compatíveis e zero aprovações por falta de evidência. O teste local
avalia comportamento. Vendas e contribuição da candidata ainda não
foram medidas.

## Verificação da correção

O teste TAP `C1 Revisão PDE preserva a #940 e encaminha as provas sem liberar o gate`
passou. A validação executou 281 casos no backend, 50 casos no worker de Têmis e
74 casos no worker de Psique, dos quais três dependem de modos especiais do
harness. As duas identidades locais dos kits de unhas e barbearia devolveram
os três pareceres ao backend, passaram pelo callback simulado de Têmis e
concluíram o gate com as provas da própria versão.

A revalidação encontrou duas dependências da auditoria. O comprovante de controles
de Vega fixa o hash do carregador de relatórios, que foi preservado. A atestação
v94 de Mira preserva a versão da candidata e atualiza exclusivamente os hashes
das fontes compartilhadas alteradas. Os testes de leitura e o empacotador
versionado confirmaram a compatibilidade. A suíte de controles usa a orientação
de segurança dentro do kit, conforme o contrato e o teste de unidade vigentes.

No MySQL 5.7 isolado, a matriz editorial `beauty-v3` passou pelas nove
combinações de desktop, iPhone e Android. O teste de cobertura confirmou os
seis perfis em duas identidades sintéticas, cada pacote com 36 arquivos e
recuperação pelo mesmo hash. Os três callbacks de Psique e a revisão simulada
de Têmis chegaram ao gate local. As 92 regras de arquitetura existentes
passaram. Esses testes não são o parecer independente sobre Capella em produção.

A topologia local também aprovou os nove grupos de controles privados, incluindo
reserva concorrente, deduplicação, acesso, recusa de callback incompatível e
limite de transferências. O teste declara a capacidade do compositor, confirma
que a fila fica vazia sem essa declaração e exercita a orientação de segurança
dentro do kit. Esses resultados usam dados e contextos sintéticos.

O CI apontou duas fontes comportamentais ainda ausentes do catálogo de agentes.
O catálogo operacional de Têmis passou a listar o novo prompt e o schema, e o
teste de cobertura do catálogo passou a integrar o aceite TAP. Isso preserva a
inspeção das versões e evita repetir a omissão em mudanças do contrato.

## Retomada verificada e acompanhamento

No SHA `9fed1e8d6727784f8e6881ac24543fcb75affaa3`, a retomada da execução
104 às 06:14:50 UTC criou #941 para Dédalo e #942 para Psique. O evento 9287
registra a passagem. As tarefas 936–939 continuaram concluídas. O parecer 940
continuou bloqueado, com o mesmo resultado e custo histórico. A atividade 3.10
continua aguardando o complemento. O cálculo final do gate ainda não começou.

A reconciliação seguinte registrou 9288 e voltou a usar a mensagem técnica
no resumo, apesar das delegações persistidas. O complemento projeta a orientação
a partir das tarefas da revisão vigente, mantém o estado bloqueado e vincula o
atalho à fila daquela origem. O filtro no backend evita carregar a fila global
para verificar duas tarefas e preserva seu comportamento quando aberto pelo menu.
A regressão cobre a reconciliação, uma segunda identidade, uma revisão mais
recente e o filtro exato da interface.
