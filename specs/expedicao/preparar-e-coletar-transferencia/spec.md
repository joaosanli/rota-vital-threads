# Spec: Preparar e coletar a transferência (contexto Expedição)

## Objetivo
Para uma alocação com reserva confirmada, a Expedição prepara o **plano de transferência**
com uma **janela de coleta**; o transportador registra a coleta dentro da janela.

## Linguagem
- **Plano de transferência** — roteiro do fornecedor ao solicitante, identificado pela tentativa.
- **Janela de coleta** — intervalo em que o transportador retira o insumo (padrão: começa 1 h depois do preparo e dura 2 h).
- **Coleta** — retirada efetiva do insumo.

## Regras
1. A janela termina depois de começar e dura no máximo 12 h (objeto de valor).
2. Um plano CANCELADO nunca volta a PREPARADO nem pode ser coletado.
3. Um plano COLETADO não pode ser cancelado (a compensação chegou tarde demais).
4. A coleta só é aceita dentro da janela.
5. Cancelar é idempotente.

## Critérios
- Dado um plano PREPARADO, quando a coleta ocorrer dentro da janela, então fica COLETADO.
- Dado um plano PREPARADO, quando a coleta ocorrer fora da janela, então é rejeitada.
- Dado um plano CANCELADO, quando chegar um preparo atrasado, então continua CANCELADO.

## Eventos
- Nenhum nesta entrega (o resultado do preparo volta à Alocação pela `ExpedicaoAcl`).

## Tarefas
- [x] `JanelaColetaTest` e `PlanoTransferenciaTest` (vermelho) → domínio (verde).
- [x] Caso de uso `RegistrarColeta` e `POST /api/expedicao/planos/{tentativaId}/coleta`.
