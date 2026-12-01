package br.com.rotavital.expedicao.negocio.dominio;

import java.time.Duration;
import java.time.Instant;

/**
 * Objeto de valor: intervalo em que o transportador retira o insumo. Termina depois de
 * comecar e dura no maximo 12 horas.
 */
public record JanelaColeta(Instant inicio, Instant fim) {

    public static final Duration ANTECEDENCIA_PADRAO = Duration.ofHours(1);
    public static final Duration DURACAO_PADRAO = Duration.ofHours(2);
    public static final Duration DURACAO_MAXIMA = Duration.ofHours(12);

    public JanelaColeta {
        if (inicio == null || fim == null || !fim.isAfter(inicio)) {
            throw new IllegalArgumentException("a janela de coleta deve terminar depois de comecar");
        }
        if (Duration.between(inicio, fim).compareTo(DURACAO_MAXIMA) > 0) {
            throw new IllegalArgumentException("a janela de coleta dura no maximo " + DURACAO_MAXIMA.toHours() + " h");
        }
    }

    /** Janela padrao: comeca 1 h depois do preparo e dura 2 h. */
    public static JanelaColeta padraoAPartirDe(Instant preparadoEm) {
        Instant inicio = preparadoEm.plus(ANTECEDENCIA_PADRAO);
        return new JanelaColeta(inicio, inicio.plus(DURACAO_PADRAO));
    }

    public boolean contem(Instant momento) {
        return !momento.isBefore(inicio) && !momento.isAfter(fim);
    }

    public Duration duracao() {
        return Duration.between(inicio, fim);
    }
}
