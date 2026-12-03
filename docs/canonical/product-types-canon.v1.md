# Tipos de Produto Canonicos v1

## Objetivo

Definir os tipos de produto do Marketing Hub para orientar decisoes futuras de nicho, hipotese, oferta, pagina, campanha, custo, preco, tracking e escala.

Este documento e a descricao canonica unica dos tipos de produto do sistema. Qualquer novo tipo, subtipo ou mudanca de regra comercial sobre tipos de produto deve ser registrado aqui antes de orientar implementacao, campanhas, experimentos ou relatorios.

## Experiência, implementação e objetivo comercial — decisão de 14/09/2026

Nos pedidos ao AIHUB, **PDE significa experiência de produto digital (Product Digital
Experience)**. A implementação varia conforme o tipo de produto, o problema resolvido e
o resultado comprado. Não é obrigatório que a experiência seja um webapp com IA: pode
ser um gerador de imagens personalizadas, um kit digital, uma automação, uma experiência
guiada ou uma combinação de formatos, conforme o contrato aprovado.

O exemplo **Quartzo** pode oferecer geração e entrega de imagens personalizadas quando
esse for o valor vendido. Isso não reclassifica os produtos existentes: Quartzo continua
identificando `LOW_TICKET_DIGITAL_PRODUCT`, e o código de catálogo `PDE` continua associado
a Opala. O uso amplo de PDE como experiência não altera códigos, vínculos ou jornadas.

O objetivo principal e mais importante é **gerar VENDAS e receitas com produtos incríveis
e comunicação eficaz**, entregando valor real ao cliente. A escolha deve comparar formatos
viáveis por utilidade, esforço de uso, prova do resultado, custo de entrega, margem e
capacidade de escala, seguindo `cadeia-produtos-pde-canon.v1.md`. A comunicação deve mostrar
o que o cliente recebe e como usa, com fidelidade à entrega real.

Homologar e medir a jornada pertinente ao formato escolhido. Para imagens personalizadas,
comprovar entradas, personalização, qualidade, acesso e entrega; para outros formatos,
comprovar seu resultado funcional. Compra, receita líquida, margem e satisfação devem ser
medidas quando disponíveis; clique, imagem gerada ou teste aprovado não comprovam venda.
Esta diretriz não modifica por si só ofertas, funis, versões aprovadas ou gates humanos.

## Compatibilidade entre produto e tipo — decisão de 15/09/2026

Ao tratar qualquer produto, as definições macro do seu tipo cadastrado são referência
obrigatória. O processo do produto deve permanecer integralmente compatível com elas em
toda a cadeia de valor. As particularidades do produto detalham sua aplicação, sem
contradizer ou substituir silenciosamente as regras do tipo.

Antes de investigar, planejar, corrigir ou executar, confirmar o vínculo oficial no backend
e consultar este cânone, o cadastro do tipo e os contratos e versões aplicáveis ao produto.
Nome, exemplo de uso ou tecnologia não permitem inferir ou mudar sua classificação.

A compatibilidade abrange processos, subprocessos, atividades, responsabilidades dos
agentes, mecanismo de valor, experiência, oferta, funil, comunicação, entrega, qualidade,
métricas e modelo de receita. Plutus considera as diretrizes econômicas do tipo e avalia
custos, limites de consumo e margem no plano financeiro específico do produto/versão;
um modelo financeiro reutilizável por tipo não aprova a viabilidade de cada produto.

A ficha versionada de `product-execution-profiles-canon.v1.md` especializa o percurso por
capacidade, formato, entrega e receita dentro dessas diretrizes. Compatibilidade não exige
atividades idênticas para todos os produtos do mesmo tipo nem define sozinha a implementação.

Em caso de divergência, registrar as definições e versões em conflito, o impacto para o
cliente e o negócio e a correção necessária. Desvios técnicos seguem o escopo local autorizado;
mudanças de produto exigem decisão explícita. Não reclassificar, alterar regras macro,
oferta ou funil aprovados, migrar execuções nem dispensar gates silenciosamente. Preservar
contratos já vendidos, histórico, custos, evidências e aprovações. Uma revisão macro nova
não reescreve vínculos ou comprovações históricas.

O modelo compartilhado do botão **Prompt para AIHUB** deve incluir esta orientação para
todos os produtos e processos, mantendo as definições do tipo como referência ao longo do
trabalho. A instrução no prompt não comprova implementação automática desses controles.

### Estrutura financeira por tipo — 20/11/2026

O tipo oficial Turmalina propõe a estrutura de assinatura mensal para planejar
adesão, renovação e custo da base gratuita. Os demais tipos conservam a estrutura
por venda. Reclassificar o produto muda a estrutura do plano de trabalho e
preserva as revisões da oferta anterior. Preço, periodicidade de cobrança efetiva
e limites continuam sujeitos à oferta do produto. As regras e fórmulas estão no
[plano financeiro de produto](product-financial-plan-canon.v1.md).

## Preparação comercial Opala — decisão de 15/09/2026

O tipo `PDE` (Opala) possui o subprocesso versionado **Preparar operação comercial
Opala**, integrado ao processo de venda, entrega e aprendizado. Ele reúne preparação
da entrada do próprio PDE, criativo, checkout e acesso, público, parecer financeiro
de Plutus e homologação da jornada completa. A IA é a capacidade geradora; o valor
vendido é a experiência útil, personalizada e acessível no cotidiano.

As regras gerais vêm do tipo; oferta, preço, público, versão, canal e orçamento vêm
do contrato aprovado de cada produto e experimento. Para o funil de entrada no PDE,
não exigir uma landing separada. Reutilizar atividades e evidências válidas do mesmo
contexto, sem duplicar produção nem copiar aprovações de outro experimento.

O backend coordena o avanço, registra responsáveis, entregas, bloqueios e evidências.
A conclusão comprova preparação comercial, nunca publicação, gasto, venda ou entrega
real. Preservar decisões humanas, validade dos limites e histórico dos ciclos abertos;
a nova definição não migra silenciosamente o ciclo 2/experimento 92 do Vega.

Alternativas avaliadas: processo independente (mais autonomia, mas duplica controles
e fragmenta a operação); atividades genéricas (menor esforço, mas mistura contratos
de tipos); subprocesso especializado (reutiliza o motor e mantém regras explícitas).
Escolhida a terceira por aderência ao tipo e menor risco de duplicação.

## Preparação comercial Quartzo — decisão de 20/09/2026

O tipo `LOW_TICKET_DIGITAL_PRODUCT` (Quartzo) recebe o subprocesso versionado
`quartzo-commercial-preparation-v1`, **Preparar operação comercial Quartzo**, no
Processo 5. Ele reutiliza o motor BPM, a página auditada pelo GeraSalesPage, a biblioteca
aprovada, o plano financeiro de Plutus e os agentes de revisão. Não exige slot Opala,
login gratuito, paywall, assinatura ou vídeo quando esses itens não pertencem à oferta.

O percurso confirma oferta e versão, página própria com prova real, criativo aprovado,
checkout e entrega do kit, público, margem e pareceres de Psique e Têmis. Personalização
exige briefing, prazo e custo de entrega explícitos; uma prévia visual não comprova a
entrega paga. Capella continua Quartzo e mantém sua proposta cadastrada.

Toda prova pertence ao mesmo produto e experimento e deve refletir os ativos atuais.
Preparação pode anteceder o primeiro ciclo de aprendizado; ausência de ciclo não permite
inventar um nem usar dados de outro experimento. Experimentos interrompidos podem ser
inspecionados e preparados sem reativação. Campanha em execução não recebe alterações
comerciais por esse subprocesso. Conclusão significa preparação, não venda, autorização
de mídia ou liberação da campanha. A ativação continua exigindo homologação e decisão
humana sobre versão, orçamento, janela e regra de parada.

Histórico, prontidão, renovação e reutilização de comprovantes são consultas: usam
o método sem lock do repositório e devem funcionar em transação somente leitura.
A reserva pessimista da ocorrência permanece exclusiva do comando que grava sua
conclusão. O contrato deve ser testado com JPA, transações Spring e MySQL 5.7 real,
incluindo preparação vazia, comprovante vigente, alteração de fonte e retorno ao pai.

Alternativas consideradas: ampliar as condições de Opala (menor início, maior risco de
misturar contratos); criar motor separado (maior custo e duplicação); especializar Quartzo
no BPM existente (contratos claros e reaproveitamento). Escolhida a terceira.

Correção de 05/10/2026: preparação Quartzo de referência com estado terminal, janela
encerrada ou ciclo fechado preserva ocorrências concluídas da mesma definição e referência.
Validade financeira e fontes atuais não apagam essa comprovação histórica. A identidade
do produto, experimento e ciclo é conferida antes de consultar fontes comerciais atuais;
novas atividades, revisões pagas e comandos continuam bloqueados na referência encerrada.
Prova ausente ou objetivo não atingido permanece pendente. O motor concilia o histórico
sem repetir tarefas ou retorno ao pai; candidatas abertas mantêm as validações de fonte,
fingerprint, economia e revisão independente. Isso não renova parecer, mídia ou orçamento.

## Preparação comercial Safira — decisão de 23/09/2026

