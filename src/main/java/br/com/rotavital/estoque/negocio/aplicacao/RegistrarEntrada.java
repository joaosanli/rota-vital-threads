package br.com.rotavital.estoque.negocio.aplicacao;

import br.com.rotavital.estoque.negocio.dominio.EstoqueRepository;
import br.com.rotavital.estoque.negocio.dominio.PosicaoEstoque;

import java.util.NoSuchElementException;

/** Caso de uso: reposicao de unidades (chegada de lote) em uma posicao existente. */
public class RegistrarEntrada {

    private final EstoqueRepository repositorio;

    public RegistrarEntrada(EstoqueRepository repositorio) {
        this.repositorio = repositorio;
    }

    public PosicaoEstoque executar(String hospitalId, String insumoId, int quantidade) {
        return ComandoNaPosicao.executar(repositorio, hospitalId, insumoId, posicao -> {
            posicao.registrarEntrada(quantidade);
            return posicao;
        }).orElseThrow(() -> new NoSuchElementException("Posicao inexistente: " + hospitalId + "/" + insumoId));
    }
}
