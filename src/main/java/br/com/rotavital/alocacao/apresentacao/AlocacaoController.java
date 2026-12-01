package br.com.rotavital.alocacao.apresentacao;

import br.com.rotavital.alocacao.negocio.aplicacao.ConfirmarAlocacao;
import br.com.rotavital.alocacao.negocio.aplicacao.ConsultarAlocacao;
import br.com.rotavital.alocacao.negocio.aplicacao.IniciarAlocacao;
import br.com.rotavital.alocacao.negocio.dominio.Alocacao;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

/** Camada de apresentacao: traduz HTTP para os casos de uso; nenhuma regra de negocio aqui. */
@RestController
@RequestMapping("/api/alocacoes")
public class AlocacaoController {

    public record IniciarRequest(String requisicaoId) { }

    public record TentativaResposta(String id, String hospitalId, int pontuacao, int quantidade, String estado) { }

    public record AlocacaoResposta(String requisicaoId, String hospitalSolicitante, String insumoId, int quantidade,
                                   String estado, String fornecedor, List<TentativaResposta> tentativas) { }

    private final IniciarAlocacao iniciar;
    private final ConfirmarAlocacao confirmar;
    private final ConsultarAlocacao consultar;

    public AlocacaoController(IniciarAlocacao iniciar, ConfirmarAlocacao confirmar, ConsultarAlocacao consultar) {
        this.iniciar = iniciar;
        this.confirmar = confirmar;
        this.consultar = consultar;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlocacaoResposta iniciar(@RequestBody IniciarRequest req) {
        return traduzindoErros(() -> resposta(iniciar.executar(req.requisicaoId())));
    }

    @PostMapping("/{requisicaoId}/confirmar")
    public AlocacaoResposta confirmar(@PathVariable String requisicaoId) {
        return traduzindoErros(() -> resposta(confirmar.executar(requisicaoId)));
    }

    @GetMapping("/{requisicaoId}")
    public AlocacaoResposta consultar(@PathVariable String requisicaoId) {
        return consultar.executar(requisicaoId).map(AlocacaoController::resposta)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alocacao inexistente"));
    }

    private static AlocacaoResposta traduzindoErros(Supplier<AlocacaoResposta> acao) {
        try {
            return acao.get();
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private static AlocacaoResposta resposta(Alocacao a) {
        return new AlocacaoResposta(a.requisicaoId(), a.pedido().hospitalSolicitante(), a.insumoId(),
                a.quantidadeSolicitada(), a.estado().name(), a.fornecedorConfirmado().orElse(null),
                a.tentativas().stream().map(t -> new TentativaResposta(t.id(), t.fornecedorId(),
                        t.pontuacao().valor(), t.quantidade(), t.estado().name())).toList());
    }
}
