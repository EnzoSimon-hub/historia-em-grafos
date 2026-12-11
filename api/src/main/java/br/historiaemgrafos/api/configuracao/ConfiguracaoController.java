package br.historiaemgrafos.api.configuracao;

import br.historiaemgrafos.api.seguranca.QuemEsta;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Aba Configurações do painel (só o curador; ver ConfiguracaoDeSeguranca). */
@RestController
@RequestMapping("/api/configuracoes")
public class ConfiguracaoController {

    private final ConfiguracaoService service;

    public ConfiguracaoController(ConfiguracaoService service) {
        this.service = service;
    }

    @GetMapping
    public ConfiguracaoResposta ler() {
        return ConfiguracaoResposta.de(service.ler(), service.usadasHoje());
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ConfiguracaoResposta salvar(@RequestBody ConfiguracaoEntrada entrada) {
        return ConfiguracaoResposta.de(service.salvar(entrada, QuemEsta.login()), service.usadasHoje());
    }

    /** Sempre 200: o estado diz se a credencial funciona. Nunca devolve a chave. */
    @PostMapping("/credencial/teste")
    public CredencialResposta testarCredencial() {
        return service.testarCredencial();
    }
}
