package br.com.rotavital.alocacao.negocio.aplicacao;

import br.com.rotavital.alocacao.negocio.dominio.Alocacao;
import br.com.rotavital.alocacao.negocio.dominio.AlocacaoRepository;
import br.com.rotavital.alocacao.negocio.dominio.EstadoAlocacao;
import br.com.rotavital.alocacao.negocio.dominio.Oferta;
import br.com.rotavital.alocacao.negocio.dominio.PedidoParaAlocar;
import br.com.rotavital.alocacao.negocio.dominio.SolicitacaoReserva;
import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoConfirmada;
import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoIniciada;
import br.com.rotavital.compartilhado.eventos.EventoDeDominio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Casos de uso da Alocacao com portas falsas (dubles), sem Spring nem banco. */
class ConfirmarAlocacaoTest {

    private final Map<String, Alocacao> banco = new HashMap<>();
    private final AlocacaoRepository repo = new AlocacaoRepository() {
        public Optional<Alocacao> buscar(String id) { return Optional.ofNullable(banco.get(id)); }
        public void salvar(Alocacao a) { banco.put(a.requisicaoId(), a); }
    };
    private final List<EventoDeDominio> publicados = new ArrayList<>();
    private final List<String> chamadas = new ArrayList<>();
    private boolean estoqueAceita = true;
    private boolean preparoFunciona = true;
    private boolean requisicaoDisponivel = true;

    private final OfertasDisponiveis ofertas = insumo -> List.of(new Oferta("H-02", 15, 10), new Oferta("H-03", 30, 30));
    private final ReservaDeEstoque estoque = new ReservaDeEstoque() {
        public boolean reservar(SolicitacaoReserva s) { chamadas.add("reservar " + s.hospitalId()); return estoqueAceita; }
        public void liberar(SolicitacaoReserva s) { chamadas.add("liberar " + s.hospitalId()); }
    };
    private final PreparoDeExpedicao expedicao = new PreparoDeExpedicao() {
        public boolean preparar(SolicitacaoReserva s) { chamadas.add("preparar " + s.hospitalId()); return preparoFunciona; }
        public void cancelar(SolicitacaoReserva s) { chamadas.add("cancelar " + s.hospitalId()); }
    };
    private final PedidosDeRequisicao pedidos = new PedidosDeRequisicao() {
        public Optional<PedidoParaAlocar> buscar(String id) {
            return "REQ-1".equals(id) ? Optional.of(new PedidoParaAlocar("REQ-1", "H-09", "I-01", 10)) : Optional.empty();
        }
        public boolean disponivelParaAlocacao(String id) { return requisicaoDisponivel; }
    };

    private IniciarAlocacao iniciar;
    private ConfirmarAlocacao confirmar;

    @BeforeEach
    void montar() {
        iniciar = new IniciarAlocacao(repo, pedidos, ofertas, publicados::add);
        confirmar = new ConfirmarAlocacao(repo, ofertas, estoque, expedicao, publicados::add);
    }

    @Test
    void caminhoFelizReservaPreparaConfirmaEPublica() {
        iniciar.executar("REQ-1");
        Alocacao a = confirmar.executar("REQ-1");

        assertThat(a.estado()).isEqualTo(EstadoAlocacao.CONFIRMADA);
        assertThat(chamadas).containsExactly("reservar H-03", "preparar H-03");
        assertThat(publicados).containsExactly(
                new AlocacaoIniciada("REQ-1", "I-01", 10),
                new AlocacaoConfirmada("REQ-1", "REQ-1-T1", "H-03", "I-01", 10));
    }

    @Test
    void preparoFalhandoCompensaEmOrdemETentaOutroHospital() {
        preparoFunciona = false;
        iniciar.executar("REQ-1");
        Alocacao a = confirmar.executar("REQ-1");

        assertThat(chamadas).containsExactly(
                "reservar H-03", "preparar H-03", "cancelar H-03", "liberar H-03",
                "reservar H-02", "preparar H-02", "cancelar H-02", "liberar H-02");
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.SEM_CANDIDATO);
    }

    @Test
    void reservaRecusadaNaoPreparaNemCompensa() {
        estoqueAceita = false;
        iniciar.executar("REQ-1");
        confirmar.executar("REQ-1");
        assertThat(chamadas).containsExactly("reservar H-03", "reservar H-02");
    }

    @Test
    void iniciarEIdempotenteEValidaARequisicao() {
        Alocacao a1 = iniciar.executar("REQ-1");
        assertThat(iniciar.executar("REQ-1")).isSameAs(a1);
        assertThat(publicados).hasSize(1);

        assertThatThrownBy(() -> iniciar.executar("REQ-404")).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> confirmar.executar("REQ-404")).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void requisicaoIndisponivelERecusada() {
        requisicaoDisponivel = false;
        assertThatThrownBy(() -> iniciar.executar("REQ-1")).isInstanceOf(IllegalStateException.class);
        assertThat(banco).isEmpty();
        assertThat(publicados).isEmpty();
    }

    @Test
    void consultarDevolveOQueFoiSalvo() {
        iniciar.executar("REQ-1");
        assertThat(new ConsultarAlocacao(repo).executar("REQ-1")).isPresent();
    }
}
