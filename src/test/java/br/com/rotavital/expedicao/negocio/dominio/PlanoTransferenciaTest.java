package br.com.rotavital.expedicao.negocio.dominio;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlanoTransferenciaTest {

    private static final Instant PREPARO = Instant.parse("2026-12-01T12:00:00Z");

    private PlanoTransferencia plano() {
        return PlanoTransferencia.preparar("REQ-1", "REQ-1-T1", "H-03", "I-01", 10, PREPARO);
    }

    @Test
    void janelaPadraoComecaUmaHoraDepoisEDuraDuas() {
        JanelaColeta j = plano().janela();
        assertThat(j.inicio()).isEqualTo(PREPARO.plus(Duration.ofHours(1)));
        assertThat(j.duracao()).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void janelaValidaNoConstrutor() {
        assertThatThrownBy(() -> new JanelaColeta(PREPARO, PREPARO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JanelaColeta(PREPARO, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JanelaColeta(PREPARO, PREPARO.plus(Duration.ofHours(13))))
                .isInstanceOf(IllegalArgumentException.class);
        JanelaColeta j = new JanelaColeta(PREPARO, PREPARO.plus(Duration.ofHours(1)));
        assertThat(j.contem(PREPARO)).isTrue();
        assertThat(j.contem(PREPARO.plus(Duration.ofHours(1)))).isTrue();
        assertThat(j.contem(PREPARO.minusSeconds(1))).isFalse();
    }

    @Test
    void coletaDentroDaJanela() {
        PlanoTransferencia p = plano();
        Instant momento = PREPARO.plus(Duration.ofMinutes(90));
        p.registrarColeta(momento);
        p.registrarColeta(momento); // repetida: idempotente
        assertThat(p.estado()).isEqualTo(PlanoTransferencia.Estado.COLETADO);
        assertThat(p.coletadoEm()).contains(momento);
        assertThat(p.estaPreparado()).isFalse();
    }

    @Test
    void coletaForaDaJanelaERejeitada() {
        PlanoTransferencia p = plano();
        assertThatThrownBy(() -> p.registrarColeta(PREPARO)).isInstanceOf(IllegalArgumentException.class);
        assertThat(p.estado()).isEqualTo(PlanoTransferencia.Estado.PREPARADO);
    }

    @Test
    void canceladoNaoEColetadoEColetadoNaoECancelado() {
        PlanoTransferencia cancelado = plano();
        cancelado.cancelar();
        cancelado.cancelar();
        assertThatThrownBy(() -> cancelado.registrarColeta(PREPARO.plus(Duration.ofMinutes(90))))
                .isInstanceOf(IllegalStateException.class);

        PlanoTransferencia coletado = plano();
        coletado.registrarColeta(PREPARO.plus(Duration.ofMinutes(90)));
        assertThatThrownBy(coletado::cancelar).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void mementoIdaEVoltaERejeitaInconsistencia() {
        PlanoTransferencia p = plano();
        p.registrarColeta(PREPARO.plus(Duration.ofMinutes(90)));
        PlanoTransferencia.Memento m = p.memento();
        assertThat(PlanoTransferencia.reconstituir(m).memento()).isEqualTo(m);

        var coletadoSemMomento = new PlanoTransferencia.Memento("REQ-1", "T1", "H-03", "I-01", 10, m.coletaInicio(),
                m.coletaFim(), PlanoTransferencia.Estado.COLETADO, null, 1);
        assertThatThrownBy(() -> PlanoTransferencia.reconstituir(coletadoSemMomento))
                .isInstanceOf(IllegalArgumentException.class);
        var semEstado = new PlanoTransferencia.Memento("REQ-1", "T1", "H-03", "I-01", 10, m.coletaInicio(),
                m.coletaFim(), null, null, 1);
        assertThatThrownBy(() -> PlanoTransferencia.reconstituir(semEstado))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validaDados() {
        assertThatThrownBy(() -> PlanoTransferencia.preparar("REQ-1", "T1", "H-03", "I-01", 0, PREPARO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PlanoTransferencia.preparar("REQ-1", "", "H-03", "I-01", 1, PREPARO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PlanoTransferencia.preparar("REQ-1", "T1", "H-03", "I-01", 1, (JanelaColeta) null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
