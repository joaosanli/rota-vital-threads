package br.com.rotavital.requisicoes.dados;

import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoId;
import br.com.rotavital.requisicoes.negocio.dominio.RequisicaoRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Repositorio em memoria (dados sinteticos; sem persistencia entre reinicios). */
@Repository
@ConditionalOnProperty(name = "rotavital.persistencia", havingValue = "memoria")
public class RequisicaoRepositoryMemoria implements RequisicaoRepository {

    private final Map<RequisicaoId, Requisicao> requisicoes = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();

    @Override
    public void salvar(Requisicao requisicao) {
        requisicoes.put(requisicao.id(), requisicao);
    }

    @Override
    public Optional<Requisicao> buscar(RequisicaoId id) {
        return Optional.ofNullable(requisicoes.get(id));
    }

    @Override
    public RequisicaoId proximoId() {
        return RequisicaoId.numero(sequencia.incrementAndGet());
    }
}
