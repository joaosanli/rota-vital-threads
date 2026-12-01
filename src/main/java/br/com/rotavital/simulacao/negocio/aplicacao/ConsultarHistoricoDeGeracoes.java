package br.com.rotavital.simulacao.negocio.aplicacao;

import br.com.rotavital.simulacao.negocio.dominio.RegistroDeGeracao;

import java.util.List;

/** Caso de uso: as 20 geracoes mais recentes. */
public class ConsultarHistoricoDeGeracoes {

    public static final int LIMITE = 20;

    private final HistoricoDeGeracoes historico;

    public ConsultarHistoricoDeGeracoes(HistoricoDeGeracoes historico) {
        this.historico = historico;
    }

    public List<RegistroDeGeracao> executar() {
        return historico.ultimas(LIMITE);
    }
}