O tipo `AI_PRODUCT` (Safira) usa `safira-commercial-preparation-v1`: v1 no Processo 5 v9
histórico e v2 no Processo 5 v10 vigente. O percurso
exige experimento de venda explícito, subtipo persistido, experiência pública do mesmo experimento,
demonstração inicial útil, diferença paga clara, checkout, entrega, suporte, reembolso, eventos,
plano comercial, economia completa e revisões independentes. Custos de IA, infraestrutura,
entrega, suporte, mídia, taxas e reembolsos devem permanecer cobertos nos cenários conservador,
esperado e de uso intenso.

A validação privada multiagente comprova somente a referência interna do produto. Ela não é cliente,
entrevista, aplicação, satisfação, venda ou autorização e não pode suprir a jornada pública. O
preflight posterior vincula slot, SHA-256 e fingerprint e comprova compra simulada, acesso, entrega,
falhas e eventos. Somente a decisão humana do Processo 5 autoriza versão, canal, teto, janela e
paradas. Essa separação evita vender uma demonstração ainda sem contrato operacional e evita repetir
chamadas pagas quando apenas uma evidência material mudou.

Decisão de 24/09/2026: toda nova divulgação comercial usa **mídia paga no Instagram**, pela
infraestrutura Meta Ads, com conta, identidade do Instagram, público e atribuição oficiais.
`DIRECT_ONE_TO_ONE`, convite individual, lista própria, contato direto e divulgação orgânica
permanecem consultáveis apenas em execuções históricas; não podem criar nova candidata, suprir
aquisição ou receber autorização no Processo 5 vigente. Essa regra vale também para Safira.

Registrar Instagram Ads no plano não autoriza campanha nem gasto. A preparação deve comprovar
comunicação, oferta, checkout, entrega, economia, identidade, público, revisões e preflight.
Versão, teto, janela e condições de parada continuam dependentes de decisão humana explícita.
Mudança de campanha, público, criativo, versão ou limite invalida somente as evidências afetadas.

Na referência encerrada de Safira, as conclusões já persistidas permanecem históricas;
vencimento financeiro ou alteração posterior de fonte não converte trabalho passado
em atividade não iniciada. O backend recusa nova preparação ou revisão e resolve o
ciclo oficial pelo experimento, inclusive quando seu ID não veio da tela. Uma
execução apenas concilia as conclusões recebidas; isso não reabre experimento nem
autoriza novo gasto. Objetivo ausente continua pendente. Candidatas abertas continuam
revalidando todas as fontes e gates pertinentes.

## Gestão das versões PDE Opala — decisão de 16/09/2026

Todo produto oficialmente vinculado ao tipo `PDE` (nome interno Opala) deve oferecer no card do
produto o acesso **Versões PDE**. A visão consolida a evolução da experiência no contexto do produto,
sem deslocar a identidade da versão para o experimento e sem exibir esse comando em outros tipos que
apenas utilizem uma experiência digital auxiliar.

Uma versão nasce em `Rascunho`, pode ser marcada como `Candidata`, torna-se `Homologada` quando os
gates aplicáveis forem comprovados e passa a `Publicada` somente pela promoção do mesmo artefato,
contrato e `experienceVersion`. `Pausada` preserva a possibilidade de retomada e `Arquivada` encerra
o uso futuro sem apagar histórico. Pré-visualização protegida e dados de QA são ambientes da mesma
versão candidata; não constituem uma segunda “versão privada”.

A lista deve apresentar somente verdades entregues pelo backend: nome e identidade da versão,
hipótese, mudança principal, vídeos vinculados e aprovados, oferta, preço, checkout, URL, experimento,
resultado da homologação, pendências e trajetória `conceito → construção → ativos → testes →
homologação → preparação comercial → publicação`. A ação **Preparar para publicação** aparece quando
todos os vínculos da candidata estiverem coerentes e restar somente registrar sua homologação; o
backend revalida destino, oferta, vídeos e kit antes de aceitar o comando. A publicação e a liberação de tráfego continuam sujeitas aos
gates humanos, financeiros e comerciais; a tela de versões não publica nem ativa campanha sozinha.

Alternativas avaliadas: criar uma tela paralela (duplicaria slots e contratos), apenas renomear a
tabela técnica existente (não explicaria a jornada) ou evoluir o cadastro atual com uma visão de
negócio agregada pelo backend. Foi escolhida a terceira, por preservar a fonte de verdade e reduzir
o risco de divergência como o ocorrido entre a versão selecionada pelo experimento e a publicada.

Para Vega v12, a identidade comercial é única: slot `v8`, experimento #92, preço de R$ 67,
checkout canônico, acesso por 90 dias sem renovação após pagamento aprovado, ativos `AD` e
`LANDING_HERO` aprovados e materiais sob `/materials/musa-v12/`.
A migração cria somente a candidata e seu rascunho; não preenche o snapshot publicado, não ativa o
slot e não altera a v7. O contrato só pode ser publicado depois que a versão alcançar `READY` pelos
gates, e `ACTIVE` continua dependendo da promoção do mesmo artefato homologado.

Na preparação comercial Opala, versões de um mesmo criativo formam uma linhagem auditável. Somente
o descendente final sem sucessor, em estado `READY` e com parecer independente `APPROVED`, representa
o anúncio efetivo; rascunhos e versões supersedidas não podem ser comparados como se fossem anúncios
simultâneos. A candidata efetiva deve respeitar os limites do canal e manter promessa, preço total,
cobrança única, duração do acesso, ausência de renovação e destino coerentes com landing e checkout.
Se usar vídeo, a mesma candidata deve carregar a governança verificável do arquivo exato, incluindo
linhagem, hashes, tarefa do provedor e licença comercial. O pacote da versão declara ainda o suporte
real disponível à cliente, com rota, persistência, retomada e fallback, sem exigir que o anúncio
publique detalhes operacionais de atendimento.

## Catálogo extensível e apelidos

O percurso operacional é definido pela ficha versionada em
`product-execution-profiles-canon.v1.md`, combinando capacidade, formato, entrega e receita.
O tipo do catálogo não determina sozinho as atividades e não obriga implementação em webapp.

Os tipos não são um `enum` fechado. O Marketing Hub deve manter um cadastro operacional com:

- `code`: identidade estável usada por integrações e agentes;
- `name`: nome canônico legível;
- `description`: fronteira do mecanismo de valor e quando usar;
- `aliases`: nomes alternativos usados somente para pesquisa e resolução interna;
- `status`: `PROPOSED`, `ACTIVE` ou `RETIRED`;
- `blueprint_version` e `primary_channel`: versão da base reutilizável e canal principal;
- trabalho do cliente, mecanismo de valor, jornada, entradas, saídas, memória, integrações,
  proteções e métricas de sucesso;
- módulos iniciais de SDK Java e React, quando aplicáveis;
- quantidade de produtos vinculados, calculada pelo backend.

Uma ideia nova pode ser cadastrada como `PROPOSED` sem alterar a classificação de produtos nem
limitar a exploração. Ela só pode receber produtos quando estiver `ACTIVE`. A ativação de tipo novo
exige nome, fronteira e base de construção completos, além do registro correspondente neste cânone.
O backend calcula e expõe se essa base está pronta e quais campos faltam; o frontend não pode
simular essa conclusão. Um tipo aposentado permanece ligado aos produtos históricos, mas não pode
receber novos vínculos.

Apelido não cria outro tipo e nunca substitui o código estável. Pessoas e agentes podem localizar o
mesmo tipo por código, nome ou apelido, mas devem persistir o identificador canônico. Apelidos de
tipo são internos e não entram automaticamente em oferta, landing, checkout ou entrega.

O universo canônico dos nomes internos de tipos é **Minerais**. Cada tipo recebe um mineral único no
campo próprio `internal_name`. O mineral não muda quando a descrição do tipo evoluir, nunca
substitui `code`, `name` ou os apelidos e não pode ser reutilizado em outro tipo. Pesquisa e telas
administrativas devem considerar o codinome; superfícies públicas não devem recebê-lo
automaticamente.

Mapa inicial aprovado em 2026-08-23:

- `PDE`: Opala;
- `LOW_TICKET_DIGITAL_PRODUCT`: Quartzo;
- `AI_PRODUCT`: Safira;
- `AI_SANDBOX_CONVERSATIONAL_PRODUCT`: Fluorita;
- `AI_PWA_CONSULTANT_PRODUCT`: Turmalina;
- `EXTERNAL_MEMBERS_AREA_PRODUCT`: Ágata;
- `AI_INTERACTIVE_EDUCATIONAL_EXPERIENCE`: Labradorita.

Adição em avaliação de 21/11/2026: `AI_DESIGNED_MANUFACTURED_PRODUCT`: **Jaspe**
(`PROPOSED`; fabricação ainda não homologada).

Em 02/12/2026, **Ametista** identifica `AI_SOCIAL_MEDIA_MANAGEMENT`.

Formato de entrega, canal, ativo comercial, mecanismo técnico e nome de trabalho do produto não
devem virar novos tipos quando puderem ser representados pelo tipo vigente, modo comercial,
subtipo, formato ou apelido. A exceção é quando a interface com o cliente muda conjuntamente a
jornada vendida, aquisição, continuidade, integrações, evidências, proteções e SDK mínimo. Essa é a
fronteira que separa o consultor PWA do consultor WhatsApp. Antes de ativar qualquer categoria nova,
comparar esses contratos com as categorias existentes para evitar fragmentar métricas e
aprendizados.

