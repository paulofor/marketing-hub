# SparkStreamer — geração audiovisual incremental e inferência local

Verificado em 2026-12-04.

A Alibaba publicou em 04/12 código e pesos de adaptação H3; 20 s de vídeo em 96,62 s em quatro RTX 5090, contra 2250 s no H3 original.

Destilação para quatro passos, atenção esparsa, quantização MXFP8 e geração causal em blocos de 0,7 s, com integração vLLM-Omni.

Preprint de 02/12, publicação do código em 04/12 e benchmark dos autores; documentação e model card verificados.

Execução em uma RTX 5090 demonstrada (6,6 s em 126,7 s), mas transformer merged necessário não foi publicado. Não é tempo real.

Pesos sujeitos à licença comunitária MiniMax H3, com restrições territoriais e comerciais; não confundir código Apache com licença dos pesos.

Fontes: https://arxiv.org/abs/2612.04263 ; https://github.com/AlibabaResearch/SparkDiffusion/blob/main/sparkstreamer/README.md ; https://huggingface.co/alibabagroup/SparkStreamer-H3-33B-158F-4Step-FP8 ; https://huggingface.co/MiniMaxAI/MiniMax-H3/blob/main/LICENSE
