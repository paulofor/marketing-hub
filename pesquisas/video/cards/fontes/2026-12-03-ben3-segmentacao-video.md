# BEN3 — remoção de fundo para vídeo

Verificado em 2026-12-03; publicação reportada em 01/12. Prama LLC disponibiliza implementação e gerador de hipóteses com pesos declarados públicos; encoder DINOv3 ViT-B/16, três máscaras candidatas, seleção por cabeça de qualidade, entrada padrão 1024x1024. Exporta WebM VP9 transparente com áudio opcional e MP4 com fundo composto, por FFmpeg. A rede de fusão comercial não está incluída. O weighted F de 0,9054 em DIS-TE corresponde ao framework MHFNet completo, não ao checkpoint público; não é benchmark temporal de vídeo. MIT declarada, sujeita à licença DINOv3 e outros termos. Model card acessível; tentativa de abrir arquivo de pesos diretamente falhou. Sem inferência executada, sem preço comercial confirmado.

Fontes: https://github.com/PramaLLC/BEN3 ; https://huggingface.co/PramaLLC/BEN3 ; https://huggingface.co/facebook/dinov3-vitb16-pretrain-lvd1689m/blob/main/LICENSE.md ; https://tensorjournal.com/en/news/ben3-background-removal-model
