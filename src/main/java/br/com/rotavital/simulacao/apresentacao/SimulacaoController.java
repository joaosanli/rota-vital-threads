package br.com.rotavital.simulacao.apresentacao;

import br.com.rotavital.simulacao.negocio.aplicacao.BasesSinteticas;
import br.com.rotavital.simulacao.negocio.aplicacao.ConsultarHistoricoDeGeracoes;
import br.com.rotavital.simulacao.negocio.aplicacao.ExecutarCruzamento;
import br.com.rotavital.simulacao.negocio.aplicacao.GerarBaseSintetica;
import br.com.rotavital.simulacao.negocio.dominio.RegistroDeGeracao;
import br.com.rotavital.simulacao.negocio.dominio.ResultadoCruzamento;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.lang.management.ManagementFactory;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Endpoints da Parte 1 (antigo CruzamentoController), agora como apresentacao do contexto
 * Simulacao. Mesmas rotas e mesmo JSON; a validacao foi para os objetos de valor.
 */
@RestController
@RequestMapping("/api")
public class SimulacaoController {

    private final ExecutarCruzamento cruzamento;
    private final GerarBaseSintetica gerar;
    private final ConsultarHistoricoDeGeracoes historico;
    private final BasesSinteticas bases;

    public SimulacaoController(ExecutarCruzamento cruzamento, GerarBaseSintetica gerar,
                               ConsultarHistoricoDeGeracoes historico, BasesSinteticas bases) {
        this.cruzamento = cruzamento;
        this.gerar = gerar;
        this.historico = historico;
        this.bases = bases;
    }

    @GetMapping("/cruzamento")
    public ResultadoCruzamento cruzamento(@RequestParam(defaultValue = "sequencial") String modo,
                                          @RequestParam(defaultValue = "1") int threads,
                                          @RequestParam(defaultValue = "100000") int requisicoes) {
        try {
            return cruzamento.executar(modo, threads, requisicoes);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PostMapping("/dados/gerar")
    public Map<String, Object> gerar(@RequestParam(defaultValue = "100000") int requisicoes) {
        GerarBaseSintetica.Resultado r;
        try {
            r = gerar.executar(requisicoes);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        var base = r.base();
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("requisicoes", base.numRequisicoes);
        corpo.put("hospitais", base.numHospitais);
        corpo.put("insumos", base.numInsumos);
        corpo.put("mediaHospitaisCandidatosPorInsumo", Math.round(base.mediaCandidatosPorInsumo() * 10) / 10.0);
        corpo.put("seed", base.seed);
        corpo.put("jaEstavaEmCache", r.jaEstavaEmCache());
        corpo.put("tempoMs", r.tempoMs());
        return corpo;
    }

    @GetMapping("/historico/geracoes")
    public List<Map<String, Object>> historicoGeracoes() {
        return historico.executar().stream().map(SimulacaoController::registro).toList();
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        Runtime rt = Runtime.getRuntime();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("servidor", "Spring Boot + Tomcat embutido");
        r.put("nucleosDisponiveis", rt.availableProcessors());
        r.put("java", System.getProperty("java.version"));
        r.put("jvm", System.getProperty("java.vm.name"));
        r.put("sistemaOperacional", System.getProperty("os.name") + " " + System.getProperty("os.arch"));
        r.put("heapMaximoMb", rt.maxMemory() / (1024 * 1024));
        r.put("argumentosJvm", ManagementFactory.getRuntimeMXBean().getInputArguments());
        r.put("basesCarregadas", new TreeSet<>(bases.tamanhosCarregados()));
        return r;
    }

    private static Map<String, Object> registro(RegistroDeGeracao g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.id());
        m.put("requisicoes", g.requisicoes());
        m.put("hospitais", g.hospitais());
        m.put("insumos", g.insumos());
        m.put("seed", g.semente());
        m.put("jaEstavaEmCache", g.jaEstavaEmCache());
        m.put("criadoEm", g.criadoEm().toString());
        return m;
    }
}
