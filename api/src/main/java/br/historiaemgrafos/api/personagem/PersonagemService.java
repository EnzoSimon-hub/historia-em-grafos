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

    /** Valida e grava um novo personagem com o próximo id livre (maior número já usado + 1). */
    public PersonagemResposta criar(PersonagemEntrada entrada) {
        validador.validar(entrada);
        Integer maior = repository.maiorNumero();
        String id = String.format("PER-%04d", (maior == null ? 0 : maior) + 1);
        Personagem novo = new Personagem(id, entrada.nome(), entrada.dinastia(),
                entrada.nascimento(), entrada.morte(), entrada.regiao());
        return PersonagemResposta.de(repository.save(novo));
    }

    /** Substituição completa: campo ausente no corpo vira null. O id é sempre o da URL. */
    public PersonagemResposta atualizar(String id, PersonagemEntrada entrada) {
        Personagem existente = encontrar(id);
        validador.validar(entrada);
        existente.setNome(entrada.nome());
        existente.setDinastia(entrada.dinastia());
        existente.setNascimento(entrada.nascimento());
        existente.setMorte(entrada.morte());
        existente.setRegiao(entrada.regiao());
        return PersonagemResposta.de(repository.save(existente));
    }

    public void remover(String id) {
        repository.delete(encontrar(id));
    }

    private Personagem encontrar(String id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException(id));
    }
}
