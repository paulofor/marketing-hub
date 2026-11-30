# Radar de IA para vídeo — 30/11/2026

## SANA-Video 2.5 — geração audiovisual acelerada por atenção híbrida

Verificação: 30/11/2026. Artigo submetido em 27/11, listado no arXiv em 30/11. NVIDIA e colaboradores.

O modelo tem 16 bilhões de parâmetros: 14B no fluxo visual e 2B no sonoro. Atenção híbrida e comunicação entre modalidades são combinadas com destilação de MiniMax H3. Em uma GB200, os autores mediram 5 s de vídeo 768p com áudio em 2,9 s (4 passos). Para 15 s: LTX-2.5 destilado 20,8 s; SANA 8 passos 14,7 s; com Sol-Engine/MXFP8/decodificador TAEHV 9 s; configuração otimizada de 4 passos 4,7 s. As últimas configurações não isolam uma única mudança. A métrica de produção de áudio favoreceu LTX-2.5 (6,71 versus 6,26 do SANA 8 passos), enquanto o deslocamento DeSync favoreceu SANA (0,69 versus 0,90 s). Resultados dos autores, não testes independentes.

Status: pesquisa limitada, página indica pesos futuros; código específico 2.5 e licença final não confirmados, sem API comercial. As referências multimodais não têm a mesma aceleração demonstrada. A licença pública do professor H3 restringe destilação em outros modelos; não inferir direitos do SANA ou ausência de autorização privada.

Aplicação: geração iterativa de tomadas, após liberação e revisão de licença. Medir custo por vídeo aprovado, não apenas latência.

Fontes:
- https://arxiv.org/html/2611.37711v1
- https://nvlabs.github.io/Sana/Video25/
- https://arxiv.org/list/cs.CV/recent
- https://huggingface.co/Lightricks/LTX-2.5
- https://www.minimax.io/news/minimax-h3-open-source
- https://design.minimax.io/h3

---

## Mundo — agente, física executável e vídeo generativo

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

---

## Renoise — direção audiovisual multi-modelo e montagem por código

Verificação: 30/11/2026. Comunicado da empresa publicado na mesma data. Não é lançamento da plataforma, ativa desde março; a estreia exata do Director Mode não foi determinada.

A empresa relata 48 modelos integrados, dos quais 22 de vídeo, 18 de imagem e 8 de áudio, incluindo MAGI-2 adicionado em novembro. O fluxo parte de um briefing, reutiliza referências de personagens e produtos e gera tomadas. Director Mode monta clipes com código, adiciona títulos, legendas e trilhas, renderiza em nuvem e revisa o resultado. Usar arquivos reais de marca na composição pode reduzir erros de logotipo e texto. A empresa relata 200 mil criadores no corpo do comunicado, mas o título menciona 100 mil; não há validação independente nem número de assinantes.

Status: plataforma ativa, agente beta; planos mensais de tabela US$20, US$60 e US$200. Montagem cloud cobrada por uso nos dois primeiros, incluída no Advanced segundo comunicado. API e MCP documentados; limite de 300 requisições/minuto, gerações e análise consomem créditos. A página MCP diz que edição cloud não funciona no ChatGPT, enquanto comunicado de 30/11 diz que funciona para assinantes. Tratar como não confirmada no ChatGPT; Claude e plugins Codex/Claude Code são alternativas documentadas. Estimativa prévia não é teto rígido de gasto. Uso comercial sujeito a termos.

Aplicação: estudar composição determinística de marcas, roteamento de modelos e revisão localizada, comparando custo por peça aprovada com um pipeline próprio.

Fontes:
- https://www.globenewswire.com/news-release/2026/11/30/3412010/0/en/renoise-nine-months-after-launch-the-ai-creation-platform-serves-100-000-creators-with-an-agent-that-works-like-a-video-director.html
- https://renoise.ai/mcp
- https://renoise.ai/features/renoise-agent
- https://github.com/renoise-ai/renoise-plugins-official

## Kling 4.0 — fim da promoção Runway Dev

A API permanece ativa. O desconto de 20% termina em 30/11 UTC; a tabela normal volta em 01/12 UTC. Sem vídeo de entrada, 1080p passa de US$0,188/s para US$0,235/s, aumento de 25% antes de arredondamento. 720p passa de US$0,1256/s para US$0,157/s. Não é aumento global do modelo, apenas fim de promoção neste fornecedor. Wan 3.0 permanece documentado a US$0,20/s em 1080p no mesmo fornecedor. Fonte: https://docs.dev.runwayml.com/guides/pricing/

## Síntese

Mundo tem maior utilidade arquitetural imediata por publicar código e adaptação. SANA 2.5 merece acompanhar os pesos; Renoise sinaliza maturação da orquestração comercial. Não houve testes próprios, contratação ou execução de APIs pagas.
