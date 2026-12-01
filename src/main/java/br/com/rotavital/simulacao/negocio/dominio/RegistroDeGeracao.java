package br.com.rotavital.simulacao.negocio.dominio;

import java.time.Instant;

/** Metadados de uma geracao de base sintetica (o que e persistido no PostgreSQL). */
public record RegistroDeGeracao(Long id, int requisicoes, int hospitais, int insumos, long semente,
                                boolean jaEstavaEmCache, Instant criadoEm) {

    public static RegistroDeGeracao novo(BaseDeDados base, boolean jaEstavaEmCache) {
        return new RegistroDeGeracao(null, base.numRequisicoes, base.numHospitais, base.numInsumos,
                base.seed, jaEstavaEmCache, null);
    }
}
