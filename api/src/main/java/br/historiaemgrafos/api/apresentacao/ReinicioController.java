package br.historiaemgrafos.api.apresentacao;

import br.historiaemgrafos.api.seguranca.QuemEsta;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Botão escondido da aba Configurações (só o curador; ver ConfiguracaoDeSeguranca). */
@RestController
public class ReinicioController {

    private final ReinicioService service;

    public ReinicioController(ReinicioService service) {
        this.service = service;
    }

    @PostMapping("/api/apresentacao/reiniciar")
    public ReinicioResposta reiniciar() {
        return service.reiniciar(QuemEsta.login());
    }
}
