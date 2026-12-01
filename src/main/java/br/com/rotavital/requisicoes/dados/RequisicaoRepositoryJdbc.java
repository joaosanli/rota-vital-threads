package br.com.rotavital.requisicoes.dados;

import br.com.rotavital.compartilhado.persistencia.ConflitoDeConcorrencia;
import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoId;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Requisicoes no PostgreSQL. A tabela {@code requisicoes_requisicao} pertence so a este
 * contexto; o agregado e gravado inteiro (memento em JSON) com controle otimista por versao.
 */
@Repository
@ConditionalOnProperty(name = "rotavital.persistencia", havingValue = "postgres", matchIfMissing = true)
public class RequisicaoRepositoryJdbc implements RequisicaoRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public RequisicaoRepositoryJdbc(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void salvar(Requisicao requisicao) {
        Requisicao.Memento m = requisicao.memento();
        try {
            String documento = json.writeValueAsString(m);
            if (m.versao() == 0) {
                jdbc.update("INSERT INTO requisicoes_requisicao (id, documento, versao) VALUES (?, ?, 1)",
                        m.id(), documento);
            } else if (jdbc.update("UPDATE requisicoes_requisicao SET documento = ?, versao = versao + 1 "
                    + "WHERE id = ? AND versao = ?", documento, m.id(), m.versao()) == 0) {
                throw new ConflitoDeConcorrencia("Requisicao", m.id());
            }
        } catch (DuplicateKeyException e) {
            throw new ConflitoDeConcorrencia("Requisicao", m.id());
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar a requisicao " + m.id(), e);
        }
    }

    @Override
    public Optional<Requisicao> buscar(RequisicaoId id) {
        return jdbc.query("SELECT documento, versao FROM requisicoes_requisicao WHERE id = ?",
                (rs, n) -> Requisicao.reconstituir(ler(rs.getString("documento"), rs.getLong("versao"))),
                id.valor()).stream().findFirst();
    }

    @Override
    public RequisicaoId proximoId() {
        return RequisicaoId.numero(jdbc.queryForObject("SELECT nextval('requisicoes_requisicao_seq')", Long.class));
    }

    private Requisicao.Memento ler(String documento, long versao) {
        try {
            ObjectNode no = (ObjectNode) json.readTree(documento);
            no.put("versao", versao);
            return json.treeToValue(no, Requisicao.Memento.class);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Documento de requisicao invalido", e);
        }
    }
}
