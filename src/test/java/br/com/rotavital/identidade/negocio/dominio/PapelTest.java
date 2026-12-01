package br.com.rotavital.identidade.negocio.dominio;

import br.com.rotavital.identidade.negocio.aplicacao.ConsultarPermissoes;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PapelTest {

    @Test
    void operadorNaoConfirmaAlocacao() {
        assertThat(Papel.OPERADOR.permite(Permissao.REGISTRAR_REQUISICAO)).isTrue();
        assertThat(Papel.OPERADOR.permite(Permissao.CONFIRMAR_ALOCACAO)).isFalse();
        assertThat(Papel.COORDENADOR.permite(Permissao.CONFIRMAR_ALOCACAO)).isTrue();
        assertThat(Papel.ADMINISTRADOR.permissoes()).containsExactlyInAnyOrder(Permissao.values());
    }

    @Test
    void permissoesDevolvidasSaoCopia() {
        Papel.OPERADOR.permissoes().clear();
        assertThat(Papel.OPERADOR.permite(Permissao.CONSULTAR_ESTOQUE)).isTrue();
    }

    @Test
    void sujeitoDesconhecidoNaoTemPermissao() {
        ProvedorDeIdentidade provedor = s -> "coordenador".equals(s) ? Optional.of(Papel.COORDENADOR) : Optional.empty();
        ConsultarPermissoes consultar = new ConsultarPermissoes(provedor);
        assertThat(consultar.executar("anonimo")).isEmpty();
        assertThat(consultar.executar("coordenador")).contains(Permissao.INICIAR_ALOCACAO);
    }
}