## Fontes consolidadas

Este canon consolida, em uma unica descricao operacional, os tipos e modos de produto ja descritos nos documentos do Marketing Hub, principalmente:

- `docs/registros/experimentos.md`;
- `docs/marketing/plano-primeira-venda-funis-produtos-2026-06-29.md`;
- `docs/implementacao/experimentos/plano-mestre-evolucao-funis-produtos-personalizacao.md`;
- `docs/canonical/product-ai-worker-canon.v1.md`;
- `docs/canonical/trafego-frio-compra-direta-canon.v1.md`;
- `docs/canonical/avatar-sales-video-canonical-rules.md`;
- `docs/plano-produtos/documento.md`;
- `docs/plano-produtos/plano_futuro_experiencia_virtual_com_ia.md`.

Quando houver diferenca entre nomes usados em documentos antigos e este canon, este documento prevalece como fonte unica para classificacao comercial dos tipos de produto.

## Mapa canonico dos tipos e modos

Tipos canonicos de produto:

| Tipo canonico | Nome operacional | Venda principal | Quando usar |
|---|---|---|---|
| `PDE` | PDE - Produto Digital Experiencial | Experiência digital orientada a uma transformação observável. | Quando o mecanismo principal é uma jornada interativa de valor, ainda que use outros modos técnicos. |
| `LOW_TICKET_DIGITAL_PRODUCT` | Produto low-ticket | Compra direta de pacote digital simples. | Para validar dor/oferta com baixo atrito e buscar primeira venda. |
| `AI_PRODUCT` | Produto IA | Ferramenta, amostra, simulador, asset pack ou entrega personalizada com IA. | Quando a personalizacao ou transformacao por IA aumenta valor percebido. |
| `AI_SANDBOX_CONVERSATIONAL_PRODUCT` | Consultor WhatsApp com IA | Consultoria contextual no WhatsApp, com texto, imagem e memória individual. | Quando menor atrito, conversa recorrente e resposta no canal já usado aumentam conversão, retenção ou ticket. |
| `AI_PWA_CONSULTANT_PRODUCT` | Consultor PWA com IA | Consultoria mobile-first instalável, com experiência visual própria, fotos e memória individual. | Quando a entrega precisa de interface rica, histórico, comparação visual e autonomia maiores que o WhatsApp oferece. |
| `EXTERNAL_MEMBERS_AREA_PRODUCT` | Area de membros externa | Acesso a conteudo, curso, comunidade ou produto protegido apos compra. | Quando a entrega exige login, progresso, acesso recorrente ou controle de assinatura. |
| `AI_INTERACTIVE_EDUCATIONAL_EXPERIENCE` | Experiencia educacional interativa com IA | Produto educacional em missoes/cenarios/personagens com feedback de IA. | Quando o valor vem de praticar situacoes, tomar decisoes e receber avaliacao. |
| `AI_SOCIAL_MEDIA_MANAGEMENT` | Gestão de redes sociais com IA | Operação editorial recorrente das contas do cliente. | Quando a entrega inclui calendário por perfil, aprovação das peças, publicação autorizada e acompanhamento dos resultados. |

Modos comerciais transversais:

| Modo | Definicao | Aplica-se a |
|---|---|---|
| `GENERIC` | Entrega igual ou quase igual para todos os compradores. | Principalmente low-ticket e area de membros. |
| `PERSONALIZED` | Entrega adaptada ao lead/cliente com dados coletados. | Produto IA, produto personalizado por lead e atendimento por sandbox. |
| `STATIC_ASSET` | Arquivo pronto: PDF, planilha, template, checklist, roteiro, pack. | Low-ticket e area de membros. |
| `GENERATED_PER_LEAD` | Saida gerada individualmente para cada lead/cliente. | Produto IA e atendimento por sandbox. |
| `HYBRID` | Estrutura-base padronizada com partes personalizadas. | Produto IA personalizado e alguns low-tickets evoluidos. |

Ativos comerciais como video de vendas, avatar, pagina, criativo, amostra, lead magnet, checkout e email nao sao automaticamente tipos de produto. Eles podem virar produto apenas quando forem a entrega comprada pelo cliente. Caso contrario, sao ativos de aquisicao, prova, conversao ou entrega.

Os nomes legados `PDE - Consultor Especialista por WhatsApp` e `Produto IA de atendimento
personalizado por sandbox` são apelidos internos de `AI_SANDBOX_CONVERSATIONAL_PRODUCT`.
`Produto low-ticket de posts personalizados` é apelido de `LOW_TICKET_DIGITAL_PRODUCT`. Um produto
web só usa `AI_PWA_CONSULTANT_PRODUCT` quando implementar a jornada rica e a base técnica deste
cânone; uma landing, formulário ou chat web isolado não cria esse tipo.

### Gestão de redes sociais com IA

O cliente compra a gestão contínua das próprias contas. Um pacote de posts avulsos cabe em
Quartzo ou Safira. Orientação por conversa cabe em um consultor. Ametista acrescenta a
responsabilidade pela agenda editorial, pela autorização de uma versão para uma conta e pela
confirmação da publicação. A definição pode ser reutilizada por outros produtos e redes.
[Base de construção v1 do catálogo](../../config/product-types/ai-social-media-management-v1.json).

