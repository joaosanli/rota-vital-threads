package br.com.rotavital.alocacao.dados;

import br.com.rotavital.alocacao.negocio.dominio.Alocacao;
import br.com.rotavital.alocacao.negocio.dominio.AlocacaoRepository;
import br.com.rotavital.compartilhado.persistencia.ConflitoDeConcorrencia;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Alocacoes no PostgreSQL. A tabela {@code alocacao_alocacao} pertence so a este contexto; o
 * agregado (raiz + tentativas) e gravado inteiro, como fronteira de consistencia, com
 * controle otimista por versao.
 */
@Repository
@ConditionalOnProperty(name = "rotavital.persistencia", havingValue = "postgres", matchIfMissing = true)
public class AlocacaoRepositoryJdbc implements AlocacaoRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public AlocacaoRepositoryJdbc(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public Optional<Alocacao> buscar(String requisicaoId) {
        return jdbc.query("SELECT documento, versao FROM alocacao_alocacao WHERE requisicao_id = ?",
                (rs, n) -> Alocacao.reconstituir(ler(rs.getString("documento"), rs.getLong("versao"))),
                requisicaoId).stream().findFirst();
    }

    @Override
    public void salvar(Alocacao alocacao) {
        Alocacao.Memento m = alocacao.memento();
        try {
            String documento = json.writeValueAsString(m);
            if (m.versao() == 0) {
                jdbc.update("INSERT INTO alocacao_alocacao (requisicao_id, estado, documento, versao) VALUES (?, ?, ?, 1)",
                        m.requisicaoId(), m.estado().name(), documento);
            } else if (jdbc.update("UPDATE alocacao_alocacao SET estado = ?, documento = ?, versao = versao + 1 "
                    + "WHERE requisicao_id = ? AND versao = ?", m.estado().name(), documento, m.requisicaoId(),
                    m.versao()) == 0) {
                throw new ConflitoDeConcorrencia("Alocacao", m.requisicaoId());
            }
        } catch (DuplicateKeyException e) {
            throw new ConflitoDeConcorrencia("Alocacao", m.requisicaoId());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar a alocacao " + m.requisicaoId(), e);
        }
    }

    private Alocacao.Memento ler(String documento, long versao) {
        try {
            ObjectNode no = (ObjectNode) json.readTree(documento);
            no.put("versao", versao);
            return json.treeToValue(no, Alocacao.Memento.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Documento de alocacao invalido", e);
        }
    }
}
