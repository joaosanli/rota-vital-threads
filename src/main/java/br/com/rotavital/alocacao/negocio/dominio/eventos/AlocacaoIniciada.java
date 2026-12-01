package br.com.rotavital.alocacao.negocio.dominio.eventos;

/** A requisicao entrou em alocacao: ja nao pode ser cancelada pelo solicitante. */
public record AlocacaoIniciada(String requisicaoId, String insumoId, int quantidade) implements EventoDeAlocacao {
}
