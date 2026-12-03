# Radar IA para Vídeo — 2026-12-03

Novidades não reportadas em 02/12: PrevisWorld, Gemini 4 Live/Translate, BEN3 e migração Synthesia.

# PrevisWorld — controle estrutural versus realismo

Verificado em 2026-12-03. Alibaba Token Hub, artigo de 01/12. 205 tarefas e 615 variantes, oito agentes e seis geradores no estudo; avaliação ponta a ponta em 50 tarefas e quatro backends. L1: volumes simples; L2: articulações; L3: detalhes geométricos. Média das sete dimensões (direto/L1/L2/L3): Seedance 2.5 4,06/3,65/3,25/2,94; MiniMax H3 3,84/3,38/2,95/2,60; Wan 3.0 4,08/3,52/3,20/2,97; Kling 4.0 4,02/3,58/3,46/3,22. L3 pode aumentar fidelidade à referência original apesar da piora estética; texto e proxy devem ter responsabilidades complementares. Baseline direto usa somente texto, não referência equivalente. Resultados dos autores, não teste independente. Dataset CC BY-NC 4.0, sem direitos sobre vídeos de origem. Código e dataset publicados; geradores citados listados na API Runway Dev, sem teste autenticado.

Fontes: https://arxiv.org/html/2612.02018v1 ; https://github.com/PrevisWorld/PrevisWorld ; https://huggingface.co/datasets/PrevisWorld/PrevisWorld ; https://docs.dev.runwayml.com/guides/models/

---

# Gemini 4 Live e Live Translate

Verificado em 2026-12-03. Anunciados em 02/12. Live: primeira resposta de áudio em 0,39 s, mais de 3x mais rápido que 3.8 Live segundo Google; percepção proativa de câmera/tela em preview; replicação customizada de voz restrita a Tier 3. Translate: mais de 70 idiomas, início abaixo de 2 s em vez de acima de 3 s, redução de eco. Mais de 2.000 vozes preset divulgadas. Preços pagos aproximados por minuto de cada modalidade: Live entrada vídeo US$0,002, áudio US$0,005 e saída áudio US$0,018; Translate entrada US$0,0053, saída US$0,0315, total US$0,0368 se durações iguais. Cobrança por tokens, não garantia de custo integral. Live/Translate em rollout na API e AI Studio, sem pesos abertos confirmados. Não geram vídeo cinematográfico nem alteram lábios. Métricas do fornecedor, sem teste autenticado. Consentimento e privacidade essenciais.

Fontes: https://blog.google/innovation-and-ai/models-and-research/gemini-models/gemini-4-live-gemini-4-live-translate/ ; https://deepmind.google/models/model-cards/gemini-4-audio/ ; https://aistudio.google.com/docs/pricing ; https://aistudio.google.com/docs/deprecations

---

# BEN3 — remoção de fundo para vídeo

Verificado em 2026-12-03; publicação reportada em 01/12. Prama LLC disponibiliza implementação e gerador de hipóteses com pesos declarados públicos; encoder DINOv3 ViT-B/16, três máscaras candidatas, seleção por cabeça de qualidade, entrada padrão 1024x1024. Exporta WebM VP9 transparente com áudio opcional e MP4 com fundo composto, por FFmpeg. A rede de fusão comercial não está incluída. O weighted F de 0,9054 em DIS-TE corresponde ao framework MHFNet completo, não ao checkpoint público; não é benchmark temporal de vídeo. MIT declarada, sujeita à licença DINOv3 e outros termos. Model card acessível; tentativa de abrir arquivo de pesos diretamente falhou. Sem inferência executada, sem preço comercial confirmado.

Fontes: https://github.com/PramaLLC/BEN3 ; https://huggingface.co/PramaLLC/BEN3 ; https://huggingface.co/facebook/dinov3-vitb16-pretrain-lvd1689m/blob/main/LICENSE.md ; https://tensorjournal.com/en/news/ben3-background-removal-model

## Synthesia: API de dublagem em transição

Em 02/12, a antiga POST /v2/dubbing perdeu a última exceção de depreciação para ativos enviados. Substituição POST /api/localizations/from-media-asset; POST /v2/assets continua ativo. Até 20 idiomas por solicitação na Localization API; lipsync padrão ligado e cobrado à parte, exige plano elegível. Sem data de retirada da API antiga; não é desligamento consumado. Sem teste autenticado ou preço efetivo por minuto reconfirmado. Fonte: https://developers.synthesia.io/docs/changelog/2026/12/2 ; https://developers.synthesia.io/docs/localization-api-introduction ; https://developers.synthesia.io/docs/api-reference/localization/create-localization-from-media-asset

## Acompanhamento de disponibilidade

Google documenta redirecionamento de gemini-omni-1.1-flash para 1.2 a partir de 03/12; não é novo anúncio, já informado em 02/12. 1.2 ativo. https://aistudio.google.com/docs/deprecations

## Prioridade Marketing Hub

Testar seleção adaptativa de nível de controle visual, percepção proativa e composição de foreground. Não integrar todos os componentes indiscriminadamente. Avaliar custo por vídeo aprovado, naturalidade e aderência separadamente. Nenhum modelo foi executado nesta rodada.
