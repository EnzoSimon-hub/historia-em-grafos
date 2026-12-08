package br.historiaemgrafos.api.seguranca;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** POST /api/sessao: o login do curador (proposta, operação O1). Rota pública. */
@RestController
public class SessaoController {

    private final SessaoService service;

    public SessaoController(SessaoService service) {
        this.service = service;
    }

    @PostMapping(path = "/api/sessao", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SessaoResposta entrar(@RequestBody SessaoEntrada entrada) {
        return service.entrar(entrada);
    }
}
