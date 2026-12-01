package br.com.rotavital.configuracao;

import br.com.rotavital.alocacao.dados.AlocacaoRepositoryMemoria;
import br.com.rotavital.alocacao.dados.EstoqueAcl;
import br.com.rotavital.alocacao.dados.ExpedicaoAcl;
import br.com.rotavital.alocacao.dados.RequisicoesAcl;
import br.com.rotavital.alocacao.negocio.aplicacao.ConfirmarAlocacao;
import br.com.rotavital.alocacao.negocio.aplicacao.IniciarAlocacao;
import br.com.rotavital.alocacao.negocio.aplicacao.PreparoDeExpedicao;
import br.com.rotavital.alocacao.negocio.dominio.eventos.EventoDeAlocacao;
import br.com.rotavital.compartilhado.eventos.EventoDeDominio;
import br.com.rotavital.compartilhado.eventos.PublicadorDeEventos;
import br.com.rotavital.estoque.dados.EstoqueRepositoryMemoria;
import br.com.rotavital.estoque.negocio.aplicacao.ConsultarPosicoes;
import br.com.rotavital.estoque.negocio.aplicacao.LiberarReserva;
import br.com.rotavital.estoque.negocio.aplicacao.ReservarInsumo;
import br.com.rotavital.expedicao.dados.PlanoRepositoryMemoria;
import br.com.rotavital.expedicao.negocio.aplicacao.CancelarTransferencia;
import br.com.rotavital.expedicao.negocio.aplicacao.PrepararTransferencia;
import br.com.rotavital.requisicoes.apresentacao.OuvinteDeEventosDeAlocacao;
import br.com.rotavital.requisicoes.dados.RequisicaoRepositoryMemoria;
import br.com.rotavital.requisicoes.negocio.aplicacao.AcompanharAlocacao;
import br.com.rotavital.requisicoes.negocio.aplicacao.CancelarRequisicao;
import br.com.rotavital.requisicoes.negocio.aplicacao.ConsultarRequisicao;
import br.com.rotavital.requisicoes.negocio.aplicacao.RegistrarRequisicao;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Composicao real dos contextos para testes, sem Spring e sem banco: mesmas classes de
 * producao, com um publicador em memoria que entrega os eventos ao ouvinte de Requisicoes
 * (o papel do ApplicationEventPublisher).
 */
public class MontagemEmMemoria {

    public final Clock relogio = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
    public final EstoqueRepositoryMemoria estoqueRepo = new EstoqueRepositoryMemoria();
    public final PlanoRepositoryMemoria planoRepo = new PlanoRepositoryMemoria();
    public final RequisicaoRepositoryMemoria requisicaoRepo = new RequisicaoRepositoryMemoria();
    public final AlocacaoRepositoryMemoria alocacaoRepo = new AlocacaoRepositoryMemoria();
    public final List<EventoDeDominio> eventosPublicados = new ArrayList<>();

    public final RegistrarRequisicao registrarRequisicao;
    public final ConsultarRequisicao consultarRequisicao;
    public final CancelarRequisicao cancelarRequisicao;
    public final EstoqueAcl estoqueAcl;
    public final ExpedicaoAcl expedicaoAcl;
    public final RequisicoesAcl requisicoesAcl;
    public final PublicadorDeEventos publicador;
    public final IniciarAlocacao iniciarAlocacao;
    public final ConfirmarAlocacao confirmarAlocacao;

    public MontagemEmMemoria() {
        this(null);
    }

    /** @param expedicaoAlternativa substitui a Expedicao (para simular falhas); null usa a real. */
    public MontagemEmMemoria(PreparoDeExpedicao expedicaoAlternativa) {
        ContextosConfig cfg = new ContextosConfig();
        registrarRequisicao = cfg.registrarRequisicao(requisicaoRepo, relogio);
        consultarRequisicao = cfg.consultarRequisicao(requisicaoRepo);
        cancelarRequisicao = cfg.cancelarRequisicao(requisicaoRepo);
        AcompanharAlocacao acompanhar = cfg.acompanharAlocacao(requisicaoRepo);
        OuvinteDeEventosDeAlocacao ouvinte = new OuvinteDeEventosDeAlocacao(acompanhar);

        publicador = evento -> {
            eventosPublicados.add(evento);
            if (evento instanceof EventoDeAlocacao e) {
                ouvinte.aoReceber(e);
            }
        };

        estoqueAcl = new EstoqueAcl(new ConsultarPosicoes(estoqueRepo), new ReservarInsumo(estoqueRepo),
                new LiberarReserva(estoqueRepo));
        expedicaoAcl = new ExpedicaoAcl(cfg.prepararTransferencia(planoRepo, relogio),
                cfg.cancelarTransferencia(planoRepo));
        requisicoesAcl = new RequisicoesAcl(consultarRequisicao);
        PreparoDeExpedicao expedicao = expedicaoAlternativa != null ? expedicaoAlternativa : expedicaoAcl;

        iniciarAlocacao = cfg.iniciarAlocacao(alocacaoRepo, requisicoesAcl, estoqueAcl, publicador);
        confirmarAlocacao = cfg.confirmarAlocacao(alocacaoRepo, estoqueAcl, estoqueAcl, expedicao, publicador);
    }

    public PrepararTransferencia novaPreparacao() {
        return new PrepararTransferencia(planoRepo, relogio);
    }

    public CancelarTransferencia novoCancelamento() {
        return new CancelarTransferencia(planoRepo);
    }

    public int saldo(String hospital, String insumo) {
        return estoqueRepo.buscar(hospital, insumo).orElseThrow().saldo();
    }
}
