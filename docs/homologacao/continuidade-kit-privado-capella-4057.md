# Continuidade do kit privado após adoção de versão

## Evidência e decisão

Capella, produto 7, cadeia 27, ciclo 20, experimento 113, candidata `capella-beleza-v4`.
O recibo 9248 adotou a definição 127 a partir da 117 e a retomada 9250 encaminhou a execução 104.
A arquitetura aprovada 927 permaneceu no Processo 2 (126) e declarou `beauty-v3`.
As tarefas 932–935 pertencem à 127 e registraram contratos prontos. O banco confirmou a espera pela
homologação técnica e a ausência de pacotes do ciclo.

Foram consideradas três alternativas. Alterar a cadeia histórica quebraria a rastreabilidade de
outros ciclos. Buscar o resultado mais recente em todas as definições poderia aceitar uma versão
sem recibo e misturar contratos. O serviço de kits passou a usar o mesmo resolvedor de recibos já
usado pela projeção de atividades, no escopo de produto, ciclo e experimento. O painel do ciclo
atribui a dependência de implementação a Dédalo e indica que Psique aguarda essa prova.

O endereço privado existente também falhava antes de servir a página. O certificado
de `pagamentopalf.site` e `www.pagamentopalf.site` expirou em 29/11 às 05:09 UTC.
O agendamento de 28/11 às 22:56 UTC concluiu os perfis do host PDE, mas nunca
incluiu o host de pagamentos. Trocar a URL afetaria provas históricas e o acesso
já configurado. A manutenção versionada passa a incluir a linhagem existente no
host correto e verifica a página real do kit por HTTPS, com ambos os nomes válidos.

## Matriz de homologação

| Dimensão | Verificação |
| --- | --- |
| Passagem | Contratos da definição adotada habilitam o acesso ao kit; a cadeia e a arquitetura históricas permanecem preservadas |
| Validações e falhas | Recibo ausente ou de outro ciclo, tentativa posterior bloqueada e pacote ausente mantêm o gate |
| Isolamento | Capella e outra identidade com recibo próprio; contrato historicamente válido sem troca de versão |
| Navegadores e entrega | Chromium desktop, iPhone 15 Pro e Pixel 7; seis especialidades de beauty-v3, 36 arquivos por pacote e recuperação |
| Integração | Backend e compositor locais, MySQL 5.7, captura técnica, callbacks independentes de Psique, Têmis e gate; modelos simulados |
| Observabilidade | Recibos, identidade, hashes, quantidade de arquivos, atividade pendente e responsável |
| HTTPS | CA local, dois nomes preservados, falhas de DNS/desafio e recarga sem alterar outros perfis; confiança externa e resposta da página após renovação |
| Métricas e segregação | Fixtures de QA não viram tráfego, compra ou receita; zero chamadas a provedores externos |

A capacidade habilita a comprovação técnica. O registro da prova e a revisão independente
continuam exigindo a candidata e as evidências próprias. O teste local verifica continuidade
e prevenção de recorrência; efeito em vendas depende de conciliação posterior.

A primeira rodada abriu os kits e concluiu a matriz técnica, mas a fixture local
de Psique ainda omitia `humanSummary`, obrigatório nos dois schemas de cenário.
A fixture agora envia o campo e identifica chaves ausentes ou extras sem afrouxar
o contrato usado pelo agente.

## Compatibilidade da revisão de Mira

O empacotador de evidências reproduziu a falha do CI do PR #5902. A revisão
vigente de Mira também referencia a projeção de trabalho, seu teste e a
fixture de integração de Têmis. A regressão cobre a candidata de Mira com
prova própria já registrada, no mesmo estado de espera pela homologação.
A responsabilidade continua com Psique, sem nova decisão humana ou gravação.

A atestação de compatibilidade v93 atualiza apenas as três fontes validadas e
mantém a v92 como base imutável. A superfície privada de Mira continuou
respondendo por HTTPS. A política de publicação e os pareceres anteriores
foram preservados.
