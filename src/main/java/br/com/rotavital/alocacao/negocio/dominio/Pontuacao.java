package br.com.rotavital.alocacao.negocio.dominio;

/** Objeto de valor: ordena as ofertas; menor e melhor. Nunca negativa. */
public record Pontuacao(int valor) implements Comparable<Pontuacao> {

    /** Penalidade em km (igual a MotorCruzamento.PENALIDADE_ESTOQUE_BAIXO_KM) para quem ficaria com estoque baixo apos atender. */
    public static final int PENALIDADE_ESTOQUE_BAIXO = 80;

    public Pontuacao {
        if (valor < 0) {
            throw new IllegalArgumentException("pontuacao nao pode ser negativa: " + valor);
        }
    }

    /** Distancia + penalidade quando a oferta nao chega ao dobro do solicitado. */
    public static Pontuacao calcular(Oferta oferta, Quantidade solicitada) {
        int penalidade = solicitada.deixariaEstoqueBaixo(oferta.quantidade()) ? PENALIDADE_ESTOQUE_BAIXO : 0;
        return new Pontuacao(oferta.distancia().km() + penalidade);
    }

    public static Pontuacao calcular(Oferta oferta, int quantidadeSolicitada) {
        return calcular(oferta, Quantidade.de(quantidadeSolicitada));
    }

    public boolean melhorQue(Pontuacao outra) {
        return valor < outra.valor;
    }

    @Override
    public int compareTo(Pontuacao outra) {
        return Integer.compare(valor, outra.valor);
    }
}
