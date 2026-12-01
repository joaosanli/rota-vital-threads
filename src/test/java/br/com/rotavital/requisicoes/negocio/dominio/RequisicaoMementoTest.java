package br.com.rotavital.requisicoes.negocio.dominio;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequisicaoMementoTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");

    @Test
    void idaEVolta() {
        Requisicao r = Requisicao.registrar(RequisicaoId.numero(3), "H-09", "I-01", Quantidade.de(10),
                Prioridade.URGENTE, AGORA);
        r.encaminharParaAlocacao();
        r.registrarAtendimento("H-03");
        Requisicao.Memento m = r.memento();
        Requisicao copia = Requisicao.reconstituir(m);
        assertThat(copia.memento()).isEqualTo(m);
        assertThat(copia.fornecedor()).contains("H-03");
        assertThat(m.versao()).isZero();
    }

    @Test
    void rejeitaEstadoInconsistente() {
        assertThatThrownBy(() -> Requisicao.reconstituir(new Requisicao.Memento("REQ-1", "H-09", "I-01", 10,
                Prioridade.ROTINA, AGORA, SituacaoRequisicao.ATENDIDA, null, 1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Requisicao.reconstituir(new Requisicao.Memento("REQ-1", "H-09", "I-01", 10,
                Prioridade.ROTINA, AGORA, null, null, 1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Requisicao.reconstituir(new Requisicao.Memento("XX", "H-09", "I-01", 10,
                Prioridade.ROTINA, AGORA, SituacaoRequisicao.REGISTRADA, null, 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
