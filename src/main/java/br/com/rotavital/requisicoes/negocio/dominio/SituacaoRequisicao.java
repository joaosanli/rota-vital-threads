package br.com.rotavital.requisicoes.negocio.dominio;

/** Ciclo de vida da requisicao. */
public enum SituacaoRequisicao {
    /** Registrada pelo hospital solicitante; ainda pode ser cancelada. */
    REGISTRADA,
    /** A Alocacao esta procurando fornecedor. */
    EM_ALOCACAO,
    /** Um fornecedor confirmou o atendimento. Terminal. */
    ATENDIDA,
    /** Nenhum fornecedor consegue atender. Terminal. */
    SEM_FORNECEDOR,
    /** Cancelada pelo solicitante antes da alocacao. Terminal. */
    CANCELADA;

    public boolean terminal() {
        return this == ATENDIDA || this == SEM_FORNECEDOR || this == CANCELADA;
    }
}
