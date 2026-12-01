package br.com.rotavital.requisicoes.apresentacao;

import br.com.rotavital.requisicoes.negocio.aplicacao.CancelarRequisicao;
import br.com.rotavital.requisicoes.negocio.aplicacao.ConsultarRequisicao;
import br.com.rotavital.requisicoes.negocio.aplicacao.RegistrarRequisicao;
import br.com.rotavital.requisicoes.negocio.dominio.Prioridade;
import br.com.rotavital.requisicoes.negocio.dominio.Requisicao;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/requisicoes")
public class RequisicaoController {

    public record RegistrarRequest(String hospitalSolicitante, String insumoId, int quantidade, Prioridade prioridade) { }

    public record RequisicaoResposta(String id, String hospitalSolicitante, String insumoId, int quantidade,
                                     String prioridade, String situacao, String fornecedor,
                                     Instant registradaEm, Instant prazoDeAtendimento) { }

    private final RegistrarRequisicao registrar;
    private final ConsultarRequisicao consultar;
    private final CancelarRequisicao cancelar;

    public RequisicaoController(RegistrarRequisicao registrar, ConsultarRequisicao consultar,
                                CancelarRequisicao cancelar) {
        this.registrar = registrar;
        this.consultar = consultar;
        this.cancelar = cancelar;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequisicaoResposta registrar(@RequestBody RegistrarRequest req) {
        try {
            return resposta(registrar.executar(req.hospitalSolicitante(), req.insumoId(), req.quantidade(),
                    req.prioridade()));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public RequisicaoResposta consultar(@PathVariable String id) {
        return consultar.executar(id).map(RequisicaoController::resposta)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requisicao inexistente"));
    }

    @PostMapping("/{id}/cancelar")
    public RequisicaoResposta cancelar(@PathVariable String id) {
        try {
            return resposta(cancelar.executar(id));
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private static RequisicaoResposta resposta(Requisicao r) {
        return new RequisicaoResposta(r.id().valor(), r.hospitalSolicitante(), r.insumoId(),
                r.quantidade().unidades(), r.prioridade().name(), r.situacao().name(),
                r.fornecedor().orElse(null), r.registradaEm(), r.prazoDeAtendimento());
    }
}
