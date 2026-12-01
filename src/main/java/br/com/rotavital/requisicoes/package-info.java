/**
 * Contexto delimitado REQUISICOES (subdominio de SUPORTE).
 *
 * <p>Responsabilidade: registrar o pedido de um insumo por um hospital solicitante,
 * definir a sua prioridade e acompanhar a sua situacao ate o atendimento.
 *
 * <p>Linguagem ubiqua: <b>Requisicao</b> (pedido de uma quantidade de um insumo),
 * <b>Prioridade</b> (URGENTE ou ROTINA, com prazo de atendimento) e <b>Situacao</b>
 * (REGISTRADA, EM_ALOCACAO, ATENDIDA, SEM_FORNECEDOR, CANCELADA).
 *
 * <p>Relacoes: fornecedor da Alocacao (cliente-fornecedor, pela interface publica
 * {@code ConsultarRequisicao}); consome os eventos publicados pela Alocacao.
 */
package br.com.rotavital.requisicoes;
