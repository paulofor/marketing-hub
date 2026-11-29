# Ferramentas de vídeo do CI do PDE — retenção mensal

O frontend do PDE falhou no PR #5902 antes de compilar. O instalador solicitava
o build diário de 11/11/2026, que respondeu HTTP 404 também na sandbox. O mesmo
instalador havia passado no PR #5883. A política do fornecedor conserva os 14
builds diários mais recentes e o último build de cada mês por dois anos.
[Política de retenção do FFmpeg-Builds](https://github.com/FFmpeg-Builds/FFmpeg-Builds#release-retention-policy).

Atualizar para outro build diário teria a mesma data de expiração curta. Usar a
tag móvel perderia o vínculo com o hash homologado. A imagem estática testada
também falhou ao decodificar o SVG. Foi adotado o build mensal GNU/glibc de
31/10/2026, da mesma série 8.1 e com SHA-256 publicado pelo fornecedor.
A regressão agora exige uma data de encerramento de mês para o pin.

O download real, a verificação SHA-256, a extração e a sonda SVG passaram.
O gerador Product UGC completou em diretório isolado e o ffprobe confirmou
1080 × 1920. Os pixels de teste foram mantidos fora das provas publicadas.
Os seis testes do instalador cobriram reúso, verificação do arquivo, erro de
download, dimensões incorretas, retenção mensal e isolamento do PATH.

Os manifestos de compatibilidade de Mira comercial e Vega v13 registram somente
as mudanças nas duas fontes do teste. Candidatas, provas, contratos de publicação
e autorizações anteriores são os mesmos. Mira e Vega responderam HTTP 200 no
pré-voo somente leitura. Esse teste não renova aprovação nem publica imagens.
