package br.historiaemgrafos.api.usuario;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import br.historiaemgrafos.api.contribuicao.ContribuicaoRepository;
import br.historiaemgrafos.api.historico.Desfazedor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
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
    private final ContribuicaoRepository contribuicoes;
    private final Desfazedor desfazedor;

    public UsuarioController(UsuarioService service, ContribuicaoRepository contribuicoes, Desfazedor desfazedor) {
        this.service = service;
        this.contribuicoes = contribuicoes;
        this.desfazedor = desfazedor;
    }

    /** Só o curador (ConfiguracaoDeSeguranca), assim como as duas rotas abaixo. */
    @GetMapping
    public List<PessoaResposta> listar() {
        return service.pessoas(contribuicoes);
    }

    @PutMapping(path = "/{login}/papel", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PessoaResposta mudarPapel(@PathVariable String login, @RequestBody PapelEntrada entrada) {
        String alterado = service.mudarPapel(login, entrada.papel()).login();
        return service.pessoas(contribuicoes).stream().filter(p -> p.login().equals(alterado)).findFirst().orElseThrow();
    }

    /** Desfaz o que a pessoa publicou (o rebaixamento é um PUT à parte). */
    @PostMapping("/{login}/desfazer")
    public Desfazedor.Relatorio desfazer(@PathVariable String login) {
        return desfazedor.desfazer(login.trim().toLowerCase());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UsuarioResposta> cadastrar(@RequestBody CadastroEntrada entrada) {
        UsuarioResposta criado = service.cadastrar(entrada);
        return ResponseEntity.created(URI.create("/api/usuarios/" + criado.login())).body(criado);
    }
}
