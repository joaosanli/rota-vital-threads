# ADR 0003 — Eventos de domínio entre Alocação e Requisições

Status: aceito  
Data: 30/11/2026

## Contexto

Na Parte 2 a requisição era um registro sem ciclo de vida: depois de alocada, o hospital
solicitante não sabia se seria atendido sem consultar o contexto de Alocação. Fazer a
Alocação chamar o repositório de Requisições criaria acesso direto entre contextos.

## Decisão

A raiz `Alocacao` registra `AlocacaoIniciada`, `AlocacaoConfirmada` e `AlocacaoSemCandidato`
(linguagem publicada, `sealed interface EventoDeAlocacao`). Os casos de uso retiram os eventos
(`retirarEventos()`) depois de salvar e os publicam pela porta `PublicadorDeEventos` do núcleo
compartilhado. Em produção, `PublicadorDeEventosSpring` usa o `ApplicationEventPublisher`;
o `OuvinteDeEventosDeAlocacao` (`@EventListener`, apresentação de Requisições) chama o caso de
uso `AcompanharAlocacao`. A Alocação lê a requisição pela interface pública
`ConsultarRequisicao`, através da camada anticorrupção `RequisicoesAcl`.

## Consequências

Nenhum contexto acessa repositório ou tabela de outro (verificado por `ArquiteturaEmCamadasTest`).
O ouvinte é síncrono e na mesma transação lógica; numa extração para microsserviços, troca-se
apenas o adaptador por uma fila com outbox/inbox (ADR 0002), sem mudar domínio nem casos de uso.
Os comandos da `Requisicao` são idempotentes para tolerar eventos repetidos.
