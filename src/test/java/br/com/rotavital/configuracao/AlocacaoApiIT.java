package br.com.rotavital.configuracao;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Ponta a ponta pela API com o Spring real: requisicao -> alocacao (agregado) -> evento
 * {@code AlocacaoConfirmada} via {@code @EventListener} -> requisicao ATENDIDA.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AlocacaoApiIT {

    @Autowired TestRestTemplate http;

    @Test
    void requisicaoUrgenteEAtendidaPeloFornecedorDeMenorPontuacao() {
        Map<?, ?> req = http.postForObject("/api/requisicoes",
                Map.of("hospitalSolicitante", "H-09", "insumoId", "I-01", "quantidade", 10, "prioridade", "URGENTE"),
                Map.class);
        String id = (String) req.get("id");
        assertEquals("REGISTRADA", req.get("situacao"));

        var iniciada = http.postForEntity("/api/alocacoes", Map.of("requisicaoId", id), Map.class);
        assertEquals(HttpStatus.CREATED, iniciada.getStatusCode());
        assertEquals("RESERVA_PENDENTE", iniciada.getBody().get("estado"));
        assertEquals("EM_ALOCACAO", http.getForObject("/api/requisicoes/" + id, Map.class).get("situacao"));

        Map<?, ?> confirmada = http.postForObject("/api/alocacoes/" + id + "/confirmar", null, Map.class);
        assertEquals("CONFIRMADA", confirmada.get("estado"));
        assertEquals("H-03", confirmada.get("fornecedor"));

        Map<?, ?> depois = http.getForObject("/api/requisicoes/" + id, Map.class);
        assertEquals("ATENDIDA", depois.get("situacao"));
        assertEquals("H-03", depois.get("fornecedor"));

        String tentativa = (String) ((List<Map<?, ?>>) confirmada.get("tentativas")).getFirst().get("id");
        Map<?, ?> plano = http.getForObject("/api/expedicao/planos/" + tentativa, Map.class);
        assertEquals("PREPARADO", plano.get("estado"));
    }

    @Test
    void requisicaoCanceladaNaoEAlocadaEInexistenteDa404() {
        Map<?, ?> req = http.postForObject("/api/requisicoes",
                Map.of("hospitalSolicitante", "H-09", "insumoId", "I-01", "quantidade", 1, "prioridade", "ROTINA"),
                Map.class);
        String id = (String) req.get("id");
        assertEquals("CANCELADA", http.postForObject("/api/requisicoes/" + id + "/cancelar", null, Map.class).get("situacao"));

        assertEquals(HttpStatus.CONFLICT,
                http.postForEntity("/api/alocacoes", Map.of("requisicaoId", id), Map.class).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND,
                http.postForEntity("/api/alocacoes", Map.of("requisicaoId", "REQ-999"), Map.class).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, http.postForEntity("/api/requisicoes",
                Map.of("hospitalSolicitante", "H-09", "insumoId", "I-01", "quantidade", 0, "prioridade", "ROTINA"),
                Map.class).getStatusCode());
    }

    @Test
    void versaoInformaOCommit() {
        Map<?, ?> versao = http.getForObject("/api/versao", Map.class);
        assertNotNull(versao.get("commit"));
    }
}
