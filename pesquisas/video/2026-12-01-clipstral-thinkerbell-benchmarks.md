# Radar de IA para vídeo — 01/12/2026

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

---

# ThinkerBell — compreensão de trajetórias antes da edição de vídeo

Verificação: 01/12/2026. Preprint submetido em 30/11/2026, Yonsei University e Sony Group Corporation (Coreia do Sul e Japão). Um reasoner visual baseado em Molmo2-8B, treinado para interpretar coordenadas e instruções, transmite estados internos ao gerador Wan2.2-A14B por acoplamento aprendido. Permite editar movimento da câmera e objetos em vídeo existente. Não é mero prompt adicional nem agente autônomo.

Em 400 pares de vídeos reais (quatro categorias), erro de trajetória dos pontos condicionados para edição conjunta câmera/objeto: 6,45 px versus 11,75 px de MotionV2V reproduzido no mesmo backbone; para câmera em cena estática, 5,53 versus 8,69 px. Em edição apenas de objeto, Go-with-the-Track teve menor erro (2,73 versus 3,69 px). Resultados dos autores, não validação independente. Em H200, 81 quadros a 480x832, 50 passos, mediana 983 s versus 963 s do baseline; pico 136,9 GiB. Reasoner cerca de 0,4 s por edição, com features reutilizadas.

Status: pesquisa limitada; artigo acessível, página de projeto não recuperada e nenhum download específico, API comercial ou licença do sistema confirmados. Não confundir pesos do backbone com a adaptação. A técnica não garante fidelidade de regiões ocultas nem física exata.

Aplicação: refazer ângulos de câmera, estabilizar filmagens e controlar movimentos de produto sem refilmar; testar preservação de identidade e detalhes, erro de trajetória e custo por tomada aprovada quando disponibilizado.

Fontes:
- https://arxiv.org/html/2611.40295v1
- https://minjung-s.github.io/thinkerbell
- https://papers.pytorch.kr/papers/2611.40295

---

## Avaliações novas em observação

AVCodeEdit (submetido em 30/11): 1.026 tarefas, 3.024 objetivos e 35.048 itens de checklist, para avaliar edição audiovisual por agentes de código. Autores relatam dificuldades especialmente em áudio e modificações multimodais. Artigo anunciado; página do projeto não recuperada e licença/download não confirmados nesta rodada. https://arxiv.org/abs/2611.41298 ; https://avcodeedit.github.io

ClayBench (submetido em 30/11): autores relatam perda de 29–45% dos requisitos atendidos no layout 3D intermediário durante a renderização generativa. Condicionamento por layout superou imagem-para-vídeo nas dificuldades avaliadas. Pesquisa publicada; acesso ao projeto e código não reconfirmado. Não é produto comercial. https://arxiv.org/abs/2611.40848 ; https://mrakas.github.io/claybench

## Triagem comercial

Notícia xAI de 30/11 remete a notas de 28/01/2026 e não representa novo lançamento. DRAMA da NeuralGarage: financiamento de US$3 milhões anunciado em 01/12, produto de edição facial lançado em outubro e já ativo, sem novo recurso comprovado na rodada. Hy3D 3.6 foi registrado em 29/11. Não duplicar. Nenhuma execução paga ou teste de inferência realizado.

## Síntese

Clipstral é a oportunidade imediata de indexação audiovisual. ThinkerBell é avanço experimental de controle de movimentos. ClayBench e AVCodeEdit são relevantes para avaliar separadamente planejamento, renderização e fidelidade de edição, mas a disponibilização ainda requer verificação.
