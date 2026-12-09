package br.historiaemgrafos.api.participacao;

import br.historiaemgrafos.api.seguranca.QuemEsta;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Rotas da participação. O vínculo é um sub-recurso do personagem
 * (/api/personagens/{id}/eventos/{eventoId}) e pode ser consultado pelos dois lados.
 */
@RestController
public class ParticipacaoController {

    private final ParticipacaoService service;

    public ParticipacaoController(ParticipacaoService service) {
        this.service = service;
    }

    @GetMapping("/api/personagens/{id}/eventos")
    public List<ParticipacaoResposta> eventosDe(@PathVariable String id) {
        return service.eventosDe(id);
    }

    /** Uma participação; é o endereço devolvido no Location do 201. */
    @GetMapping("/api/personagens/{id}/eventos/{eventoId}")
    public ParticipacaoResposta buscar(@PathVariable String id, @PathVariable String eventoId) {
        return service.buscar(id, eventoId);
    }

    @GetMapping("/api/eventos/{id}/participantes")
    public List<ParticipanteResposta> participantesDe(@PathVariable String id) {
        return service.participantesDe(id);
    }

    /**
     * PUT é idempotente: cria o vínculo (201 + Location) ou, se ele já existe, atualiza a
     * descrição (200). O corpo {"descricao": "..."} é opcional.
     */
    @PutMapping("/api/personagens/{id}/eventos/{eventoId}")
    public ResponseEntity<ParticipacaoResposta> vincular(@PathVariable String id, @PathVariable String eventoId,
                                                         @RequestBody(required = false) ParticipacaoEntrada entrada) {
        ParticipacaoService.Vinculado resultado = service.vincular(id, eventoId, entrada, QuemEsta.login());
        if (resultado.criada()) {
            return ResponseEntity.created(URI.create("/api/personagens/" + id + "/eventos/" + eventoId))
                    .body(resultado.participacao());
        }
        return ResponseEntity.ok(resultado.participacao());
    }

    /** 204 No Content; o personagem e o evento continuam existindo. */
    @DeleteMapping("/api/personagens/{id}/eventos/{eventoId}")
    public ResponseEntity<Void> desvincular(@PathVariable String id, @PathVariable String eventoId) {
        service.desvincular(id, eventoId);
        return ResponseEntity.noContent().build();
    }
}
