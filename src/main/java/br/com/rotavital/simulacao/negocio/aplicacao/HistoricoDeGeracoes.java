package br.com.rotavital.simulacao.negocio.aplicacao;

import br.com.rotavital.simulacao.negocio.dominio.RegistroDeGeracao;

import java.util.List;

/** Porta: historico persistente das geracoes (PostgreSQL na camada de dados). */
public interface HistoricoDeGeracoes {

    void registrar(RegistroDeGeracao registro);

    /** Mais recentes primeiro. */
    List<RegistroDeGeracao> ultimas(int limite);
}
