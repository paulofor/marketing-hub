# Radar de IA para vídeo — 04/12/2026

## SparkStreamer — geração audiovisual incremental e inferência local

A Alibaba publicou em 04/12 código e pesos de adaptação H3; 20 s de vídeo em 96,62 s em quatro RTX 5090, contra 2250 s no H3 original.

Destilação para quatro passos, atenção esparsa, quantização MXFP8 e geração causal em blocos de 0,7 s, com integração vLLM-Omni.

Execução em uma RTX 5090 demonstrada (6,6 s em 126,7 s), mas transformer merged necessário não foi publicado. Não é tempo real.

Pesos sujeitos à licença comunitária MiniMax H3, com restrições territoriais e comerciais; não confundir código Apache com licença dos pesos.

Aplicação: Explorar infraestrutura própria de geração audiovisual e mensurar custo por clipe aprovado.

Fontes: https://arxiv.org/abs/2612.04263 ; https://github.com/AlibabaResearch/SparkDiffusion/blob/main/sparkstreamer/README.md ; https://huggingface.co/alibabagroup/SparkStreamer-H3-33B-158F-4Step-FP8 ; https://huggingface.co/MiniMaxAI/MiniMax-H3/blob/main/LICENSE

## ABot-World 0.5 — causalidade física em vídeos interativos

Relatório técnico divulgado em 04/12: treinamento de 150 mil a 1,2 milhão de exemplos elevou índice físico Iris de 32,43 para 68,07 e Halo de 41,50 para 84,32.

PhysTracer seleciona cadeias causais; EventAlign associa eventos localizados ao tempo; falhas de rollouts orientam novos dados; memória e controle interativo.

Iris 5B sem áudio, 1280x704 a cerca de 21 fps em RTX 5090; Halo 30B com som a 24 fps em 720p usa quatro B200. Modelos lançados em novembro, novidade é relatório.

Não tratar como simulador físico validado. Iris tem Apache 2.0 com avisos de terceiros; Halo é hospedado, sem pesos públicos confirmados.

Aplicação: Prototipar demonstrações interativas de produtos e narrativas cujas ações alteram estados persistentes.

Fontes: https://arxiv.org/abs/2612.05986 ; https://amap-cvlab.github.io/ABot-World/ ; https://github.com/amap-cvlab/ABot-World ; https://huggingface.co/acvlab/ABot-World-0-5-5B-Iris

## DAJA — edição conjunta de objetos e seus sons

Em benchmark de 180 casos, adaptação de H3 elevou A-FES de 0,067 a 0,465 e V-FES de 0,790 a 0,840.

LoRA em tokens de áudio com backbone congelado; treinamento 80% áudio e 20% audiovisual; planejador separa análise multimodal de formulação do prompt.

Resultados autorais; não verificado em execução nem confirmado para dublagem/lipsync.

Licença própria do código/LoRA não confirmada; modelo H3 tem restrições. Não usar comercialmente sem revisão.

Aplicação: Alterar objetos e sons associados em cenas existentes, preservando os demais elementos; apoiar agente de pós-produção.

Fontes: https://arxiv.org/html/2611.41728v1 ; https://github.com/YujiaHu1109/DAJA ; https://huggingface.co/Cicici1109/DAJA/tree/main

## HeyGen — API em transição

Comunicado de dezembro (01/12), recapitulacao de 03/12: APIs v1/v2 sem suporte desde 31/10 e em remoção, migrar para v3; Avatar 6 até 2K, HeyGen Video 1 de 5 a 30 s até 2K, Decision 1 anunciado em novembro para classificação estruturada multimodal. Não são lançamentos de hoje. Decision 1 e Turbo ativos por API, preços OpenRouter/Vercel de US$ 0,14 e 0,09 por milhão de tokens de entrada respectivamente; validar critérios próprios. https://heygen.noticeable.news/publications/december-2026-enterprise-api-releases ; https://www.heygen.com/blog/heygen-november-2026-release ; https://vercel.com/ai-gateway/models/heygen/heygen-decision-1

## MiniMax M4 — compreensão e agentes

Anunciado 03–04/12, multimodal com compreensão de vídeo, 2,74 trilhões de parâmetros e 66B ativos, contexto de 1M. API documentada ativa a US$ 0,80/3,10 por milhão de tokens de entrada/saída. Pesos prometidos, ainda não publicados; não é gerador de vídeo. Sem benchmark audiovisual independente confirmado nesta rodada. https://github.com/MiniMax-AI/MiniMax-M4 ; https://runware.ai/docs/models/minimax-m4 ; https://ir.minimax.io/news-events/new-releases

## Outros sinais

Seedance 2.5 4K já estava documentado em novembro; não é novo lançamento. Seedance 3.0 não anunciado segundo fal em 03/12. https://dev.runwayml.com/learn/seedance-2-5-api ; https://fal.ai/learn/tools/seedance-3-0

Limitações: sem inferência, chamadas autenticadas ou downloads completos; benchmarks de autores, não comparação global entre modelos. Testar custo por vídeo aprovado e conferir licenças antes de produção.
