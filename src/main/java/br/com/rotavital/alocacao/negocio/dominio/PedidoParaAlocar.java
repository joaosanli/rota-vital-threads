package br.com.rotavital.alocacao.negocio.dominio;

/**
 * Objeto de valor: a requisicao vista pela Alocacao (traduzida pela camada anticorrupcao
 * {@code RequisicoesAcl}). Carrega apenas o que a alocacao precisa decidir.
 */
public record PedidoParaAlocar(String requisicaoId, String hospitalSolicitante, String insumoId,
                               Quantidade quantidade) {

    public PedidoParaAlocar {
        if (requisicaoId == null || requisicaoId.isBlank() || insumoId == null || insumoId.isBlank()) {
            throw new IllegalArgumentException("requisicaoId e insumoId obrigatorios");
        }
        if (hospitalSolicitante == null || hospitalSolicitante.isBlank()) {
            throw new IllegalArgumentException("hospital solicitante obrigatorio");
        }
        if (quantidade == null) {
            throw new IllegalArgumentException("quantidade obrigatoria");
        }
    }

    public PedidoParaAlocar(String requisicaoId, String hospitalSolicitante, String insumoId, int unidades) {
        this(requisicaoId, hospitalSolicitante, insumoId, Quantidade.de(unidades));
    }

    public boolean feitoPor(String hospitalId) {
        return hospitalSolicitante.equals(hospitalId);
    }
}
