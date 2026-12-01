package br.com.rotavital.alocacao.negocio.dominio;

/** Objeto de valor: pedido de reserva ao Estoque, correlacionado por requisicaoId e tentativaId. */
public record SolicitacaoReserva(String requisicaoId, String tentativaId, String hospitalId,
                                 String insumoId, int quantidade) {

    public SolicitacaoReserva {
        if (tentativaId == null || tentativaId.isBlank() || hospitalId == null || hospitalId.isBlank()) {
            throw new IllegalArgumentException("tentativaId e hospitalId obrigatorios");
        }
        Quantidade.de(quantidade);
    }
}
