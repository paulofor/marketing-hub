# Radar de IA para vídeo — 28/11/2026

Dois avanços científicos relevantes, não registrados nas rodadas anteriores. A repercussão em 28/11 não é a data original dos artigos. Não foi confirmado lançamento generalista comercial novo de magnitude semelhante nesta rodada.

## Lyris — planejamento espacial e memória 3D para vídeo longo

NVIDIA e University of Pennsylvania: preprint de 23/11/2026, revisão de 24/11. Demonstra trajetórias de mais de três minutos e 50 metros a partir de uma foto; autores relatam erro de câmera 3,8 vezes menor e melhora média de 22% na consistência ao revisitar locais, em quatro conjuntos de dados.

Um VLM planeja caixas 3D rotuladas para regiões ainda não observadas; uma nuvem de pontos persistente guarda regiões já vistas. Renderizações de layout e memória, além de referências de aparência, condicionam o gerador. O experimento principal usa MiniMax H3 adaptado e há variante treinada com Cosmos3 Nano.

**Status:** Pesquisa limitada: página e artigo disponíveis, sem código, pesos adaptados, API ou preço comercial confirmados. Não é interativo; resolução experimental 832 x 480. O artigo CC BY 4.0 não equivale a licença de implementação.

**Evidência:** Preprint e demonstrações oficiais; resultados dos autores, sem reprodução independente. Avaliação em trajetórias de ida e volta com até cerca de um minuto, distinta da duração máxima demonstrada.

**Aplicação:** Pré-visualização cinematográfica, cenários recorrentes, tours virtuais sintéticos e publicidade com cenários controláveis. Não representa reconstrução fiel de ambientes reais não fotografados.

**Hipótese:** Comparar um pipeline com layout 3D persistente e referências de aparência contra geração por imagens de referência apenas, medindo consistência de objetos, erro de câmera e custo por cena aprovada.

**Riscos:** Geometria estimada pode acumular erros; regiões invisíveis são inventadas; treinamento em cenas estáticas; caixas não especificam forma fina; uso em documentários exige transparência.

Fontes:
- https://arxiv.org/abs/2611.31239
- https://arxiv.org/html/2611.31239v2
- https://research.nvidia.com/labs/sil/projects/lyris/

## ShowNow — geração de futuros alternativos para vídeo interativo

National University of Singapore: preprint em 25/11/2026, código e pesos confirmados em 28/11. No ViZDoom, a latência mediana da interação à exibição caiu de 620 para 208 ms frente à implementação SolarWM-FT; em teste com políticas equivalentes, ticks vazios de reinício caíram de 1,56% para 0,09%.

Durante a exibição do trecho atual, o modelo prepara até oito continuações de ações discretas, reutilizando histórico de atenção. A ação seleciona uma ramificação; apenas ela é incorporada ao histórico e decodificada. O processo se repete em blocos de quatro quadros.

**Status:** Código e pesos de inferência 5B BF16 (~10 GB) Apache 2.0; exemplos BSD-3-Clause e dependências sob licenças próprias. H100 80 GB recomendada; 33B não incluído. Sem API comercial oficial confirmada; áudio nativo não documentado.

**Evidência:** Preprint, código e pesos públicos; benchmark dos autores em ambiente de jogo. Uma H100 gera 864 x 480 a 16 fps com oito futuros preparados.

**Aplicação:** Pesquisa de vídeo interativo, narrativas ramificadas e experiências de demonstração de produtos com escolhas discretas, mediante adaptação e validação para outro domínio.

**Hipótese:** Prototipar uma narrativa de escolhas discretas e medir latência P50/P95, continuidade visual, descarte de candidatos e custo de GPU, comparando pré-geração com geração reativa.

**Riscos:** Generalização para cenas reais e comandos livres não demonstrada; consistência cai em trajetórias longas; custo de alternativas descartadas e licenças de dependências devem ser considerados.

Fontes:
- https://arxiv.org/abs/2611.34693
- https://arxiv.org/html/2611.34693v1
- https://github.com/showlab/ShowNow
- https://huggingface.co/songyiren/ShowNow-5B-8F

## Comparação
Lyris (EUA) prioriza persistência espacial e direção de câmera offline; ShowNow (Singapura, baseado em tecnologia Wan chinesa) prioriza latência e escolhas discretas, com execução própria. Não são substitutos comprovados de geradores comerciais generalistas, nem seus benchmarks são diretamente comparáveis. Para o Marketing Hub, priorizar memória de cenas e avaliação de continuidade; tratar antecipação de alternativas como hipótese para experiências interativas. Não houve teste próprio nem contratação de infraestrutura.
