package br.historiaemgrafos.api.contribuicao;

import br.historiaemgrafos.api.auditoria.Auditor;
import br.historiaemgrafos.api.seguranca.QuemEsta;
import br.historiaemgrafos.api.usuario.Papel;
import br.historiaemgrafos.api.usuario.UsuarioRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Rotas da fila. Propor e listar: qualquer conta; aprovar e recusar: só o curador. */
@RestController
@RequestMapping("/api/contribuicoes")
public class ContribuicaoController {

    private final ContribuicaoService service;
    private final UsuarioRepository usuarios;
    private final Auditor auditor;

    public ContribuicaoController(ContribuicaoService service, UsuarioRepository usuarios, Auditor auditor) {
        this.service = service;
        this.usuarios = usuarios;
        this.auditor = auditor;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ContribuicaoResposta> propor(@RequestBody ContribuicaoEntrada entrada) {
        ContribuicaoResposta criada = service.propor(entrada, QuemEsta.login());
        return ResponseEntity.created(URI.create("/api/contribuicoes/" + criada.id())).body(criada);
    }

    @GetMapping
    public List<ContribuicaoResposta> listar(@RequestParam(required = false) Estado estado) {
        return service.listar(QuemEsta.login(), papel(), estado);
    }

    @GetMapping("/{id}")
    public ContribuicaoResposta buscar(@PathVariable String id) {
        return service.buscar(id, QuemEsta.login(), papel());
    }

    @PostMapping("/{id}/aprovar")
    public ContribuicaoResposta aprovar(@PathVariable String id) {
        return service.aprovar(id, QuemEsta.login());
    }

    @PostMapping(path = "/{id}/recusar", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ContribuicaoResposta recusar(@PathVariable String id, @RequestBody RecusaEntrada entrada) {
        return service.recusar(id, entrada.motivo(), QuemEsta.login());
    }

    /**
     * Refaz o parecer da IA (só o curador). Responde 202 na hora, já sem o parecer
     * antigo, e audita em segundo plano: Wikidata e IA podem levar mais que o
     * tempo-limite do navegador. A fila mostra "Auditando…" e consulta de novo.
     */
    @PostMapping("/{id}/auditar")
    public ResponseEntity<ContribuicaoResposta> auditar(@PathVariable String id) {
        String encontrada = service.encontrar(id).id();
        service.limparParecer(encontrada);
        ContribuicaoResposta resposta = service.buscar(encontrada, QuemEsta.login(), Papel.CURADOR);
        auditor.auditarDepois(encontrada);
        return ResponseEntity.accepted().body(resposta);
    }

    private Papel papel() {
        return usuarios.buscar(QuemEsta.login()).map(u -> u.papel()).orElse(null);
    }
}
