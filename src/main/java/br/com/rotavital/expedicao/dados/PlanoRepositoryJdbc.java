package br.com.rotavital.expedicao.dados;

import br.com.rotavital.compartilhado.persistencia.ConflitoDeConcorrencia;
import br.com.rotavital.expedicao.negocio.dominio.PlanoRepository;
import br.com.rotavital.expedicao.negocio.dominio.PlanoTransferencia;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Planos de transferencia no PostgreSQL (tabela {@code expedicao_plano}, so deste contexto). */
@Repository
@ConditionalOnProperty(name = "rotavital.persistencia", havingValue = "postgres", matchIfMissing = true)
public class PlanoRepositoryJdbc implements PlanoRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public PlanoRepositoryJdbc(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public Optional<PlanoTransferencia> buscar(String tentativaId) {
        return jdbc.query("SELECT documento, versao FROM expedicao_plano WHERE tentativa_id = ?",
                (rs, n) -> PlanoTransferencia.reconstituir(ler(rs.getString("documento"), rs.getLong("versao"))),
                tentativaId).stream().findFirst();
    }

    @Override
    public void salvar(PlanoTransferencia plano) {
        PlanoTransferencia.Memento m = plano.memento();
        try {
            String documento = json.writeValueAsString(m);
            if (m.versao() == 0) {
                jdbc.update("INSERT INTO expedicao_plano (tentativa_id, estado, documento, versao) VALUES (?, ?, ?, 1)",
                        m.tentativaId(), m.estado().name(), documento);
            } else if (jdbc.update("UPDATE expedicao_plano SET estado = ?, documento = ?, versao = versao + 1 "
                    + "WHERE tentativa_id = ? AND versao = ?", m.estado().name(), documento, m.tentativaId(),
                    m.versao()) == 0) {
                throw new ConflitoDeConcorrencia("PlanoTransferencia", m.tentativaId());
            }
        } catch (DuplicateKeyException e) {
            throw new ConflitoDeConcorrencia("PlanoTransferencia", m.tentativaId());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar o plano " + m.tentativaId(), e);
        }
    }

    private PlanoTransferencia.Memento ler(String documento, long versao) {
        try {
            ObjectNode no = (ObjectNode) json.readTree(documento);
            no.put("versao", versao);
            return json.treeToValue(no, PlanoTransferencia.Memento.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Documento de plano invalido", e);
        }
    }
}
