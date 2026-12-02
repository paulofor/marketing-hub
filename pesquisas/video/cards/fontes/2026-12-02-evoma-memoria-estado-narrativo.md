# EvoMA — memória dinâmica de entidades e estados narrativos

Verificação: 02/12/2026. Artigo submetido em 30/11, HKUST e MetaX. Código disponível e dois adaptadores LoRA (699 MB no repositório de pesos). Licença das contribuições originais CC BY-NC 4.0: uso comercial direto exige autorização. Dados originais de treinamento não incluídos. Sem API hospedada própria confirmada.

O agente separa identidade persistente de estados mutáveis, verifica mudanças contra quadros gerados e recupera referências históricas. Qwen3-VL-8B-Instruct é compartilhado por escritor, verificador e recuperador; escritor e recuperador recebem LoRAs distintas treinadas com GRPO. Na comparação longa, geradores de imagem e vídeo são iguais para todos os métodos. ISA médio nos primeiros quadros: VideoMemory 0,6129; EvoMA Base 0,7438; EvoMA GRPO 0,7944. Na avaliação interativa, alinhamento médio de estado 0,9133 e 0,9214 para Base e GRPO. Estudo dos autores, sem reprodução própria.

Aplicação: implementar de modo independente memória versionada de personagens, objetos e ambientes, com validação antes de persistir. Testar 20 histórias, medir preservação de identidade, mudanças legítimas, reversões e custo. Não reutilizar código/pesos não comerciais em produto sem autorização.

Fontes:
- https://arxiv.org/html/2612.00098v1
- https://github.com/yfbacc/EvoMA
- https://huggingface.co/YUANHENG666/EvoMA/tree/main
- https://yfbacc.github.io/EvoMA/
