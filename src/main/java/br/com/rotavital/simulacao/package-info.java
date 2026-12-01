/**
 * Contexto delimitado SIMULACAO (codigo da Parte 1 / Threads II, reorganizado em camadas).
 *
 * <p>Responsabilidade: gerar bases sinteticas reproduziveis e comparar o cruzamento
 * requisicoes x estoque nos modos sequencial, plataforma e virtual. Nao participa do fluxo
 * de alocacao; serve para medir desempenho.
 *
 * <p>Linguagem: <b>Base sintetica</b>, <b>Cruzamento</b>, <b>Modo de processamento</b>,
 * <b>Numero de threads</b>, <b>Tamanho da base</b>, <b>Registro de geracao</b>.
 *
 * <p>Dados: tabela {@code historico_geracoes} no PostgreSQL (so deste contexto).
 */
package br.com.rotavital.simulacao;
