package br.com.rotavital.requisicoes.negocio.aplicacao;

import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoId;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoRepository;

import java.util.Optional;

/** Caso de uso (interface publica do contexto): consultar uma requisicao pelo id. */
public class ConsultarRequisicao {

    private final RequisicaoRepository repositorio;

    public ConsultarRequisicao(RequisicaoRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Vazio se o id nao existe ou nem tem o formato REQ-n. */
    public Optional<Requisicao> executar(String id) {
        try {
            return repositorio.buscar(new RequisicaoId(id));
        } catch (IllegalArgumentException formatoInvalido) {
            return Optional.empty();
        }
    }
}
