package br.com.rotavital.estoque.negocio.dominio;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Raiz do agregado do Estoque: saldo de um insumo em um hospital.
 *
 * <p>Invariantes: o saldo nunca fica negativo (garantido por {@link Saldo}); reservar e
 * liberar sao idempotentes por tentativaId; uma tentativa ja liberada nao pode ser
 * reaberta por comando atrasado; entrada exige quantidade positiva.
 */
public class PosicaoEstoque {

    private final String hospitalId;
    private final String insumoId;
    private Saldo saldo;
    private final Map<String, Integer> reservas = new HashMap<>();
    private final Set<String> liberadas = new HashSet<>();
    private long versao;

    /** Estado gravavel da raiz (padrao Memento). {@code versao} = 0 para posicao nova. */
    public record Memento(String hospitalId, String insumoId, int saldo, Map<String, Integer> reservas,
                          Set<String> liberadas, long versao) { }

    public static PosicaoEstoque reconstituir(Memento m) {
        PosicaoEstoque p = new PosicaoEstoque(m.hospitalId(), m.insumoId(), Saldo.de(m.saldo()));
        if (m.reservas() != null) {
            m.reservas().forEach((tentativa, qtd) -> {
                if (qtd == null || qtd <= 0) {
                    throw new IllegalArgumentException("reserva gravada invalida: " + tentativa);
                }
                p.reservas.put(tentativa, qtd);
            });
        }
        if (m.liberadas() != null) {
            p.liberadas.addAll(m.liberadas());
        }
        p.versao = m.versao();
        return p;
    }

    public synchronized Memento memento() {
        return new Memento(hospitalId, insumoId, saldo.unidades(), Map.copyOf(reservas), Set.copyOf(liberadas), versao);
    }

    public PosicaoEstoque(String hospitalId, String insumoId, Saldo saldoInicial) {
        if (hospitalId == null || hospitalId.isBlank() || insumoId == null || insumoId.isBlank()) {
            throw new IllegalArgumentException("hospital e insumo sao obrigatorios");
        }
        if (saldoInicial == null) {
            throw new IllegalArgumentException("saldo inicial obrigatorio");
        }
        this.hospitalId = hospitalId;
        this.insumoId = insumoId;
        this.saldo = saldoInicial;
    }

    public PosicaoEstoque(String hospitalId, String insumoId, int saldoInicial) {
        this(hospitalId, insumoId, Saldo.de(saldoInicial));
    }

    /** @return true se a reserva foi feita agora ou ja existia para a tentativa. */
    public synchronized boolean reservar(String tentativaId, int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("quantidade deve ser positiva");
        }
        if (reservas.containsKey(tentativaId)) {
            return true;
        }
        if (liberadas.contains(tentativaId) || !saldo.cobre(quantidade)) {
            return false;
        }
        saldo = saldo.menos(quantidade);
        reservas.put(tentativaId, quantidade);
        return true;
    }

    /** Devolve ao saldo as unidades da tentativa (compensacao). Idempotente. */
    public synchronized void liberar(String tentativaId) {
        Integer quantidade = reservas.remove(tentativaId);
        if (quantidade != null) {
            saldo = saldo.mais(quantidade);
        }
        liberadas.add(tentativaId);
    }

    /** Reposicao de unidades (ex.: chegada de lote). */
    public synchronized void registrarEntrada(int quantidade) {
        saldo = saldo.mais(quantidade);
    }

    public synchronized int reservado() {
        return reservas.values().stream().mapToInt(Integer::intValue).sum();
    }

    public synchronized boolean possuiReserva(String tentativaId) {
        return reservas.containsKey(tentativaId);
    }

    public String hospitalId() { return hospitalId; }
    public String insumoId() { return insumoId; }
    public synchronized int saldo() { return saldo.unidades(); }
}
