# ShowNow — geração de futuros alternativos para vídeo interativo

Revisão: 2026-11-28.

## Achado
National University of Singapore: preprint em 25/11/2026, código e pesos confirmados em 28/11. No ViZDoom, a latência mediana da interação à exibição caiu de 620 para 208 ms frente à implementação SolarWM-FT; em teste com políticas equivalentes, ticks vazios de reinício caíram de 1,56% para 0,09%.

## Mecanismo
Durante a exibição do trecho atual, o modelo prepara até oito continuações de ações discretas, reutilizando histórico de atenção. A ação seleciona uma ramificação; apenas ela é incorporada ao histórico e decodificada. O processo se repete em blocos de quatro quadros.

## Aplicação
Pesquisa de vídeo interativo, narrativas ramificadas e experiências de demonstração de produtos com escolhas discretas, mediante adaptação e validação para outro domínio.

## Evidência
Preprint, código e pesos públicos; benchmark dos autores em ambiente de jogo. Uma H100 gera 864 x 480 a 16 fps com oito futuros preparados.

## Hipótese
Prototipar uma narrativa de escolhas discretas e medir latência P50/P95, continuidade visual, descarte de candidatos e custo de GPU, comparando pré-geração com geração reativa.

## Riscos e limites
Generalização para cenas reais e comandos livres não demonstrada; consistência cai em trajetórias longas; custo de alternativas descartadas e licenças de dependências devem ser considerados.

Código e pesos de inferência 5B BF16 (~10 GB) Apache 2.0; exemplos BSD-3-Clause e dependências sob licenças próprias. H100 80 GB recomendada; 33B não incluído. Sem API comercial oficial confirmada; áudio nativo não documentado.

## Fontes
- https://arxiv.org/abs/2611.34693
- https://arxiv.org/html/2611.34693v1
- https://github.com/showlab/ShowNow
- https://huggingface.co/songyiren/ShowNow-5B-8F
