# Spec: Acompanhar a requisição pela alocação (contexto Requisições)

## Objetivo
O hospital solicitante registra uma requisição e acompanha a situação dela sem consultar
o contexto de Alocação: a requisição muda de situação ao receber os eventos de alocação.

## Linguagem
- **Requisição** — pedido de uma **quantidade** de um **insumo** por um **hospital solicitante**, com **prioridade** (URGENTE ou ROTINA).
- **Situação** — REGISTRADA, EM_ALOCACAO, ATENDIDA, SEM_FORNECEDOR, CANCELADA.
- **Fornecedor** — hospital que atende a requisição (informado pela Alocação).

## Regras (invariantes do agregado `Requisicao`)
1. `RequisicaoId` segue o formato `REQ-n`; `Quantidade` é positiva (objetos de valor).
2. Só uma requisição REGISTRADA pode ser **cancelada**.
3. Só uma requisição REGISTRADA ou EM_ALOCACAO pode ser **alocada**.
4. ATENDIDA e SEM_FORNECEDOR só a partir de EM_ALOCACAO; situações terminais não mudam.
5. O fornecedor não pode ser o próprio hospital solicitante.
6. Receber o mesmo evento duas vezes não altera o resultado (idempotência).

## Critérios
- Dado que H-09 registrou uma requisição URGENTE de 10 un de I-01, quando a alocação for iniciada e confirmada, então a requisição fica ATENDIDA por H-03, o saldo de H-03 cai para 20 e há plano PREPARADO.
- Dado uma requisição de 50 un, quando a alocação for iniciada e confirmada, então fica SEM_FORNECEDOR.
- Dado uma requisição cancelada, quando a alocação for iniciada, então a alocação é recusada.

## Eventos
- Consome `AlocacaoIniciada`, `AlocacaoConfirmada`, `AlocacaoSemCandidato` (em memória, `@EventListener`).

## Fora do escopo
- Persistência em banco das requisições (repositório em memória com dados sintéticos).

## Tarefas
- [x] `RequisicaoTest` (vermelho) → entidade rica com ciclo de vida (verde).
- [x] Caso de uso `AcompanharAlocacao` + ouvinte de eventos.
- [x] `requisicao-atendida.feature` com os três critérios.
- [x] Endpoint `POST /api/requisicoes/{id}/cancelar`.
