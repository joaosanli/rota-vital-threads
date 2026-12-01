package br.com.rotavital.simulacao.negocio.dominio;

import java.util.Arrays;
import java.util.Locale;

/** Forma de executar o cruzamento (Parte 1 / Threads II). */
public enum ModoProcessamento {
    SEQUENCIAL, PLATAFORMA, VIRTUAL,
    /** Apenas didatico: demonstra a condicao de corrida. Nao usado em producao. */
    INSEGURO;

    public static ModoProcessamento de(String nome) {
        if (nome != null) {
            for (ModoProcessamento m : values()) {
                if (m.name().equalsIgnoreCase(nome.trim())) {
                    return m;
                }
            }
        }
        throw new IllegalArgumentException("modo inválido: " + nome + " (use "
                + String.join(" | ", Arrays.stream(values()).map(ModoProcessamento::nome).toList()) + ")");
    }

    public String nome() {
        return name().toLowerCase(Locale.ROOT);
    }
}
