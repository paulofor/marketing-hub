# I2VT — edição de vídeo aprendida com imagens

Rodada: 29/11/2026. Código e três adaptações anunciados em 24/11; preprint de 25/11. Instituições dos EUA, Singapura e Austrália.

O método ajusta LoRA de editores de vídeo preexistentes com orientação de um editor de imagens congelado em cada etapa da trajetória de denoising. Usa 17.227 imagens; o professor não é necessário na inferência. Os autores relatam 20 GPU-h A100 para 1.3B e 20–25 GPU-h B300 para os maiores. OpenVE++ tem 207 pares de vídeo/instrução. Avaliação Gemini 3.8 Flash (1–5): Bernini-R-1.3B 1,54→3,39; Bernini-R-14B 2,30→3,77; VideoCoF 1,16→4,01. Não é avaliação independente nem comparação com todos os serviços comerciais.

Código e adaptação 1.3B Apache 2.0 verificados. O README anuncia outras duas adaptações, cujas páginas individuais não puderam ser recuperadas nesta rodada. As dependências têm licenças próprias. Sem API comercial confirmada. Áudio, generalização e custo por clipe não comprovados. Aplicação: correção de iluminação, gestos e expressão em clipes consentidos; medir fidelidade e estabilidade temporal antes de adoção.

Fontes primárias:
- https://arxiv.org/html/2611.34941v1
- https://i2v-transfer.github.io/
- https://github.com/HorizonWind2004/i2v-transfer
- https://huggingface.co/sanaka87/i2vt-1.3b
