package br.com.rotavital.alocacao.negocio.dominio;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Objetos de valor da Alocacao: imutaveis, iguais por valor e validados no construtor. */
class ObjetosDeValorAlocacaoTest {

    @Nested
    class QuantidadeTest {
        @ParameterizedTest
        @ValueSource(ints = {0, -1, -10})
        void rejeitaNaoPositiva(int unidades) {
            assertThatThrownBy(() -> Quantidade.de(unidades)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void igualdadePorValor() {
            assertThat(Quantidade.de(10)).isEqualTo(new Quantidade(10));
        }

        @Test
        void cabeEmEstoqueBaixo() {
            Quantidade dez = Quantidade.de(10);
            assertThat(dez.cabeEm(10)).isTrue();
            assertThat(dez.cabeEm(9)).isFalse();
            assertThat(dez.deixariaEstoqueBaixo(19)).isTrue();
            assertThat(dez.deixariaEstoqueBaixo(20)).isFalse();
        }
    }

    @Nested
    class DistanciaTest {
        @Test
        void rejeitaNegativa() {
            assertThatThrownBy(() -> Distancia.emKm(-1)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void zeroEValidaEComparavel() {
            assertThat(Distancia.emKm(0).km()).isZero();
            assertThat(Distancia.emKm(5)).isLessThan(Distancia.emKm(10));
        }
    }

    @Nested
    class PontuacaoTest {
        @Test
        void estoqueBaixoRecebePenalidadeDe80() {
            assertThat(Pontuacao.calcular(new Oferta("H-02", 15, 10), 10).valor()).isEqualTo(90);
            assertThat(Pontuacao.calcular(new Oferta("H-03", 30, 30), 10).valor()).isEqualTo(30);
        }

        @Test
        void rejeitaNegativaEComparaPorValor() {
            assertThatThrownBy(() -> new Pontuacao(-1)).isInstanceOf(IllegalArgumentException.class);
            assertThat(new Pontuacao(30).melhorQue(new Pontuacao(90))).isTrue();
            assertThat(new Pontuacao(90).compareTo(new Pontuacao(30))).isPositive();
        }
    }

    @Nested
    class OfertaTest {
        private final PedidoParaAlocar pedido = new PedidoParaAlocar("REQ-1", "H-09", "I-01", 10);

        @Test
        void validaNoConstrutor() {
            assertThatThrownBy(() -> new Oferta(" ", 1, 1)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Oferta("H-01", -1, 1)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Oferta("H-01", 1, -1)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Oferta("H-01", 1, null)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void podeAtenderSomenteComSaldoSuficienteEOutroHospital() {
            assertThat(new Oferta("H-03", 30, 30).podeAtender(pedido)).isTrue();
            assertThat(new Oferta("H-01", 8, 5).podeAtender(pedido)).isFalse();
            assertThat(new Oferta("H-09", 30, 1).podeAtender(pedido)).isFalse();
        }
    }

    @Nested
    class PedidoESolicitacaoTest {
        @Test
        void pedidoValidaCampos() {
            assertThatThrownBy(() -> new PedidoParaAlocar("", "H-09", "I-01", 1))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new PedidoParaAlocar("REQ-1", "", "I-01", 1))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new PedidoParaAlocar("REQ-1", "H-09", "I-01", (Quantidade) null))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new PedidoParaAlocar("REQ-1", "H-09", "I-01", 0))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void solicitacaoValidaCampos() {
            assertThatThrownBy(() -> new SolicitacaoReserva("REQ-1", "", "H-01", "I-01", 1))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new SolicitacaoReserva("REQ-1", "T1", "H-01", "I-01", 0))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void politicaIgnoraHospitaisJaTentados() {
            var pedido = new PedidoParaAlocar("REQ-1", "H-09", "I-01", 10);
            var ofertas = List.of(new Oferta("H-02", 15, 10), new Oferta("H-03", 30, 30));
            assertThat(PoliticaDeRanking.selecionar(ofertas, pedido, java.util.Set.of("H-03")))
                    .map(Oferta::hospitalId).contains("H-02");
        }
    }

    @Test
    void estadosTerminais() {
        assertThat(EstadoAlocacao.CONFIRMADA.terminal()).isTrue();
        assertThat(EstadoAlocacao.SEM_CANDIDATO.terminal()).isTrue();
        assertThat(EstadoAlocacao.COMPENSANDO.terminal()).isFalse();
        assertThat(EstadoTentativa.CONFIRMADA.ativa()).isFalse();
        assertThat(EstadoTentativa.RESERVADA.ativa()).isTrue();
    }
}
