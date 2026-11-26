package br.historiaemgrafos.api.carga;

import br.historiaemgrafos.api.erro.BancoIndisponivel;
import br.historiaemgrafos.api.evento.Evento;
import br.historiaemgrafos.api.evento.EventoRepository;
import br.historiaemgrafos.api.participacao.ParticipacaoRepository;
import br.historiaemgrafos.api.personagem.Personagem;
import br.historiaemgrafos.api.personagem.PersonagemRepository;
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
 * Ao subir, garante as restrições de id único e carrega o acervo de exemplo
 * (servidor/acervo-inicial.json, o mesmo da Etapa 05) uma única vez por parte:
 * personagens se não houver nenhum; eventos e participações se não houver nenhum evento.
 * Assim um banco criado na Etapa 06 (só personagens) recebe os eventos, e o que for
 * apagado depois pela API não volta (ver {@link MarcadorDeCarga}).
 */
@Component
public class CargaInicial implements ApplicationRunner {

    /** Quantos nós e arestas a carga gravou. */
    public record Resultado(int personagens, int eventos, int participacoes) {
        boolean vazio() {
            return personagens == 0 && eventos == 0 && participacoes == 0;
        }
    }

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    static final List<String> RESTRICOES = List.of(
            "CREATE CONSTRAINT personagem_id IF NOT EXISTS FOR (p:Personagem) REQUIRE p.id IS UNIQUE",
            "CREATE CONSTRAINT evento_id IF NOT EXISTS FOR (e:Evento) REQUIRE e.id IS UNIQUE");

    private final PersonagemRepository personagens;
    private final EventoRepository eventos;
    private final ParticipacaoRepository participacoes;
    private final MarcadorDeCarga marcador;
    private final Neo4jClient neo4j;
    private final JsonMapper json;
    private final Path arquivo;

    private static final String PERSONAGENS = "personagens";
    private static final String EVENTOS = "eventos";

    public CargaInicial(PersonagemRepository personagens, EventoRepository eventos,
                        ParticipacaoRepository participacoes, MarcadorDeCarga marcador, Neo4jClient neo4j,
                        JsonMapper json, @Value("${acervo.arquivo-inicial}") String arquivo) {
        this.personagens = personagens;
        this.eventos = eventos;
        this.participacoes = participacoes;
        this.marcador = marcador;
        this.neo4j = neo4j;
        this.json = json;
        /* Recebido como texto: convertido pelo Spring, o caminho seria lido como recurso do
           classpath e falharia dentro do .jar. Ver localizarAcervo(). */
        this.arquivo = Path.of(arquivo);
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            RESTRICOES.forEach(cypher -> neo4j.query(cypher).run());
            Resultado carregados = carregarSeVazio();
            if (!carregados.vazio()) {
                log.info("Acervo inicial carregado: {} personagens, {} eventos, {} participações.",
                        carregados.personagens(), carregados.eventos(), carregados.participacoes());
            }
        } catch (RuntimeException e) {
            if (!BancoIndisponivel.causou(e)) {
                throw e;
            }
            log.warn("Neo4j indisponível na subida; a carga inicial não foi feita. "
                    + "As rotas responderão 503 até o banco voltar; reinicie a API para carregar o acervo.");
        }
    }

    /**
     * Carrega do acervo de exemplo cada parte (personagens; eventos e participações) que estiver
     * vazia e ainda não tiver sido carregada. Depois registra as duas partes como tratadas: o que
     * o curador apagar pela API não volta na próxima subida.
     */
    public Resultado carregarSeVazio() {
        boolean semPersonagens = !marcador.jaCarregado(PERSONAGENS) && personagens.count() == 0;
        boolean semEventos = !marcador.jaCarregado(EVENTOS) && eventos.count() == 0;
        if (!semPersonagens && !semEventos) {
            marcarTudo();
            return new Resultado(0, 0, 0);
        }
        Optional<Path> encontrado = localizarAcervo();
        if (encontrado.isEmpty()) {
            log.warn("Acervo inicial não encontrado em {}; a API sobe com o banco vazio.", arquivo.toAbsolutePath());
            return new Resultado(0, 0, 0);
        }
        JsonNode acervo = json.readTree(encontrado.get().toFile());
        int p = semPersonagens ? gravarPersonagens(acervo) : 0;
        int e = semEventos ? gravarEventos(acervo) : 0;
        int r = semEventos ? gravarParticipacoes(acervo) : 0;
        marcarTudo();
        return new Resultado(p, e, r);
    }

    private void marcarTudo() {
        marcador.marcar(PERSONAGENS);
        marcador.marcar(EVENTOS);
    }

    private int gravarPersonagens(JsonNode acervo) {
        List<Personagem> lista = new ArrayList<>();
        for (JsonNode p : acervo.path("personagens")) {
            lista.add(new Personagem(
                    p.path("id").asString(),
                    p.path("nome").asString(),
                    textoOuNulo(p, "dinastia"),
                    p.hasNonNull("nascimento") ? p.get("nascimento").asInt() : null,
                    p.hasNonNull("morte") ? p.get("morte").asInt() : null,
                    textoOuNulo(p, "regiao")));
        }
        personagens.saveAll(lista);
        return lista.size();
    }

    private int gravarEventos(JsonNode acervo) {
        List<Evento> lista = new ArrayList<>();
        for (JsonNode e : acervo.path("eventos")) {
            lista.add(new Evento(
                    e.path("id").asString(),
                    e.path("nome").asString(),
                    textoOuNulo(e, "data"),
                    textoOuNulo(e, "descricao")));
        }
        eventos.saveAll(lista);
        return lista.size();
    }

    /** Relações PARTICIPOU_DA do acervo; as que apontam para um personagem inexistente são ignoradas. */
    private int gravarParticipacoes(JsonNode acervo) {
        int gravadas = 0;
        for (JsonNode r : acervo.path("relacoes")) {
            if ("PARTICIPOU_DA".equals(r.path("tipo").asString(""))
                    && participacoes.vincular(r.path("origem").asString(), r.path("destino").asString(),
                    textoOuNulo(r, "descricao"))) {
                gravadas++;
            }
        }
        return gravadas;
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
