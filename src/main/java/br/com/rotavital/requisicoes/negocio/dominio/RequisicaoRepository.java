package br.com.rotavital.requisicoes.negocio.dominio;

import java.util.Optional;

/** Porta de persistencia da raiz Requisicao; implementada na camada de dados. */
public interface RequisicaoRepository {
    void salvar(Requisicao requisicao);

    Optional<Requisicao> buscar(RequisicaoId id);

    RequisicaoId proximoId();
}
