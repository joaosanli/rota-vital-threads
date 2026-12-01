package br.com.rotavital.estoque.negocio.dominio;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PosicaoEstoqueTest {

    @Test
    void saldoEObjetoDeValorNuncaNegativo() {
        assertThatThrownBy(() -> Saldo.de(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Saldo.de(5).menos(6)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Saldo.de(5).mais(0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(Saldo.de(5).menos(5)).isEqualTo(Saldo.ZERO);
        assertThat(Saldo.de(5).mais(3)).isEqualTo(Saldo.de(8));
        assertThat(Saldo.de(5).cobre(5)).isTrue();
    }

    @Test
    void reservaEIdempotentePorTentativa() {
        PosicaoEstoque p = new PosicaoEstoque("H-03", "I-01", 30);
        assertThat(p.reservar("T1", 10)).isTrue();
        assertThat(p.reservar("T1", 10)).isTrue();
        assertThat(p.saldo()).isEqualTo(20);
        assertThat(p.reservado()).isEqualTo(10);
        assertThat(p.possuiReserva("T1")).isTrue();
    }

    @Test
    void recusaReservaSemSaldoSemAlterarNada() {
        PosicaoEstoque p = new PosicaoEstoque("H-01", "I-01", 8);
        assertThat(p.reservar("T1", 10)).isFalse();
        assertThat(p.saldo()).isEqualTo(8);
        assertThatThrownBy(() -> p.reservar("T2", 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void liberadaNaoReabrePorComandoAtrasado() {
        PosicaoEstoque p = new PosicaoEstoque("H-03", "I-01", 30);
        p.reservar("T1", 10);
        p.liberar("T1");
        p.liberar("T1");
        assertThat(p.saldo()).isEqualTo(30);
        assertThat(p.reservar("T1", 10)).isFalse();
        assertThat(p.possuiReserva("T1")).isFalse();
    }

    @Test
    void entradaRepoeSaldo() {
        PosicaoEstoque p = new PosicaoEstoque("H-03", "I-01", 0);
        p.registrarEntrada(12);
        assertThat(p.saldo()).isEqualTo(12);
        assertThatThrownBy(() -> p.registrarEntrada(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validaIdentificacao() {
        assertThatThrownBy(() -> new PosicaoEstoque("", "I-01", 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PosicaoEstoque("H-01", "I-01", (Saldo) null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
