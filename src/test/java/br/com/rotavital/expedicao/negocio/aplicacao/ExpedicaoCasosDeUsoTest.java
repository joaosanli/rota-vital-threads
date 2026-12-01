package br.com.rotavital.expedicao.negocio.aplicacao;

import br.com.rotavital.expedicao.dados.PlanoRepositoryMemoria;
import br.com.rotavital.expedicao.negocio.dominio.PlanoTransferencia;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExpedicaoCasosDeUsoTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");
    private final PlanoRepositoryMemoria repo = new PlanoRepositoryMemoria();
    private final PrepararTransferencia preparar = new PrepararTransferencia(repo, Clock.fixed(AGORA, ZoneOffset.UTC));

    @Test
    void prepararEIdempotenteENaoReabrePlanoCancelado() {
        assertThat(preparar.executar("REQ-1", "T1", "H-03", "I-01", 10)).isTrue();
        assertThat(preparar.executar("REQ-1", "T1", "H-03", "I-01", 10)).isTrue();
        new CancelarTransferencia(repo).executar("T1");
        new CancelarTransferencia(repo).executar("inexistente");
        assertThat(preparar.executar("REQ-1", "T1", "H-03", "I-01", 10)).isFalse();
        assertThat(new ConsultarPlano(repo).executar("T1").orElseThrow().estado())
                .isEqualTo(PlanoTransferencia.Estado.CANCELADO);
    }

    @Test
    void dadosInvalidosNaoGeramPlano() {
        assertThat(preparar.executar("REQ-1", "T2", "H-03", "I-01", 0)).isFalse();
        assertThat(repo.buscar("T2")).isEmpty();
    }

    @Test
    void registrarColetaUsaORelogio() {
        preparar.executar("REQ-1", "T3", "H-03", "I-01", 10);
        Clock dentroDaJanela = Clock.fixed(AGORA.plus(Duration.ofMinutes(90)), ZoneOffset.UTC);
        PlanoTransferencia p = new RegistrarColeta(repo, dentroDaJanela).executar("T3");
        assertThat(p.estado()).isEqualTo(PlanoTransferencia.Estado.COLETADO);
        assertThatThrownBy(() -> new RegistrarColeta(repo, dentroDaJanela).executar("T9"))
                .isInstanceOf(NoSuchElementException.class);
    }
}
