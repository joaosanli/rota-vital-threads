package br.com.rotavital.compartilhado.persistencia;

/**
 * Outro comando alterou o mesmo agregado entre a leitura e a gravacao (controle otimista
 * por versao). Quem chamou deve recarregar o agregado e tentar de novo.
 */
public class ConflitoDeConcorrencia extends RuntimeException {

    public ConflitoDeConcorrencia(String agregado, String id) {
        super(agregado + " " + id + " foi alterado por outro comando; tente novamente");
    }
}
