package br.historiaemgrafos.api.evento;

import br.historiaemgrafos.api.erro.RecursoNaoEncontradoException;
import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.stereotype.Service;

import java.util.List;

/** Regras de negócio do recurso eventos. */
@Service
public class EventoService {

    private final EventoRepository repository;
    private final ValidadorDeCampos validador;

    public EventoService(EventoRepository repository, ValidadorDeCampos validador) {
        this.repository = repository;
        this.validador = validador;
    }

    /** Lista todos, ordenados por nome; com {@code nome}, só os que contêm o termo. */
    public List<EventoResposta> listar(String nome) {
        List<Evento> encontrados = (nome == null || nome.isBlank())
                ? repository.findAllByOrderByNomeAsc()
                : repository.buscarPorNome(nome.trim());
        return encontrados.stream().map(EventoResposta::de).toList();
    }

    public EventoResposta buscar(String id) {
        return EventoResposta.de(encontrar(id));
    }

    /** Valida e grava com o próximo id livre; id repetido (cadastro simultâneo) vira 409. */
    public EventoResposta criar(EventoEntrada entrada, String autor) {
        validador.validar(entrada, EventoEntrada.ORDEM);
        Integer maior = repository.maiorNumero();
        String id = String.format("EVE-%04d", (maior == null ? 0 : maior) + 1);
        return EventoResposta.de(repository.inserir(id, entrada.nome(), entrada.data(), entrada.descricao(), entrada.fonte(), autor));
    }

    /** Substituição completa dos atributos; as participações do evento são preservadas. */
    public EventoResposta atualizar(String id, EventoEntrada entrada, String autor) {
        Evento existente = encontrar(id);
        validador.validar(entrada, EventoEntrada.ORDEM);
        existente.setNome(entrada.nome());
        existente.setData(entrada.data());
        existente.setDescricao(entrada.descricao());
        existente.setFonte(entrada.fonte());
        existente.setAutor(autor);
        return EventoResposta.de(repository.save(existente));
    }

    /** Exclui o evento; as participações ligadas a ele saem junto (DETACH DELETE). */
    public void remover(String id) {
        repository.delete(encontrar(id));
    }

    public Evento encontrar(String id) {
        return repository.findById(id).orElseThrow(() -> RecursoNaoEncontradoException.evento(id));
    }

    /** Recria uma entidade excluída com o mesmo id e os mesmos valores (usado pelo desfazer). */
    public EventoResposta restaurar(EventoResposta r) {
        return EventoResposta.de(repository.inserir(r.id(), r.nome(), r.data(), r.descricao(), r.fonte(), r.autor()));
    }
}
