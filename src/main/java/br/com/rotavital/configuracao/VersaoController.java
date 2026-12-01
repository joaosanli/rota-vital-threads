package br.com.rotavital.configuracao;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Informa qual commit esta no ar. O Render injeta RENDER_GIT_COMMIT; o teste de fumaca da
 * esteira compara esse valor com o SHA que acabou de passar nos testes.
 */
@RestController
public class VersaoController {

    private final String commit;

    public VersaoController(@Value("${RENDER_GIT_COMMIT:${APP_COMMIT:desconhecido}}") String commit) {
        this.commit = commit;
    }

    @GetMapping("/api/versao")
    public Map<String, Object> versao() {
        return Map.of(
                "commit", commit,
                "arquitetura", "monolito modular DDD (Parte 3)",
                "contextos", List.of("alocacao", "requisicoes", "estoque", "expedicao", "identidade", "simulacao"));
    }
}
