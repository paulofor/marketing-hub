# Desenvolvimento privado de Turmalina

A execução 103 do produto 4, cadeia 27, ciclo 22 e experimento 115 preserva a especificação 924, os componentes 925, o acesso 929 e a homologação 931. Em 04/12/2026 o banco e a tela indicavam 5/11 e espera na avaliação aderente. A causa está no uso do mesmo requisito de cobertura integral para iniciar a revisão privada e para liberar comunicação. O executor de especificações devolve texto e o processo não abria uma construção de software.

O patch da solicitação 4086 teve seu manifesto conferido, SHA-256 `f5771be2af309d34b55705e5fb7c20a78e2803ed8b646b62d5a04fbd73bf26cc`. Foram recuperados código, testes e atestação da superfície privada. A leitura local de cor oferece orientação delimitada. O protótipo não faz interpretação visual irrestrita.

| Desenho considerado | Benefício | Custo e risco |
| --- | --- | --- |
| Ampliar o prompt da especificação | Menor ajuste | Continua faltando software utilizável |
| Orquestrador independente | Permite pipeline de builds próprio | Duplica fila, auditoria e passagem de autoridade |
| Subprocesso do Processo 3 com construção versionada | Reaproveita tarefas de Dédalo, repositório, catálogo de evidências e revisões | Requer vincular especificação, compilação, prova e versão publicada |

## Matriz de homologação

| Percurso | Aceite local |
| --- | --- |
| Protótipo | A especificação aceita inicia uma construção de Dédalo. A mesma entrada reutiliza a construção. A entrega identifica execução, fonte, versão, URL privada e provas. |
| Recuperação | Resultado recuperado da 4086 passa por compilação e uso real; versão divergente, tarefa antiga, URL ou prova incompleta impedem entrega. |
| Avaliação independente | O pacote privado habilita Psique a avaliar o recorte. O gate integral conserva os critérios de produto e a decisão de Têmis. |
| Versão final | Exige decisão explícita e o protótipo avaliado por Psique. A construção referencia a origem aprovada e mantém a evidência do protótipo. |
| Abrangência | Outra identidade Turmalina recebe ordem própria. Outro tipo mantém seu fluxo. Ciclo encerrado e STOP preservam os dados. |
| Uso | Chromium desktop, iPhone 15 Pro e Pixel 7 emulados. Exercitar entrada, orientação por cor, recusa, salvamento, retomada, adaptação, isolamento e recuperação. |
| Economia | Tráfego de teste segregado, zero chamadas pagas na matriz; aprovação de experiência e vendas exigem evidência própria. |

## Uso e rastreabilidade

Na página de atividades do Processo 3, **Desenvolvimento de software** mostra a especificação, o subprocesso, a tarefa de Dédalo e, após a conferência da publicação privada, a candidata e suas provas. Especificações aceitas após a adoção abrem a chamada automaticamente. Para uma execução anterior, **Construir protótipo da especificação** vincula a especificação aceita ao novo subprocesso dentro da mesma execução.

Uma fonte nova e seus testes ficam na tarefa de implementação. O recurso **Consultar fontes de Dédalo** permite recuperar o JSON. O comando `node scripts/materialize-turmalina-software.mjs proposta.json novo-diretorio` prepara os arquivos para revisão e testes no fluxo do repositório. A entrega de Dédalo só termina quando a revisão testada serve a candidata privada. No catálogo existente, a receita informa a origem, especificação, modo, arquivos e hashes, testes executados, capacidades exigidas e requisitos em aberto. Para FINAL, cada par de história e critério aponta a um cenário aprovado em `coverage`.

A decisão **Preparar versão final** fica disponível após três avaliações independentes do mesmo protótipo. O backend preserva o protótipo, suas fontes e os identificadores dos pareceres de origem. Nenhum teste local produz parecer em nome de Psique. A decisão de construir a versão final e a autorização comercial são distintas.

## Reprodução local

