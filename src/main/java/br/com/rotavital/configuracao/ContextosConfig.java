package br.com.rotavital.configuracao;

import br.com.rotavital.alocacao.negocio.aplicacao.ConfirmarAlocacao;
import br.com.rotavital.alocacao.negocio.aplicacao.ConsultarAlocacao;
import br.com.rotavital.alocacao.negocio.aplicacao.IniciarAlocacao;
import br.com.rotavital.alocacao.negocio.aplicacao.OfertasDisponiveis;
import br.com.rotavital.alocacao.negocio.aplicacao.PedidosDeRequisicao;
import br.com.rotavital.alocacao.negocio.aplicacao.PreparoDeExpedicao;
import br.com.rotavital.alocacao.negocio.aplicacao.ReservaDeEstoque;
import br.com.rotavital.alocacao.negocio.dominio.AlocacaoRepository;
import br.com.rotavital.compartilhado.eventos.PublicadorDeEventos;
import br.com.rotavital.estoque.negocio.aplicacao.ConsultarPosicoes;
import br.com.rotavital.estoque.negocio.aplicacao.LiberarReserva;
import br.com.rotavital.estoque.negocio.aplicacao.RegistrarEntrada;
import br.com.rotavital.estoque.negocio.aplicacao.ReservarInsumo;
import br.com.rotavital.estoque.negocio.dominio.EstoqueRepository;
import br.com.rotavital.expedicao.negocio.aplicacao.CancelarTransferencia;
import br.com.rotavital.expedicao.negocio.aplicacao.ConsultarPlano;
import br.com.rotavital.expedicao.negocio.aplicacao.PrepararTransferencia;
import br.com.rotavital.expedicao.negocio.aplicacao.RegistrarColeta;
import br.com.rotavital.expedicao.negocio.dominio.PlanoRepository;
import br.com.rotavital.identidade.negocio.aplicacao.ConsultarPermissoes;
import br.com.rotavital.identidade.negocio.dominio.ProvedorDeIdentidade;
import br.com.rotavital.requisicoes.negocio.aplicacao.AcompanharAlocacao;
import br.com.rotavital.requisicoes.negocio.aplicacao.CancelarRequisicao;
import br.com.rotavital.requisicoes.negocio.aplicacao.ConsultarRequisicao;
import br.com.rotavital.requisicoes.negocio.aplicacao.RegistrarRequisicao;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoRepository;
import br.com.rotavital.simulacao.negocio.aplicacao.BasesSinteticas;
import br.com.rotavital.simulacao.negocio.aplicacao.ConsultarHistoricoDeGeracoes;
import br.com.rotavital.simulacao.negocio.aplicacao.ExecutarCruzamento;
import br.com.rotavital.simulacao.negocio.aplicacao.GerarBaseSintetica;
import br.com.rotavital.simulacao.negocio.aplicacao.HistoricoDeGeracoes;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Composicao (Clean Architecture: "main component"): instancia os casos de uso, que nao
 * conhecem Spring, e liga as portas as implementacoes da camada de dados. Unico lugar que
 * enxerga todos os contextos.
 */
@Configuration
public class ContextosConfig {

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }

    // Alocacao (core)
    @Bean
    IniciarAlocacao iniciarAlocacao(AlocacaoRepository repo, PedidosDeRequisicao pedidos,
                                    OfertasDisponiveis ofertas, PublicadorDeEventos publicador) {
        return new IniciarAlocacao(repo, pedidos, ofertas, publicador);
    }

    @Bean
    ConfirmarAlocacao confirmarAlocacao(AlocacaoRepository repo, OfertasDisponiveis ofertas,
                                        ReservaDeEstoque estoque, PreparoDeExpedicao expedicao,
                                        PublicadorDeEventos publicador) {
        return new ConfirmarAlocacao(repo, ofertas, estoque, expedicao, publicador);
    }

    @Bean
    ConsultarAlocacao consultarAlocacao(AlocacaoRepository repo) {
        return new ConsultarAlocacao(repo);
    }

    // Estoque
    @Bean
    ConsultarPosicoes consultarPosicoes(EstoqueRepository repo) {
        return new ConsultarPosicoes(repo);
    }

    @Bean
    ReservarInsumo reservarInsumo(EstoqueRepository repo) {
        return new ReservarInsumo(repo);
    }

    @Bean
    LiberarReserva liberarReserva(EstoqueRepository repo) {
        return new LiberarReserva(repo);
    }

    @Bean
    RegistrarEntrada registrarEntrada(EstoqueRepository repo) {
        return new RegistrarEntrada(repo);
    }

    // Expedicao
    @Bean
    PrepararTransferencia prepararTransferencia(PlanoRepository repo, Clock relogio) {
        return new PrepararTransferencia(repo, relogio);
    }

    @Bean
    CancelarTransferencia cancelarTransferencia(PlanoRepository repo) {
        return new CancelarTransferencia(repo);
    }

    @Bean
    ConsultarPlano consultarPlano(PlanoRepository repo) {
        return new ConsultarPlano(repo);
    }

    @Bean
    RegistrarColeta registrarColeta(PlanoRepository repo, Clock relogio) {
        return new RegistrarColeta(repo, relogio);
    }

    // Requisicoes
    @Bean
    RegistrarRequisicao registrarRequisicao(RequisicaoRepository repo, Clock relogio) {
        return new RegistrarRequisicao(repo, relogio);
    }

    @Bean
    ConsultarRequisicao consultarRequisicao(RequisicaoRepository repo) {
        return new ConsultarRequisicao(repo);
    }

    @Bean
    CancelarRequisicao cancelarRequisicao(RequisicaoRepository repo) {
        return new CancelarRequisicao(repo);
    }

    @Bean
    AcompanharAlocacao acompanharAlocacao(RequisicaoRepository repo) {
        return new AcompanharAlocacao(repo);
    }

    // Identidade
    @Bean
    ConsultarPermissoes consultarPermissoes(ProvedorDeIdentidade provedor) {
        return new ConsultarPermissoes(provedor);
    }

    // Simulacao (Parte 1)
    @Bean
    ExecutarCruzamento executarCruzamento(BasesSinteticas bases) {
        return new ExecutarCruzamento(bases);
    }

    @Bean
    GerarBaseSintetica gerarBaseSintetica(BasesSinteticas bases, HistoricoDeGeracoes historico) {
        return new GerarBaseSintetica(bases, historico);
    }

    @Bean
    ConsultarHistoricoDeGeracoes consultarHistoricoDeGeracoes(HistoricoDeGeracoes historico) {
        return new ConsultarHistoricoDeGeracoes(historico);
    }
}
