package br.com.rotavital.simulacao.negocio.aplicacao;

import br.com.rotavital.simulacao.negocio.dominio.BaseDeDados;
import br.com.rotavital.simulacao.negocio.dominio.TamanhoDaBase;

import java.util.Set;

/** Porta: snapshots sinteticos em memoria, por tamanho. */
public interface BasesSinteticas {

    /** Gera (ou devolve do cache) a base com o tamanho pedido. */
    BaseDeDados obter(TamanhoDaBase tamanho);

    boolean carregada(TamanhoDaBase tamanho);

    Set<Integer> tamanhosCarregados();
}
