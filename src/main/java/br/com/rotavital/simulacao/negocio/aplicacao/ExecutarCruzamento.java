package br.com.rotavital.simulacao.negocio.aplicacao;

import br.com.rotavital.simulacao.negocio.dominio.BaseDeDados;
import br.com.rotavital.simulacao.negocio.dominio.ModoProcessamento;
import br.com.rotavital.simulacao.negocio.dominio.MotorCruzamento;
import br.com.rotavital.simulacao.negocio.dominio.NumeroDeThreads;
import br.com.rotavital.simulacao.negocio.dominio.ResultadoCruzamento;
import br.com.rotavital.simulacao.negocio.dominio.TamanhoDaBase;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Caso de uso (antigo CruzamentoService): executa o cruzamento requisicoes x estoque no modo
 * pedido. Valida modo, threads e tamanho ANTES de gerar a base (evita alocar memoria para
 * pedidos invalidos).
 *
 * <p>Os pools de threads de plataforma sao criados uma vez por tamanho e reaproveitados;
 * {@link #close()} os encerra (o Spring chama ao desligar).
 */
public class ExecutarCruzamento implements AutoCloseable {

    private final BasesSinteticas bases;
    private final Map<Integer, ExecutorService> pools = new ConcurrentHashMap<>();

    public ExecutarCruzamento(BasesSinteticas bases) {
        this.bases = bases;
    }

    public ResultadoCruzamento executar(String modo, int threads, int requisicoes) {
        TamanhoDaBase tamanho = new TamanhoDaBase(requisicoes);
        NumeroDeThreads n = new NumeroDeThreads(threads);
        ModoProcessamento m = ModoProcessamento.de(modo);
        BaseDeDados base = bases.obter(tamanho);
        return switch (m) {
            case SEQUENCIAL -> MotorCruzamento.sequencial(base);
            case PLATAFORMA -> MotorCruzamento.comExecutor("plataforma", base, n.valor(), pool(n.valor()));
            case VIRTUAL -> MotorCruzamento.virtual(base, n.valor());
            case INSEGURO -> MotorCruzamento.inseguro(base, n.valor());
        };
    }

    private ExecutorService pool(int n) {
        return pools.computeIfAbsent(n, k -> Executors.newFixedThreadPool(k, MotorCruzamento.fabricaPlataforma(k)));
    }

    @Override
    public void close() {
        pools.values().forEach(ExecutorService::shutdown);
    }
}
