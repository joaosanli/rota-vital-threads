package br.com.rotavital.simulacao.negocio.dominio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Validacoes que antes ficavam no controller agora sao objetos de valor do dominio. */
class ObjetosDeValorSimulacaoTest {

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 5_000_001})
    void tamanhoDaBaseForaDosLimites(int requisicoes) {
        assertThatThrownBy(() -> new TamanhoDaBase(requisicoes))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entre 1 e 5000000");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 3, 64})
    void threadsForaDasPermitidas(int n) {
        assertThatThrownBy(() -> new NumeroDeThreads(n)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void modoAceitaNomesEmQualquerCaixa() {
        assertThat(ModoProcessamento.de("Virtual")).isEqualTo(ModoProcessamento.VIRTUAL);
        assertThat(ModoProcessamento.SEQUENCIAL.nome()).isEqualTo("sequencial");
        assertThatThrownBy(() -> ModoProcessamento.de("inexistente")).hasMessageContaining("modo inválido");
        assertThatThrownBy(() -> ModoProcessamento.de(null)).isInstanceOf(IllegalArgumentException.class);
    }
}
