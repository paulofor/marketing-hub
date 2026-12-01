# ThinkerBell — compreensão de trajetórias antes da edição de vídeo

Verificação: 01/12/2026. Preprint submetido em 30/11/2026, Yonsei University e Sony Group Corporation (Coreia do Sul e Japão). Um reasoner visual baseado em Molmo2-8B, treinado para interpretar coordenadas e instruções, transmite estados internos ao gerador Wan2.2-A14B por acoplamento aprendido. Permite editar movimento da câmera e objetos em vídeo existente. Não é mero prompt adicional nem agente autônomo.

Em 400 pares de vídeos reais (quatro categorias), erro de trajetória dos pontos condicionados para edição conjunta câmera/objeto: 6,45 px versus 11,75 px de MotionV2V reproduzido no mesmo backbone; para câmera em cena estática, 5,53 versus 8,69 px. Em edição apenas de objeto, Go-with-the-Track teve menor erro (2,73 versus 3,69 px). Resultados dos autores, não validação independente. Em H200, 81 quadros a 480x832, 50 passos, mediana 983 s versus 963 s do baseline; pico 136,9 GiB. Reasoner cerca de 0,4 s por edição, com features reutilizadas.

Status: pesquisa limitada; artigo acessível, página de projeto não recuperada e nenhum download específico, API comercial ou licença do sistema confirmados. Não confundir pesos do backbone com a adaptação. A técnica não garante fidelidade de regiões ocultas nem física exata.

Aplicação: refazer ângulos de câmera, estabilizar filmagens e controlar movimentos de produto sem refilmar; testar preservação de identidade e detalhes, erro de trajetória e custo por tomada aprovada quando disponibilizado.

Fontes:
- https://arxiv.org/html/2611.40295v1
- https://minjung-s.github.io/thinkerbell
- https://papers.pytorch.kr/papers/2611.40295
