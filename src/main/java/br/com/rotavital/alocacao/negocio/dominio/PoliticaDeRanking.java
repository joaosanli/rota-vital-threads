package br.com.rotavital.alocacao.negocio.dominio;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servico de dominio: reproduz a selecao do MotorCruzamento. Descarta oferta que nao pode
 * atender o pedido (saldo insuficiente ou do proprio solicitante) e as ja tentadas, pontua
 * (distancia + penalidade de estoque baixo) e desempata pelo menor ID de fornecedor.
 */
public final class PoliticaDeRanking {

    private PoliticaDeRanking() {
    }

    public static Optional<Oferta> selecionar(List<Oferta> ofertas, PedidoParaAlocar pedido, Set<String> jaTentados) {
        return ofertas.stream()
                .filter(o -> o.podeAtender(pedido))
                .filter(o -> !jaTentados.contains(o.hospitalId()))
                .min(Comparator.comparing((Oferta o) -> o.pontuarPara(pedido.quantidade()))
                        .thenComparing(Oferta::hospitalId));
    }
}
