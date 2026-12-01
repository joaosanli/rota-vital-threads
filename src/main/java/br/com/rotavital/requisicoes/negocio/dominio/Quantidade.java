package br.com.rotavital.requisicoes.negocio.dominio;

/**
 * Objeto de valor: unidades pedidas na requisicao. Positiva e com teto de 1.000 unidades
 * por requisicao (acima disso o pedido e tratado fora do Rota Vital).
 */
public record Quantidade(int unidades) {

    public static final int MAXIMO_POR_REQUISICAO = 1_000;

    public Quantidade {
        if (unidades <= 0) {
            throw new IllegalArgumentException("quantidade deve ser positiva: " + unidades);
        }
        if (unidades > MAXIMO_POR_REQUISICAO) {
            throw new IllegalArgumentException("quantidade acima do maximo de " + MAXIMO_POR_REQUISICAO);
        }
    }

    public static Quantidade de(int unidades) {
        return new Quantidade(unidades);
    }
}
