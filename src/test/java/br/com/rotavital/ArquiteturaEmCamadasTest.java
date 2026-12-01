package br.com.rotavital;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Garante a regra de dependencia (Clean Architecture) lendo o codigo-fonte:
 * <ul>
 *   <li>dominio e aplicacao nao conhecem framework, banco, dados nem apresentacao;</li>
 *   <li>o negocio de um contexto nao importa outro contexto (so o nucleo compartilhado);</li>
 *   <li>apresentacao e dados so enxergam outro contexto pela interface publica (aplicacao)
 *       ou pela linguagem publicada (eventos);</li>
 *   <li>o dominio nao e anemico: sem setters publicos.</li>
 * </ul>
 */
class ArquiteturaEmCamadasTest {

    private static final Path RAIZ = Path.of("src/main/java/br/com/rotavital");
    private static final List<String> CONTEXTOS =
            List.of("alocacao", "requisicoes", "estoque", "expedicao", "identidade", "simulacao");
    private static final Pattern IMPORT = Pattern.compile("^import\\s+(?:static\\s+)?([\\w.]+)", Pattern.MULTILINE);
    private static final Pattern SETTER = Pattern.compile("public\\s+void\\s+set[A-Z]\\w*\\s*\\(");

    private static List<String> imports(Path arquivo) throws IOException {
        Matcher m = IMPORT.matcher(Files.readString(arquivo));
        return m.results().map(r -> r.group(1)).toList();
    }

    private static List<Path> arquivos(String contexto, String camada) throws IOException {
        Path base = RAIZ.resolve(contexto);
        try (Stream<Path> s = Files.walk(base)) {
            return s.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> p.toString().replace('\\', '/').contains("/" + camada + "/"))
                    .toList();
        }
    }

    @Test
    void todoContextoTemAsTresCamadas() {
        for (String ctx : CONTEXTOS) {
            for (String camada : List.of("apresentacao", "negocio/aplicacao", "negocio/dominio", "dados")) {
                assertThat(RAIZ.resolve(ctx).resolve(camada)).as("%s/%s", ctx, camada).isDirectory();
            }
        }
    }

    @Test
    void dominioNaoDependeDeFrameworkBancoNemDeOutrasCamadas() throws IOException {
        for (String ctx : CONTEXTOS) {
            for (Path arq : arquivos(ctx, "dominio")) {
                for (String imp : imports(arq)) {
                    assertThat(imp).as("%s importa %s", arq, imp)
                            .doesNotStartWith("org.springframework")
                            .doesNotStartWith("jakarta.")
                            .doesNotStartWith("java.sql")
                            .doesNotContain(".dados.")
                            .doesNotContain(".apresentacao.")
                            .doesNotContain(".aplicacao.")
                            .doesNotContain(".configuracao.");
                }
            }
        }
    }

    @Test
    void aplicacaoNaoDependeDeFrameworkDadosNemApresentacao() throws IOException {
        for (String ctx : CONTEXTOS) {
            for (Path arq : arquivos(ctx, "aplicacao")) {
                for (String imp : imports(arq)) {
                    assertThat(imp).as("%s importa %s", arq, imp)
                            .doesNotStartWith("org.springframework")
                            .doesNotStartWith("jakarta.")
                            .doesNotStartWith("java.sql")
                            .doesNotContain(".dados.")
                            .doesNotContain(".apresentacao.")
                            .doesNotContain(".configuracao.");
                }
            }
        }
    }

    @Test
    void negocioDeUmContextoNaoImportaOutroContexto() throws IOException {
        for (String ctx : CONTEXTOS) {
            for (String camada : List.of("dominio", "aplicacao")) {
                for (Path arq : arquivos(ctx, camada)) {
                    for (String imp : imports(arq)) {
                        for (String outro : CONTEXTOS) {
                            if (!outro.equals(ctx)) {
                                assertThat(imp).as("%s importa %s", arq, imp)
                                        .doesNotStartWith("br.com.rotavital." + outro + ".");
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void outroContextoSoEVistoPelaInterfacePublicaOuPorEvento() throws IOException {
        for (String ctx : CONTEXTOS) {
            for (String camada : List.of("apresentacao", "dados")) {
                for (Path arq : arquivos(ctx, camada)) {
                    for (String imp : imports(arq)) {
                        for (String outro : CONTEXTOS) {
                            if (!outro.equals(ctx) && imp.startsWith("br.com.rotavital." + outro + ".")) {
                                assertThat(imp).as("%s acessa %s", arq, imp)
                                        .matches("br\\.com\\.rotavital\\." + outro
                                                + "\\.negocio\\.(aplicacao\\.\\w+|dominio\\.eventos\\.\\w+)");
                                assertThat(imp).as("%s acessa repositorio de %s", arq, outro)
                                        .doesNotContain("Repository");
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void apresentacaoNaoAcessaDadosDiretamente() throws IOException {
        for (String ctx : CONTEXTOS) {
            for (Path arq : arquivos(ctx, "apresentacao")) {
                for (String imp : imports(arq)) {
                    assertThat(imp).as("%s importa %s", arq, imp).doesNotContain(".dados.");
                }
            }
        }
    }

    @Test
    void dominioNaoTemSettersPublicos() throws IOException {
        for (String ctx : CONTEXTOS) {
            for (Path arq : arquivos(ctx, "dominio")) {
                assertThat(SETTER.matcher(Files.readString(arq)).find())
                        .as("%s expoe setter publico (modelo anemico)", arq).isFalse();
            }
        }
    }

    private static final Pattern TABELA =
            Pattern.compile("(?i)\\b(?:FROM|INTO|UPDATE|JOIN|TABLE)\\s+([a-z_][a-z0-9_]*)");

    @Test
    void jdbcSoNaCamadaDeDadosECadaContextoSoTocaAsPropriasTabelas() throws IOException {
        try (Stream<Path> s = Files.walk(RAIZ)) {
            for (Path arq : s.filter(p -> p.toString().endsWith(".java")).toList()) {
                String caminho = arq.toString().replace('\\', '/');
                String codigo = Files.readString(arq);
                if (!caminho.contains("/dados/")) {
                    assertThat(codigo).as("%s usa JDBC fora da camada de dados", arq).doesNotContain("JdbcTemplate");
                    continue;
                }
                String ctx = caminho.replaceAll(".*/rotavital/(\\w+)/dados/.*", "$1");
                Matcher m = TABELA.matcher(codigo);
                while (m.find()) {
                    String tabela = m.group(1).toLowerCase();
                    boolean propria = tabela.startsWith(ctx + "_")
                            || ("simulacao".equals(ctx) && tabela.equals("historico_geracoes"));
                    assertThat(propria).as("%s acessa a tabela %s, que nao e do contexto %s", arq, tabela, ctx).isTrue();
                }
            }
        }
    }
}
