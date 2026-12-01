package br.com.rotavital.simulacao.dados;

import br.com.rotavital.simulacao.negocio.aplicacao.HistoricoDeGeracoes;
import br.com.rotavital.simulacao.negocio.dominio.RegistroDeGeracao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Persiste os metadados das geracoes no PostgreSQL (tabela {@code historico_geracoes}, que
 * pertence somente ao contexto Simulacao).
 */
@Repository
public class HistoricoGeracoesJdbc implements HistoricoDeGeracoes {

    private final JdbcTemplate jdbc;

    public HistoricoGeracoesJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void registrar(RegistroDeGeracao r) {
        jdbc.update("""
                INSERT INTO historico_geracoes
                    (requisicoes, hospitais, insumos, semente, ja_estava_em_cache)
                VALUES (?, ?, ?, ?, ?)
                """, r.requisicoes(), r.hospitais(), r.insumos(), r.semente(), r.jaEstavaEmCache());
    }

    @Override
    public List<RegistroDeGeracao> ultimas(int limite) {
        return jdbc.query("""
                SELECT id, requisicoes, hospitais, insumos, semente,
                       ja_estava_em_cache, criado_em
                FROM historico_geracoes
                ORDER BY id DESC
                LIMIT ?
                """, (rs, numero) -> new RegistroDeGeracao(
                rs.getLong("id"), rs.getInt("requisicoes"), rs.getInt("hospitais"), rs.getInt("insumos"),
                rs.getLong("semente"), rs.getBoolean("ja_estava_em_cache"),
                rs.getTimestamp("criado_em").toInstant()), limite);
    }
}
