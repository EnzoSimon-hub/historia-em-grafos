package br.historiaemgrafos.api.evento;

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

/** Rotas HTTP do recurso eventos. */
@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final EventoService service;
    private final EscritaNoAcervo escrita;

    public EventoController(EventoService service, EscritaNoAcervo escrita) {
        this.service = service;
        this.escrita = escrita;
    }

    @GetMapping
    public List<EventoResposta> listar(@RequestParam(required = false) String nome) {
        return service.listar(nome);
    }

    @GetMapping("/{id}")
    public EventoResposta buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    /** 201 Created, com o endereço do novo recurso no cabeçalho Location. */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EventoResposta> criar(@RequestBody EventoEntrada entrada) {
        EventoResposta criado = (EventoResposta) escrita.executar(Operacao.CRIAR_EVENTO, null, entrada, QuemEsta.login(), null).resposta();
        return ResponseEntity.created(URI.create("/api/eventos/" + criado.id())).body(criado);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public EventoResposta atualizar(@PathVariable String id, @RequestBody EventoEntrada entrada) {
        return (EventoResposta) escrita.executar(Operacao.EDITAR_EVENTO, id, entrada, QuemEsta.login(), null).resposta();
    }

    /** 204 No Content. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable String id) {
        escrita.executar(Operacao.EXCLUIR_EVENTO, id, null, QuemEsta.login(), null);
        return ResponseEntity.noContent().build();
    }
}
