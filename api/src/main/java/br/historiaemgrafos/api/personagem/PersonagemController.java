package br.historiaemgrafos.api.personagem;

import br.historiaemgrafos.api.historico.EscritaNoAcervo;
import br.historiaemgrafos.api.historico.Operacao;
import br.historiaemgrafos.api.seguranca.QuemEsta;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Rotas HTTP do recurso personagens. */
@RestController
@RequestMapping("/api/personagens")
public class PersonagemController {

    private final PersonagemService service;
    private final EscritaNoAcervo escrita;

    public PersonagemController(PersonagemService service, EscritaNoAcervo escrita) {
        this.service = service;
        this.escrita = escrita;
    }

    @GetMapping
    public List<PersonagemResposta> listar(@RequestParam(required = false) String nome) {
        return service.listar(nome);
    }

    @GetMapping("/{id}")
    public PersonagemResposta buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    /** 201 Created, com o endereço do novo recurso no cabeçalho Location. */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PersonagemResposta> criar(@RequestBody PersonagemEntrada entrada) {
        PersonagemResposta criado = (PersonagemResposta) escrita.executar(Operacao.CRIAR_PERSONAGEM, null, entrada, QuemEsta.login(), null).resposta();
        return ResponseEntity.created(URI.create("/api/personagens/" + criado.id())).body(criado);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PersonagemResposta atualizar(@PathVariable String id, @RequestBody PersonagemEntrada entrada) {
        return (PersonagemResposta) escrita.executar(Operacao.EDITAR_PERSONAGEM, id, entrada, QuemEsta.login(), null).resposta();
    }

    /** 204 No Content: a exclusão não tem corpo de resposta. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable String id) {
        escrita.executar(Operacao.EXCLUIR_PERSONAGEM, id, null, QuemEsta.login(), null);
        return ResponseEntity.noContent().build();
    }
}
