package br.com.rotavital.requisicoes.negocio.aplicacao;

import br.com.rotavital.requisicoes.dados.RequisicaoRepositoryMemoria;
import br.com.rotavital.requisicoes.negocio.dominio.Prioridade;
import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.SituacaoRequisicao;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AcompanharAlocacaoTest {

    private final RequisicaoRepositoryMemoria repo = new RequisicaoRepositoryMemoria();
    private final RegistrarRequisicao registrar = new RegistrarRequisicao(repo,
            Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC));
    private final AcompanharAlocacao acompanhar = new AcompanharAlocacao(repo);
    private final ConsultarRequisicao consultar = new ConsultarRequisicao(repo);

    @Test
    void registraComIdSequencialEMomento() {
        Requisicao r1 = registrar.executar("H-09", "I-01", 10, Prioridade.URGENTE);
        Requisicao r2 = registrar.executar("H-08", "I-02", 3, Prioridade.ROTINA);
        assertThat(r1.id().valor()).isEqualTo("REQ-1");
        assertThat(r2.id().valor()).isEqualTo("REQ-2");
        assertThat(r1.registradaEm()).isEqualTo(Instant.parse("2026-12-01T12:00:00Z"));
    }

    @Test
    void eventosDeAlocacaoAtualizamASituacao() {
        String id = registrar.executar("H-09", "I-01", 10, Prioridade.URGENTE).id().valor();
        acompanhar.alocacaoIniciada(id);
        acompanhar.alocacaoConfirmada(id, "H-03");
        Requisicao r = consultar.executar(id).orElseThrow();
        assertThat(r.situacao()).isEqualTo(SituacaoRequisicao.ATENDIDA);
        assertThat(r.fornecedor()).contains("H-03");

        String outra = registrar.executar("H-09", "I-01", 50, Prioridade.ROTINA).id().valor();
        acompanhar.alocacaoIniciada(outra);
        acompanhar.alocacaoSemCandidato(outra);
        assertThat(consultar.executar(outra).orElseThrow().situacao()).isEqualTo(SituacaoRequisicao.SEM_FORNECEDOR);
    }

    @Test
    void eventoDeRequisicaoDesconhecidaEIgnorado() {
        acompanhar.alocacaoIniciada("REQ-99");
        acompanhar.alocacaoConfirmada("lixo", "H-03");
        assertThat(consultar.executar("REQ-99")).isEmpty();
        assertThat(consultar.executar("lixo")).isEmpty();
    }

    @Test
    void cancelar() {
        String id = registrar.executar("H-09", "I-01", 10, Prioridade.ROTINA).id().valor();
        CancelarRequisicao cancelar = new CancelarRequisicao(repo);
        assertThat(cancelar.executar(id).situacao()).isEqualTo(SituacaoRequisicao.CANCELADA);
        assertThatThrownBy(() -> cancelar.executar("REQ-99")).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void registrarRejeitaQuantidadeInvalida() {
        assertThatThrownBy(() -> registrar.executar("H-09", "I-01", 0, Prioridade.ROTINA))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
