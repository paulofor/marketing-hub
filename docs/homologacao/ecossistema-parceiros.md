# Cadastro de parceiros e ecossistemas de produto

Na solicitação 4085, Jaspe estava em avaliação no catálogo do Marketing Hub e ainda não tinha produtos vinculados. O blueprint citava fabricantes candidatos, mas a plataforma não tinha uma relação consultável entre cada parceiro, sua função e o tipo ou produto atendido.

Manter nomes na descrição do tipo teria o menor custo imediato, mas repetiria contatos e impediria consultar as responsabilidades por produto. Um cadastro exclusivo de Jaspe resolveria o primeiro caso e exigiria outro cadastro para a próxima família. O diretório compartilhado aproveita as identidades do catálogo existente e permite preparar o ecossistema de um tipo proposto e montar equipes específicas para produtos.

## Matriz local de aceite

| Percurso | Resultado verificável |
| --- | --- |
| Cadastro | Registrar nome, serviço e referência de contato, editar e consultar após recarregar a página. Rejeitar nome vazio, nome duplicado e serviço ausente. |
| Organização | Associar fabricação e entrega ao tipo Jaspe antes de existir um produto desse tipo. Permitir as duas funções para o mesmo parceiro. |
| Reutilização | Associar um parceiro a dois produtos com responsabilidades diferentes. Editar ou retirar um vínculo preserva o diretório, o tipo e os demais produtos, inclusive quando os IDs de produto e tipo coincidem. |
| Falhas e recuperação | Destino/parceiro inexistente e função inválida recebem erro HTTP. Repetir a gravação de um vínculo depois de perder a confirmação produz apenas um registro. A tela mantém o erro e permite retomar. |
| Integração e observabilidade | Aplicar o changelog em MySQL 5.7, passar por controller e serviço reais, conferir releitura e mensagens da API. Tela acessível pelo menu, pelo tipo e pelo produto. |
| Dispositivos e métricas | Testar em Chromium desktop e celular emulado. Usar banco e parceiros sintéticos isolados. Não há chamada a IA, cotação, fabricação ou transporte nesse percurso. |

O contrato de concepção de Dédalo já exige SKUs de uma fonte confiável. O novo contrato de consulta identifica candidatos e suas responsabilidades; cadastrar ou vincular um parceiro não fornece ficha de SKU, homologação ou autorização de fabricar. O teste preventivo verifica o isolamento e o replay sem alterar os direitos dos agentes. O efeito em custo por entrega e contribuição só poderá ser medido quando houver operações reais conciliadas.

## Reprodução

1. Com Java 21 e Node 20, instalar o frontend pelo lockfile com `npm ci --prefix frontend`.
2. Subir o MySQL exclusivo com `docker compose -p <projeto-de-teste> -f infra/testing/partner-ecosystems/compose.yaml up -d --wait`.
3. Gerar a aplicação de teste com `mvn -f backend/ads-service/pom.xml -Dtest=PartnerDirectoryTest test dependency:build-classpath -Dmdep.outputFile=target/partner-test.classpath`. Dentro de `backend/ads-service`, iniciar `java -cp "target/test-classes:target/classes:$(cat target/partner-test.classpath)" com.marketinghub.partner.PartnerLocalApplication`. Quando a engine Docker estiver no host dedicado da sandbox, definir `PARTNER_TEST_DB_HOST=sandbox-docker`.
4. Em outro terminal, gerar o bundle com `VITE_API_URL=http://127.0.0.1:18344 npm --prefix frontend run build` e servi-lo com `npm --prefix frontend run preview -- --host 127.0.0.1 --port 18344 --strictPort`.
5. Na raiz, executar `NODE_PATH=./frontend/node_modules node --test --test-reporter=tap infra/testing/partner-ecosystems/test-flow.cjs` com Chromium local. A homologação usa as fichas e os vínculos reais do módulo; apenas catálogos auxiliares e notificações da shell recebem fixtures.
6. Encerrar os dois processos locais e o projeto Compose isolado com `docker compose -p <projeto-de-teste> -f infra/testing/partner-ecosystems/compose.yaml down --volumes --remove-orphans`.

## Candidatos iniciais de Jaspe

A pesquisa do tipo já identificou impressão plana e uma possível expansão têxtil. As fichas iniciais usam as páginas institucionais como referência de contato. Preço, SKU, região atendida e prazo para cada pedido precisam de confirmação específica.

| Candidato | Aplicação a examinar | Fonte |
| --- | --- | --- |
| Prodigi | Impressão sob demanda e envio de arte de parede e papelaria | [Catálogo e rede de produção](https://www.prodigi.com/) |
| Gelato | Produção e entrega de impressos por rede de parceiros | [Impressão sob demanda](https://www.gelato.com/print-on-demand) |
| Contrado | Fabricação de têxteis e itens personalizados de hotelaria | [Linha de hospitalidade](https://www.contrado.com/custom-hospitality-supplies) |

## Resultado local em 03/12/2026

- O Spring aplicou os três changesets do módulo em MySQL 5.7. O teste funcional TAP passou em Chromium desktop e Pixel 7 emulado. As chamadas do cadastro cruzaram a API real e foram relidas após persistência.
- A recuperação após confirmação perdida produziu um único vínculo. Dois cadastros concorrentes do mesmo nome produziram uma ficha e um conflito HTTP 409. A remoção preservou o parceiro no diretório e as funções dos demais destinos.
- Passaram 21 testes de backend (cadastro e regressões do catálogo), 20 da interface (menu, produtos e tipos) e 30 do harness Jaspe (concepção e preflight). TypeScript e build do frontend passaram. As simulações não alimentaram dados de vendas.
- As 92 verificações de arquitetura passaram sem alteração nas regras. O Liquibase validou o master completo no banco isolado e o OpenAPI teve as referências internas conferidas.
