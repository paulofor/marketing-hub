# ABot-World 0.5 — causalidade física em vídeos interativos

Verificado em 2026-12-04.

Relatório técnico divulgado em 04/12: treinamento de 150 mil a 1,2 milhão de exemplos elevou índice físico Iris de 32,43 para 68,07 e Halo de 41,50 para 84,32.

PhysTracer seleciona cadeias causais; EventAlign associa eventos localizados ao tempo; falhas de rollouts orientam novos dados; memória e controle interativo.

Preprint submetido 03/12 e relatório anunciado 04/12; avaliação autoral em 319 casos por Qwen3.8-27B.

Iris 5B sem áudio, 1280x704 a cerca de 21 fps em RTX 5090; Halo 30B com som a 24 fps em 720p usa quatro B200. Modelos lançados em novembro, novidade é relatório.

Não tratar como simulador físico validado. Iris tem Apache 2.0 com avisos de terceiros; Halo é hospedado, sem pesos públicos confirmados.

Fontes: https://arxiv.org/abs/2612.05986 ; https://amap-cvlab.github.io/ABot-World/ ; https://github.com/amap-cvlab/ABot-World ; https://huggingface.co/acvlab/ABot-World-0-5-5B-Iris
