package br.com.rotavital.estoque.negocio.aplicacao;

import br.com.rotavital.compartilhado.persistencia.ConflitoDeConcorrencia;
import br.com.rotavital.estoque.negocio.dominio.EstoqueRepository;
import br.com.rotavital.estoque.negocio.dominio.PosicaoEstoque;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Repositorio falso que simula o banco: cada leitura reconstitui a posicao a partir do
 * memento gravado e a gravacao confere a versao (como o EstoqueRepositoryJdbc).
 */
class EstoqueCasosDeUsoTest {

    static class BancoFalso implements EstoqueRepository {
        PosicaoEstoque.Memento gravado = new PosicaoEstoque("H-03", "I-01", 30).memento();
        int conflitosForcados;
        int gravacoes;

        public List<PosicaoEstoque> porInsumo(String insumoId) { return List.of(PosicaoEstoque.reconstituir(gravado)); }

        public Optional<PosicaoEstoque> buscar(String h, String i) {
            return "H-03".equals(h) ? Optional.of(PosicaoEstoque.reconstituir(gravado)) : Optional.empty();
        }

        public void salvar(PosicaoEstoque p) {
            PosicaoEstoque.Memento m = p.memento();
            if (conflitosForcados > 0 || m.versao() != gravado.versao()) {
                conflitosForcados--;
                throw new ConflitoDeConcorrencia("PosicaoEstoque", "H-03|I-01");
            }
            gravacoes++;
            gravado = new PosicaoEstoque.Memento(m.hospitalId(), m.insumoId(), m.saldo(), m.reservas(), m.liberadas(),
                    m.versao() + 1);
        }
    }

    @Test
    void reservaGravaEOutraInstanciaEnxergaOSaldo() {
        BancoFalso banco = new BancoFalso();
        assertThat(new ReservarInsumo(banco).executar("H-03", "I-01", "T1", 10)).isTrue();
        assertThat(banco.gravado.saldo()).isEqualTo(20);
        assertThat(new ReservarInsumo(banco).executar("H-03", "I-01", "T1", 10)).isTrue(); // idempotente
        assertThat(banco.gravado.saldo()).isEqualTo(20);
        new LiberarReserva(banco).executar("H-03", "I-01", "T1");
        assertThat(banco.gravado.saldo()).isEqualTo(30);
        assertThat(banco.gravado.liberadas()).containsExactly("T1");
    }

    @Test
    void conflitoDeConcorrenciaERepetidoAteGravar() {
        BancoFalso banco = new BancoFalso();
        banco.conflitosForcados = 2;
        assertThat(new ReservarInsumo(banco).executar("H-03", "I-01", "T1", 10)).isTrue();
        assertThat(banco.gravacoes).isEqualTo(1);
        assertThat(banco.gravado.saldo()).isEqualTo(20);
    }

    @Test
    void desistePassadoOLimiteDeTentativas() {
        BancoFalso banco = new BancoFalso();
        banco.conflitosForcados = ComandoNaPosicao.TENTATIVAS;
        assertThatThrownBy(() -> new ReservarInsumo(banco).executar("H-03", "I-01", "T1", 10))
                .isInstanceOf(ConflitoDeConcorrencia.class);
    }

    @Test
    void posicaoInexistente() {
        BancoFalso banco = new BancoFalso();
        assertThat(new ReservarInsumo(banco).executar("H-99", "I-01", "T1", 1)).isFalse();
        assertThatThrownBy(() -> new RegistrarEntrada(banco).executar("H-99", "I-01", 1))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void entradaRepoeSaldo() {
        BancoFalso banco = new BancoFalso();
        assertThat(new RegistrarEntrada(banco).executar("H-03", "I-01", 5).saldo()).isEqualTo(35);
        assertThat(new ConsultarPosicoes(banco).porInsumo("I-01")).hasSize(1);
    }

    @Test
    void mementoRejeitaReservaInvalida() {
        assertThatThrownBy(() -> PosicaoEstoque.reconstituir(new PosicaoEstoque.Memento("H-03", "I-01", 1,
                Map.of("T1", 0), Set.of(), 1))).isInstanceOf(IllegalArgumentException.class);
        PosicaoEstoque semColecoes = PosicaoEstoque.reconstituir(new PosicaoEstoque.Memento("H-03", "I-01", 1,
                null, null, 1));
        assertThat(semColecoes.reservado()).isZero();
    }
}
