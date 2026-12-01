package br.com.rotavital.estoque.negocio.dominio;

/** Objeto de valor: unidades disponiveis de um insumo. Imutavel e nunca negativo. */
public record Saldo(int unidades) {

    public static final Saldo ZERO = new Saldo(0);

    public Saldo {
        if (unidades < 0) {
            throw new IllegalArgumentException("saldo nao pode ser negativo: " + unidades);
        }
    }

    public static Saldo de(int unidades) {
        return new Saldo(unidades);
    }

    public boolean cobre(int quantidade) {
        return unidades >= quantidade;
    }

    /** Novo saldo com a retirada; rejeita retirada maior que o disponivel. */
    public Saldo menos(int quantidade) {
        exigirPositiva(quantidade);
        return new Saldo(unidades - quantidade);
    }

    public Saldo mais(int quantidade) {
        exigirPositiva(quantidade);
        return new Saldo(unidades + quantidade);
    }

    private static void exigirPositiva(int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("quantidade deve ser positiva: " + quantidade);
        }
    }
}
