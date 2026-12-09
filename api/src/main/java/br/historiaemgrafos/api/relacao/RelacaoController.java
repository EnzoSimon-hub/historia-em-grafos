package br.historiaemgrafos.api.relacao;

import org.springframework.http.HttpStatus;
import br.historiaemgrafos.api.seguranca.QuemEsta;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Rotas HTTP das relações entre entidades (catálogo, consulta, vincular, desvincular). */
@RestController
@RequestMapping("/api/relacoes")
public class RelacaoController {

    private final RelacaoService service;

    public RelacaoController(RelacaoService service) {
        this.service = service;
    }

    /** O catálogo: que tipos existem e entre que espécies cada um pode ligar. */
    @GetMapping("/tipos")
    public List<TipoDeRelacao> tipos() {
        return service.tipos();
    }

    @GetMapping
    public List<RelacaoResposta> listar(@RequestParam(required = false) String entidade) {
        return service.listar(entidade);
    }

    /** PUT porque repetir o mesmo trio não cria outra relação: 201 se nova, 200 se só mudou a descrição. */
    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RelacaoResposta> vincular(@RequestBody RelacaoEntrada entrada) {
        RelacaoService.Gravacao gravacao = service.vincular(entrada, QuemEsta.login());
        return ResponseEntity.status(gravacao.criada() ? HttpStatus.CREATED : HttpStatus.OK).body(gravacao.relacao());
    }

    /** 204 No Content. A relação é identificada pelo trio, enviado como parâmetros da URL. */
    @DeleteMapping
    public ResponseEntity<Void> desvincular(@RequestParam(required = false) String origem,
                                            @RequestParam(required = false) String tipo,
                                            @RequestParam(required = false) String destino) {
        service.desvincular(origem, tipo, destino);
        return ResponseEntity.noContent().build();
    }
}
