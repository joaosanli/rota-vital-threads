package br.com.rotavital.simulacao.negocio.dominio;

/** Objeto de valor: numero de requisicoes sinteticas da base (1 a 5 milhoes). */
public record TamanhoDaBase(int requisicoes) {

    public static final int MAXIMO = 5_000_000;

    public TamanhoDaBase {
        if (requisicoes < 1 || requisicoes > MAXIMO) {
            throw new IllegalArgumentException("requisicoes deve estar entre 1 e " + MAXIMO);
        }
    }
}
