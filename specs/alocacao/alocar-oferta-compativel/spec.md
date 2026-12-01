# Spec: Alocar oferta compatível (contexto Alocação)

## Objetivo
A analista de abastecimento quer que o sistema recomende **um único fornecedor** para uma
requisição, reserve o insumo no Estoque e só considere a alocação confirmada quando a
Expedição preparar a transferência. Assim o pedido fica rastreável e nunca há duas
reservas ativas para a mesma requisição.

## Linguagem
- **Alocação** — decisão de qual fornecedor atende uma requisição (raiz do agregado).
- **Pedido para alocar** — visão da requisição dentro da Alocação (requisição, hospital solicitante, insumo, quantidade).
- **Oferta** — candidato a fornecedor: hospital, quantidade disponível e **distância**.
- **Pontuação** — distância + penalidade de 80 se o fornecedor ficaria com estoque baixo (oferta < 2 × quantidade). Menor é melhor.
- **Tentativa** — rodada de seleção de uma oferta; só uma fica ativa.
- **Solicitação de reserva** — pedido enviado ao Estoque, correlacionado por `requisicaoId` e `tentativaId`.
- **Compensação** — liberar a reserva e cancelar o preparo quando o preparo falha.

## Regras (invariantes do agregado `Alocacao`)
1. Só entram no ranking ofertas cuja quantidade **atende** a quantidade solicitada.
2. O **hospital solicitante nunca é fornecedor de si mesmo**.
3. Existe no máximo **uma tentativa ativa**.
4. A tentativa ativa escolhe a oferta de **menor pontuação** (empate: menor id) e reserva exatamente a quantidade solicitada.
5. Só confirma depois de **reserva confirmada e preparo concluído**.
6. Nova tentativa só começa quando reserva e preparo da anterior estão em estado terminal; um hospital já tentado não é repetido.
7. Comandos atrasados sobre tentativa terminal são ignorados.
8. `Quantidade` é positiva; `Distancia` não é negativa; `Pontuacao` não é negativa (objetos de valor imutáveis, validados no construtor).

## Critérios
- Dado um pedido de 10 unidades de I-01 e ofertas H-01 (8 un, 5 km), H-02 (15 un, 10 km), H-03 (30 un, 30 km), quando a alocação ranquear, então seleciona H-03 com pontuação 30 e fica em `RESERVA_PENDENTE`.
- Dado o mesmo pedido feito **pelo H-03**, então seleciona H-02 com pontuação 90.
- Dado uma alocação em `RESERVA_PENDENTE`, quando o Estoque confirmar a reserva, então fica em `PREPARO_PENDENTE` e não está `CONFIRMADA`.
- Quando o preparo falhar e o Estoque liberar a reserva, então a alocação volta a `ABERTA` e a tentativa anterior fica `ENCERRADA`.
- Dado um pedido de 50 unidades sem oferta suficiente, então a alocação fica `SEM_CANDIDATO`.

## Eventos
- Publica `AlocacaoIniciada`, `AlocacaoConfirmada` e `AlocacaoSemCandidato` (consumidos por Requisições).

## Fora do escopo
- Cálculo real de rotas (a distância vem de tabela sintética na `EstoqueAcl`).
- Timeouts, retries e outbox da projeção distribuída (ADR 0002).

## Tarefas
- [x] Escrever `QuantidadeTest`, `DistanciaTest`, `PontuacaoTest` (vermelho) e criar os objetos de valor (verde).
- [x] Teste `naoRecomendaOProprioHospitalSolicitante` (vermelho) → regra 2 em `PoliticaDeRanking` (verde) → extrair `Oferta.podeAtender` (refatoração).
- [x] Eventos de domínio retirados pela raiz (`retirarEventos`) e publicados pelos casos de uso.
- [x] Cenário Gherkin do solicitante em `alocacao.feature`.
