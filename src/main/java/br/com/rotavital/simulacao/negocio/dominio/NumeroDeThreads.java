package br.com.rotavital.simulacao.negocio.dominio;

import java.util.List;

/** Objeto de valor: quantidade de threads do experimento, restrita as potencias de 2 medidas. */
public record NumeroDeThreads(int valor) {

    public static final List<Integer> PERMITIDOS = List.of(1, 2, 4, 8, 16, 32);

    public NumeroDeThreads {
        if (!PERMITIDOS.contains(valor)) {
            throw new IllegalArgumentException("threads deve ser um de " + PERMITIDOS);
        }
    }
}
