package br.com.rotavital.alocacao.negocio.dominio.eventos;

/** Nenhuma oferta restante consegue atender a requisicao. */
public record AlocacaoSemCandidato(String requisicaoId, String insumoId, int quantidade) implements EventoDeAlocacao {
}
