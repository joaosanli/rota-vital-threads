package br.com.rotavital.estoque.negocio.aplicacao;

import br.com.rotavital.compartilhado.persistencia.ConflitoDeConcorrencia;
import br.com.rotavital.estoque.negocio.dominio.EstoqueRepository;
import br.com.rotavital.estoque.negocio.dominio.PosicaoEstoque;

import java.util.Optional;
import java.util.function.Function;

/**
 * Executa um comando em uma posicao de estoque: le, aplica, grava. Em conflito de
 * concorrencia (outra reserva gravou antes), recarrega e tenta de novo; assim a reserva
 * continua atomica mesmo com varias instancias da API.
 */
final class ComandoNaPosicao {

    static final int TENTATIVAS = 5;

    private ComandoNaPosicao() {
    }

    static <T> Optional<T> executar(EstoqueRepository repositorio, String hospitalId, String insumoId,
                                    Function<PosicaoEstoque, T> comando) {
        for (int i = 1; ; i++) {
            Optional<PosicaoEstoque> posicao = repositorio.buscar(hospitalId, insumoId);
            if (posicao.isEmpty()) {
                return Optional.empty();
            }
            T resultado = comando.apply(posicao.get());
            try {
                repositorio.salvar(posicao.get());
                return Optional.ofNullable(resultado);
            } catch (ConflitoDeConcorrencia e) {
                if (i >= TENTATIVAS) {
                    throw e;
                }
            }
        }
    }
}
