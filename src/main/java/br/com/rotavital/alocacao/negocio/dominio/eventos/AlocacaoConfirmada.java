package br.com.rotavital.alocacao.negocio.dominio.eventos;

/** Reserva confirmada e preparo concluido: o fornecedor atendera a requisicao. */
public record AlocacaoConfirmada(String requisicaoId, String tentativaId, String fornecedorId,
                                 String insumoId, int quantidade) implements EventoDeAlocacao {
}
