# Retorno das provas à revisão da candidata

Em 7 de dezembro de 2026 a execução 104 do Processo 3 estava em 8/10. A especificação, a técnica e três cenários já estavam aceitos. O parecer 940 de Têmis pedia controles de uso e recuperação e a avaliação de cinco especialidades da candidata `capella-beleza-v4`. As tarefas 941 de Dédalo e 942 de Psique estavam pendentes sem vínculo com processo ou atividade e sem recebimento. As filas dos dois executores consultam o código do processo e da atividade. Os sete pacotes privados da candidata já estavam persistidos. O demonstrativo do ciclo 20 indicava saldo de preparação disponível.

## Decisão de desenho

| Alternativa | Benefício | Risco e esforço |
| --- | --- | --- |
| Reabrir a revisão com a mesma entrada | Alteração pequena | Repete a pergunta e consome orçamento sem produzir a prova pedida |
| Vincular as duas tarefas uma vez para Capella | Preserva os identificadores atuais | Exige intervenção por produto e deixa a devolução ao parecerista sem controle |
| Fazer o BPM reservar o trabalho faltante e devolver o conjunto à revisão | Aproveita as filas, os callbacks e a auditoria existentes. Também recupera as tarefas legadas | Exige uma rota condicional e verificação de identidade entre os agentes |

Foi adotada a terceira alternativa. A origem do custo continua sendo o experimento. O vínculo adicional identifica a revisão bloqueada. A execução do agente e o modelo de dados das atividades continuam sendo os pontos de consulta do operador.

## Matriz de homologação

| Percurso | Critério observado |
| --- | --- |
| Capella e produto com outros identificadores | Reservar o trabalho de cada agente uma vez, preservar as atividades aceitas e voltar à revisão independente na mesma candidata |
| Falta parcial, versão diferente ou captura alheia | Conservar o gate fechado, o responsável e a prova exigida |
| Repetição de consulta ou reenvio de callback | Recuperar a tarefa e o resultado aceitos com a mesma identidade |
| Avaliação visual negativa documentada | Encaminhar o achado a Têmis e impedir aprovação com deficiência vigente |
| STOP, ciclo encerrado ou saldo insuficiente | Impedir a nova reserva e preservar as provas produzidas |
| Controles de Dédalo | MySQL 5.7, quota concorrente, idempotência, inventário, isolamento, expiração, revogação e recuperação da mesma composição |
| Inspeção de Psique | Chromium em desktop, iPhone 15 Pro e Pixel 7 na matriz técnica. Inspeção móvel dos originais aderentes em duas identidades, com os arquivos, capturas e avaliações vinculados |
| Observabilidade | Mostrar tarefas pendentes e entregues na revisão, autor e critério. Separar ensaios locais de medições da execução e de resultados comerciais |
| Caminho antes válido | Preservar o parecer já aceito e a sequência normal do gate |

A regressão usa banco efêmero, compositor privado, navegador e callbacks dos workers. O modelo de Psique é simulado na homologação. O recibo dos controles identifica os arquivos testados por conteúdo. Têmis recebe esses resultados junto às observações da matriz da candidata e às capturas anexadas em cada tarefa. A comprovação de impacto em vendas depende de compras e contribuição conciliadas.

A aceitação privada preservada no parecer 940 identifica o backend `adbee7970f264da08333bb234202cb1a0e633142`. A comparação com esse commit confirmou conteúdo idêntico nos quatro arquivos Java de serviço, apresentação, armazenamento e contrato e nos três arquivos web do kit cobertos pelo recibo local. O escopo distingue a implementação dos controles e os hashes individuais dos pacotes.

A rodada física recuperou 36 arquivos e o mesmo hash após retorno, limitou a duas reservas em quatro pedidos simultâneos, aceitou dez transferências e recusou acesso após expiração ou revogação. Os callbacks de Psique confirmaram as capturas móveis dos pacotes originais de barbearia e cabelo em identidades sintéticas distintas. No MySQL 5.7.44, o rollback antes de uso e a reaplicação passaram. Com tarefa já vinculada, a reversão parou antes de alterar o histórico. O teste de aceite reproduz a passagem com `node --test --test-reporter=tap scripts/tests/test-bpm-review-evidence-cycle.cjs`.

Na tela local, Chromium em desktop e iPhone 15 Pro emulado exibiram, na mesma revisão sintética, a prova concluída de Dédalo e a pendente de Psique. O filtro chegou ao endpoint com o número do parecer.

## Compatibilidade dos produtos que usam o mesmo executor

O CI do [PR 5935](https://github.com/paulofor/marketing-hub/pull/5935) apontou divergência entre o executor de Psique e a prova vigente de Mira. O empacotador comercial reproduziu o erro na sandbox. A conferência de todos os manifestos vigentes identificou cinco fontes da Mira e uma fonte da Vega afetadas. A versão do produto e o conteúdo das superfícies privadas são os mesmos.

Reescrever os hashes nos manifestos históricos apagaria a referência das avaliações anteriores. Duplicar o executor e o serviço de processos criaria dois controles de rumo. Foram emitidas duas revisões de compatibilidade, vinculadas aos manifestos anteriores pelo SHA-256. Os caminhos e hashes anteriores e atuais estão explícitos em cada revisão. O resolvedor de publicação do PDE mantém as duas superfícies fora do deploy desta mudança. A conferência do pacote de provas passou com 878 arquivos e 236 manifestos. O teste C1 passou a verificar o pacote comercial, a seleção de publicação e os percursos já existentes de Mira e Vega a cada execução.
