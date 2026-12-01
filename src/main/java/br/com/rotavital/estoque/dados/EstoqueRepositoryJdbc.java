package br.com.rotavital.estoque.dados;

import br.com.rotavital.compartilhado.persistencia.ConflitoDeConcorrencia;
import br.com.rotavital.estoque.negocio.dominio.EstoqueRepository;
import br.com.rotavital.estoque.negocio.dominio.PosicaoEstoque;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Posicoes de estoque no PostgreSQL (tabela {@code estoque_posicao}, so deste contexto).
 * A versao garante a reserva atomica entre varias instancias: uma gravacao concorrente
 * gera {@link ConflitoDeConcorrencia} e o caso de uso recarrega e tenta de novo.
 * Na primeira subida, semeia os saldos sinteticos (H-01: 8, H-02: 15, H-03: 30 de I-01).
 */
@Repository
@ConditionalOnProperty(name = "rotavital.persistencia", havingValue = "postgres", matchIfMissing = true)
public class EstoqueRepositoryJdbc implements EstoqueRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final RowMapper<PosicaoEstoque> mapeador;

    public EstoqueRepositoryJdbc(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
        this.mapeador = (rs, n) -> PosicaoEstoque.reconstituir(ler(rs.getString("documento"), rs.getLong("versao")));
        semearSeVazio("H-01", "I-01", 8);
        semearSeVazio("H-02", "I-01", 15);
        semearSeVazio("H-03", "I-01", 30);
    }

    private void semearSeVazio(String hospitalId, String insumoId, int saldo) {
        if (buscar(hospitalId, insumoId).isEmpty()) {
            try {
                salvar(new PosicaoEstoque(hospitalId, insumoId, saldo));
            } catch (ConflitoDeConcorrencia outraInstanciaSemeouAntes) {
                // ok: a posicao ja existe
            }
        }
    }

    @Override
    public List<PosicaoEstoque> porInsumo(String insumoId) {
        return jdbc.query("SELECT documento, versao FROM estoque_posicao WHERE insumo_id = ? ORDER BY hospital_id",
                mapeador, insumoId);
    }

    @Override
    public Optional<PosicaoEstoque> buscar(String hospitalId, String insumoId) {
        return jdbc.query("SELECT documento, versao FROM estoque_posicao WHERE hospital_id = ? AND insumo_id = ?",
                mapeador, hospitalId, insumoId).stream().findFirst();
    }

    @Override
    public void salvar(PosicaoEstoque posicao) {
        PosicaoEstoque.Memento m = posicao.memento();
        String chave = m.hospitalId() + "|" + m.insumoId();
        try {
            String documento = json.writeValueAsString(m);
            if (m.versao() == 0) {
                jdbc.update("INSERT INTO estoque_posicao (hospital_id, insumo_id, saldo, documento, versao) "
                        + "VALUES (?, ?, ?, ?, 1)", m.hospitalId(), m.insumoId(), m.saldo(), documento);
            } else if (jdbc.update("UPDATE estoque_posicao SET saldo = ?, documento = ?, versao = versao + 1 "
                    + "WHERE hospital_id = ? AND insumo_id = ? AND versao = ?",
                    m.saldo(), documento, m.hospitalId(), m.insumoId(), m.versao()) == 0) {
                throw new ConflitoDeConcorrencia("PosicaoEstoque", chave);
            }
        } catch (DuplicateKeyException e) {
            throw new ConflitoDeConcorrencia("PosicaoEstoque", chave);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar a posicao " + chave, e);
        }
    }

    private PosicaoEstoque.Memento ler(String documento, long versao) {
        try {
            ObjectNode no = (ObjectNode) json.readTree(documento);
            no.put("versao", versao);
            return json.treeToValue(no, PosicaoEstoque.Memento.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Documento de posicao invalido", e);
        }
    }
}
