package br.com.rotavital.alocacao.negocio.dominio;

/**
 * Entidade interna do agregado Alocacao: uma rodada de selecao de oferta. Os comandos sao
 * package-private: so a raiz {@code Alocacao} altera uma tentativa.
 */
public class Tentativa {

    private final String id;
    private final Oferta oferta;
    private final Pontuacao pontuacao;
    private final Quantidade quantidade;
    private EstadoTentativa estado = EstadoTentativa.RESERVA_PENDENTE;
    private boolean reservaTerminal;
    private boolean preparoTerminal;

    /** Estado gravavel da tentativa; so a raiz Alocacao o usa. */
    public record Memento(String id, String hospitalId, int quantidadeOfertada, int distanciaKm, int quantidade,
                          EstadoTentativa estado, boolean reservaTerminal, boolean preparoTerminal) { }

    Tentativa(String id, Oferta oferta, Quantidade quantidade) {
        this.id = id;
        this.oferta = oferta;
        this.quantidade = quantidade;
        this.pontuacao = oferta.pontuarPara(quantidade);
    }

    static Tentativa reconstituir(Memento m) {
        if (m.estado() == null) {
            throw new IllegalArgumentException("estado da tentativa obrigatorio");
        }
        Tentativa t = new Tentativa(m.id(), new Oferta(m.hospitalId(), m.quantidadeOfertada(), m.distanciaKm()),
                Quantidade.de(m.quantidade()));
        t.estado = m.estado();
        t.reservaTerminal = m.reservaTerminal();
        t.preparoTerminal = m.preparoTerminal();
        return t;
    }

    Memento memento() {
        return new Memento(id, oferta.hospitalId(), oferta.quantidade(), oferta.distancia().km(),
                quantidade.unidades(), estado, reservaTerminal, preparoTerminal);
    }

    public String id() { return id; }
    public Oferta oferta() { return oferta; }
    public String fornecedorId() { return oferta.hospitalId(); }
    public Pontuacao pontuacao() { return pontuacao; }
    public int quantidade() { return quantidade.unidades(); }
    public EstadoTentativa estado() { return estado; }
    public boolean reservaTerminal() { return reservaTerminal; }
    public boolean preparoTerminal() { return preparoTerminal; }

    public boolean ativa() {
        return estado.ativa();
    }

    void reservaConfirmada() {
        if (estado == EstadoTentativa.RESERVA_PENDENTE) {
            estado = EstadoTentativa.RESERVADA;
        }
    }

    /** Reserva recusada: nada foi reservado nem preparado; ambos ja sao terminais. */
    void reservaRecusada() {
        if (estado == EstadoTentativa.RESERVA_PENDENTE) {
            reservaTerminal = true;
            preparoTerminal = true;
            estado = EstadoTentativa.ENCERRADA;
        }
    }

    void preparoConcluido() {
        if (estado == EstadoTentativa.RESERVADA) {
            estado = EstadoTentativa.CONFIRMADA;
        }
    }

    void preparoFalhou() {
        if (estado == EstadoTentativa.RESERVADA) {
            preparoTerminal = true;
            estado = EstadoTentativa.COMPENSANDO;
        }
    }

    void reservaLiberada() {
        if (estado == EstadoTentativa.COMPENSANDO) {
            reservaTerminal = true;
            if (preparoTerminal) {
                estado = EstadoTentativa.ENCERRADA;
            }
        }
    }
}
