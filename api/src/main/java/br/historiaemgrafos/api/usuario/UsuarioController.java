package br.historiaemgrafos.api.usuario;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Rotas de contas. O cadastro é público: toda conta nova começa como novato. */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    /** Só o curador (ConfiguracaoDeSeguranca). */
    @GetMapping
    public List<UsuarioResposta> listar() {
        return service.listar();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UsuarioResposta> cadastrar(@RequestBody CadastroEntrada entrada) {
        UsuarioResposta criado = service.cadastrar(entrada);
        return ResponseEntity.created(URI.create("/api/usuarios/" + criado.login())).body(criado);
    }
}
