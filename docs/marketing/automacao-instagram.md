# Automação no Instagram

> STATUS: PROPOSTA
>
> FONTE CANÔNICA: [Social Media Worker](../canonical/social-media-worker-canon.v1.md) e [governança do sistema](../canonical/system-governance-canon.v3.md)
>
> ÚLTIMA VALIDAÇÃO: 2026-12-13 (documentação pública da Meta)

Para começar com um perfil de produto, prepare o conteúdo em lote e agende as peças aprovadas no Meta Business Suite. Uma integração com o Marketing Hub faz sentido quando a operação precisa de uma fila própria, de várias contas ou de cruzar a distribuição com dados de vendas.

## O que dá para automatizar

| Tarefa | Como funciona |
| --- | --- |
| **Preparar o perfil** | Gerar opções de nome e `@`, bio, foto de perfil, capas de destaques e pautas iniciais. A disponibilidade do `@` é confirmada no Instagram. O responsável abre a conta, faz a verificação solicitada e escolhe a modalidade profissional, empresa ou criador. A API oficial opera sobre contas existentes. [Referência de contas](https://developers.facebook.com/documentation/instagram-platform/instagram-graph-api/reference/ig-user) |
| **Produzir conteúdo** | Gerar arte, roteiro, legenda e texto alternativo em lote. Na revisão, conferir as afirmações sobre o produto, os direitos de uso dos materiais e o destino do CTA. |
| **Agendar e publicar** | O planejador do Meta Business Suite agenda posts, Reels e Stories. Uma integração própria pode usar a API para publicar imagens, Reels, carrosséis e Stories compatíveis com a conta e o formato. A API de publicação de Stories tem restrições, como figurinhas de link e de enquete. [Planejador da Meta](https://business.secure.facebook.com/business/learn/video/meta-business-suite-tips?locale=pt_BR) · [Publicação pela API](https://developers.facebook.com/documentation/instagram-platform/content-publishing) · [Restrições por formato](https://developers.facebook.com/documentation/instagram-platform/instagram-graph-api/reference/ig-user/media#creating) |
| **Atender e moderar** | A caixa de entrada da Meta permite automatizar saudações, mensagens de ausência e respostas a perguntas frequentes. Um conector com as permissões adequadas também pode receber e responder mensagens e moderar comentários. Um exemplo é enviar o link da demonstração quando alguém pedir no Direct e encaminhar dúvidas comerciais para atendimento humano. [Caixa de entrada da Meta](https://en-gb.facebook.com/business/learn/lessons/meta-business-suite-inbox-insights?locale=en_GB) · [Plataforma do Instagram](https://developers.facebook.com/documentation/instagram-platform) |
| **Medir desempenho** | Coletar métricas disponíveis no Insights, como alcance, visualizações e interações. Na jornada do produto, medir sessões, checkouts e vendas reconciliadas usando links rastreáveis onde o formato permitir. Alcance e engajamento ajudam a escolher pautas. Venda e contribuição sustentam a decisão comercial. [Insights da Meta](https://business.secure.facebook.com/business/learn/video/meta-business-suite-tips?locale=pt_BR) |

## Primeiro ciclo sugerido

1. Escolher um produto, o público, o problema que será demonstrado e o destino do CTA, como uma demonstração ou página de oferta.
2. Preparar seis peças, por exemplo, duas sobre o problema, duas demonstrações curtas, uma sobre uma objeção frequente e uma com convite à ação.
3. Revisar e aprovar as peças, conferir a conta e os links e agendar o lote no Meta Business Suite.
4. Conferir quais peças foram publicadas e comparar os resultados por tema e formato. Registrar visualizações e interações, avanço na jornada e vendas atribuídas quando houver evidência.

## Caminho de integração no Marketing Hub

O [fluxo de distribuição orgânica](distribuicao-organica-videos.md) documenta uma fila por produto e o YouTube como primeiro canal. Para adicionar Instagram, a proposta é reaproveitar o plano de conteúdo, a aprovação, a fila e o acompanhamento pelo `social-media-worker`, com um executor próprio para o canal.

- **Conexão da conta.** Avaliar o Login Unificado, recomendado pela Meta para novas integrações. Ele usa um portfólio empresarial, dispensa uma Página do Facebook e exige autorização dos ativos e permissões solicitados. Conferir a elegibilidade da conta e o nível de acesso necessário antes da implementação. [Login Unificado da Meta](https://developers.facebook.com/documentation/instagram-platform/instagram-api-with-unified-login)
- **Publicação.** Começar por um formato em uma conta profissional autorizada. Preservar o gate humano da pauta e a ação de enfileiramento. Registrar conta, produto, peça, horário programado, status, identificador e URL da publicação quando disponíveis.
- **Recuperação.** Validar arquivo, formato e permissão antes de enviar. Em falha com resultado incerto, consultar o estado na Meta antes de repetir para evitar duplicatas. Mostrar uma ação de recuperação quando a autorização expirar ou o formato for recusado.
- **Homologação.** Validar a fila, a aprovação e o caminho de erro com dados de teste. Confirmar separadamente a publicação controlada, a URL externa e a chegada das métricas. Liberar outros formatos e contas conforme os resultados observados.

A validação registrada neste guia cobre as capacidades documentadas pela Meta. Conexão, publicação e coleta de métricas do Instagram pelo Marketing Hub ficam pendentes de implementação e homologação.
