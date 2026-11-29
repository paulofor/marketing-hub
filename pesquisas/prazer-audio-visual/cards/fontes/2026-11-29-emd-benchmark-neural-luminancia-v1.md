# Fonte revisada v1 — Benchmark neural audiovisual com controle de luminância

Rodada: 2026-11-29. Candidato DRAFT; não validação comercial.

Gifford AT et al. A large dataset of human EEG responses to short naturalistic videos for studying dynamic audio-visual event processing. Scientific Data, 27/11/2026, artigo aceito em publicação antecipada. DOI: https://doi.org/10.1038/s41597-026-08751-6.

## Método e resultado
Seis adultos assistiram a 1.102 vídeos de três segundos com fixação central; 34 vídeos eram silenciosos. Foram registrados EEG de 128 canais e rastreamento ocular. O conjunto prevê 1.000 vídeos de treino e 102 de teste. A validação mostrou informação sobre os estímulos no EEG e correspondência temporal com os vídeos. A pupila apresentou correlação negativa com a luminância média a partir de 0,3 s após o início do estímulo.

## Aplicação e hipótese
Psique pode usar o EMD para testar modelos temporais de representação audiovisual em vídeos não vistos no treino. Comparar atributos visuais estáticos e temporais, incluindo luminância como controle explícito da resposta pupilar. Medir desempenho fora da amostra e estabilidade por participante; validar separadamente agrado e compreensão com avaliações humanas voluntárias.

## Evidência, riscos e limites
Evidência moderada para viabilidade técnica e associação pupila-luminância no protocolo; baixa para generalização. Amostra de seis pessoas, fixação central, clipes curtos, sem medidas diretas de prazer ou dopamina. Não inferir emoção a partir da pupila nem usar previsão neural como prova de conversão. Verificar permissões dos vídeos, separar clipes e participantes conforme a finalidade e evitar vazamento de dados.

Dados: https://openneuro.org/datasets/ds008257
Código: https://github.com/gifale95/EMD
