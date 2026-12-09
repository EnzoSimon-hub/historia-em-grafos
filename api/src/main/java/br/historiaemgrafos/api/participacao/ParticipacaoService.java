package br.historiaemgrafos.api.participacao;

import br.historiaemgrafos.api.erro.RecursoNaoEncontradoException;
import br.historiaemgrafos.api.evento.Evento;
import br.historiaemgrafos.api.evento.EventoResposta;
import br.historiaemgrafos.api.evento.EventoService;
import br.historiaemgrafos.api.personagem.PersonagemRepository;
import br.historiaemgrafos.api.personagem.PersonagemResposta;
import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.stereotype.Service;

import java.util.List;

/** Regras da relação Personagem —PARTICIPOU_DA→ Evento. */
@Service
public class ParticipacaoService {

    /** Resultado do vínculo: a participação e se ela acabou de ser criada (201) ou já existia (200). */
    public record Vinculado(ParticipacaoResposta participacao, boolean criada) {
    }

    private static final List<String> ORDEM = List.of("descricao", "fonte");

    private final ParticipacaoRepository repository;
    private final PersonagemRepository personagens;
    private final EventoService eventos;
    private final ValidadorDeCampos validador;

    public ParticipacaoService(ParticipacaoRepository repository, PersonagemRepository personagens,
                               EventoService eventos, ValidadorDeCampos validador) {
        this.repository = repository;
        this.personagens = personagens;
        this.eventos = eventos;
        this.validador = validador;
    }

    public List<ParticipacaoResposta> eventosDe(String personagemId) {
        exigirPersonagem(personagemId);
        return repository.eventosDe(personagemId).stream()
                .map(v -> new ParticipacaoResposta(EventoResposta.de(v.entidade()), v.descricao(), v.fonte(), v.autor()))
                .toList();
    }

    public List<ParticipanteResposta> participantesDe(String eventoId) {
        eventos.encontrar(eventoId);
        return repository.participantesDe(eventoId).stream()
                .map(v -> new ParticipanteResposta(PersonagemResposta.de(v.entidade()), v.descricao(), v.fonte(), v.autor()))
                .toList();
    }

    /** Uma participação: 404 se o personagem, o evento ou o vínculo não existir. */
    public ParticipacaoResposta buscar(String personagemId, String eventoId) {
        exigirPersonagem(personagemId);
        eventos.encontrar(eventoId);
        return repository.participacao(personagemId, eventoId)
                .map(v -> new ParticipacaoResposta(EventoResposta.de(v.entidade()), v.descricao(), v.fonte(), v.autor()))
                .orElseThrow(() -> RecursoNaoEncontradoException.participacao(personagemId, eventoId));
    }

    /** A participação, se existir (sem 404). */
    public java.util.Optional<ParticipacaoResposta> talvez(String personagemId, String eventoId) {
        return repository.participacao(personagemId, eventoId)
                .map(v -> new ParticipacaoResposta(EventoResposta.de(v.entidade()), v.descricao(), v.fonte(), v.autor()));
    }

    /** Cria o vínculo ou atualiza a descrição de um já existente. Corpo ausente = sem descrição. */
    public Vinculado vincular(String personagemId, String eventoId, ParticipacaoEntrada entrada, String autor) {
        exigirPersonagem(personagemId);
        Evento evento = eventos.encontrar(eventoId);
        ParticipacaoEntrada corpo = entrada == null ? new ParticipacaoEntrada(null, null) : entrada;
        validador.validar(corpo, ORDEM);

        boolean existia = repository.existe(personagemId, eventoId);
        repository.vincular(personagemId, eventoId, corpo.descricao(), corpo.fonte(), autor);
        return new Vinculado(new ParticipacaoResposta(EventoResposta.de(evento), corpo.descricao(), corpo.fonte(), autor), !existia);
    }

    public void desvincular(String personagemId, String eventoId) {
        exigirPersonagem(personagemId);
        eventos.encontrar(eventoId);
        if (!repository.desvincular(personagemId, eventoId)) {
            throw RecursoNaoEncontradoException.participacao(personagemId, eventoId);
        }
    }

    private void exigirPersonagem(String id) {
        if (!personagens.existsById(id)) {
            throw RecursoNaoEncontradoException.personagem(id);
        }
    }
}
