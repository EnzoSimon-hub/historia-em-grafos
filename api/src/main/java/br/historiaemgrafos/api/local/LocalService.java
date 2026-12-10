package br.historiaemgrafos.api.local;

import br.historiaemgrafos.api.erro.RecursoNaoEncontradoException;
import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.stereotype.Service;

import java.util.List;

/** Regras de negócio do recurso locais (mesmo contrato de eventos). */
@Service
public class LocalService {

    private final LocalRepository repository;
    private final ValidadorDeCampos validador;

    public LocalService(LocalRepository repository, ValidadorDeCampos validador) {
        this.repository = repository;
        this.validador = validador;
    }

    /** Lista todos, ordenados por nome; com {@code nome}, só os que contêm o termo. */
    public List<LocalResposta> listar(String nome) {
        List<Local> encontrados = (nome == null || nome.isBlank())
                ? repository.findAllByOrderByNomeAsc()
                : repository.buscarPorNome(nome.trim());
        return encontrados.stream().map(LocalResposta::de).toList();
    }

    public LocalResposta buscar(String id) {
        return LocalResposta.de(encontrar(id));
    }

    /** Valida e grava com o próximo id livre; id repetido (cadastro simultâneo) vira 409. */
    public LocalResposta criar(LocalEntrada entrada, String autor) {
        validador.validar(entrada, LocalEntrada.ORDEM);
        Integer maior = repository.maiorNumero();
        String id = String.format("LOC-%04d", (maior == null ? 0 : maior) + 1);
        return LocalResposta.de(repository.inserir(id, entrada.nome(), entrada.tipo(), entrada.descricao(), entrada.fonte(), autor));
    }

    /** Substituição completa dos atributos; as relações do local são preservadas. */
    public LocalResposta atualizar(String id, LocalEntrada entrada, String autor) {
        Local existente = encontrar(id);
        validador.validar(entrada, LocalEntrada.ORDEM);
        existente.setNome(entrada.nome());
        existente.setTipo(entrada.tipo());
        existente.setDescricao(entrada.descricao());
        existente.setFonte(entrada.fonte());
        existente.setAutor(autor);
        return LocalResposta.de(repository.save(existente));
    }

    /** Exclui o local e, junto, todas as relações que tocam nele. */
    public void remover(String id) {
        repository.delete(encontrar(id));
    }

    private Local encontrar(String id) {
        return repository.findById(id).orElseThrow(() -> RecursoNaoEncontradoException.local(id));
    }

    /** Recria uma entidade excluída com o mesmo id e os mesmos valores (usado pelo desfazer). */
    public LocalResposta restaurar(LocalResposta r) {
        return LocalResposta.de(repository.inserir(r.id(), r.nome(), r.tipo(), r.descricao(), r.fonte(), r.autor()));
    }
}
