# Lyris — planejamento espacial e memória 3D para vídeo longo

Revisão: 2026-11-28.

## Achado
NVIDIA e University of Pennsylvania: preprint de 23/11/2026, revisão de 24/11. Demonstra trajetórias de mais de três minutos e 50 metros a partir de uma foto; autores relatam erro de câmera 3,8 vezes menor e melhora média de 22% na consistência ao revisitar locais, em quatro conjuntos de dados.

## Mecanismo
Um VLM planeja caixas 3D rotuladas para regiões ainda não observadas; uma nuvem de pontos persistente guarda regiões já vistas. Renderizações de layout e memória, além de referências de aparência, condicionam o gerador. O experimento principal usa MiniMax H3 adaptado e há variante treinada com Cosmos3 Nano.

## Aplicação
Pré-visualização cinematográfica, cenários recorrentes, tours virtuais sintéticos e publicidade com cenários controláveis. Não representa reconstrução fiel de ambientes reais não fotografados.

## Evidência
Preprint e demonstrações oficiais; resultados dos autores, sem reprodução independente. Avaliação em trajetórias de ida e volta com até cerca de um minuto, distinta da duração máxima demonstrada.

## Hipótese
Comparar um pipeline com layout 3D persistente e referências de aparência contra geração por imagens de referência apenas, medindo consistência de objetos, erro de câmera e custo por cena aprovada.

## Riscos e limites
Geometria estimada pode acumular erros; regiões invisíveis são inventadas; treinamento em cenas estáticas; caixas não especificam forma fina; uso em documentários exige transparência.

Pesquisa limitada: página e artigo disponíveis, sem código, pesos adaptados, API ou preço comercial confirmados. Não é interativo; resolução experimental 832 x 480. O artigo CC BY 4.0 não equivale a licença de implementação.

## Fontes
- https://arxiv.org/abs/2611.31239
- https://arxiv.org/html/2611.31239v2
- https://research.nvidia.com/labs/sil/projects/lyris/