Use a topologia MySQL e os dois módulos Java da [fixture da Vega](../../infra/testing/musa-consultor/README.md), o frontend administrativo e as dependências de teste do repositório. Compile o frontend PDE com Vite e sirva o diretório compilado pela configuração `vite.vega-style.config.ts`, preservando a origem do navegador no proxy local. A suíte `infra/testing/turmalina-value-delivery/software-development.test.mjs` com `TURMALINA_E2E=1` verifica a migração MySQL 5.7, a chamada pai/filho, a tarefa e o replay do executor, a decisão na tela e o uso do software compilado. `TURMALINA_TEST_DB_HOST=sandbox-docker` seleciona o MySQL exclusivo. A variável opcional `TURMALINA_PILOT_FIXTURE` aponta para as entradas locais da #924 e da #931, recuperadas em leitura; o repositório usa exemplos sintéticos na ausência dessa variável.

O indicador a observar após adoção é o tempo da especificação aceita até a primeira avaliação da candidata privada. A sandbox mediu funcionamento. O tempo de passagem no processo publicado e a contribuição por venda continuam sem medição.

A captura do Pixel 7 emulado mostra a compilação privada em uso. A escolha do almoço permanece salva depois de a cliente sintética adaptar as peças para uma videochamada. A orientação faz referência ao azul detectado localmente, e a tela oferece rever a preferência. [Captura da candidata compilada](evidencias/vega-4110/uso-privado-pixel7.png).

## Contrato administrativo

A raiz do recurso é `/api/products/{productId}/process-runs/{runId}/turmalina-development/v1`. O backend valida a identidade do produto, do processo e da execução.

| Operação | Resultado |
| --- | --- |
| GET na raiz | Fases, estados, vínculo pai/filho, especificação, tarefa de Dédalo, prova e elegibilidade de preparação final. |
| POST em `/prototype` | Adesão da especificação aceita em execução anterior. Repetir o comando recupera a mesma construção. |
| GET em `/builds/{buildId}/sources` | Fontes e testes propostos ou referências verificáveis da candidata recuperada. |
| POST em `/final/from/{prototypeId}` | Decisão explícita sobre o protótipo entregue e aprovado nos três cenários. Repetir recupera a mesma decisão. |

Em 04/12, a candidata publicada na URL da #931 identificava o commit `48d6942d89a676d7330067c8f16ea677d40b912c` e a fonte `3fd96bb05b578118a9f6a7a14d9cef565720cffe86a9fce09fc01b66d213c8c5`. A fonte testada e selecionada para v10 foi `7c67553c5700fe499636888a486c456c3003905223a678af640f099911721d05`. A comparação impede atribuir a nova entrega à imagem anterior.

Na sandbox, passaram os nove percursos de navegador. O cenário aderente também passou no PWA compilado em Pixel 7 e desktop. A matriz usou tráfego de validação e registrou zero chamadas a provedores. O teste de aceite percorreu o backend, o executor de Dédalo, a tela administrativa e o PWA compilado. O replay do resultado original da #925 passou em memória sem modificar os bytes. Os 54 testes selecionados do painel administrativo e os 39 testes de empacotamento e seleção de destino passaram. A migração foi aplicada e reaplicada em MySQL 5.7 real. A decisão de Psique usada no teste de preparação final foi simulada na sandbox.

O publicador principal teve a chave anterior revogada nos seis destinos documentados em 21/11. Os workflows desta entrega também selecionam credenciais específicas para a versão privada no PDE e para os workers de Dédalo e Psique. Em 04/12 os metadados desses dois cadastros ainda indicavam atualizações anteriores ao incidente. O registro disponível cobre a chave do publicador principal. A integração que dispara esses dois deploys aguarda o comprovante de substituição e revogação aplicável aos consumidores específicos. O PR pode seguir para revisão e testes. [Recibo do publicador principal](https://github.com/paulofor/marketing-hub/pull/5859#issuecomment-7065402521) · [Registro do incidente](financial-cumulative-ceilings-v1.md#bloqueio-externo-observado-na-publicação).
