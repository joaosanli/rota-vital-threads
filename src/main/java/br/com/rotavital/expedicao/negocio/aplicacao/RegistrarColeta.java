package br.com.rotavital.expedicao.negocio.aplicacao;

import br.com.rotavital.expedicao.negocio.dominio.PlanoRepository;
import br.com.rotavital.expedicao.negocio.dominio.PlanoTransferencia;

import java.time.Clock;
import java.util.NoSuchElementException;

/** Caso de uso: o transportador informa que retirou o insumo. */
public class RegistrarColeta {

    private final PlanoRepository repositorio;
    private final Clock relogio;

    public RegistrarColeta(PlanoRepository repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    public PlanoTransferencia executar(String tentativaId) {
        PlanoTransferencia plano = repositorio.buscar(tentativaId)
                .orElseThrow(() -> new NoSuchElementException("Plano inexistente: " + tentativaId));
        plano.registrarColeta(relogio.instant());
        repositorio.salvar(plano);
        return plano;
    }
}
