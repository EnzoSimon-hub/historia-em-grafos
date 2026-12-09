package br.historiaemgrafos.api.personagem;

import br.historiaemgrafos.api.erro.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;

import java.util.List;

/** Regras de negócio do recurso personagens. */
@Service
public class PersonagemService {

    private final PersonagemRepository repository;
    private final ValidadorPersonagem validador;

    public PersonagemService(PersonagemRepository repository, ValidadorPersonagem validador) {
        this.repository = repository;
        this.validador = validador;
    }

    /** Lista todos, ordenados por nome; com {@code nome}, só os que contêm o termo. */
    public List<PersonagemResposta> listar(String nome) {
        List<Personagem> encontrados = (nome == null || nome.isBlank())
                ? repository.findAllByOrderByNomeAsc()
                : repository.buscarPorNome(nome.trim());
        return encontrados.stream().map(PersonagemResposta::de).toList();
    }

    public PersonagemResposta buscar(String id) {
        return PersonagemResposta.de(encontrar(id));
    }

    /**
     * Valida e grava um novo personagem com o próximo id livre (maior número já usado + 1).
     * Se outro cadastro simultâneo pegar o mesmo id, a restrição única do banco recusa
     * a gravação e a resposta é 409, em vez de um sobrescrever o outro.
     */
    public PersonagemResposta criar(PersonagemEntrada entrada, String autor) {
        validador.validar(entrada);
        Integer maior = repository.maiorNumero();
        String id = String.format("PER-%04d", (maior == null ? 0 : maior) + 1);
        return PersonagemResposta.de(repository.inserir(id, entrada.nome(), entrada.dinastia(),
                entrada.nascimento(), entrada.morte(), entrada.regiao(), entrada.fonte(), autor));
    }

    /** Substituição completa: campo ausente no corpo vira null. O id é sempre o da URL. */
    public PersonagemResposta atualizar(String id, PersonagemEntrada entrada, String autor) {
        Personagem existente = encontrar(id);
        validador.validar(entrada);
        existente.setNome(entrada.nome());
        existente.setDinastia(entrada.dinastia());
        existente.setNascimento(entrada.nascimento());
        existente.setMorte(entrada.morte());
        existente.setRegiao(entrada.regiao());
        existente.setFonte(entrada.fonte());
        existente.setAutor(autor);
        return PersonagemResposta.de(repository.save(existente));
    }

    public void remover(String id) {
        repository.delete(encontrar(id));
    }

    private Personagem encontrar(String id) {
        return repository.findById(id).orElseThrow(() -> RecursoNaoEncontradoException.personagem(id));
    }

    /** Recria uma entidade excluída com o mesmo id e os mesmos valores (usado pelo desfazer). */
    public PersonagemResposta restaurar(PersonagemResposta r) {
        return PersonagemResposta.de(repository.inserir(r.id(), r.nome(), r.dinastia(), r.nascimento(), r.morte(), r.regiao(), r.fonte(), r.autor()));
    }
}
