package br.com.rotavital.alocacao.negocio.dominio;

/**
 * Objeto de valor: quantidade de unidades solicitadas de um insumo. Imutavel e sempre
 * positiva (validada no construtor).
 */
public record Quantidade(int unidades) {

    public Quantidade {
        if (unidades <= 0) {
            throw new IllegalArgumentException("quantidade deve ser positiva: " + unidades);
        }
    }

    public static Quantidade de(int unidades) {
        return new Quantidade(unidades);
    }

    /** Estoque baixo: quem fica com menos do que o dobro do pedido apos atender. */
    public boolean deixariaEstoqueBaixo(int disponivel) {
        return disponivel < 2 * unidades;
    }

    public boolean cabeEm(int disponivel) {
        return disponivel >= unidades;
    }
}
