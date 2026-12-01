package br.com.rotavital.requisicoes.negocio.dominio;

import java.time.Instant;
import java.util.Optional;

/**
 * Raiz do agregado Requisicao: pedido de uma quantidade de um insumo por um hospital
 * solicitante. Nao tem setters; a situacao so muda pelos comandos abaixo, que rejeitam
 * transicoes invalidas.
 *
 * <p>Invariantes:
 * <ol>
 *   <li>so uma requisicao REGISTRADA pode ser cancelada;</li>
 *   <li>so REGISTRADA ou EM_ALOCACAO pode ser alocada;</li>
 *   <li>ATENDIDA e SEM_FORNECEDOR so a partir de EM_ALOCACAO; terminais nao mudam;</li>
 *   <li>o fornecedor nao pode ser o proprio hospital solicitante;</li>
 *   <li>repetir o mesmo fato (evento duplicado) nao altera o resultado.</li>
 * </ol>
 */
public class Requisicao {

    private final RequisicaoId id;
    private final String hospitalSolicitante;
    private final String insumoId;
    private final Quantidade quantidade;
    private final Prioridade prioridade;
    private final Instant registradaEm;
    private SituacaoRequisicao situacao = SituacaoRequisicao.REGISTRADA;
    private String fornecedor;
    private long versao;

    /**
     * Estado gravavel da raiz (padrao Memento): a camada de dados persiste e reconstitui o
     * agregado sem setters e sem conhecer os campos privados. {@code versao} = 0 para
     * agregado ainda nao persistido (controle otimista de concorrencia).
     */
    public record Memento(String id, String hospitalSolicitante, String insumoId, int quantidade,
                          Prioridade prioridade, Instant registradaEm, SituacaoRequisicao situacao,
                          String fornecedor, long versao) { }

    private Requisicao(RequisicaoId id, String hospitalSolicitante, String insumoId,
                       Quantidade quantidade, Prioridade prioridade, Instant registradaEm) {
        if (id == null || quantidade == null || registradaEm == null) {
            throw new IllegalArgumentException("id, quantidade e momento do registro sao obrigatorios");
        }
        if (hospitalSolicitante == null || hospitalSolicitante.isBlank() || insumoId == null || insumoId.isBlank()) {
            throw new IllegalArgumentException("hospital solicitante e insumo sao obrigatorios");
        }
        if (prioridade == null) {
            throw new IllegalArgumentException("prioridade obrigatoria");
        }
        this.id = id;
        this.hospitalSolicitante = hospitalSolicitante;
        this.insumoId = insumoId;
        this.quantidade = quantidade;
        this.prioridade = prioridade;
        this.registradaEm = registradaEm;
    }

    public static Requisicao registrar(RequisicaoId id, String hospitalSolicitante, String insumoId,
                                       Quantidade quantidade, Prioridade prioridade, Instant agora) {
        return new Requisicao(id, hospitalSolicitante, insumoId, quantidade, prioridade, agora);
    }

    /** Reconstitui a raiz gravada, revalidando as invariantes de construcao. */
    public static Requisicao reconstituir(Memento m) {
        Requisicao r = new Requisicao(new RequisicaoId(m.id()), m.hospitalSolicitante(), m.insumoId(),
                Quantidade.de(m.quantidade()), m.prioridade(), m.registradaEm());
        if (m.situacao() == null) {
            throw new IllegalArgumentException("situacao obrigatoria");
        }
        if (m.situacao() == SituacaoRequisicao.ATENDIDA && (m.fornecedor() == null || m.fornecedor().isBlank())) {
            throw new IllegalArgumentException("requisicao atendida exige fornecedor");
        }
        r.situacao = m.situacao();
        r.fornecedor = m.fornecedor();
        r.versao = m.versao();
        return r;
    }

    public Memento memento() {
        return new Memento(id.valor(), hospitalSolicitante, insumoId, quantidade.unidades(), prioridade,
                registradaEm, situacao, fornecedor, versao);
    }

    /** A Alocacao comecou a procurar fornecedor. Idempotente. */
    public void encaminharParaAlocacao() {
        if (situacao == SituacaoRequisicao.EM_ALOCACAO) {
            return;
        }
        exigir(situacao == SituacaoRequisicao.REGISTRADA, "encaminhar para alocacao");
        situacao = SituacaoRequisicao.EM_ALOCACAO;
    }

    /** Um fornecedor confirmou o atendimento. Idempotente para o mesmo fornecedor. */
    public void registrarAtendimento(String fornecedorId) {
        if (fornecedorId == null || fornecedorId.isBlank()) {
            throw new IllegalArgumentException("fornecedor obrigatorio");
        }
        if (fornecedorId.equals(hospitalSolicitante)) {
            throw new IllegalArgumentException("o hospital solicitante nao pode ser o proprio fornecedor");
        }
        if (situacao == SituacaoRequisicao.ATENDIDA && fornecedorId.equals(fornecedor)) {
            return;
        }
        exigir(situacao == SituacaoRequisicao.EM_ALOCACAO, "registrar atendimento");
        situacao = SituacaoRequisicao.ATENDIDA;
        fornecedor = fornecedorId;
    }

    /** Nenhuma oferta atende a requisicao. Idempotente. */
    public void registrarFaltaDeFornecedor() {
        if (situacao == SituacaoRequisicao.SEM_FORNECEDOR) {
            return;
        }
        exigir(situacao == SituacaoRequisicao.EM_ALOCACAO, "registrar falta de fornecedor");
        situacao = SituacaoRequisicao.SEM_FORNECEDOR;
    }

    /** O solicitante desistiu antes da alocacao comecar. */
    public void cancelar() {
        if (situacao == SituacaoRequisicao.CANCELADA) {
            return;
        }
        exigir(situacao == SituacaoRequisicao.REGISTRADA, "cancelar");
        situacao = SituacaoRequisicao.CANCELADA;
    }

    public boolean podeSerAlocada() {
        return situacao == SituacaoRequisicao.REGISTRADA || situacao == SituacaoRequisicao.EM_ALOCACAO;
    }

    public boolean ehUrgente() {
        return prioridade == Prioridade.URGENTE;
    }

    /** Momento limite para atender, conforme a prioridade. */
    public Instant prazoDeAtendimento() {
        return registradaEm.plus(prioridade.prazoDeAtendimento());
    }

    public boolean atrasadaEm(Instant agora) {
        return !situacao.terminal() && agora.isAfter(prazoDeAtendimento());
    }

    private void exigir(boolean condicao, String operacao) {
        if (!condicao) {
            throw new IllegalStateException("Nao e possivel " + operacao + " uma requisicao " + situacao);
        }
    }

    public RequisicaoId id() { return id; }
    public String hospitalSolicitante() { return hospitalSolicitante; }
    public String insumoId() { return insumoId; }
    public Quantidade quantidade() { return quantidade; }
    public Prioridade prioridade() { return prioridade; }
    public Instant registradaEm() { return registradaEm; }
    public SituacaoRequisicao situacao() { return situacao; }
    public Optional<String> fornecedor() { return Optional.ofNullable(fornecedor); }
}
