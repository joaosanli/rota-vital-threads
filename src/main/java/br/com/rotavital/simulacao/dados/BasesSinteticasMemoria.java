package br.com.rotavital.simulacao.dados;

import br.com.rotavital.simulacao.negocio.aplicacao.BasesSinteticas;
import br.com.rotavital.simulacao.negocio.dominio.BaseDeDados;
import br.com.rotavital.simulacao.negocio.dominio.GeradorDeDados;
import br.com.rotavital.simulacao.negocio.dominio.TamanhoDaBase;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Antigo RepositorioDeDados: mantem em memoria os snapshots gerados com semente fixa. Em
 * producao viria do banco com UMA leitura; aqui e gerado para isolar o custo de
 * PROCESSAMENTO, que e o gargalo estudado em Threads II.
 */
@Component
public class BasesSinteticasMemoria implements BasesSinteticas {

    public static final int HOSPITAIS_PADRAO = 1_000;
    public static final int INSUMOS_PADRAO = 30;
    public static final long SEED_PADRAO = 42L;

    private final Map<Integer, BaseDeDados> porTamanho = new ConcurrentHashMap<>();

    @Override
    public BaseDeDados obter(TamanhoDaBase tamanho) {
        return porTamanho.computeIfAbsent(tamanho.requisicoes(),
                r -> GeradorDeDados.gerar(r, HOSPITAIS_PADRAO, INSUMOS_PADRAO, SEED_PADRAO));
    }

    @Override
    public boolean carregada(TamanhoDaBase tamanho) {
        return porTamanho.containsKey(tamanho.requisicoes());
    }

    @Override
    public Set<Integer> tamanhosCarregados() {
        return Set.copyOf(porTamanho.keySet());
    }
}
