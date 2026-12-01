package br.com.rotavital.alocacao.negocio.aplicacao;

import br.com.rotavital.alocacao.negocio.dominio.Alocacao;
import br.com.rotavital.alocacao.negocio.dominio.AlocacaoRepository;
import br.com.rotavital.alocacao.negocio.dominio.PedidoParaAlocar;
import br.com.rotavital.compartilhado.eventos.PublicadorDeEventos;

import java.util.NoSuchElementException;

/**
 * Caso de uso: le o pedido da requisicao, ranqueia as ofertas e abre a primeira tentativa
 * (fica RESERVA_PENDENTE ou SEM_CANDIDATO). Publica os eventos registrados pela raiz.
 */
public class IniciarAlocacao {

    private final AlocacaoRepository repositorio;
    private final PedidosDeRequisicao pedidos;
    private final OfertasDisponiveis ofertas;
    private final PublicadorDeEventos publicador;

    public IniciarAlocacao(AlocacaoRepository repositorio, PedidosDeRequisicao pedidos,
                           OfertasDisponiveis ofertas, PublicadorDeEventos publicador) {
        this.repositorio = repositorio;
        this.pedidos = pedidos;
        this.ofertas = ofertas;
        this.publicador = publicador;
    }

    /**
     * Idempotente por requisicaoId: repetir o comando devolve a alocacao existente.
     *
     * @throws NoSuchElementException se a requisicao nao existe
     * @throws IllegalStateException  se a requisicao nao esta disponivel (ex.: cancelada)
     */
    public Alocacao executar(String requisicaoId) {
        var existente = repositorio.buscar(requisicaoId);
        if (existente.isPresent()) {
            return existente.get();
        }
        PedidoParaAlocar pedido = pedidos.buscar(requisicaoId)
                .orElseThrow(() -> new NoSuchElementException("Requisicao inexistente: " + requisicaoId));
        if (!pedidos.disponivelParaAlocacao(requisicaoId)) {
            throw new IllegalStateException("Requisicao " + requisicaoId + " nao esta disponivel para alocacao");
        }
        Alocacao alocacao = Alocacao.iniciar(pedido);
        alocacao.iniciarTentativa(ofertas.para(pedido.insumoId()));
        repositorio.salvar(alocacao);
        alocacao.retirarEventos().forEach(publicador::publicar);
        return alocacao;
    }
}
