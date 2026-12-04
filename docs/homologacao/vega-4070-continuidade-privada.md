# Vega/MUSA na passagem para Psique

O ciclo 22, experimento 115 e candidata `musa-consultor-pwa-v1` têm um recorte privado
registrado e homologado tecnicamente na tarefa #931. Na execução #103 do Processo 3 v12,
as tarefas #924, #925 e #929 entregaram especificações. A #924 marcou três histórias
como adiadas. J13 exige orientação ligada à mídia autorizada. J14 exige instalação
opcional após o primeiro resultado e reabertura segura. J15 preserva a hipótese de
premium e exige que contratação permaneça bloqueada até definir condições.

Em 01/12/2026 a execução tinha 5 de 11 atividades concluídas. O backend aguardava a
proposta completa na atividade 7 e não havia tarefa daquele experimento em andamento.
O monitor mostrava Dédalo e Psique disponíveis. O job da #4045 constava como falho,
sem PR ou publicação. O registro de retenção ainda aguardava inspeção e o GitHub
não retornou o SHA local informado.

Forçar a revisão seria rápido, mas desrespeitaria a proposta e poderia consumir
orçamento em parecer prematuro. Reespecificar tudo perderia os contratos e a prova
técnica já aceitos. A opção adotada reaproveita a jornada privada, testa a instalação
e a memória revisável e corrige a identificação de quem precisa entregar a prova.
O contrato de revisão mantém a exigência de especificação integral, homologação
técnica aprovada e evidência vinculada à candidata.

## Matriz local

| Dimensão | Verificação |
| --- | --- |
| Valor inicial e retorno | Orientação explicada com poucas peças, salvamento, reabertura, adaptação à nova ocasião |
| Controle e privacidade | Revisar e retirar preferência, manter a escolha original, recusar revisão vencida e acesso a outra sessão |
| Instalação e falhas | Convite após valor, manifesto e worker restritos à candidata, reabertura online e falha offline sem repertório em cache |
| Integrações | Navegador, gateway PDE e MySQL 5.7 locais. Perda de resposta HTTP e recuperação pelo identificador existente |
| Passagem | Recorte homologado fica com Dédalo para implementação e Psique aguarda. Outra identidade e o caminho válido de revisão permanecem independentes |
| Métricas e segregação | Acessos sintéticos, transporte de checkout sem cobrança, nenhuma chamada a provedor e nenhuma evidência comercial |
| Dispositivos | Chromium desktop, iPhone 15 Pro e Pixel 7 emulados. A emulação não valida instalação nativa no iOS ou Android |

O teste TAP `infra/testing/musa-consultor/private-continuity.test.mjs` usa a
topologia da [homologação local](../../infra/testing/musa-consultor/README.md).
O relatório de percursos serve à validação privada. Uma prova integral futura precisa
das histórias, dos resultados executados e dos pareceres independentes da mesma candidata.

## Resultado verificado

- Nove percursos passaram em Chromium, gateway e MySQL 5.7.44 locais. Depois
  de impedir que uma orientação voltasse a gravar a preferência retirada,
  os três percursos aderentes passaram de novo. O backend passou 110 testes,
  incluindo o catálogo do harness, com um teste de snapshot condicionado a
  uma fixture opcional. O SDK de consultoria passou seus três testes com doubles.
- O build TypeScript/Vite passou. O manifesto usa ícones derivados do monograma
  do logo MUSA já versionado. O Chromium confirmou o manifesto, as dimensões
  dos ícones e a instalação. A abertura nativa em janela separada não foi
  confirmada pelo teste DevTools. A reabertura pela URL do manifesto passou
  com a sessão privada e ficou indisponível sem rede, sem cache de repertório.
- A plataforma preservou a execução #103 e o evento 6943, sem tarefa de
  revisão em andamento. A interpretação visual na jornada MUSA e a definição
  do premium seguem pendentes. A conferência local validou o empacotamento de
  870 arquivos e 233 manifestos após as atestações de fontes compartilhadas
  de Mira v94 e Vega v17. Os 17 testes do empacotador passaram. As atestações
  anteriores e as políticas de publicação foram preservadas.

## Preparação da prova visual e da economia

O SDK já recebe imagem local, confere o conteúdo e o hash auditado, isola a
entrada por interação e descarta o workspace. Os 27 testes de SDK e transporte
de consultoria passaram com imagens sintéticas e transporte de modelo simulado.
Incluem rejeição de arquivo incompatível, arquivo acima do limite, link simbólico,
hash divergente, memória de outra sessão e descarte em falha. A próxima prova
da jornada deve ligar uma foto autorizada à sugestão observável de Vega, conferir
a revogação e demonstrar que trocar a foto altera o que a orientação afirma.
A política registrada da candidata exclui inferência externa. Esses testes
comprovam a preparação do SDK, sem execução visual real pela Vega.

O ciclo preserva base gratuita e premium opcional. A simulação de Plutus #908
usou R$ 40 como hipótese e estimou sobra por venda antes de aquisição de
R$ 16,78 no cenário conservador, R$ 25,28 no esperado e R$ 9,98 no de uso intenso.
As premissas incluíram entrega, processamento delimitado, armazenamento,
suporte, pagamentos, tributos e provisões. Esses valores ainda precisariam
absorver custos incrementais de interpretação de fotos, aquisição e a sobra
desejada por venda. São referências para dimensionar benefício e limite do
premium, com preço, volume e contribuição comercial ainda em aberto.
O checkout permaneceu apenas simulado e sem cobrança.

