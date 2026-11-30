# Mundo — agente, física executável e vídeo generativo

Verificação: 30/11/2026. Artigo submetido em 27/11 e listado em 30/11.

O sistema constrói uma representação 3D editável a partir de imagens. O agente usado por padrão no artigo é GPT-6 Astra com harness Codex; o repositório também documenta Claude Code. O motor MuJoCo calcula a trajetória e contatos; MiniMax H3 Ref2VA com LoRA rank 128 converte quadros de geometria aproximada em vídeo. O treinamento do renderizador usou 56 A100, 3 mil iterações, vídeos de 124 quadros em 640x480. A inferência documentada usa oito GPUs por padrão.

No benchmark físico dos autores, Mundo obteve IoU de trajetória 0,83 e erro de 12,7 pixels, contra 0,29 e 93,9 pixels do H3 orientado por texto. A avaliação automática de fotorrealismo foi 0,91 para ambos. Na reconstrução CA-1M, F1@25 do fluxo completo foi 51,3 contra 41,0 sem agente; variantes com GPT-5.6 Sol e Claude Opus 5.5 obtiveram 43,5 e 50,5. Não constitui ranking geral dos LLMs.

Status: código ativo Apache 2.0 e arquivo mundo_lora.safetensors de 2,39 GB listado sob Apache 2.0. A execução depende do H3 e de outras dependências com suas próprias licenças; não há API comercial específica confirmada. Geometria e parâmetros físicos inferidos são aproximações, não medições de objetos reais.

Aplicação: controle de câmera, demonstração de produtos, animações e VFX com física explícita. Medir trajetória, fidelidade visual, custo e taxa de aprovação em cenas próprias.

Fontes:
- https://arxiv.org/html/2611.37932v1
- https://mundo-world-model.github.io/
- https://github.com/Luo-Yihang/Mundo
- https://huggingface.co/Luo-Yihang/Mundo/tree/main
- https://design.minimax.io/h3
