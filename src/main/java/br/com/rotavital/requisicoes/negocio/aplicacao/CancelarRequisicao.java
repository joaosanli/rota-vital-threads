package br.com.rotavital.requisicoes.negocio.aplicacao;

import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoRepository;

import java.util.NoSuchElementException;

/** Caso de uso: o solicitante cancela a requisicao (so enquanto REGISTRADA). */
public class CancelarRequisicao {

    private final RequisicaoRepository repositorio;
    private final ConsultarRequisicao consultar;

    public CancelarRequisicao(RequisicaoRepository repositorio) {
        this.repositorio = repositorio;
        this.consultar = new ConsultarRequisicao(repositorio);
    }

    public Requisicao executar(String id) {
        Requisicao requisicao = consultar.executar(id)
                .orElseThrow(() -> new NoSuchElementException("Requisicao inexistente: " + id));
        requisicao.cancelar();
        repositorio.salvar(requisicao);
        return requisicao;
    }
}
