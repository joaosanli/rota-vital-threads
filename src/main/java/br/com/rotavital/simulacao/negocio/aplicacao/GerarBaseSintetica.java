package br.com.rotavital.simulacao.negocio.aplicacao;

import br.com.rotavital.simulacao.negocio.dominio.BaseDeDados;
import br.com.rotavital.simulacao.negocio.dominio.RegistroDeGeracao;
import br.com.rotavital.simulacao.negocio.dominio.TamanhoDaBase;

/**
 * Caso de uso: gera (ou reaproveita) o snapshot sintetico e registra os metadados no
 * historico. O cruzamento continua sem E/S, preservando os benchmarks.
 */
public class GerarBaseSintetica {

    public record Resultado(BaseDeDados base, boolean jaEstavaEmCache, double tempoMs) { }

    private final BasesSinteticas bases;
    private final HistoricoDeGeracoes historico;

    public GerarBaseSintetica(BasesSinteticas bases, HistoricoDeGeracoes historico) {
        this.bases = bases;
        this.historico = historico;
    }

    public Resultado executar(int requisicoes) {
        TamanhoDaBase tamanho = new TamanhoDaBase(requisicoes);
        long t0 = System.nanoTime();
        boolean jaExistia = bases.carregada(tamanho);
        BaseDeDados base = bases.obter(tamanho);
        historico.registrar(RegistroDeGeracao.novo(base, jaExistia));
        return new Resultado(base, jaExistia, (System.nanoTime() - t0) / 1_000_000.0);
    }
}
