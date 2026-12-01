package br.com.rotavital.alocacao.negocio.dominio;

import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoConfirmada;
import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoIniciada;
import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoSemCandidato;
import br.com.rotavital.alocacao.negocio.dominio.eventos.EventoDeAlocacao;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Raiz do agregado Alocacao (contexto core). E o unico ponto de alteracao do agregado:
 * {@link Tentativa} so muda por meio dos metodos desta classe.
 *
 * <p>Invariantes protegidas:
 * <ol>
 *   <li>so entram no ranking ofertas com quantidade maior ou igual a solicitada;</li>
 *   <li>o hospital solicitante nunca e fornecedor de si mesmo;</li>
 *   <li>existe no maximo uma tentativa ativa;</li>
 *   <li>a tentativa ativa escolhe a oferta de menor pontuacao e reserva exatamente a
 *       quantidade solicitada;</li>
 *   <li>so confirma depois de reserva confirmada E preparo concluido;</li>
 *   <li>nova tentativa so comeca com reserva e preparo da anterior em estado terminal;
 *       comandos atrasados sobre tentativa terminal sao ignorados.</li>
 * </ol>
 *
 * <p>Os fatos relevantes para outros contextos ficam em {@link #retirarEventos()}.
 */
public class Alocacao {

    private final PedidoParaAlocar pedido;
    private final List<Tentativa> tentativas = new ArrayList<>();
    private final List<EventoDeAlocacao> eventos = new ArrayList<>();
    private EstadoAlocacao estado = EstadoAlocacao.ABERTA;
    private long versao;

    /** Estado gravavel da raiz (padrao Memento). {@code versao} = 0 para agregado novo. */
    public record Memento(String requisicaoId, String hospitalSolicitante, String insumoId, int quantidade,
                          EstadoAlocacao estado, List<Tentativa.Memento> tentativas, long versao) { }

    private Alocacao(PedidoParaAlocar pedido) {
        if (pedido == null) {
            throw new IllegalArgumentException("pedido obrigatorio");
        }
        this.pedido = pedido;
    }

    /** Fabrica: abre a alocacao de um pedido e registra {@link AlocacaoIniciada}. */
    public static Alocacao iniciar(PedidoParaAlocar pedido) {
        Alocacao alocacao = new Alocacao(pedido);
        alocacao.eventos.add(new AlocacaoIniciada(pedido.requisicaoId(), pedido.insumoId(),
                pedido.quantidade().unidades()));
        return alocacao;
    }

    /**
     * Reconstitui a raiz gravada. Rejeita estado que quebra a invariante de no maximo uma
     * tentativa ativa. Nao gera eventos (os fatos ja foram publicados).
     */
    public static Alocacao reconstituir(Memento m) {
        if (m.estado() == null || m.tentativas() == null) {
            throw new IllegalArgumentException("estado e tentativas obrigatorios");
        }
        Alocacao a = new Alocacao(new PedidoParaAlocar(m.requisicaoId(), m.hospitalSolicitante(), m.insumoId(),
                m.quantidade()));
        m.tentativas().forEach(t -> a.tentativas.add(Tentativa.reconstituir(t)));
        if (a.tentativas.stream().filter(Tentativa::ativa).count() > 1) {
            throw new IllegalArgumentException("alocacao gravada com mais de uma tentativa ativa");
        }
        a.estado = m.estado();
        a.versao = m.versao();
        return a;
    }

    public Memento memento() {
        return new Memento(requisicaoId(), pedido.hospitalSolicitante(), insumoId(), quantidadeSolicitada(), estado,
                tentativas.stream().map(Tentativa::memento).toList(), versao);
    }

    /** Ranqueia as ofertas e abre uma tentativa com a melhor. Retorna a solicitacao de reserva. */
    public Optional<SolicitacaoReserva> iniciarTentativa(List<Oferta> ofertas) {
        if (estado != EstadoAlocacao.ABERTA) {
            throw new IllegalStateException("Nao e possivel iniciar tentativa em " + estado);
        }
        Set<String> jaTentados = tentativas.stream().map(Tentativa::fornecedorId).collect(Collectors.toSet());

        Optional<Oferta> melhor = PoliticaDeRanking.selecionar(ofertas, pedido, jaTentados);
        if (melhor.isEmpty()) {
            estado = EstadoAlocacao.SEM_CANDIDATO;
            eventos.add(new AlocacaoSemCandidato(requisicaoId(), insumoId(), quantidadeSolicitada()));
            return Optional.empty();
        }
        String tentativaId = requisicaoId() + "-T" + (tentativas.size() + 1);
        tentativas.add(new Tentativa(tentativaId, melhor.get(), pedido.quantidade()));
        estado = EstadoAlocacao.RESERVA_PENDENTE;
        return Optional.of(solicitacaoPendente());
    }

    public SolicitacaoReserva solicitacaoPendente() {
        Tentativa t = tentativaAtiva().orElseThrow(() -> new IllegalStateException("Sem tentativa ativa"));
        return new SolicitacaoReserva(requisicaoId(), t.id(), t.fornecedorId(), insumoId(), t.quantidade());
    }

    public void registrarReservaConfirmada(String tentativaId) {
        Tentativa t = tentativa(tentativaId);
        t.reservaConfirmada();
        if (t.estado() == EstadoTentativa.RESERVADA) {
            estado = EstadoAlocacao.PREPARO_PENDENTE;
        }
    }

    public void registrarReservaRecusada(String tentativaId) {
        Tentativa t = tentativa(tentativaId);
        t.reservaRecusada();
        reavaliarAposEncerramento(t);
    }

    public void registrarPreparoConcluido(String tentativaId) {
        Tentativa t = tentativa(tentativaId);
        t.preparoConcluido();
        if (t.estado() == EstadoTentativa.CONFIRMADA && estado != EstadoAlocacao.CONFIRMADA) {
            estado = EstadoAlocacao.CONFIRMADA;
            eventos.add(new AlocacaoConfirmada(requisicaoId(), t.id(), t.fornecedorId(), insumoId(),
                    t.quantidade()));
        }
    }

    public void registrarPreparoFalhou(String tentativaId) {
        Tentativa t = tentativa(tentativaId);
        t.preparoFalhou();
        if (t.estado() == EstadoTentativa.COMPENSANDO) {
            estado = EstadoAlocacao.COMPENSANDO;
        }
    }

    public void registrarReservaLiberada(String tentativaId) {
        Tentativa t = tentativa(tentativaId);
        t.reservaLiberada();
        reavaliarAposEncerramento(t);
    }

    private void reavaliarAposEncerramento(Tentativa t) {
        if (t.estado() == EstadoTentativa.ENCERRADA && estado != EstadoAlocacao.CONFIRMADA) {
            estado = EstadoAlocacao.ABERTA;
        }
    }

    /** Devolve e limpa os eventos registrados desde a ultima chamada. */
    public List<EventoDeAlocacao> retirarEventos() {
        List<EventoDeAlocacao> copia = List.copyOf(eventos);
        eventos.clear();
        return copia;
    }

    public boolean concluida() {
        return estado.terminal();
    }

    public Optional<String> fornecedorConfirmado() {
        return estado != EstadoAlocacao.CONFIRMADA ? Optional.empty()
                : tentativas.stream().filter(t -> t.estado() == EstadoTentativa.CONFIRMADA)
                .map(Tentativa::fornecedorId).findFirst();
    }

    public Optional<Tentativa> tentativaAtiva() {
        return tentativas.stream().filter(Tentativa::ativa).findFirst();
    }

    private Tentativa tentativa(String id) {
        return tentativas.stream().filter(t -> t.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tentativa desconhecida: " + id));
    }

    public PedidoParaAlocar pedido() { return pedido; }
    public String requisicaoId() { return pedido.requisicaoId(); }
    public String insumoId() { return pedido.insumoId(); }
    public int quantidadeSolicitada() { return pedido.quantidade().unidades(); }
    public EstadoAlocacao estado() { return estado; }
    public List<Tentativa> tentativas() { return Collections.unmodifiableList(tentativas); }
}
