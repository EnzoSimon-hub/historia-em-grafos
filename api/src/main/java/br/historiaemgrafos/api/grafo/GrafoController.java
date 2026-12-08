package br.historiaemgrafos.api.grafo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/grafo: público, usado pela tela do grafo e pelas contagens do painel. */
@RestController
public class GrafoController {

    private final GrafoRepository repository;

    public GrafoController(GrafoRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/grafo")
    public GrafoResposta grafo() {
        return new GrafoResposta(repository.nos(), repository.arestas());
    }
}
