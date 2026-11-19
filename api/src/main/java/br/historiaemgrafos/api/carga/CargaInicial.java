package br.historiaemgrafos.api.carga;

import br.historiaemgrafos.api.personagem.Personagem;
import br.historiaemgrafos.api.personagem.PersonagemRepository;
import br.historiaemgrafos.api.erro.BancoIndisponivel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Ao subir, garante a restrição de id único e, com o banco vazio, carrega os
 * personagens do acervo de exemplo (servidor/acervo-inicial.json, o mesmo da Etapa 05).
 */
@Component
public class CargaInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private final PersonagemRepository repository;
    private final Neo4jClient neo4j;
    private final JsonMapper json;
    private final Path arquivo;

    public CargaInicial(PersonagemRepository repository, Neo4jClient neo4j, JsonMapper json,
                        @Value("${acervo.arquivo-inicial}") String arquivo) {
        this.repository = repository;
        this.neo4j = neo4j;
        this.json = json;
        /* Recebido como texto: convertido pelo Spring, o caminho seria lido como recurso do
           classpath e falharia dentro do .jar. Ver localizarAcervo(). */
        this.arquivo = Path.of(arquivo);
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            neo4j.query("CREATE CONSTRAINT personagem_id IF NOT EXISTS FOR (p:Personagem) REQUIRE p.id IS UNIQUE").run();
            int carregados = carregarSeVazio();
            if (carregados > 0) {
                log.info("Acervo inicial carregado: {} personagens.", carregados);
            }
        } catch (RuntimeException e) {
            if (!BancoIndisponivel.causou(e)) {
                throw e;
            }
            log.warn("Neo4j indisponível na subida; a carga inicial não foi feita. "
                    + "As rotas responderão 503 até o banco voltar; reinicie a API para carregar o acervo.");
        }
    }

    /** Carrega o acervo de exemplo se não houver nenhum personagem. Devolve quantos gravou. */
    public int carregarSeVazio() {
        if (repository.count() > 0) {
            return 0;
        }
        Optional<Path> encontrado = localizarAcervo();
        if (encontrado.isEmpty()) {
            log.warn("Acervo inicial não encontrado em {}; a API sobe com o banco vazio.", arquivo.toAbsolutePath());
            return 0;
        }
        JsonNode acervo = json.readTree(encontrado.get().toFile());
        List<Personagem> personagens = new ArrayList<>();
        for (JsonNode p : acervo.path("personagens")) {
            personagens.add(new Personagem(
                    p.path("id").asString(),
                    p.path("nome").asString(),
                    textoOuNulo(p, "dinastia"),
                    p.hasNonNull("nascimento") ? p.get("nascimento").asInt() : null,
                    p.hasNonNull("morte") ? p.get("morte").asInt() : null,
                    textoOuNulo(p, "regiao")));
        }
        repository.saveAll(personagens);
        return personagens.size();
    }

    /**
     * O caminho configurado é relativo à raiz do repositório. A API pode ser iniciada da raiz
     * (java -jar, IDE) ou de dentro de api/ (mvnw), então a pasta de cima também é procurada.
     */
    private Optional<Path> localizarAcervo() {
        if (Files.isRegularFile(arquivo)) {
            return Optional.of(arquivo);
        }
        if (!arquivo.isAbsolute()) {
            Path naPastaDeCima = Path.of("..").resolve(arquivo);
            if (Files.isRegularFile(naPastaDeCima)) {
                return Optional.of(naPastaDeCima);
            }
        }
        return Optional.empty();
    }

    private static String textoOuNulo(JsonNode no, String campo) {
        String valor = no.path(campo).asString("").trim();
        return valor.isEmpty() ? null : valor;
    }
}
