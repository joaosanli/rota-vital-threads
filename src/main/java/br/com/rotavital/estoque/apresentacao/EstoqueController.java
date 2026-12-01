package br.com.rotavital.estoque.apresentacao;

import br.com.rotavital.estoque.negocio.aplicacao.ConsultarPosicoes;
import br.com.rotavital.estoque.negocio.aplicacao.RegistrarEntrada;
import br.com.rotavital.estoque.negocio.dominio.PosicaoEstoque;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/estoque")
public class EstoqueController {

    public record PosicaoResposta(String hospitalId, String insumoId, int saldo) { }

    public record EntradaRequest(int quantidade) { }

    private final ConsultarPosicoes consultar;
    private final RegistrarEntrada registrarEntrada;

    public EstoqueController(ConsultarPosicoes consultar, RegistrarEntrada registrarEntrada) {
        this.consultar = consultar;
        this.registrarEntrada = registrarEntrada;
    }

    @GetMapping("/{insumoId}")
    public List<PosicaoResposta> consultar(@PathVariable String insumoId) {
        return consultar.porInsumo(insumoId).stream().map(EstoqueController::resposta).toList();
    }

    @PostMapping("/{insumoId}/{hospitalId}/entradas")
    public PosicaoResposta entrada(@PathVariable String insumoId, @PathVariable String hospitalId,
                                   @RequestBody EntradaRequest req) {
        try {
            return resposta(registrarEntrada.executar(hospitalId, insumoId, req.quantidade()));
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private static PosicaoResposta resposta(PosicaoEstoque p) {
        return new PosicaoResposta(p.hospitalId(), p.insumoId(), p.saldo());
    }
}
