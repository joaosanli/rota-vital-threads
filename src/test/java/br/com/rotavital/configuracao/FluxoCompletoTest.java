package br.com.rotavital.configuracao;

import br.com.rotavital.alocacao.dados.ExpedicaoAcl;
import br.com.rotavital.alocacao.negocio.aplicacao.PreparoDeExpedicao;
import br.com.rotavital.alocacao.negocio.dominio.Alocacao;
import br.com.rotavital.alocacao.negocio.dominio.EstadoAlocacao;
import br.com.rotavital.alocacao.negocio.dominio.SolicitacaoReserva;
import br.com.rotavital.expedicao.negocio.dominio.PlanoTransferencia;
import br.com.rotavital.requisicoes.negocio.dominio.Prioridade;
import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.SituacaoRequisicao;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Fluxo atravessando os contextos com a composicao real (sem Spring e sem banco). */
class FluxoCompletoTest {

    @Test
    void requisicaoUrgenteViraAlocacaoConfirmadaComReservaPlanoERequisicaoAtendida() {
        var m = new MontagemEmMemoria();
        Requisicao req = m.registrarRequisicao.executar("H-09", "I-01", 10, Prioridade.URGENTE);

        Alocacao a = m.iniciarAlocacao.executar(req.id().valor());
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.RESERVA_PENDENTE);
        assertThat(m.saldo("H-03", "I-01")).isEqualTo(30); // nada reservado ate confirmar
        assertThat(req.situacao()).isEqualTo(SituacaoRequisicao.EM_ALOCACAO);

        a = m.confirmarAlocacao.executar(req.id().valor());

        assertThat(a.estado()).isEqualTo(EstadoAlocacao.CONFIRMADA);
        assertThat(m.saldo("H-03", "I-01")).isEqualTo(20);
        PlanoTransferencia plano = m.planoRepo.buscar(a.tentativas().get(0).id()).orElseThrow();
        assertThat(plano.estado()).isEqualTo(PlanoTransferencia.Estado.PREPARADO);
        assertThat(plano.fornecedorId()).isEqualTo("H-03");
        assertThat(req.situacao()).isEqualTo(SituacaoRequisicao.ATENDIDA);
        assertThat(req.fornecedor()).contains("H-03");
    }

    @Test
    void semOfertaSuficienteTerminaSemReservarERequisicaoFicaSemFornecedor() {
        var m = new MontagemEmMemoria();
        Requisicao req = m.registrarRequisicao.executar("H-09", "I-01", 50, Prioridade.URGENTE);
        m.iniciarAlocacao.executar(req.id().valor());
        Alocacao a = m.confirmarAlocacao.executar(req.id().valor());
        assertThat(a.estado()).isEqualTo(EstadoAlocacao.SEM_CANDIDATO);
        assertThat(m.saldo("H-03", "I-01")).isEqualTo(30);
        assertThat(req.situacao()).isEqualTo(SituacaoRequisicao.SEM_FORNECEDOR);
    }

    @Test
    void falhaNoPreparoCompensaELiberaReservaEUsaProximaOferta() {
        // expedicao que falha na primeira tentativa e funciona nas demais
        var falhaUmaVez = new PreparoDeExpedicao() {
            boolean primeira = true;
            ExpedicaoAcl real;

            @Override
            public boolean preparar(SolicitacaoReserva s) {
                if (primeira) {
                    primeira = false;
                    real.preparar(s);   // plano chegou a existir
                    return false;       // mas o preparo falhou
                }
                return real.preparar(s);
            }

            @Override
            public void cancelar(SolicitacaoReserva s) {
                real.cancelar(s);
            }
        };
        var m = new MontagemEmMemoria(falhaUmaVez);
        falhaUmaVez.real = m.expedicaoAcl;

        Requisicao req = m.registrarRequisicao.executar("H-09", "I-01", 10, Prioridade.URGENTE);
        String id = req.id().valor();
        m.iniciarAlocacao.executar(id);
        Alocacao a = m.confirmarAlocacao.executar(id);

        assertThat(a.estado()).isEqualTo(EstadoAlocacao.CONFIRMADA);
        assertThat(a.tentativas()).hasSize(2);
        assertThat(a.tentativas().get(0).fornecedorId()).isEqualTo("H-03");
        assertThat(m.saldo("H-03", "I-01")).isEqualTo(30);                  // reserva da 1a tentativa liberada
        assertThat(a.tentativas().get(1).fornecedorId()).isEqualTo("H-02");
        assertThat(m.saldo("H-02", "I-01")).isEqualTo(5);                   // 2a tentativa reservou 10 de 15
        assertThat(m.planoRepo.buscar(id + "-T1").orElseThrow().estado())
                .isEqualTo(PlanoTransferencia.Estado.CANCELADO);
        assertThat(req.fornecedor()).contains("H-02");
    }

    @Test
    void iniciarEIdempotentePorRequisicao() {
        var m = new MontagemEmMemoria();
        String id = m.registrarRequisicao.executar("H-09", "I-01", 10, Prioridade.ROTINA).id().valor();
        Alocacao a1 = m.iniciarAlocacao.executar(id);
        Alocacao a2 = m.iniciarAlocacao.executar(id);
        assertThat(a2).isSameAs(a1);
        assertThat(a1.tentativas()).hasSize(1);
        assertThat(m.eventosPublicados).hasSize(1);
    }
}
