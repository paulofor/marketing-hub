# Homologação do radar de Argos

O teste usa os módulos reais de Argos, a API Spring, MySQL 5.7 com o changelog da aplicação e o bundle administrativo em Chromium. A permissão PLAY, os feeds, as demais páginas da API e o envio final do formulário usam fixtures locais. Nenhuma inferência, compra ou publicação comercial participa da homologação.

Na raiz do repositório, com Java 21, Maven, Node 20 e Chromium:

1. Instale com `npm ci --prefix frontend` e `npm ci --prefix product-discovery-worker`.
2. Suba `infra/testing/argos-trends/compose.yaml` com o projeto Compose exclusivo da sandbox.
3. Execute `mvn -B -f backend/ads-service/pom.xml -Dtest=TrendRadarServiceTest test dependency:build-classpath -Dmdep.outputFile=target/trend-test.classpath`.
4. Execute `VITE_API_URL=http://127.0.0.1:18483 npm --prefix frontend run build`.
5. Execute `node --test --test-reporter=tap infra/testing/argos-trends/test-flow.cjs`, com `NODE_PATH` apontando para a instalação de Playwright. Para a engine Docker da sandbox, exporte `TREND_TEST_DB_HOST=sandbox-docker`. O padrão é loopback.
6. Encerre o projeto Compose exclusivo com `down --volumes --remove-orphans`.

A matriz cobre STOP, tema novo sem lista prévia, termo acompanhado, datas e procedência, duplicidade, reinício, fonte vazia, falha parcial, histórico, leitura desktop/celular e transporte da fonte até a pesquisa. Os testes do executor complementam com perda de callback, outro termo configurado e XML inválido.
