package br.com.rotavital.alocacao.negocio.dominio.eventos;

import br.com.rotavital.compartilhado.eventos.EventoDeDominio;

/**
 * Linguagem publicada do contexto Alocacao: os unicos fatos que outros contextos podem
 * consumir. Registrados pela raiz {@code Alocacao} e publicados pelos casos de uso.
 */
public sealed interface EventoDeAlocacao extends EventoDeDominio
        permits AlocacaoIniciada, AlocacaoConfirmada, AlocacaoSemCandidato {

    String requisicaoId();
}
