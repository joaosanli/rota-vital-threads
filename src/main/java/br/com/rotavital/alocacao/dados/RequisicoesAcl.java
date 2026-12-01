package br.com.rotavital.alocacao.dados;

import br.com.rotavital.alocacao.negocio.aplicacao.PedidosDeRequisicao;
import br.com.rotavital.alocacao.negocio.dominio.PedidoParaAlocar;
import br.com.rotavital.requisicoes.negocio.aplicacao.ConsultarRequisicao;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Camada anticorrupcao: traduz a {@code Requisicao} do contexto Requisicoes (pela interface
 * publica {@link ConsultarRequisicao}) para o {@link PedidoParaAlocar} da Alocacao. Nenhuma
 * tabela ou repositorio de Requisicoes e acessado diretamente.
 */
@Component
public class RequisicoesAcl implements PedidosDeRequisicao {

    private final ConsultarRequisicao consultar;

    public RequisicoesAcl(ConsultarRequisicao consultar) {
        this.consultar = consultar;
    }

    @Override
    public Optional<PedidoParaAlocar> buscar(String requisicaoId) {
        return consultar.executar(requisicaoId).map(r -> new PedidoParaAlocar(
                r.id().valor(), r.hospitalSolicitante(), r.insumoId(), r.quantidade().unidades()));
    }

    @Override
    public boolean disponivelParaAlocacao(String requisicaoId) {
        return consultar.executar(requisicaoId).map(r -> r.podeSerAlocada()).orElse(false);
    }
}
