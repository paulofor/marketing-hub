# Clipstral — busca semântica de vídeo com pesos abertos

Verificação: 01/12/2026. Lançamento Mistral AI, França, em 30/11/2026. Modelo de 1,24B parâmetros, embeddings de 1024 dimensões, entradas de texto multilíngue, imagens e clipes. O encoder temporal de quatro camadas processa 16 quadros por clipe nos testes. Pesos, código e tokenizer publicados sob Apache 2.0; documentação marca GA para o modelo, sem tarifa ou endpoint hospedado específico confirmado. Não gera vídeo nem interpreta áudio. Clipes de treinamento até cerca de um minuto; vídeos longos exigem segmentação. Não codifica texto e imagem conjuntamente.

No protocolo dos autores (37 benchmarks), recall@1 médio de recuperação de vídeo: Clipstral 64,0, Qwen3-VL-Embedding-2B 61,9, Qwen3-VL-Embedding-8B 66,2; classificação de vídeo 57,0, 57,8 e 61,7 respectivamente. Não há teste próprio ou validação independente nesta rodada. Qwen 2B e 8B têm pesos disponíveis. Mistral documenta CPU e GPU; recomenda uma H100 para indexar grandes acervos, não como mínimo obrigatório.

Aplicação: indexar clipes por cena e timecode, armazenar vetores no pgvector, buscar referências por texto em português ou imagem, detectar duplicatas e selecionar candidatos para revisão por agente multimodal. Medir recall@5, latência, custo e erros em 100 consultas de um acervo próprio. Não confundir similaridade semântica com impacto emocional ou verificação factual.

Fontes:
- https://mistral.ai/news/mistral-multimodal-embed/
- https://huggingface.co/mistralai/Mistral-Multimodal-Embed-1B
- https://github.com/mistral/mistral-multimodal-embed
- https://docs.mistral.ai/models/mistral-multimodal-embed
- https://arxiv.org/html/2611.40240v1
- https://huggingface.co/Qwen/Qwen3-VL-Embedding-2B
- https://huggingface.co/Qwen/Qwen3-VL-Embedding-8B
