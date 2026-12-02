# Enquadramento cinematográfico: rótulo automático não é verificação final

## Evidência encontrada
Ledo e Brudy (Autodesk Research), relatório técnico de 30/11/2026, listado em 02/12: https://arxiv.org/html/2612.00116v1 (seções 3, 4 e 5.6). Comparação de 24 modelos visuais de linguagem com sete categorias de enquadramento em 990 fotogramas ShotDeck.

## Resultados observados
A melhor configuração testada concordou exatamente com 698/990 rótulos de referência (70,5%); aceitando categorias vizinhas, atingiu 96,8%. Inverter a ordem das opções alterou até 34,3% das classificações nos dois modelos examinados nesse teste. Em Qwen 3 VL 32B, a mudança de instrução alterou 606 respostas apesar de a concordância passar apenas de 50,6% para 51,2%.

## Hipótese interpretativa
A ambiguidade sobre o sujeito principal e as fronteiras entre categorias pode contribuir para divergências; os mecanismos não foram isolados. Consistência de respostas não implica correção.

## Aplicação possível
Apolo pode registrar sujeito pretendido, referência visual e faixa aceitável de enquadramento; Têmis pode encaminhar divergências para revisão humana, preservando modelo, instrução e fotograma de evidência. Comparar revisão convencional e revisão assistida em peças com anotação humana independente, medindo falsos aceites, retrabalho e tempo.

## Limites
Rótulos de referência sem validação sistemática por cinematógrafos, seleção da melhor configuração no próprio conjunto, imagens estáticas de uma biblioteca e condições de inferência desiguais. Não houve teste de geração de vídeo, experiência humana ou vendas. Nenhum resultado comercial foi observado.
