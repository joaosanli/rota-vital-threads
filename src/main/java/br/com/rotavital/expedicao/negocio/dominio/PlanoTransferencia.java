package br.com.rotavital.expedicao.negocio.dominio;

import java.time.Instant;
import java.util.Optional;

/**
 * Raiz do agregado da Expedicao.
 *
 * <p>Invariantes: um plano CANCELADO nunca volta a PREPARADO nem e coletado (comando atrasado
 * nao reabre a tentativa); um plano COLETADO nao pode ser cancelado; a coleta so e aceita
 * dentro da {@link JanelaColeta}; cancelar e idempotente.
 */
public class PlanoTransferencia {

    public enum Estado { PREPARADO, COLETADO, CANCELADO }

    private final String requisicaoId;
    private final String tentativaId;
    private final String fornecedorId;
    private final String insumoId;
    private final int quantidade;
    private final JanelaColeta janela;
    private Estado estado = Estado.PREPARADO;
    private Instant coletadoEm;
    private long versao;

    /** Estado gravavel da raiz (padrao Memento). {@code versao} = 0 para plano novo. */
    public record Memento(String requisicaoId, String tentativaId, String fornecedorId, String insumoId,
                          int quantidade, Instant coletaInicio, Instant coletaFim, Estado estado,
                          Instant coletadoEm, long versao) { }

    public static PlanoTransferencia reconstituir(Memento m) {
        PlanoTransferencia p = new PlanoTransferencia(m.requisicaoId(), m.tentativaId(), m.fornecedorId(),
                m.insumoId(), m.quantidade(), new JanelaColeta(m.coletaInicio(), m.coletaFim()));
        if (m.estado() == null || (m.estado() == Estado.COLETADO) != (m.coletadoEm() != null)) {
            throw new IllegalArgumentException("estado do plano gravado inconsistente");
        }
        p.estado = m.estado();
        p.coletadoEm = m.coletadoEm();
        p.versao = m.versao();
        return p;
    }

    public Memento memento() {
        return new Memento(requisicaoId, tentativaId, fornecedorId, insumoId, quantidade, janela.inicio(),
                janela.fim(), estado, coletadoEm, versao);
    }

    private PlanoTransferencia(String requisicaoId, String tentativaId, String fornecedorId,
                               String insumoId, int quantidade, JanelaColeta janela) {
        if (tentativaId == null || tentativaId.isBlank() || fornecedorId == null || fornecedorId.isBlank()) {
            throw new IllegalArgumentException("tentativa e fornecedor sao obrigatorios");
        }
        if (quantidade <= 0) {
            throw new IllegalArgumentException("quantidade deve ser positiva");
        }
        if (janela == null) {
            throw new IllegalArgumentException("janela de coleta obrigatoria");
        }
        this.requisicaoId = requisicaoId;
        this.tentativaId = tentativaId;
        this.fornecedorId = fornecedorId;
        this.insumoId = insumoId;
        this.quantidade = quantidade;
        this.janela = janela;
    }

    /** Fabrica: plano preparado com a janela padrao a partir do momento do preparo. */
    public static PlanoTransferencia preparar(String requisicaoId, String tentativaId, String fornecedorId,
                                              String insumoId, int quantidade, Instant agora) {
        return new PlanoTransferencia(requisicaoId, tentativaId, fornecedorId, insumoId, quantidade,
                JanelaColeta.padraoAPartirDe(agora));
    }

    public static PlanoTransferencia preparar(String requisicaoId, String tentativaId, String fornecedorId,
                                              String insumoId, int quantidade, JanelaColeta janela) {
        return new PlanoTransferencia(requisicaoId, tentativaId, fornecedorId, insumoId, quantidade, janela);
    }

    /** Compensacao: cancela o plano. Idempotente; rejeitado se o insumo ja foi coletado. */
    public void cancelar() {
        if (estado == Estado.COLETADO) {
            throw new IllegalStateException("Plano " + tentativaId + " ja foi coletado e nao pode ser cancelado");
        }
        estado = Estado.CANCELADO;
    }

    /** O transportador retirou o insumo. So dentro da janela e com o plano preparado. */
    public void registrarColeta(Instant momento) {
        if (estado == Estado.COLETADO) {
            return;
        }
        if (estado == Estado.CANCELADO) {
            throw new IllegalStateException("Plano " + tentativaId + " cancelado nao pode ser coletado");
        }
        if (!janela.contem(momento)) {
            throw new IllegalArgumentException("Coleta fora da janela " + janela.inicio() + " - " + janela.fim());
        }
        estado = Estado.COLETADO;
        coletadoEm = momento;
    }

    public boolean estaPreparado() {
        return estado == Estado.PREPARADO;
    }

    public String requisicaoId() { return requisicaoId; }
    public String tentativaId() { return tentativaId; }
    public String fornecedorId() { return fornecedorId; }
    public String insumoId() { return insumoId; }
    public int quantidade() { return quantidade; }
    public JanelaColeta janela() { return janela; }
    public Estado estado() { return estado; }
    public Optional<Instant> coletadoEm() { return Optional.ofNullable(coletadoEm); }
}
