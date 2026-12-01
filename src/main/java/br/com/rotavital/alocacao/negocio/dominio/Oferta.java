package br.com.rotavital.alocacao.negocio.dominio;

/** Objeto de valor: candidato a fornecedor, com quantidade disponivel e distancia ate o solicitante. */
public record Oferta(String hospitalId, int quantidade, Distancia distancia) {

    public Oferta {
        if (hospitalId == null || hospitalId.isBlank()) {
            throw new IllegalArgumentException("hospitalId obrigatorio");
        }
        if (quantidade < 0) {
            throw new IllegalArgumentException("quantidade disponivel nao pode ser negativa");
        }
        if (distancia == null) {
            throw new IllegalArgumentException("distancia obrigatoria");
        }
    }

    public Oferta(String hospitalId, int quantidade, int distanciaKm) {
        this(hospitalId, quantidade, Distancia.emKm(distanciaKm));
    }

    /** A oferta atende o pedido se tem a quantidade inteira e nao e do proprio solicitante. */
    public boolean podeAtender(PedidoParaAlocar pedido) {
        return pedido.quantidade().cabeEm(quantidade) && !pedido.feitoPor(hospitalId);
    }

    public Pontuacao pontuarPara(Quantidade solicitada) {
        return Pontuacao.calcular(this, solicitada);
    }
}
