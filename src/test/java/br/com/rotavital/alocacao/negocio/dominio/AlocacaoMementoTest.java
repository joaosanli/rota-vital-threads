package br.com.rotavital.alocacao.negocio.dominio;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Gravar e reconstituir o agregado nao perde estado nem aceita estado invalido. */
class AlocacaoMementoTest {

    @Test
    void reconstituiComTentativasEstadoEVersaoSemRepetirEventos() {
        Alocacao a = Alocacao.iniciar(new PedidoParaAlocar("REQ-1", "H-09", "I-01", 10));
        String t = a.iniciarTentativa(List.of(new Oferta("H-02", 15, 10), new Oferta("H-03", 30, 30)))
                .orElseThrow().tentativaId();
        a.registrarReservaConfirmada(t);
        Alocacao.Memento m = a.memento();

        Alocacao copia = Alocacao.reconstituir(new Alocacao.Memento(m.requisicaoId(), m.hospitalSolicitante(),
                m.insumoId(), m.quantidade(), m.estado(), m.tentativas(), 7));

        assertThat(copia.memento()).isEqualTo(new Alocacao.Memento(m.requisicaoId(), m.hospitalSolicitante(),
                m.insumoId(), m.quantidade(), m.estado(), m.tentativas(), 7));
        assertThat(copia.estado()).isEqualTo(EstadoAlocacao.PREPARO_PENDENTE);
        assertThat(copia.tentativaAtiva().orElseThrow().pontuacao().valor()).isEqualTo(30);
        assertThat(copia.retirarEventos()).isEmpty();

        copia.registrarPreparoConcluido(t);
        assertThat(copia.fornecedorConfirmado()).contains("H-03");
    }

    @Test
    void rejeitaEstadoGravadoQueQuebraInvariantes() {
        var ativa1 = new Tentativa.Memento("REQ-1-T1", "H-03", 30, 30, 10, EstadoTentativa.RESERVA_PENDENTE, false, false);
        var ativa2 = new Tentativa.Memento("REQ-1-T2", "H-02", 15, 10, 10, EstadoTentativa.RESERVADA, false, false);
        assertThatThrownBy(() -> Alocacao.reconstituir(new Alocacao.Memento("REQ-1", "H-09", "I-01", 10,
                EstadoAlocacao.RESERVA_PENDENTE, List.of(ativa1, ativa2), 1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Alocacao.reconstituir(new Alocacao.Memento("REQ-1", "H-09", "I-01", 10,
                null, List.of(), 1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Alocacao.reconstituir(new Alocacao.Memento("REQ-1", "H-09", "I-01", 10,
                EstadoAlocacao.ABERTA, null, 1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Alocacao.reconstituir(new Alocacao.Memento("REQ-1", "H-09", "I-01", 0,
                EstadoAlocacao.ABERTA, List.of(), 1))).isInstanceOf(IllegalArgumentException.class);
        var semEstado = new Tentativa.Memento("REQ-1-T1", "H-03", 30, 30, 10, null, false, false);
        assertThatThrownBy(() -> Alocacao.reconstituir(new Alocacao.Memento("REQ-1", "H-09", "I-01", 10,
                EstadoAlocacao.ABERTA, List.of(semEstado), 1))).isInstanceOf(IllegalArgumentException.class);
    }
}
