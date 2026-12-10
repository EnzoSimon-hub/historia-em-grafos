package br.historiaemgrafos.api.local;

import br.historiaemgrafos.api.historico.EscritaNoAcervo;
import br.historiaemgrafos.api.historico.Operacao;
import br.historiaemgrafos.api.seguranca.QuemEsta;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Rotas HTTP do recurso locais. */
@RestController
@RequestMapping("/api/locais")
public class LocalController {

    private final LocalService service;
    private final EscritaNoAcervo escrita;

    public LocalController(LocalService service, EscritaNoAcervo escrita) {
        this.service = service;
        this.escrita = escrita;
    }

    @GetMapping
    public List<LocalResposta> listar(@RequestParam(required = false) String nome) {
        return service.listar(nome);
    }

    @GetMapping("/{id}")
    public LocalResposta buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    /** 201 Created, com o endereço do novo recurso no cabeçalho Location. */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LocalResposta> criar(@RequestBody LocalEntrada entrada) {
        LocalResposta criado = (LocalResposta) escrita.executar(Operacao.CRIAR_LOCAL, null, entrada, QuemEsta.login(), null).resposta();
        return ResponseEntity.created(URI.create("/api/locais/" + criado.id())).body(criado);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public LocalResposta atualizar(@PathVariable String id, @RequestBody LocalEntrada entrada) {
        return (LocalResposta) escrita.executar(Operacao.EDITAR_LOCAL, id, entrada, QuemEsta.login(), null).resposta();
    }

    /** 204 No Content. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable String id) {
        escrita.executar(Operacao.EXCLUIR_LOCAL, id, null, QuemEsta.login(), null);
        return ResponseEntity.noContent().build();
    }
}
