package br.com.rotavital.expedicao.negocio.aplicacao;

import br.com.rotavital.expedicao.negocio.dominio.PlanoRepository;
import br.com.rotavital.expedicao.negocio.dominio.PlanoTransferencia;

import java.time.Clock;

/** Caso de uso: preparar o plano de transferencia (janela padrao definida no dominio). */
public class PrepararTransferencia {

    private final PlanoRepository repositorio;
    private final Clock relogio;

    public PrepararTransferencia(PlanoRepository repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    /** @return true se o plano esta preparado; false se ja foi cancelado ou os dados sao invalidos. */
    public boolean executar(String requisicaoId, String tentativaId, String fornecedorId,
                            String insumoId, int quantidade) {
        var existente = repositorio.buscar(tentativaId);
        if (existente.isPresent()) {
            return existente.get().estaPreparado();
        }
        try {
            repositorio.salvar(PlanoTransferencia.preparar(requisicaoId, tentativaId, fornecedorId, insumoId,
                    quantidade, relogio.instant()));
            return true;
        } catch (IllegalArgumentException dadosInvalidos) {
            return false;
        }
    }
}
