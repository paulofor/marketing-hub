# SANA-Video 2.5 — geração audiovisual acelerada por atenção híbrida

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
