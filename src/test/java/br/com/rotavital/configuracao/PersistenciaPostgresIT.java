package br.com.rotavital.configuracao;

import br.com.rotavital.alocacao.negocio.dominio.AlocacaoRepository;
import br.com.rotavital.compartilhado.persistencia.ConflitoDeConcorrencia;
import br.com.rotavital.estoque.negocio.dominio.EstoqueRepository;
import br.com.rotavital.estoque.negocio.dominio.PosicaoEstoque;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Repositorios JDBC reais: os agregados sobrevivem fora da memoria e a versao barra gravacao concorrente. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PersistenciaPostgresIT {

    @Autowired TestRestTemplate http;
    @Autowired EstoqueRepository estoque;
    @Autowired RequisicaoRepository requisicoes;
    @Autowired AlocacaoRepository alocacoes;

    @Test
    void usaOsRepositoriosDoBanco() {
        assertThat(estoque.getClass().getSimpleName()).startsWith("EstoqueRepositoryJdbc");
        assertThat(requisicoes.getClass().getSimpleName()).startsWith("RequisicaoRepositoryJdbc");
        assertThat(alocacoes.getClass().getSimpleName()).startsWith("AlocacaoRepositoryJdbc");
    }

    @Test
    void gravacaoConcorrenteDaMesmaPosicaoEDetectada() {
        estoque.salvar(new PosicaoEstoque("H-77", "I-77", 10));
        PosicaoEstoque leitura1 = estoque.buscar("H-77", "I-77").orElseThrow();
        PosicaoEstoque leitura2 = estoque.buscar("H-77", "I-77").orElseThrow();
        leitura1.reservar("T1", 4);
        leitura2.reservar("T2", 8);
        estoque.salvar(leitura1);
        assertThatThrownBy(() -> estoque.salvar(leitura2)).isInstanceOf(ConflitoDeConcorrencia.class);
        assertThat(estoque.buscar("H-77", "I-77").orElseThrow().saldo()).isEqualTo(6);
        assertThatThrownBy(() -> estoque.salvar(new PosicaoEstoque("H-77", "I-77", 1)))
                .isInstanceOf(ConflitoDeConcorrencia.class);
    }

    @Test
    void fluxoCompletoFicaGravadoNoBanco() {
        Map<?, ?> req = http.postForObject("/api/requisicoes",
                Map.of("hospitalSolicitante", "H-08", "insumoId", "I-01", "quantidade", 2, "prioridade", "ROTINA"),
                Map.class);
        String id = (String) req.get("id");
        http.postForObject("/api/alocacoes", Map.of("requisicaoId", id), Map.class);
        http.postForObject("/api/alocacoes/" + id + "/confirmar", null, Map.class);

        assertThat(alocacoes.buscar(id).orElseThrow().fornecedorConfirmado()).isPresent();
        assertThat(requisicoes.buscar(new br.com.rotavital.requisicoes.negocio.dominio.RequisicaoId(id))
                .orElseThrow().situacao().name()).isEqualTo("ATENDIDA");

        String fornecedor = alocacoes.buscar(id).orElseThrow().fornecedorConfirmado().orElseThrow();
        int antes = estoque.buscar(fornecedor, "I-01").orElseThrow().saldo();
        Map<?, ?> reposto = http.postForObject("/api/estoque/I-01/" + fornecedor + "/entradas",
                Map.of("quantidade", 2), Map.class);
        assertThat(reposto.get("saldo")).isEqualTo(antes + 2);
    }
}
