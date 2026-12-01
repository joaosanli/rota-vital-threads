package br.com.rotavital.alocacao.negocio.dominio;

import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoConfirmada;
import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoIniciada;
import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoSemCandidato;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Testes unitarios do agregado Alocacao: sem Spring, sem banco. */
class AlocacaoTest {

    private static final List<Oferta> OFERTAS = List.of(
            new Oferta("H-01", 8, 5), new Oferta("H-02", 15, 10), new Oferta("H-03", 30, 30));

    private Alocacao nova() {
        return Alocacao.iniciar(new PedidoParaAlocar("REQ-1", "H-09", "I-01", 10));
    }

    @Test
    @DisplayName("Invariante 1: oferta com saldo menor que o pedido nao entra no ranking")
    void descartaOfertaInsuficiente() {
        Alocacao a = nova();
        var s = a.iniciarTentativa(List.of(new Oferta("H-01", 8, 5)));
        assertThat(s).isEmpty();
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.SEM_CANDIDATO);
    }

    @Test
    @DisplayName("Invariante 2: o hospital solicitante nunca e fornecedor de si mesmo")
    void naoRecomendaOProprioHospitalSolicitante() {
        Alocacao a = Alocacao.iniciar(new PedidoParaAlocar("REQ-2", "H-03", "I-01", 10));
        SolicitacaoReserva s = a.iniciarTentativa(OFERTAS).orElseThrow();
        assertThat(s.hospitalId()).isEqualTo("H-02");
        assertThat(a.tentativaAtiva().orElseThrow().pontuacao()).isEqualTo(new Pontuacao(90));
    }

    @Test
    @DisplayName("Invariante 3: nao abre segunda tentativa com uma ativa")
    void naoAbreSegundaTentativaComUmaAtiva() {
        Alocacao a = nova();
        a.iniciarTentativa(OFERTAS);
        assertThatThrownBy(() -> a.iniciarTentativa(OFERTAS)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Invariante 4: escolhe a menor pontuacao e reserva a quantidade exata")
    void escolheMenorPontuacaoEReservaQuantidadeExata() {
        Alocacao a = nova();
        SolicitacaoReserva s = a.iniciarTentativa(OFERTAS).orElseThrow();
        assertThat(s.hospitalId()).isEqualTo("H-03");
        assertThat(s.quantidade()).isEqualTo(10);
        assertThat(s.tentativaId()).isEqualTo("REQ-1-T1");
        assertThat(a.tentativaAtiva().orElseThrow().pontuacao().valor()).isEqualTo(30);
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.RESERVA_PENDENTE);
    }

    @Test
    @DisplayName("Invariante 5: so confirma apos reserva E preparo")
    void soConfirmaAposReservaEPreparo() {
        Alocacao a = nova();
        String t = a.iniciarTentativa(OFERTAS).orElseThrow().tentativaId();
        a.registrarPreparoConcluido(t); // fora de ordem: ignorado
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.RESERVA_PENDENTE);
        a.registrarReservaConfirmada(t);
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.PREPARO_PENDENTE);
        assertThat(a.fornecedorConfirmado()).isEmpty();
        a.registrarPreparoConcluido(t);
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.CONFIRMADA);
        assertThat(a.fornecedorConfirmado()).contains("H-03");
        assertThat(a.concluida()).isTrue();
    }

    @Test
    @DisplayName("Invariante 6: nova tentativa so apos estados terminais e sem repetir hospital")
    void novaTentativaSoAposEstadosTerminais() {
        Alocacao a = nova();
        String t = a.iniciarTentativa(OFERTAS).orElseThrow().tentativaId();
        a.registrarReservaConfirmada(t);
        a.registrarPreparoFalhou(t);
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.COMPENSANDO);
        assertThatThrownBy(() -> a.iniciarTentativa(OFERTAS)).isInstanceOf(IllegalStateException.class);
        a.registrarReservaLiberada(t);
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.ABERTA);

        SolicitacaoReserva proxima = a.iniciarTentativa(OFERTAS).orElseThrow();
        assertThat(proxima.hospitalId()).isEqualTo("H-02");
        assertThat(proxima.tentativaId()).isEqualTo("REQ-1-T2");
    }

    @Test
    @DisplayName("Invariante 7: comando atrasado nao reabre tentativa encerrada")
    void comandoAtrasadoNaoReabreTentativaEncerrada() {
        Alocacao a = nova();
        String t = a.iniciarTentativa(OFERTAS).orElseThrow().tentativaId();
        a.registrarReservaRecusada(t);
        a.registrarReservaConfirmada(t); // atrasado
        a.registrarPreparoConcluido(t);  // atrasado
        assertThat(a.tentativas().get(0).estado()).isEqualTo(EstadoTentativa.ENCERRADA);
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.ABERTA);
    }

    @Test
    void tentativaDesconhecidaERejeitada() {
        Alocacao a = nova();
        a.iniciarTentativa(OFERTAS);
        assertThatThrownBy(() -> a.registrarReservaConfirmada("REQ-1-T9"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void semTentativaAtivaNaoHaSolicitacaoPendente() {
        assertThatThrownBy(() -> nova().solicitacaoPendente()).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void empateDePontuacaoVaiParaOMenorId() {
        Alocacao a = nova();
        var s = a.iniciarTentativa(List.of(new Oferta("H-09", 30, 20), new Oferta("H-04", 30, 20),
                new Oferta("H-05", 30, 20)));
        // H-09 e o proprio solicitante; entre H-04 e H-05 vence o menor id
        assertThat(s.orElseThrow().hospitalId()).isEqualTo("H-04");
    }

    @Test
    void registraEventosNaOrdemEOsEntregaUmaSoVez() {
        Alocacao a = nova();
        String t = a.iniciarTentativa(OFERTAS).orElseThrow().tentativaId();
        a.registrarReservaConfirmada(t);
        a.registrarPreparoConcluido(t);
        a.registrarPreparoConcluido(t); // repetido: nao gera segundo evento

        assertThat(a.retirarEventos()).containsExactly(
                new AlocacaoIniciada("REQ-1", "I-01", 10),
                new AlocacaoConfirmada("REQ-1", "REQ-1-T1", "H-03", "I-01", 10));
        assertThat(a.retirarEventos()).isEmpty();
    }

    @Test
    void semCandidatoGeraEvento() {
        Alocacao a = nova();
        a.retirarEventos();
        a.iniciarTentativa(List.of());
        assertThat(a.retirarEventos()).containsExactly(new AlocacaoSemCandidato("REQ-1", "I-01", 10));
    }

    @Test
    void pedidoObrigatorio() {
        assertThatThrownBy(() -> Alocacao.iniciar(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tentativaExpoeEstadoInterno() {
        Alocacao a = nova();
        String t = a.iniciarTentativa(OFERTAS).orElseThrow().tentativaId();
        a.registrarReservaConfirmada(t);
        a.registrarPreparoFalhou(t);
        Tentativa tentativa = a.tentativas().get(0);
        assertThat(tentativa.preparoTerminal()).isTrue();
        assertThat(tentativa.reservaTerminal()).isFalse();
        assertThat(tentativa.oferta().hospitalId()).isEqualTo("H-03");
        assertThatThrownBy(() -> a.tentativas().clear()).isInstanceOf(UnsupportedOperationException.class);
    }
}
