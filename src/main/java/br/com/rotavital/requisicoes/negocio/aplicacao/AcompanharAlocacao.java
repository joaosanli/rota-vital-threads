package br.com.rotavital.requisicoes.negocio.aplicacao;

import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoRepository;

import java.util.function.Consumer;

/**
 * Caso de uso: atualiza a requisicao com o resultado da alocacao. Recebe apenas dados
 * primitivos; quem traduz os eventos do contexto Alocacao e o ouvinte na apresentacao.
 */
public class AcompanharAlocacao {

    private final RequisicaoRepository repositorio;
    private final ConsultarRequisicao consultar;

    public AcompanharAlocacao(RequisicaoRepository repositorio) {
        this.repositorio = repositorio;
        this.consultar = new ConsultarRequisicao(repositorio);
    }

    public void alocacaoIniciada(String requisicaoId) {
        atualizar(requisicaoId, Requisicao::encaminharParaAlocacao);
    }

    public void alocacaoConfirmada(String requisicaoId, String fornecedorId) {
        atualizar(requisicaoId, r -> r.registrarAtendimento(fornecedorId));
    }

    public void alocacaoSemCandidato(String requisicaoId) {
        atualizar(requisicaoId, Requisicao::registrarFaltaDeFornecedor);
    }

    private void atualizar(String requisicaoId, Consumer<Requisicao> comando) {
        consultar.executar(requisicaoId).ifPresent(r -> {
            comando.accept(r);
            repositorio.salvar(r);
        });
    }
}
