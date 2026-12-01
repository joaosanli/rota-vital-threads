package br.com.rotavital.configuracao;

import br.com.rotavital.compartilhado.persistencia.ConflitoDeConcorrencia;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** Gravacao concorrente do mesmo agregado vira HTTP 409; o cliente pode repetir o comando. */
@RestControllerAdvice
public class TratamentoDeConflitos {

    @ExceptionHandler(ConflitoDeConcorrencia.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> conflito(ConflitoDeConcorrencia e) {
        return Map.of("erro", e.getMessage());
    }
}
