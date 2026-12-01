package br.com.rotavital.requisicoes.negocio.dominio;

import java.time.Duration;

/** Grau de urgencia da requisicao e o prazo maximo para atende-la. */
public enum Prioridade {
    URGENTE(Duration.ofHours(4)),
    ROTINA(Duration.ofHours(48));

    private final Duration prazoDeAtendimento;

    Prioridade(Duration prazoDeAtendimento) {
        this.prazoDeAtendimento = prazoDeAtendimento;
    }

    public Duration prazoDeAtendimento() {
        return prazoDeAtendimento;
    }
}
