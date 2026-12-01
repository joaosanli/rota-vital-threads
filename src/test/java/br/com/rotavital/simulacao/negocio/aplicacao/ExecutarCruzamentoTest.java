package br.com.rotavital.simulacao.negocio.aplicacao;

import br.com.rotavital.simulacao.dados.BasesSinteticasMemoria;
import br.com.rotavital.simulacao.negocio.dominio.RegistroDeGeracao;
import br.com.rotavital.simulacao.negocio.dominio.TamanhoDaBase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Antigos CruzamentoServiceTest e RepositorioDeDadosTest (ciclo TDD da E2), agora no contexto Simulacao. */
class ExecutarCruzamentoTest {

    @Test
    void modoInvalidoNaoDeveGerarBase() {
        var bases = new BasesSinteticasMemoria();
        try (var caso = new ExecutarCruzamento(bases)) {
            assertThrows(IllegalArgumentException.class, () -> caso.executar("inexistente", 4, 10));
        }
        assertTrue(bases.tamanhosCarregados().isEmpty(), "Rejeitar modo antes de alocar a base");
    }

    @Test
    void threadsInvalidasNaoDevemGerarBase() {
        var bases = new BasesSinteticasMemoria();
        try (var caso = new ExecutarCruzamento(bases)) {
            assertThrows(IllegalArgumentException.class, () -> caso.executar("plataforma", 3, 10));
        }
        assertTrue(bases.tamanhosCarregados().isEmpty());
    }

    @Test
    void todosOsModosValidosDevolvemOMesmoChecksum() {
        try (var caso = new ExecutarCruzamento(new BasesSinteticasMemoria())) {
            var seq = caso.executar("sequencial", 1, 500);
            for (String modo : List.of("plataforma", "virtual")) {
                assertEquals(seq.checksum(), caso.executar(modo, 4, 500).checksum());
            }
            assertEquals(500, caso.executar("inseguro", 2, 500).requisicoes());
        }
    }

    @Test
    void mesmaQuantidadeReutilizaBaseEmCache() {
        var bases = new BasesSinteticasMemoria();
        assertSame(bases.obter(new TamanhoDaBase(10)), bases.obter(new TamanhoDaBase(10)));
    }

    @Test
    void mesmaSementeReproduzPedidosEEstoqueSemCacheCompartilhado() {
        var primeira = new BasesSinteticasMemoria().obter(new TamanhoDaBase(40));
        var segunda = new BasesSinteticasMemoria().obter(new TamanhoDaBase(40));
        assertEquals(42L, primeira.seed);
        assertArrayEquals(primeira.reqQuantidade, segunda.reqQuantidade);
        assertArrayEquals(primeira.reqInsumo, segunda.reqInsumo);
        assertArrayEquals(primeira.estoque, segunda.estoque);
    }

    @Test
    void gerarRegistraNoHistoricoEInformaCache() {
        List<RegistroDeGeracao> gravados = new ArrayList<>();
        HistoricoDeGeracoes historico = new HistoricoDeGeracoes() {
            public void registrar(RegistroDeGeracao r) { gravados.add(r); }
            public List<RegistroDeGeracao> ultimas(int limite) { return gravados.reversed().stream().limit(limite).toList(); }
        };
        var gerar = new GerarBaseSintetica(new BasesSinteticasMemoria(), historico);

        assertFalse(gerar.executar(37).jaEstavaEmCache());
        assertTrue(gerar.executar(37).jaEstavaEmCache());
        assertThrows(IllegalArgumentException.class, () -> gerar.executar(0));
        assertEquals(2, gravados.size());
        assertEquals(37, gravados.get(0).requisicoes());
        assertEquals(2, new ConsultarHistoricoDeGeracoes(historico).executar().size());
    }
}
