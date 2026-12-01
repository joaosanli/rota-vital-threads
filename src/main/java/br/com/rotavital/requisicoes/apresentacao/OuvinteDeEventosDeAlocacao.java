package br.com.rotavital.requisicoes.apresentacao;

import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoConfirmada;
import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoIniciada;
import br.com.rotavital.alocacao.negocio.dominio.eventos.AlocacaoSemCandidato;
import br.com.rotavital.alocacao.negocio.dominio.eventos.EventoDeAlocacao;
import br.com.rotavital.requisicoes.negocio.aplicacao.AcompanharAlocacao;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Adaptador de entrada orientado a eventos: consome a linguagem publicada da Alocacao
 * (em memoria, {@code @EventListener}) e chama o caso de uso do contexto Requisicoes.
 * Em uma extracao para microsservicos, este ouvinte passaria a ler de uma fila.
 */
@Component
public class OuvinteDeEventosDeAlocacao {

    private final AcompanharAlocacao acompanhar;

    public OuvinteDeEventosDeAlocacao(AcompanharAlocacao acompanhar) {
        this.acompanhar = acompanhar;
    }

    @EventListener
    public void aoReceber(EventoDeAlocacao evento) {
        switch (evento) {
            case AlocacaoIniciada e -> acompanhar.alocacaoIniciada(e.requisicaoId());
            case AlocacaoConfirmada e -> acompanhar.alocacaoConfirmada(e.requisicaoId(), e.fornecedorId());
            case AlocacaoSemCandidato e -> acompanhar.alocacaoSemCandidato(e.requisicaoId());
        }
    }
}
