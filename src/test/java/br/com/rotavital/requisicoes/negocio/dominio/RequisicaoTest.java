package br.com.rotavital.requisicoes.negocio.dominio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Agregado Requisicao: ciclo de vida protegido pela raiz. */
class RequisicaoTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");

    private Requisicao nova(Prioridade prioridade) {
        return Requisicao.registrar(RequisicaoId.numero(1), "H-09", "I-01", Quantidade.de(10), prioridade, AGORA);
    }

    @Test
    void nasceRegistradaESemFornecedor() {
        Requisicao r = nova(Prioridade.URGENTE);
        assertThat(r.situacao()).isEqualTo(SituacaoRequisicao.REGISTRADA);
        assertThat(r.fornecedor()).isEmpty();
        assertThat(r.podeSerAlocada()).isTrue();
        assertThat(r.ehUrgente()).isTrue();
    }

    @Test
    void cicloCompletoAteAtendida() {
        Requisicao r = nova(Prioridade.ROTINA);
        r.encaminharParaAlocacao();
        r.encaminharParaAlocacao(); // evento duplicado: idempotente
        assertThat(r.situacao()).isEqualTo(SituacaoRequisicao.EM_ALOCACAO);
        r.registrarAtendimento("H-03");
        r.registrarAtendimento("H-03"); // idempotente
        assertThat(r.situacao()).isEqualTo(SituacaoRequisicao.ATENDIDA);
        assertThat(r.fornecedor()).contains("H-03");
        assertThat(r.podeSerAlocada()).isFalse();
    }

    @Test
    void naoAtendeSemPassarPelaAlocacao() {
        Requisicao r = nova(Prioridade.ROTINA);
        assertThatThrownBy(() -> r.registrarAtendimento("H-03")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(r::registrarFaltaDeFornecedor).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void solicitanteNaoPodeSerOProprioFornecedor() {
        Requisicao r = nova(Prioridade.ROTINA);
        r.encaminharParaAlocacao();
        assertThatThrownBy(() -> r.registrarAtendimento("H-09")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> r.registrarAtendimento(" ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void atendidaNaoTrocaDeFornecedor() {
        Requisicao r = nova(Prioridade.ROTINA);
        r.encaminharParaAlocacao();
        r.registrarAtendimento("H-03");
        assertThatThrownBy(() -> r.registrarAtendimento("H-02")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void semFornecedorETerminal() {
        Requisicao r = nova(Prioridade.ROTINA);
        r.encaminharParaAlocacao();
        r.registrarFaltaDeFornecedor();
        r.registrarFaltaDeFornecedor();
        assertThat(r.situacao()).isEqualTo(SituacaoRequisicao.SEM_FORNECEDOR);
        assertThat(r.situacao().terminal()).isTrue();
        assertThatThrownBy(r::encaminharParaAlocacao).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void soCancelaEnquantoRegistrada() {
        Requisicao r = nova(Prioridade.ROTINA);
        r.cancelar();
        r.cancelar();
        assertThat(r.situacao()).isEqualTo(SituacaoRequisicao.CANCELADA);
        assertThat(r.podeSerAlocada()).isFalse();
        assertThatThrownBy(r::encaminharParaAlocacao).isInstanceOf(IllegalStateException.class);

        Requisicao emAlocacao = nova(Prioridade.ROTINA);
        emAlocacao.encaminharParaAlocacao();
        assertThatThrownBy(emAlocacao::cancelar).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void prazoDependeDaPrioridade() {
        assertThat(nova(Prioridade.URGENTE).prazoDeAtendimento()).isEqualTo(AGORA.plus(Duration.ofHours(4)));
        assertThat(nova(Prioridade.ROTINA).prazoDeAtendimento()).isEqualTo(AGORA.plus(Duration.ofHours(48)));
        Requisicao urgente = nova(Prioridade.URGENTE);
        assertThat(urgente.atrasadaEm(AGORA.plus(Duration.ofHours(5)))).isTrue();
        assertThat(urgente.atrasadaEm(AGORA.plus(Duration.ofHours(1)))).isFalse();
        urgente.cancelar();
        assertThat(urgente.atrasadaEm(AGORA.plus(Duration.ofHours(5)))).isFalse();
    }

    @Test
    void validaCamposObrigatorios() {
        assertThatThrownBy(() -> Requisicao.registrar(RequisicaoId.numero(1), "", "I-01", Quantidade.de(1),
                Prioridade.ROTINA, AGORA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Requisicao.registrar(RequisicaoId.numero(1), "H-09", "I-01", Quantidade.de(1),
                null, AGORA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Requisicao.registrar(null, "H-09", "I-01", Quantidade.de(1),
                Prioridade.ROTINA, AGORA)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -5, 1001})
    void quantidadeForaDosLimitesERejeitada(int unidades) {
        assertThatThrownBy(() -> Quantidade.de(unidades)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "REQ-", "REQ-0", "req-1", "X-1"})
    void idForaDoFormatoERejeitado(String valor) {
        assertThatThrownBy(() -> new RequisicaoId(valor)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void idNoFormatoCorreto() {
        assertThat(RequisicaoId.numero(42)).isEqualTo(new RequisicaoId("REQ-42"));
        assertThat(RequisicaoId.numero(42).toString()).isEqualTo("REQ-42");
    }
}