## Aprendizado reutilizável

O painel antes interpretava a primeira prova do recorte como implementação pronta e
atribuía a espera a Psique. O estado de espera persistido e a causa emitida pelo contrato
de valor agora identificam Dédalo como responsável pela entrega, mesmo quando o
recorte está registrado. A regressão cobre Vega, outra identidade e a homologação
anteriormente válida. O sinal é observado sem iniciar tarefas. A métrica local é a
atribuição correta com os aceites preservados. Acompanhar tempo de espera e novos
disparos indevidos após adoção. Uma reversão pode restaurar apenas a projeção sem
alterar tarefas, provas ou histórico financeiro.

## Retomada #4086

O patch íntegro da #4070 foi reaplicado sobre a main 87b7ccf2f. O MCP confirmou
a execução 103 em WAITING_INPUT, atividade 7, com 5/11 concluídas e a tarefa
931 concluída. O contrato da tarefa 924 define J13, J14 e J15 como adiados.

Foram comparados três caminhos: análise externa amplia a leitura visual e exige
permissões e cobertura econômica próprias; exigir descrição manual custa menos,
mas não comprova orientação por foto; ler a cor de uma peça no dispositivo
produz uma orientação útil sem transferir a mídia. A retomada adota a terceira
opção com cobertura explícita de cor predominante. A experiência textual segue
disponível, e não há classificação corporal nem identificação de peças pela foto.

| Dimensão | Verificação adicional |
| --- | --- |
| Valor visual | Mesmo contexto com fotos sintéticas de cores distintas produz sugestões distintas |
| Privacidade e falhas | Consentimento específico, rejeição de formato inválido, remoção antes do envio e nenhum arquivo transmitido |
| Continuidade | Escolha salva e adaptada sem reutilizar a foto automaticamente; resultado textual anterior preservado |
| Observabilidade | Evidência de geração na operação existente, sem binário, chamada externa, pagamento ou evento humano |
| Navegadores | Chromium desktop, iPhone 15 Pro e Pixel 7 emulados |

A matriz da retomada passou nove percursos no caminho navegador → gateway PDE →
backend → MySQL 5.7. Nos três dispositivos emulados, duas fotos sintéticas de cor
distinta alteraram a recomendação com as mesmas respostas. O teste também
recusou o arquivo corrompido e conferiu o payload sem mídia depois da retirada
da autorização. Repertório, adaptação, preferência revisável, recuperação,
isolamento e checkout técnico sem cobrança passaram. A instalação e retomada
foram exercitadas em Chromium, com convite simulado e navegação à URL do
manifesto. O resultado não comprova a abertura pelo ícone em aparelhos físicos.

A candidata publicada respondeu na URL usada por #931, com pagamento e chamadas
externas desabilitados e sem a nova capacidade de cor. O gate da atividade 7
exige uma especificação de escopo PRODUCT ligada à Big Idea e um relatório
executado por critério da mesma candidata. A #924 continua como PROTOTYPE_SLICE.
A cor local não demonstra a interpretação visual contextual ampla prevista
no J13-C2. A falta de preço, duração, franquia, regras de renovação/cancelamento
e suporte bloqueia a contratação premium. A especificação J15-C2 dispensa venda
real para validação privada. O processo ainda precisa de uma especificação privada
atualizada e rastreável que trate a trava comercial como tal e de uma nova prova
técnica complementar que preserve #931.

O harness passa a comparar entradas visuais variando uma única dimensão, confere
o payload efetivamente enviado e registra zero chamadas de provedor. A adoção
da prova de cor se limita à leitura de peça centralizada com cor predominante.
Dédalo responde pela cobertura funcional e pela prova por história. Psique
revisa a candidata que o gate aceitar. Comparar, após adoção, a proporção de
orientações úteis por tentativa e o tempo até o primeiro resultado. A matriz
não mede comportamento de mercado e não altera o histórico financeiro.

A validação de TypeScript, o build específico de Vega e os testes do gateway
passaram. Na regressão Java do backend, 61 passaram e o caso opcional dependente
do snapshot original de callback foi dispensado. O empacotador passou 17 testes
e montou as atestações recuperadas. O verificador auxiliar de Rigel ainda aponta
divergência no hash de ProductCatalogService frente à homologação v12. O mesmo
hash divergente está na main 87b7ccf2f, sem alteração de Vega nesse arquivo.

Na conferência de encerramento, o resultado persistido da #925 foi reaplicado
somente em memória com a especificação e a base da #924. A suíte de continuidade
e do catálogo passou 31 testes sem dispensas. A leitura da candidata publicada
seguiu sem leitura visual. O resolvedor do pipeline inicialmente rejeitou o
fingerprint de frontend herdado. O manifesto novo v17 passou a apontar para
a fonte local exata e o precheck selecionou v10, conservando os manifestos
históricos. Isso comprova a preparação do deploy, sem execução de workflow.
