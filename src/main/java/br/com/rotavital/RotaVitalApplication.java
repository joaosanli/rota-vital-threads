package br.com.rotavital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Rota Vital: monolito modular organizado por contexto delimitado (alocacao, requisicoes,
 * estoque, expedicao, identidade e simulacao), cada um com apresentacao, negocio
 * (aplicacao + dominio) e dados. A composicao fica em {@code configuracao}.
 */
@SpringBootApplication
public class RotaVitalApplication {
    public static void main(String[] args) {
        SpringApplication.run(RotaVitalApplication.class, args);
    }
}
