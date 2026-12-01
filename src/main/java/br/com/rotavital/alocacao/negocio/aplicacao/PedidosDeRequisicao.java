package br.com.rotavital.alocacao.negocio.aplicacao;

import br.com.rotavital.alocacao.negocio.dominio.PedidoParaAlocar;

import java.util.Optional;

/** Porta: le a requisicao do contexto Requisicoes ja no modelo da Alocacao. */
public interface PedidosDeRequisicao {

    /** Vazio se a requisicao nao existe. */
    Optional<PedidoParaAlocar> buscar(String requisicaoId);

    /** Falso se a requisicao foi cancelada ou ja foi encerrada. */
    boolean disponivelParaAlocacao(String requisicaoId);
}
