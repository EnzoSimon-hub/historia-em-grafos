package br.historiaemgrafos.api.historico;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/** GET /api/historico: as escritas gravadas, mais novas primeiro (só o curador). */
@RestController
public class HistoricoController {

    private final HistoricoRepository historico;
    private final JsonMapper json;

    public HistoricoController(HistoricoRepository historico, JsonMapper json) {
        this.historico = historico;
        this.json = json;
    }

    @GetMapping("/api/historico")
    public List<RegistroResposta> listar(@RequestParam(required = false) String usuario) {
        List<Registro> registros = usuario == null || usuario.isBlank()
                ? historico.todos() : historico.doUsuario(usuario.trim().toLowerCase());
        return registros.stream().map(this::resposta).toList();
    }

    private RegistroResposta resposta(Registro r) {
        return new RegistroResposta(r.id(), r.quando(), r.operacao(), r.alvo(), arvore(r.antes()), arvore(r.depois()),
                r.login(), r.contribuicao(), r.desfeito());
    }

    private JsonNode arvore(String texto) {
        return texto == null ? null : json.readTree(texto);
    }
}
