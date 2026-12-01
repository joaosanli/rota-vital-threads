# Spec: Reservar insumo (contexto Estoque)

## Objetivo
O Estoque é a autoridade sobre saldos: reserva e libera unidades de forma atômica e
idempotente, para que uma oferta desatualizada nunca deixe o saldo negativo.

## Linguagem
- **Posição de estoque** — saldo de um insumo em um hospital (raiz do agregado).
- **Saldo** — unidades disponíveis, nunca negativo (objeto de valor).
- **Reserva** — separação atômica de unidades para uma tentativa.
- **Entrada** — reposição de unidades.

## Regras
1. O saldo nunca fica negativo.
2. Reservar e liberar são idempotentes por `tentativaId`.
3. Uma tentativa liberada não pode ser reaberta por comando atrasado.
4. Entrada exige quantidade positiva.

## Critérios
- Dado saldo 30, quando reservar 10 para T1 duas vezes, então o saldo fica 20.
- Dado saldo 8, quando reservar 10, então a reserva é recusada e o saldo continua 8.
- Dado T1 liberada, quando chegar a reserva atrasada de T1, então é recusada.

## Tarefas
- [x] `SaldoTest` e `PosicaoEstoqueTest`.
- [x] `Saldo` substitui o `int` dentro da posição.