O primeiro caso é um painel web para Instagram. A pessoa pode montar uma pauta, revisar
legendas e exportar rascunhos antes de conectar a conta. Para publicar e consultar métricas,
o produto precisa implementar a conexão oficial, obter as permissões pertinentes para uma
conta profissional de empresa ou criador e respeitar a revogação. A documentação do provedor
descreve as capacidades disponíveis. [API do Instagram, da Meta](https://www.postman.com/meta/instagram/collection/6yqw8pt/instagram-api).

O aceite de uma publicação exige correspondência entre conta autorizada, revisão aprovada e
identificador externo. Um retorno incerto exige conciliação antes de nova tentativa. A hipótese
de valor é reduzir o tempo do briefing à peça aprovada e manter regularidade. Registrar custos e
falhas por entrega. Usar compras conciliadas para avaliar contribuição comercial. A ativação do
tipo no catálogo permite classificá-lo em novos produtos. A integração e a operação de cada
conta dependem da construção, homologação e autorização do produto específico.

## Regra financeira comum

Todo produto precisa ser financeiramente viavel para o negocio. Antes de escalar, a decisao deve considerar:

- custo de midia;
- custo de IA;
- custo de producao e operacao;
- preco possivel;
- margem esperada;
- capacidade de entrega sem esforco manual relevante;
- lucro esperado em relacao ao risco do experimento.

Produto sem caminho plausivel de lucro nao deve receber escala paga, mesmo quando gerar curiosidade ou cliques.

## Funil canonico Clube MUSA/PDE com paywall interno

Produtos PDE ou areas de membros com assinatura devem usar o tipo operacional de experimento
`PDE_MEMBERSHIP_SUBSCRIPTION_FUNNEL` quando a jornada comercial depender de entrada na area,
login, visualizacao inicial, compra do acesso e ativacao pos-compra.

Funil obrigatório:

```text
Visualizacao do anuncio
→ clique no anuncio para a tela de login do PDE/MUSA
→ login ou criacao de conta
→ entrada no sistema
→ visualizacao da parte inicial gratuita
→ bloqueio das partes mais importantes
→ visualizacao da oferta de compra do acesso
→ clique no plano/checkout
→ compra ou assinatura aprovada
→ acesso completo liberado
→ primeiro uso/ativacao
```

Eventos operacionais mínimos para esse funil:

- `PDE_LOGIN_ENTRY`: entrada na tela de login do PDE/MUSA vinda do anuncio;
- `LOGIN_STARTED`: início de login ou criação de conta;
- `LOGIN_COMPLETED`: login concluído por Google, magic link ou e-mail;
- `PDE_INITIAL_ACCESS_VIEWED`: visualização da parte inicial gratuita;
- `PDE_IMPORTANT_PART_BLOCKED`: tentativa de continuar em parte importante bloqueada;
- `PAYWALL_VIEWED`: visualização da oferta de compra do acesso;
- `SUBSCRIPTION_CLICKED`: clique no plano ou checkout;
- `SUBSCRIPTION_APPROVED`: assinatura ou compra aprovada;
- `ACCESS_RELEASED`: acesso completo liberado após compra ou assinatura aprovada;
- `FIRST_USE`: primeiro consumo real da experiência, como abrir missão/material ou concluir a primeira missão.

Quando o produto depende de uma entrega operacional anterior ao uso, a regra específica prevalece:
`DELIVERY_COMPLETED` marca a persistência da entrega material e `FIRST_USE` só pode ocorrer após a
primeira aplicação comprovada. Briefing inicial não representa primeiro uso nesse tipo de jornada.

O login nao libera acesso completo. Ele libera somente entrada no sistema e consumo da parte inicial gratuita. As partes mais importantes do PDE/MUSA devem exigir compra aprovada. E proibido criar fluxo canonico alternativo em que anuncio leve direto para checkout ou em que qualquer e-mail valido libere toda a experiencia sem pagamento.

A compra aprovada nao deve ser tratada como fim do funil. Para produto recorrente, o sistema
deve medir ativacao pos-compra porque ela antecipa retencao, renovacao, upgrade, cancelamento
e risco de churn.

## Produto low-ticket

Produto low-ticket e um pacote de infoprodutos de baixo custo, produzido majoritariamente com IA e entregue de forma digital.

Caracteristicas obrigatorias:

- preco baixo o suficiente para compra de baixo atrito;
- entrega composta por ativos digitais, como PDF, checklist, roteiro, template, mensagens prontas, planilha simples, diagnostico, prompts, mini-kit ou plano de acao;
- producao automatizavel por IA, sem consultoria, call, acompanhamento humano ou promessa de gestao manual;
- promessa especifica, aplicavel rapidamente e ligada a uma dor real;
- pagina de venda direta quando o objetivo for venda, com checkout, tracking e prova/preview do que sera recebido;
- margem positiva apos considerar midia, IA, taxas e custo operacional.

O low-ticket deve reduzir dor e esforco de forma simples. Ele nao deve prometer resultado absoluto, renda garantida, agenda cheia garantida, cura, automacao total ou qualquer entrega que dependa de trabalho humano recorrente.

### Variações canonicas de low-ticket

#### Produto generico ou semi-generico

Produto generico ou semi-generico e o modo preferencial de low-ticket para primeira venda. A entrega e igual ou quase igual para todos os compradores, com adaptacao minima feita pelo proprio cliente.

Exemplos:

- kit de mensagens prontas;
- checklist operacional;
- planilha simples;
- roteiro de atendimento;
- mini-diagnostico preenchivel;
- pacote de templates;
- prompts de IA aplicaveis pelo comprador;
- plano de acao de 7 dias.

Uso recomendado:

- quando a dor e clara e repetida no nicho;
- quando o comprador consegue perceber valor por preview;
- quando a primeira meta e medir compra aprovada, nao apenas lead;
- quando os dados do usuario nao sao obrigatorios para entregar a primeira versao.

Funil recomendado para primeira venda:

```text
Anuncio
→ pagina propria de venda curta
→ checkout
→ entrega simples
```

#### Produto personalizado por lead

Produto personalizado por lead e uma entrega digital em que parte relevante do produto depende de dados coletados antes ou depois da compra.

Ele pode ser low-ticket evoluido, Produto IA ou hibrido. A classificacao final depende do mecanismo principal:

- se a personalizacao for leve e a entrega for majoritariamente estatica, classificar como low-ticket `HYBRID`;
- se a personalizacao depender de geracao, revisao, transformacao ou diagnostico por IA, classificar como `AI_PRODUCT`;
- se a personalizacao acontecer dentro de conversa com memoria individual e sandbox por cliente, classificar como `AI_SANDBOX_CONVERSATIONAL_PRODUCT`.

Uso recomendado:

- quando os dados do lead aumentam claramente a utilidade da entrega;
- quando a amostra personalizada melhora desejo e prova;
- quando o custo de coleta, IA e follow-up cabe na margem;
- quando o funil consegue explicar por que o usuario deve informar seus dados.

Risco principal: transformar formulario em barreira antes do valor percebido. Para primeira venda, produto generico low-ticket costuma ser mais simples e direto.

## Produto IA

Produto IA e um infoproduto/ferramenta com integracao a API de IA da OpenAI, embalado para o usuario como uma ferramenta simples, facil e quase magica de usar no dia a dia.

Para o usuario, o valor percebido nao deve ser "usar IA". O valor deve ser a ferramenta resolvendo uma tarefa real com pouco esforco, como organizar informacoes, transformar entradas brutas em saidas uteis, gerar materiais aplicaveis, diagnosticar uma rotina, adaptar mensagens, montar planos ou simplificar decisoes.

Caracteristicas obrigatorias:

- usa OpenAI por tras para gerar, transformar, revisar, classificar ou personalizar a entrega;
- experiencia simples para o usuario, sem exigir que ele entenda prompts, modelos ou configuracoes de IA;
- resolve uma tarefa frequente ou dolorosa da rotina da persona;
- entrega saida pratica, editavel ou acionavel;
- possui tracking de uso, custo de IA, resultado e sinal de valor percebido;
- tem modelo economico com margem positiva considerando chamadas de IA, infraestrutura, suporte, midia e taxas;
- antes de campanha paga dedicada, precisa demonstrar dor unica, promessa clara, entregavel demonstravel e sinal de interesse qualificado.

Produto IA pode nascer como teste controlado dentro do planejamento, mas so deve virar campanha ou produto principal quando o ganho percebido for claro e o custo por uso permitir lucro.

### Subtipos canonicos de Produto IA

Produto IA nao deve ser tratado como uma categoria unica. O sistema deve classificar o subtipo porque cada um possui promessa, custo, experiencia, metrica e risco operacional diferentes.

Subtipos iniciais:

| Subtipo | Nome operacional | Objetivo comercial | Uso recomendado |
|---|---|---|---|
| `AI_VISUAL_PREVIEW` | AI Visual Preview | Mostrar uma previa visual do resultado, do depois ou da entrega. | Quando a imagem ajuda o lead a entender rapidamente o beneficio prometido. |
| `AI_PERSONALIZED_SAMPLE` | AI Personalized Sample | Gerar uma amostra visual ou textual exclusiva para o lead antes da compra. | Primeiro MVP recomendado para testar impacto visual e personalizacao. |
| `AI_PERSONALIZED_PAID_DELIVERY` | AI Personalized Paid Delivery | Vender a entrega personalizada completa e coletar os dados necessários somente depois do pagamento aprovado. | Quando a oferta principal já é uma aplicação ou entrega individualizada paga, sem amostra gratuita. |
| `AI_TRANSFORMATION_SIMULATOR` | AI Transformation Simulator | Simular visualmente uma transformacao desejada. | Quando a promessa depende de comparar estado atual e estado desejado. |
| `AI_VISUAL_ASSET_PACK` | AI Visual Asset Pack | Entregar pacote de imagens, criativos, mockups ou materiais visuais personalizados. | Quando o cliente compra ativos prontos para usar. |
| `AI_IDENTITY_AVATAR_PRODUCT` | AI Identity / Avatar Product | Criar representacao visual de pessoa, marca, persona, avatar ou estilo. | Quando identidade, pertencimento ou expressao visual forem parte central do valor. |
| `AI_REPORT_VISUAL_EVIDENCE` | AI Report + Visual Evidence | Combinar diagnostico textual com imagens, graficos ou quadros visuais. | Quando o visual aumenta clareza, prova ou urgencia da decisao. |

O subtipo nao substitui o tipo principal `Produto IA`. Ele especializa a experiencia para que o sistema consiga comparar resultados, custos e aprendizados entre produtos parecidos.

### Persistencia operacional do subtipo

O subtipo de Produto IA deve ser persistido como `product_ai_subtype` na hipotese e no experimento.

Regra operacional:

- a hipotese pode declarar o subtipo quando o fluxo sistemico identificar que a oferta e Produto IA;
- o experimento herda o subtipo da hipotese quando nasce pelo fluxo normal;
- se o experimento declarar um subtipo explicitamente, esse valor deve ficar registrado para rastrear a variacao testada;
- o primeiro MVP que oferece uma amostra gratuita antes da compra usa `AI_PERSONALIZED_SAMPLE`;
- a entrega personalizada completa vendida antes da coleta usa `AI_PERSONALIZED_PAID_DELIVERY` e nunca deve herdar os gates de amostra gratuita;
- as colunas `product_ai_subtype` devem permanecer em `VARCHAR(48)`, com mapeamento JDBC textual explícito, para aceitar evolução versionada sem o Hibernate recriar `ENUM` nativo no MySQL;
- relatórios, custos, prompts, schemas e aprendizados devem sempre conseguir voltar ao tipo/subtipo do produto testado.

### Regra mandatória — Produto IA nasce pelo sistema

Nenhum Produto IA, low-ticket, oferta, pagina, checkout, amostra, promessa ou variacao deve ser criado manualmente como atalho fora dos recursos do Marketing Hub.

Todo Produto IA deve nascer por uma execucao rastreavel do sistema, preservando no minimo:

- nicho ou contexto de origem;
- hipotese;
- dor principal;
- resultado desejado;
- mecanismo plausivel;
- prova ou evidencia usada;
- oferta;
- tipo e subtipo de produto;
- prompts e schemas usados;
- custos estimados e realizados de IA;
- experimento de validacao;
- versao ou variavel primaria quando for uma variacao.

Antes de criar o experimento, o backend deve validar o preparo da hipotese Produto IA por endpoint sistemico. Para o MVP `AI_PERSONALIZED_SAMPLE`, a hipotese so pode virar experimento quando possuir nicho/contexto, dor principal, persona, promessa, mecanismo, preco, pacote de oferta, entregaveis do pacote e descricao da amostra personalizada. A tela pode exibir bloqueios e aplicar um rascunho canonico, mas a trava definitiva fica no backend.

Quando uma hipotese criada pelo sistema ja possuir nicho/contexto, dor principal, persona, promessa e mecanismo, mas ainda nao possuir os campos operacionais do MVP, o backend pode executar o comando sistemico `POST /api/product-ai/hypotheses/{hypothesisId}/personalized-sample-preparation`. Esse comando apenas completa a hipotese existente com `AI_PERSONALIZED_SAMPLE`, preco inicial, pacote de oferta e entregavel minimo de amostra personalizada. Ele nao cria experimento e nao autoriza atalho manual fora do fluxo.

Quando o aprendizado comercial indicar que o funil gratuito nao esta gerando compra, o backend pode executar `POST /api/product-ai/hypotheses/{hypothesisId}/experiment-preparation` com `productAiSubtype=AI_VISUAL_PREVIEW` para criar ou reaproveitar uma variante paralela da mesma base comercial. Essa variante representa o Funil B de venda de entrada: pagina curta, CTA de checkout, compra da previa visual por preco baixo e envio dos dados/foto depois do pagamento. A hipotese original `AI_PERSONALIZED_SAMPLE` deve permanecer intacta para preservar comparacao e aprendizado entre funil de amostra gratuita e funil de previa paga.

Quando a oferta vende desde a origem uma aplicação ou entrega individualizada completa, o preparo sistêmico deve usar `productAiSubtype=AI_PERSONALIZED_PAID_DELIVERY`. O anúncio conduz à página comercial ou superfície de produto auditada, o checkout antecede qualquer liberação, e os dados necessários para personalizar a entrega são coletados somente depois da confirmação do pagamento. Esse subtipo não pode exigir `LeadPortalFlow`, página de amostra ou amostra gratuita; deve exigir checkout, eventos conciliados, controle de acesso, experiência paga funcional, primeiro uso observável, custo de IA e política de reembolso.

Um experimento Produto IA nao pode ser criado com subtipo diferente do subtipo preparado na hipotese vinculada. Se a tela selecionar `AI_VISUAL_PREVIEW`, deve primeiro usar a variante retornada pelo preparo sistemico antes de salvar o experimento. Essa trava evita misturar metricas de lead/amostra com metricas de venda de entrada.

Depois que o experimento `AI_PERSONALIZED_SAMPLE` existir, a publicacao de campanha deve continuar bloqueada ate existir um funil canonico de coleta no Lead Portal. A criacao, manutencao, formulario, upload, acompanhamento e experiencia publica desse funil pertencem ao `lead-portal`; o backend principal do Marketing Hub nao deve expor endpoint publico ou de atendimento de lead/cliente para esse caso. A prontidao deve aceitar somente um contrato de template canonico completo, sem exigir campos de outro template. O briefing generico coleta e-mail, negocio/projeto, contexto atual, objetivo visual e dados de personalizacao. A microamostra de redes sociais coleta e-mail, nome profissional, servico divulgado e escolha de estilo visual; foto de referencia permanece opcional. Nome e WhatsApp podem ser solicitados dentro dos dados de personalizacao no template generico quando forem necessarios para a peca, mas nao devem criar dois campos obrigatorios adicionais antes da amostra. Um formulario que misture campos parciais de templates diferentes deve continuar bloqueado.

Quando o contexto comercial do experimento indicar o piloto `DecoraIA Express`, decoracao ou melhoria de ambiente por foto, o fluxo do Lead Portal deve especializar o funil de `AI_PERSONALIZED_SAMPLE` para coletar foto do ambiente por `IMAGE_UPLOAD`, ambiente a transformar, incomodo principal, objetivo visual, orcamento aproximado, dados de personalizacao e preferencias visuais. Essa especializacao nao cria novo tipo de produto; ela e a primeira variacao concreta do Produto IA visual personalizado.

A pagina de venda aprovada pelo GeraSalesPage para `AI_PERSONALIZED_SAMPLE` deve ser publicada dentro desse mesmo `LeadPortalFlow` de coleta, com formulario gerenciado pelo Lead Portal. O link de campanha deve apontar para esse funil-pagina unico. E proibido publicar uma pagina separada que trate o funil como checkout direto ou que pule a coleta de dados de personalizacao.

Para `AI_VISUAL_PREVIEW` usado como Funil B de venda de entrada, a primeira acao publica deve ser o checkout da previa paga, nao um formulario gratuito. A coleta de foto, objetivo visual e preferencias ocorre depois da compra aprovada, para medir disposicao real de pagamento antes de acionar a personalizacao completa.

Para `AI_PERSONALIZED_PAID_DELIVERY`, a prova anterior ao checkout deve demonstrar o produto real sem entregar gratuitamente o valor completo. A coleta pública pré-pagamento deve se limitar ao necessário para pagamento e consentimento. A personalização completa, o acesso e o consumo das tentativas ou direitos comprados só podem começar após evento de pagamento aprovado e idempotente. Uma superfície própria de produto pode cumprir página, checkout, instrumentação e entrega quando seu preflight produtivo auditado comprovar esses contratos; logs isolados não substituem os eventos persistidos. Para mídia paga, prontidão, autorização e liberação devem reconhecer a mesma prova vigente do Processo 5, vinculada ao slot, ao SHA-256 da experiência e ao fingerprint comercial; a integração concluída no Processo 4 não substitui esse preflight.

O valor central de `AI_PERSONALIZED_SAMPLE` e vender uma solucao aplicada a realidade do lead, nao vender "IA", template generico ou PDF estatico. A amostra gratuita deve provar a personalizacao com um recorte pequeno e util; o produto pago deve entregar a versao completa tambem personalizada, usando os dados capturados no Lead Portal. Se a amostra for personalizada e a entrega paga for generica, o funil quebra a promessa, reduz valor percebido e aumenta risco de frustracao.

Funil canonico recomendado para o primeiro teste:

```text
Anuncio
→ Lead Portal com promessa e formulario curto
→ Amostra personalizada gratuita
→ E-mail 1: entrega da amostra e oferta leve
→ E-mail 2: follow-up de conversao
→ Checkout
→ Entrega paga personalizada
```

Para o primeiro experimento, a sequencia deve ser simples: dois e-mails sao suficientes para validar interesse, clique e compra sem aumentar complexidade operacional. Sequencias maiores so devem ser usadas depois, quando houver evidencia de abertura, clique, resposta ou interesse sem compra.

O produto pago deve ser uma entrega hibrida personalizada: estrutura-base padronizada para escalar, com conteudo final adaptado aos dados do lead. A entrega deve conter diagnostico, plano ou materiais aplicaveis ao contexto declarado, separando claramente o que foi recebido como amostra gratuita e o que foi liberado apos pagamento.

Exemplo canonico de aplicacao: para manicures em domicilio, a amostra gratuita pode ser um post personalizado acompanhado de uma legenda pronta, suficiente para demonstrar qualidade e aplicacao sem substituir o produto completo. A compra deve entregar o kit completo do experimento, com materiais adicionais coerentes com a promessa, adaptados ao tom escolhido e aos dados informados. O experimento de amostra deve gerar somente uma imagem por pacote; aumentar a quantidade de pecas exige nova versao ou decisao comercial explicita.

Os prompts ativos do GeraSalesPage devem receber contexto suficiente para diferenciar venda direta de funil de personalização. Para `AI_PERSONALIZED_SAMPLE`, o destino comercial da página deve ser o funil-pagina do Lead Portal, deixando claro para o worker que a primeira ação pública é coleta de dados, não checkout direto. Para `AI_PERSONALIZED_PAID_DELIVERY`, a ação comercial primária é compra e a coleta de personalização completa ocorre após pagamento aprovado. O quality review deve aceitar formulário gratuito somente no subtipo de amostra e deve bloquear qualquer ambiguidade entre amostra gratuita, produto pago, preço e entrega paga.

Para `AI_PERSONALIZED_SAMPLE`, a pagina publicada dentro do Lead Portal nunca deve embutir o proprio Lead Portal, flow ou funil em `iframe`. O backend deve remover iframe autorreferente antes de publicar e os prompts/schemas ativos devem instruir o worker a usar bloco de formulario gerenciado, nao iframe, para evitar recursao visual e perda de experiencia do lead.

Depois da compra aprovada, a entrega paga do `AI_PERSONALIZED_SAMPLE` deve ser executada pelo módulo externo `product-ai-worker`, no pipeline versionado `personalizedsample.v1` e etapa `paid-delivery`. O backend deve enfileirar a entrega, entregar prompt/schema versionados pelo `pending`, receber `recebeRequest` antes da chamada OpenAI, receber `recebeResponse` com saída funcional, tokens, service tier e artefato, calcular o custo autoritativo e marcar a compra como entregue. E proibido vender Produto IA dependendo de entrega manual ou de worker que acesse banco diretamente.

Criar o mesmo conceito para outro nicho exige nova execucao do fluxo com novo contexto de nicho. Variar um produto para melhora exige nova versao ou novo experimento com variavel primaria declarada.

Padroes externos, como os dossies da Biblioteca de Paginas de Vendas, podem ser usados como insumo de briefing e aprendizado. Eles nao podem substituir a geracao rastreavel de hipotese, dor, mecanismo, prova, oferta e experimento pelo sistema.

### Produto IA com video, avatar ou imagem

Video, avatar e imagem podem assumir dois papeis diferentes:

- ativo comercial: criativo, prova visual, video de vendas, avatar explicando a oferta ou bloco de pagina;
- produto comprado: video personalizado, avatar do cliente, pack visual, simulacao, identidade ou asset visual entregue ao comprador.

Quando forem apenas ativos comerciais, devem seguir os canones dos respectivos modulos, mas nao criam novo tipo de produto.

Quando forem a entrega comprada, devem ser classificados como `AI_PRODUCT` no subtipo mais proximo:

- `AI_VISUAL_PREVIEW` para previa visual;
- `AI_VISUAL_ASSET_PACK` para pacote de imagens/criativos/mockups;
- `AI_IDENTITY_AVATAR_PRODUCT` para avatar, identidade ou personagem;
- `AI_TRANSFORMATION_SIMULATOR` para antes/depois ou simulacao visual;
- `AI_REPORT_VISUAL_EVIDENCE` para diagnostico com evidencia visual.

O modulo Avatar Sales Video deve ser tratado como capacidade de ativo/produto audiovisual com regras proprias de evidencia, etica, personagem e publicacao. Ele nao substitui o tipo principal do produto vendido.

## Princípios comuns dos consultores com IA

Os comentários, reclamações e artigos consolidados em `/pesquisas` reforçam que o consultor não
deve ser definido pelo chat nem pelo modelo. Seu produto é um **workflow vertical de decisão e
acompanhamento**. Os sinais são insumos de desenho, não prova de venda; receita só existe após
pagamento reconciliado do próprio produto.

Todo Consultor PWA ou WhatsApp deve seguir estes princípios:

- **momento concreto antes da persona:** declarar qual situação faz a pessoa procurar ajuda agora,
  o custo do erro ou do esforço e qual decisão precisa ser tomada;
- **microvalor observável:** entregar rapidamente uma interpretação, comparação, organização ou
  próxima ação que a pessoa consiga conferir; apenas explicar o tema ou repetir conteúdo gratuito
  não sustenta um produto pago;
- **ciclo de relacionamento:** operar `contexto → interpretação → recomendação → ação → feedback →
  memória revisada`, permitindo que um novo contato comece melhor que o anterior;
- **personalização autorizada:** perguntar o necessário e distinguir dado declarado, observado,
  confirmado e inferido. Atributo íntimo ou sensível não pode ser adivinhado a partir de foto,
  comportamento ou histórico;
- **controle proporcional ao risco:** pesquisar, organizar e recomendar podem ser automáticos;
  compra, pagamento, publicação, comunicação externa e outra ação de alto impacto exigem
  confirmação e caminho de interrupção, correção ou atendimento humano;
- **certeza do próximo passo:** a orientação deve dizer o que foi entendido, o que recomenda, em
  qual evidência/confiança se apoia, qual limitação existe e o que acontecerá se a pessoa avançar;
- **empatia sem personificação enganosa:** reconhecer de forma breve a intenção, o esforço ou a
  ansiedade da situação, sem afirmar sentimentos humanos, intimidade inexistente ou certeza que a
  evidência não oferece;
- **vantagem contra o gratuito:** cada produto concreto precisa declarar qual trabalho executa que
  ChatGPT, busca, planilha ou comparação manual não resolvem com esforço semelhante;
- **retenção por utilidade:** retorno, instalação e notificação só são solicitados depois de valor
  percebido e quando ajudarem a próxima missão, nunca apenas para aumentar presença ou disparos.

Base interna desta decisão:

- `pesquisas/ia-aplicada/2026-08-24-produtos-digitais-tendencias-consumo.md`: usuários pagam pela
  interpretação e pelo próximo passo, não pelo acesso ao chatbot;
- `pesquisas/ia-aplicada/2026-08-27-produtos-digitais-tendencias-consumo.md`: memória contextual,
  recorrência e orientação por objetivo são o ativo central do especialista vertical;
- `pesquisas/momentos-de-compra-b2c/2026-08-28-momentos-de-compra-b2c.md`: microvalor, estado
  operacional persistente, evidência auditável e vantagem sobre a alternativa gratuita;
- `pesquisas/neuromarketing/2026-08-26-0137-neuromarketing.md` e
  `pesquisas/neuromarketing/2026-08-27-0125-neuromarketing.md`: empatia, reversibilidade,
  permissão e personalização baseada no que a pessoa escolheu declarar;
- `pesquisas/neuromarketing/2026-08-29-0139-neuromarketing.md`: contexto de confiança antes de
  interagir no WhatsApp;
- `docs/pesquisa-profunda/pesquisa-pde-mobile-entrada-na-vida-do-cliente-brasileiro.md`: URL e
  microvalor antes de instalação ou cadastro pesado.

## Consultor PWA com IA — Turmalina

O `AI_PWA_CONSULTANT_PRODUCT` é um consultor pessoal mobile-first acessado por URL HTTPS e
instalável como PWA. Seu valor não é oferecer um chat genérico: é tornar uma capacidade sofisticada
de IA simples, visual, contínua e orientada ao trabalho concreto do cliente. A interface própria
permite organizar fotos, comparações, histórico, cartões de orientação e direitos de dados com mais
clareza que um mensageiro.

Fluxo mínimo:

```text
Link profundo abre a missão prometida
→ demonstração ou microvalor efêmero com a menor entrada possível
→ login ou vínculo seguro quando for necessário salvar, retomar ou acessar dado privado
→ consentimento contextual para uso de dados, memória e mídia
→ objetivo, contexto declarado e foto opcional
→ estado de processamento compreensível
→ microresultado, evidência, confiança e uma próxima ação
→ refinamento ou comparação
→ avaliação de utilidade
→ memória autorizada para contato futuro
→ convite de instalação somente após valor e com benefício explícito
→ retorno na etapa correta da missão
```

Base obrigatória de construção:

- PWA em React 18, responsiva e acessível, com manifest, service worker, HTTPS e fallback quando
  instalação, câmera ou recurso do dispositivo não estiver disponível;
- frontend consumindo somente o backend PDE; navegador nunca acessa Codex App Server, banco ou
  endpoint de outro módulo;
- backend PDE como fonte de identidade, acesso, consentimento, memória, pendência, auditoria,
  métricas, gate e resultado;
- worker Java usando o perfil de consultores do PDE Harness SDK e Codex App Server local por
  `stdio`, sem OpenAI API direta;
- imagens copiadas para workspace efêmero segregado após validação de tipo, tamanho e SHA-256;
  caminhos originais e conteúdo privado não podem aparecer em prompt, log ou outro cliente;
- memória durável no escopo `tenant + produto + cliente`, com fatos relevantes filtrados antes do
  ranking, procedência, confiança, validade, correção e esquecimento; thread apenas para contexto
  recente da conversa;
- prompt separado em parte do agente, parte da atividade e mensagem atual, todos versionados e
  auditáveis junto ao schema e ao prompt completo efetivamente executado;
- envelope do consultor exigindo microvalor operacional, personalização autorizada, incerteza
  explícita, uma próxima ação prioritária e controle proporcional ao risco;
- resposta funcional estruturada em mensagem, recomendação, justificativa, próxima pergunta,
  candidatos de memória e bloqueio com orientação e links seguros;
- eventos segregados por navegador, sistema operacional e modo `browser` ou `standalone/PWA`, com
  convite de instalação registrado somente depois de microvalor comprovado.

Entradas mínimas: cliente autenticado, objetivo atual, contexto necessário, consentimento e mídia
autorizada quando útil. Saídas mínimas: recomendação principal, motivo simples, próximo passo,
estado de bloqueio e oportunidade clara de refinamento. Um produto específico, como a Amora, deve
especializar identidade, método, limites e schema no worker, sem alterar o núcleo do SDK.

Métricas mínimas: entrada, microvalor, tempo até valor, abandono antes do valor e da identificação,
login, primeira mensagem, foto enviada, orientação entregue, utilidade, refinamento, próxima ação
aceita, convite de instalação após valor, instalação e uso posterior, retorno D1/D7/D30, compra ou
renovação reconciliada, custo, margem, erro, ajuda, reclamação, correção e exclusão. Eventos de QA
devem ser segregados e nunca contam como venda.

Use Turmalina quando uma experiência visual própria, histórico navegável, comparação ou interação
mais rica for parte do valor vendido. Não use para uma landing, formulário, chat web isolado ou
simples espelho do WhatsApp.

## Consultor WhatsApp com IA — Fluorita

O `AI_SANDBOX_CONVERSATIONAL_PRODUCT`, de nome operacional **Consultor WhatsApp com IA**, é um
produto conversacional em que o cliente entra pelo WhatsApp, faz uma solicitação ou continua uma
conversa anterior e recebe resposta personalizada com texto, imagem ou ambos. O valor central não é
"conversar com IA"; é receber atendimento útil, contextual e personalizado, com memória do
relacionamento e capacidade de transformar dados do próprio cliente em orientação, diagnóstico,
proposta, criativo, plano ou entrega aplicável. A evolução do nome preserva o código Fluorita e todo
produto histórico já vinculado.

Este tipo usa o conceito operacional do exemplo `/exemplos/aih6`: uma solicitacao entra pelo front/backend, o backend cria uma execucao isolada, o Codex App Server disponibiliza uma sandbox para o modelo trabalhar, o modelo usa ferramentas e contexto dentro dessa sandbox, devolve um resultado auditavel e a execucao e encerrada. A diferenca canonica e que, neste produto, a sandbox nao baixa um repositorio para gerar codigo; ela baixa ou recebe os dados de relacionamento daquele cliente, materiais autorizados e fontes complementares necessarias para produzir uma resposta comercial ou operacional personalizada.

O runtime canônico deste tipo é o PDE Harness SDK sobre o Codex App Server, conforme
`docs/canonical/pde-platform-canon.v1.md`. PDE novo baseado em agentes não pode chamar diretamente
a OpenAI API nem usar o OpenAI Agents SDK como runtime; deve acessar o App Server local ao worker
por `stdio` usando o PDE Harness SDK em Java 21, com sessão ChatGPT gerenciada pelo Codex, contratos
tipados e isolamento por cliente.
Indisponibilidade do App Server bloqueia a execução e nunca autoriza fallback silencioso para API.

Fluxo canonico inicial:

```text
Cliente envia mensagem no WhatsApp
→ provedor WhatsApp entrega evento ao backend
→ backend identifica cliente, conversa, produto e contexto autorizado
→ primeira resposta reafirma marca, origem, motivo, escopo e opções de parar ou falar com pessoa
→ cliente confirma o objetivo e as permissões desta interação
→ backend cria uma sandbox exclusiva para aquele cliente/interacao via Codex App Server
→ sandbox recebe historico de interacoes, dados permitidos e materiais auxiliares
→ modelo analisa, pesquisa quando permitido e produz microvalor operacional
→ resposta apresenta evidência/confiança, uma próxima ação e o que acontecerá depois
→ backend envia texto e/ou imagem pelo WhatsApp
→ backend registra entrada, contexto, permissões, resposta, feedback, custos, status e resultado
→ memória é revisada somente com fatos úteis e procedência explícita
→ sandbox e descartada
```

Caracteristicas obrigatorias:

- uma sandbox isolada por cliente/interacao relevante, sem reutilizar workspace entre clientes;
- historico do cliente carregado a partir de dados persistidos e autorizados, nunca por memoria solta do modelo;
- memoria de relacionamento persistida pelo backend no escopo `tenant + produto + cliente`, com
  revisao, procedencia, validade, correcao e exclusao auditaveis; a thread do Codex serve apenas como
  continuidade recente e nunca como unica memoria do cliente;
- vinculo de thread restrito ao escopo `tenant + produto + versao + cliente + conversa`; receber um
  `threadId` sem esse vinculo, com memoria de outro escopo ou com revisao regressiva deve bloquear a
  execucao antes de carregar o historico;
- recuperacao seletiva: cada contato recebe resumo e fatos relevantes para a missao atual, dentro de
  limite de contexto, em vez de copiar indiscriminadamente todo o historico do relacionamento;
- filtragem antes da relevancia: banco e indice de busca devem restringir primeiro o escopo exato
  `tenant + produto + cliente`; busca global seguida de filtro posterior e proibida porque pode
  colocar dados de outro relacionamento no conjunto candidato;
- toda interacao deve permanecer em trilha imutavel e idempotente antes de alimentar uma nova
  revisao de memoria. Correcao explicita atual do cliente prevalece sobre fato antigo ou inferido;
  inferencias permanecem rotuladas com procedencia, confianca e validade;
- a primeira resposta deve incluir contexto de confiança: marca, origem da conversa, motivo,
  capacidade do consultor, próximo passo e opções de encerrar ou pedir atendimento humano;
- personalização sensível usa somente dado declarado e autorizado. Quando faltar contexto, o
  consultor pergunta em vez de inferir corpo, saúde, finanças, identidade ou atributo íntimo;
- a resposta deve executar microtrabalho verificável, explicitar evidência e confiança, priorizar
  uma próxima ação e informar o que acontece depois; resposta genérica não conclui a missão;
- ações de alto impacto carregam envelope de permissão e confirmação; o consultor não compra, paga,
  publica, envia comunicação externa ou ultrapassa o escopo por conta própria;
- separacao clara entre dados do cliente, materiais de apoio, fontes externas e resposta final;
- registro auditavel da mensagem recebida, contexto entregue a sandbox, prompts/schemas quando houver, resposta enviada, midia gerada, custo, erro e status;
- resposta enviada pelo canal original do cliente, inicialmente WhatsApp, com suporte a texto e imagem quando o caso de uso exigir;
- encerramento e descarte da sandbox apos a execucao, preservando apenas os registros necessarios no banco;
- protecao de privacidade: dados de um cliente nunca podem aparecer na sandbox, resposta ou artefatos de outro cliente;
- identificadores de thread e vinculos de memoria nunca podem ser recebidos do WhatsApp, frontend
  ou outro canal publico; somente o backend os resolve pela conversa autenticada;
- direito de correcao e esquecimento: o backend deve invalidar memoria, vinculos e threads associados
  quando a politica ou solicitacao autorizada exigir, sem reaproveitar o dado removido em contato
  futuro;
- modelo economico com margem positiva considerando WhatsApp, IA, imagem, infraestrutura, armazenamento, suporte e recuperacao de falhas.

Usos recomendados:

- consultoria automatizada de entrada, com diagnostico personalizado e proximo passo pago;
- atendimento pos-lead para aumentar conversao de produtos digitais;
- entrega personalizada sob demanda, quando o valor depende do historico e do contexto do cliente;
- geracao de criativos, mensagens, planos, roteiros, imagens ou recomendacoes a partir de dados do proprio cliente;
- reativacao de leads e clientes com abordagem contextual, em vez de disparo generico.

Este tipo deve ser tratado como produto de alto potencial comercial porque combina canal de resposta direta, personalizacao real e reducao forte de esforco para o cliente. O risco principal e operacional: se a memoria estiver incompleta, se a sandbox misturar clientes, se a resposta nao for auditavel ou se o custo por atendimento superar a margem, o produto perde escalabilidade. Por isso, a primeira versao deve priorizar poucos casos de uso de alto valor percebido, resposta curta, custo controlado e metricas claras.

Metricas minimas:

- taxa de resposta do cliente no WhatsApp;
- contexto de confiança exibido e objetivo confirmado;
- microvalor alcançado e continuidade por três ou mais mensagens;
- tempo ate primeira resposta util;
- custo medio por atendimento;
- taxa de aceite da próxima ação, clique, agendamento, compra ou proximo passo;
- taxa de reabertura de conversa;
- satisfacao, reclamacao ou sinal negativo;
- correção, esquecimento, opt-out e intervenção humana;
- margem por conversa, por cliente e por oferta;
- recorrencia de uso quando o produto for vendido como assinatura ou acompanhamento.

Gatilhos de bloqueio:

- ausencia de identificacao segura do cliente;
- historico insuficiente para personalizacao prometida;
- risco de expor dado de outro cliente;
- solicitacao fora do escopo do produto vendido;
- necessidade de decisao humana, juridica, medica, financeira ou sensivel sem protocolo especifico;
- custo estimado acima da margem esperada;
- falha no registro auditavel da interacao.

Este tipo nao substitui low-ticket nem Produto IA tradicional. Ele deve ser escolhido quando o canal conversacional e a memoria do relacionamento aumentam a conversao ou o valor percebido mais do que uma pagina, formulario, entrega estatica ou ferramenta self-service.

## Area de membros externa

Area de membros externa e um produto digital em que a venda, pagamento ou assinatura podem acontecer em plataforma externa, como Kiwify, enquanto o Marketing Hub ou sistema associado controla acesso, login, conteudo, progresso, eventos de compra e status de assinatura.

Este tipo serve para produtos que nao cabem bem como simples arquivo entregue apos checkout.

Caracteristicas obrigatorias:

- compra aprovada libera acesso, nunca promessa sem validacao de pagamento;
- eventos de venda, reembolso, chargeback, cancelamento e renovacao devem ser recebidos por webhook ou reconciliados por API;
- acesso precisa ser idempotente, auditavel e reversivel;
- usuario, produto, matricula/acesso e eventos comerciais devem ficar rastreados;
- se houver assinatura, o produto deve tratar atraso, cancelamento, renovacao e expiracao;
- o conteudo protegido deve ser coerente com a oferta vendida.

Usos recomendados:

- curso, comunidade, biblioteca, assinatura, clube, area de alunos ou produto com atualizacoes;
- produto com multiplos modulos, aulas, downloads ou progresso;
- entrega que precisa de controle de acesso depois da compra;
- produto vendido por checkout externo com area propria de consumo.

Este tipo pode conter low-tickets, Produto IA ou experiencias educacionais, mas sua caracteristica principal e o controle de acesso e consumo pos-compra.

Metricas minimas:

- compra aprovada;
- liberacao de acesso;
- primeiro acesso;
- consumo de conteudo;
- renovacao, cancelamento, reembolso e chargeback;
- tickets de suporte;
- margem por aluno/assinante.

## Experiencia educacional interativa com IA

Experiencia educacional interativa com IA e um produto em que o usuario aprende praticando em cenarios, missoes, personagens, decisoes, consequencias e feedback. O valor central nao e assistir aulas; e viver uma situacao simulada, tomar decisoes e melhorar com avaliacao.

Exemplos:

- treinamento de vendas com cliente simulado;
- atendimento a cliente insatisfeito;
- lideranca e resolucao de conflitos;
- marketing com campanhas ficticias e analise de resultado;
- programacao ou operacao em ambiente simulado;
- empreendedorismo com decisoes e consequencias.

Caracteristicas obrigatorias:

- possui experiencia, missoes, cenarios, personagens, decisoes, feedback e progresso;
- IA pode atuar como personagem, tutor, avaliador ou narrador;
- compra/acesso deve ser controlado por backend ou area de membros;
- historico de interacoes, progresso, notas e feedbacks deve ser persistido;
- promessa deve ser ligada a pratica e evolucao de habilidade, nao a resultado garantido;
- criterios de avaliacao devem ser claros, auditaveis e coerentes com o conteudo vendido.

Usos recomendados:

- quando o cliente precisa treinar comportamento, julgamento, comunicacao ou tomada de decisao;
- quando a pratica simulada aumenta mais valor percebido do que aula passiva;
- quando a recorrencia ou assinatura pode ser sustentada por novas missoes e cenarios.

Este tipo pode usar `AI_PRODUCT` internamente, mas deve ser classificado separadamente quando a experiencia educacional completa for o produto vendido.

## Decisao entre tipos

Use low-ticket quando o problema pode ser resolvido por um pacote digital estatico ou semi-estatico, barato, rapido de produzir e vendavel por pagina curta.

Use Produto IA quando o valor principal depende de transformar uma entrada especifica do usuario em uma saida personalizada, com reducao forte de esforco e experiencia simples.

Use Consultor WhatsApp com IA quando o valor principal depende de conversa, memória individual,
contexto acumulado e resposta personalizada no canal que o cliente já usa, com o menor atrito de
entrada possível.

Use Consultor PWA com IA quando o valor depende também de interface visual própria, comparação,
histórico navegável, instalação opcional, controle de dados e uma jornada self-service mais rica.

Use area de membros externa quando a entrega precisa de acesso protegido, progresso, recorrencia, assinatura, biblioteca, comunidade ou controle pos-compra.

Use experiencia educacional interativa com IA quando o produto vendido for pratica simulada com missoes, personagens, decisoes, consequencias e feedback.

Quando houver dúvida, comece por low-ticket genérico para validar dor/oferta com menor custo.
Evolua para Produto IA quando a personalização aumentar claramente a percepção de valor e a margem
continuar viável. Entre os consultores, prefira WhatsApp para provar conversa e recorrência com baixo
atrito; adote PWA quando a experiência visual própria for parte mensurável da entrega. Evolua para
área de membros ou experiência educacional quando a venda exigir consumo recorrente, progresso ou
treinamento mais profundo.


### Entrega visual paga reutilizável — 2026-10-21

`PDE_PAID_VISUAL_V1` materializa `AI_PERSONALIZED_PAID_DELIVERY` sem reutilizar a autorização de uma preparação privada. A versão publicada mantém `paidVisualDelivery` com `commercialPlanId`, `model`, `maxGenerationUsd`, `accessDays: 7` e `maxRegenerations: 1`; o teto por geração é entrada da homologação econômica, nunca um valor escolhido no navegador. A compra deve corresponder ao produto, experimento, versão, preço e moeda da oferta; novos direitos exigem experimento RUNNING, slot ACTIVE e validação OK. Callback antigo aprovado não reverte reembolso.

O backend principal persiste o pedido e os vínculos das duas tentativas. A cliente recebe acesso no e-mail confirmado, informa ocasião e peças depois da compra e recupera a mesma imagem sem inferência adicional. O prazo termina em sete dias ou na ocasião informada, o que vier primeiro. A regeneração é explícita, única e só sucede entrega concluída. Resultado inválido, custo desconhecido ou interrupção preservam auditoria e não geram retentativa paga automática. A fila/executor visual existentes mantêm request, resposta e estimativa por tentativa; custos de entrega CUSTOMER não entram como preparação AGENT_VALIDATION. Sem reconciliação, o custo não é tratado como zero.

A superfície `paid-visual.html?experiment=<id>` preserva a raiz privada e não exibe checkout antes das liberações. Esta capacidade técnica não equivale a publicação comercial ou parecer independente. [Contrato HTTP](../swagger/pde-paid-visual-v1-swagger.yaml) e [matriz local](../homologacao/alcyone-entrega-paga-v1.md).

## Turmalina na cadeia — decisão de 21/11/2026

A base `consultant-pwa-v2` já cadastrada é a fonte de requisitos do Processo 3 tipado;
não duplicar seus textos em uma categoria nova. `TURMALINA_VALUE_DELIVERY_V1` fixa essa base e a
Big Idea do produto no contexto, exige histórias/estados de tela, critérios executáveis e provas
por critério. Reutilização requer origem; adiamento torna a entrega um recorte, sem afirmar produto
completo. O contrato detalhado está em `cadeia-produtos-pde-canon.v1.md`. Histórico, outros tipos,
ofertas, direitos e autorizações não são alterados retroativamente.

## Produto físico concebido por IA e fabricado sob demanda — Jaspe v1

Solicitação de 21/11/2026: pesquisar concepção por IA e fabricação terceirizada, comparar ao menos
10 ideias, reduzir a três e selecionar uma aplicação. A pesquisa e as alternativas estão em
[`ia-concepcao-fabricacao-2026-11-21.md`](../pesquisas/ia-concepcao-fabricacao-2026-11-21.md).

Código novo: `AI_DESIGNED_MANUFACTURED_PRODUCT`; mineral exclusivo **Jaspe**. O cadastro inicial é
`PROPOSED`, sem reclassificar produtos existentes, abrir ciclo, vincular experimentos ou mudar a cadeia.
A base reproduzível está em `config/product-types/ai-designed-manufactured-product-v1.json` e deve
ser cadastrada pelo formulário existente `/product-types`. Não usar seed que ative fabricação.

A fronteira é a **entrega física personalizada**: concepção, arquivo fabricável, fornecedor, prova,
cotação, pagamento, fabricação, rastreio, perdas e suporte. Trata-se de uma extensão explícita do
catálogo para entrega híbrida; os tipos digitais existentes mantêm seus contratos. Uma venda apenas
de arquivo/estampa continua Safira ou Quartzo conforme o mecanismo, sem criar categoria por tecnologia.

Primeira aplicação proposta: coleções de identidade local para pequenas hospedagens. Começar por
impressão plana coordenada (três artes e cartão); tecidos, embalagem, CAD e bens regulados não estão
incluídos na homologação v1. Viabilidade do fornecedor e exemplos estrangeiros não comprovam demanda,
baixa saturação ou contribuição do novo produto. Preços/custos de cenários permanecem hipóteses.

A base `pde-platform/pde-harness-sdk`, pacote `harness.v1.manufacturing`, oferece prompt/schema de
concepção e preflight de bytes PNG/JPEG. Reutiliza segregação e validador do harness central, não
acessa banco, não chama fornecedores, não cria pedidos e não decide avanço. O resultado técnico
inclui escopo, hash, ficha/SKU, dimensões, resolução e motivos; `productionAuthorized()` é sempre
falso. O worker que adotar a biblioteca deverá persistir resultados/auditoria pelos contratos do
backend. O catálogo completo não demonstra que esse executor existe ou que a produção foi homologada.

O backend recebe ficha real/versionada do fabricante; o modelo não escolhe resolução universal,
material imaginário ou custo zero. Brief, artefato e revisão pertencem ao mesmo tenant, produto,
cliente e versão. Somente catálogo confiável limita os SKUs. Concepção é `CONCEPT_ONLY`; não pode
conter aprovação, preço inventado, arquivo inexistente ou pedido como se fossem fatos.

Antes de ativar comercialmente um produto, comprovar integração de catálogo/cotação/pedido/status,
idempotência/reconciliação, prova física, direitos, oferta, custos integrais, revisões independentes,
compra/entrega e autorizações. Antes do mercado, fontes públicas, agentes e testes determinísticos;
no mercado, comportamento voluntário com compras líquidas e contribuição. Nenhum recrutamento.
Não estabelecer nova margem mínima pelo usuário nem usar exemplos como orçamento aprovado.

A aquisição segue a política vigente da cadeia; não criar exceção de mídia ou contato direto.
Argos pesquisa; Atena define oferta; Plutus avalia economia; Dédalo constrói; Íris comunica a prova;
Psique e Têmis revisam separadamente; Hermes opera somente aquisição autorizada.

Melhoria reutilizável: concepção e mockup não equivalem a arquivo fabricável. O preflight verifica
bytes e contexto antes de permitir seguir à revisão técnica; sua suíte cobre falhas e outro
produto/cliente, mantendo consultores anteriores. Resultado técnico não prova fidelidade da cor
impressa, estética, acabamento ou vendas. O registro de homologação descreve testes e limitações.

### Ecossistemas de parceiros

O cadastro administrativo em `/partners` identifica parceiros potenciais por nome, serviços e contato. Um tipo em avaliação, como Jaspe, pode reunir candidatos antes do primeiro produto. Cada produto monta seu próprio ecossistema, com atribuição explícita de fabricação, entrega ou ambas. A ficha pode atender vários produtos e cada um conserva sua função quando outro vínculo é alterado ou removido.

Para consultar um ecossistema, o backend expõe as fichas vinculadas e suas funções por escopo e ID estável. Uma ficha é fonte de planejamento; homologação de SKU, cotação, margem e autorização de produção continuam exigindo suas próprias evidências. [Contrato do diretório](../swagger/partner-directory-swagger.yaml).
