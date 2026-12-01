package br.com.rotavital.alocacao.negocio.dominio;

/** Objeto de valor: distancia rodoviaria em km entre fornecedor e solicitante. Nunca negativa. */
public record Distancia(int km) implements Comparable<Distancia> {

    public Distancia {
        if (km < 0) {
            throw new IllegalArgumentException("distancia nao pode ser negativa: " + km);
        }
    }

    public static Distancia emKm(int km) {
        return new Distancia(km);
    }

    @Override
    public int compareTo(Distancia outra) {
        return Integer.compare(km, outra.km);
    }
}
