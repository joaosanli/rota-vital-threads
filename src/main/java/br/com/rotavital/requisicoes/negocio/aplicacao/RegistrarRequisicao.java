package br.com.rotavital.requisicoes.negocio.aplicacao;

import br.com.rotavital.requisicoes.negocio.dominio.Prioridade;
import br.com.rotavital.requisicoes.negocio.dominio.Quantidade;
import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoRepository;

import java.time.Clock;

/** Caso de uso: registrar uma requisicao com identificador sequencial (REQ-n). */
public class RegistrarRequisicao {

    private final RequisicaoRepository repositorio;
    private final Clock relogio;

    public RegistrarRequisicao(RequisicaoRepository repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    public Requisicao executar(String hospitalSolicitante, String insumoId, int quantidade, Prioridade prioridade) {
        Quantidade qtd = Quantidade.de(quantidade);
        Requisicao requisicao = Requisicao.registrar(repositorio.proximoId(), hospitalSolicitante, insumoId,
                qtd, prioridade, relogio.instant());
        repositorio.salvar(requisicao);
        return requisicao;
    }
}
