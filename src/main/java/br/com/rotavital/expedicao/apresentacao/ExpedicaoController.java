package br.com.rotavital.expedicao.apresentacao;

import br.com.rotavital.expedicao.negocio.aplicacao.ConsultarPlano;
import br.com.rotavital.expedicao.negocio.aplicacao.RegistrarColeta;
import br.com.rotavital.expedicao.negocio.dominio.PlanoTransferencia;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/expedicao")
public class ExpedicaoController {

    public record PlanoResposta(String requisicaoId, String tentativaId, String fornecedorId, String insumoId,
                                int quantidade, Instant coletaInicio, Instant coletaFim, String estado,
                                Instant coletadoEm) { }

    private final ConsultarPlano consultar;
    private final RegistrarColeta registrarColeta;

    public ExpedicaoController(ConsultarPlano consultar, RegistrarColeta registrarColeta) {
        this.consultar = consultar;
        this.registrarColeta = registrarColeta;
    }

    @GetMapping("/planos/{tentativaId}")
    public PlanoResposta consultar(@PathVariable String tentativaId) {
        return consultar.executar(tentativaId).map(ExpedicaoController::resposta)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plano inexistente"));
    }

    @PostMapping("/planos/{tentativaId}/coleta")
    public PlanoResposta coletar(@PathVariable String tentativaId) {
        try {
            return resposta(registrarColeta.executar(tentativaId));
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private static PlanoResposta resposta(PlanoTransferencia p) {
        return new PlanoResposta(p.requisicaoId(), p.tentativaId(), p.fornecedorId(), p.insumoId(),
                p.quantidade(), p.janela().inicio(), p.janela().fim(), p.estado().name(),
                p.coletadoEm().orElse(null));
    }
}
