package br.com.rotavital.requisicoes.aceite;

import br.com.rotavital.configuracao.MontagemEmMemoria;
import br.com.rotavital.expedicao.negocio.dominio.PlanoTransferencia;
import br.com.rotavital.requisicoes.negocio.dominio.Prioridade;
import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.SituacaoRequisicao;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.E;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Passos do cenario entre contextos: usa a composicao real (casos de uso, ACLs, evento
 * em memoria), sem Spring e sem banco.
 */
public class RequisicaoSteps {

    private final MontagemEmMemoria sistema = new MontagemEmMemoria();
    private Requisicao requisicao;
    private RuntimeException erro;

    @Dado("que o hospital {word} registrou uma requisição {word} de {int} unidades do insumo {word}")
    public void registrou(String hospital, String prioridade, int unidades, String insumo) {
        requisicao = sistema.registrarRequisicao.executar(hospital, insumo, unidades, Prioridade.valueOf(prioridade));
    }

    @E("que a requisição foi cancelada")
    public void cancelada() {
        sistema.cancelarRequisicao.executar(requisicao.id().valor());
    }

    @Quando("a alocação dessa requisição for iniciada e confirmada")
    public void iniciadaEConfirmada() {
        iniciada();
        sistema.confirmarAlocacao.executar(requisicao.id().valor());
    }

    @Quando("a alocação dessa requisição for iniciada")
    public void iniciada() {
        try {
            sistema.iniciarAlocacao.executar(requisicao.id().valor());
        } catch (IllegalStateException e) {
            erro = e;
        }
    }

    @Então("a requisição deve ficar {word}")
    public void situacao(String situacao) {
        assertThat(requisicao.situacao()).isEqualTo(SituacaoRequisicao.valueOf(situacao));
    }

    @E("o fornecedor da requisição deve ser {word}")
    public void fornecedor(String hospital) {
        assertThat(requisicao.fornecedor()).contains(hospital);
    }

    @E("o saldo de {word} em {word} deve ser {int}")
    public void saldo(String insumo, String hospital, int esperado) {
        assertThat(sistema.saldo(hospital, insumo)).isEqualTo(esperado);
    }

    @E("deve existir um plano de transferência PREPARADO para {word}")
    public void plano(String fornecedor) {
        PlanoTransferencia plano = sistema.planoRepo.buscar(requisicao.id().valor() + "-T1").orElseThrow();
        assertThat(plano.estado()).isEqualTo(PlanoTransferencia.Estado.PREPARADO);
        assertThat(plano.fornecedorId()).isEqualTo(fornecedor);
    }

    @Então("a alocação deve ser recusada")
    public void recusada() {
        assertThat(erro).isNotNull().hasMessageContaining("nao esta disponivel");
        assertThat(sistema.alocacaoRepo.buscar(requisicao.id().valor())).isEmpty();
    }
}
