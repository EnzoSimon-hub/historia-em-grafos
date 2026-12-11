package br.historiaemgrafos.api.carga;

import br.historiaemgrafos.api.erro.BancoIndisponivel;
import br.historiaemgrafos.api.evento.Evento;
import br.historiaemgrafos.api.evento.EventoRepository;
import br.historiaemgrafos.api.local.Local;
import br.historiaemgrafos.api.local.LocalRepository;
import br.historiaemgrafos.api.participacao.ParticipacaoRepository;
import br.historiaemgrafos.api.personagem.Personagem;
import br.historiaemgrafos.api.personagem.PersonagemRepository;
import br.historiaemgrafos.api.relacao.Catalogo;
import br.historiaemgrafos.api.relacao.RegraDoCatalogo;
import br.historiaemgrafos.api.relacao.RelacaoRepository;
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
 * personagens se não houver nenhum; eventos e participações se não houver nenhum evento;
 * locais se não houver nenhum local; as demais relações do catálogo (PAI_DE, GOVERNOU...)
 * uma única vez.
 * Assim um banco criado numa etapa anterior recebe só as partes que faltam, e o que for
 * apagado depois pela API não volta (ver {@link MarcadorDeCarga}).
 */
@Component
public class CargaInicial implements ApplicationRunner {

    /** Quantos nós e arestas a carga gravou. */
    public record Resultado(int personagens, int eventos, int participacoes, int locais, int relacoes) {
        boolean vazio() {
            return personagens == 0 && eventos == 0 && participacoes == 0 && locais == 0 && relacoes == 0;
        }
    }

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    static final List<String> RESTRICOES = List.of(
            "CREATE CONSTRAINT personagem_id IF NOT EXISTS FOR (p:Personagem) REQUIRE p.id IS UNIQUE",
            "CREATE CONSTRAINT evento_id IF NOT EXISTS FOR (e:Evento) REQUIRE e.id IS UNIQUE",
            "CREATE CONSTRAINT local_id IF NOT EXISTS FOR (l:Local) REQUIRE l.id IS UNIQUE",
            "CREATE CONSTRAINT usuario_login IF NOT EXISTS FOR (u:Usuario) REQUIRE u.login IS UNIQUE",
            /* Um nó só de configuração: sem isto, dois MERGE simultâneos num banco novo criam dois. */
            "CREATE CONSTRAINT configuracao_id IF NOT EXISTS FOR (c:Configuracao) REQUIRE c.id IS UNIQUE");

    private final PersonagemRepository personagens;
    private final EventoRepository eventos;
    private final ParticipacaoRepository participacoes;
    private final LocalRepository locais;
    private final RelacaoRepository relacoes;
    private final MarcadorDeCarga marcador;
    private final Neo4jClient neo4j;
    private final JsonMapper json;
    private final Path arquivo;

    private static final String PERSONAGENS = "personagens";
    private static final String EVENTOS = "eventos";
    private static final String LOCAIS = "locais";
    private static final String RELACOES = "relacoes";

    public CargaInicial(PersonagemRepository personagens, EventoRepository eventos,
                        ParticipacaoRepository participacoes, LocalRepository locais,
                        RelacaoRepository relacoes,
                        MarcadorDeCarga marcador, Neo4jClient neo4j,
                        JsonMapper json, @Value("${acervo.arquivo-inicial}") String arquivo) {
        this.personagens = personagens;
        this.eventos = eventos;
        this.participacoes = participacoes;
        this.locais = locais;
        this.relacoes = relacoes;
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
                log.info("Acervo inicial carregado: {} personagens, {} eventos, {} participações, {} locais, "
                                + "{} relações.", carregados.personagens(), carregados.eventos(),
                        carregados.participacoes(), carregados.locais(), carregados.relacoes());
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
        boolean semLocais = !marcador.jaCarregado(LOCAIS) && locais.count() == 0;
        /* As relações gerais não têm contagem própria a conferir: o marcador basta, e o MERGE
           de RelacaoRepository.vincular nunca duplica uma relação que já esteja no banco. */
        boolean semRelacoes = !marcador.jaCarregado(RELACOES);
        if (!semPersonagens && !semEventos && !semLocais && !semRelacoes) {
            marcarTudo();
            return new Resultado(0, 0, 0, 0, 0);
        }
        Optional<Path> encontrado = localizarAcervo();
        if (encontrado.isEmpty()) {
            log.warn("Acervo inicial não encontrado em {}; a API sobe com o banco vazio.", arquivo.toAbsolutePath());
            return new Resultado(0, 0, 0, 0, 0);
        }
        JsonNode acervo = json.readTree(encontrado.get().toFile());
        int p = semPersonagens ? gravarPersonagens(acervo) : 0;
        int e = semEventos ? gravarEventos(acervo) : 0;
        int r = semEventos ? gravarParticipacoes(acervo) : 0;
        int l = semLocais ? gravarLocais(acervo) : 0;
        int g = semRelacoes ? gravarRelacoes(acervo) : 0;
        marcarTudo();
        return new Resultado(p, e, r, l, g);
    }

    private void marcarTudo() {
        marcador.marcar(PERSONAGENS);
        marcador.marcar(EVENTOS);
        marcador.marcar(LOCAIS);
        marcador.marcar(RELACOES);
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

    /** O acervo traz só nome e tipo dos locais; a descrição fica para o curador preencher. */
    private int gravarLocais(JsonNode acervo) {
        List<Local> lista = new ArrayList<>();
        for (JsonNode l : acervo.path("locais")) {
            lista.add(new Local(
                    l.path("id").asString(),
                    l.path("nome").asString(),
                    textoOuNulo(l, "tipo"),
                    textoOuNulo(l, "descricao")));
        }
        locais.saveAll(lista);
        return lista.size();
    }

    /**
     * As relações do acervo que não são PARTICIPOU_DA (essas vêm com os eventos), conferidas
     * contra o catálogo: a que apontar para uma entidade inexistente ou não couber nele é
     * ignorada com um aviso no log, em vez de derrubar a subida.
     */
    private int gravarRelacoes(JsonNode acervo) {
        int gravadas = 0;
        for (JsonNode r : acervo.path("relacoes")) {
            String tipo = r.path("tipo").asString("");
            if ("PARTICIPOU_DA".equals(tipo)) {
                continue;
            }
            String origem = r.path("origem").asString("");
            String destino = r.path("destino").asString("");
            Optional<RegraDoCatalogo> regra = relacoes.entidade(origem).flatMap(o -> relacoes.entidade(destino)
                    .flatMap(d -> Catalogo.regraPara(tipo, o.entidade(), d.entidade())));
            if (regra.isEmpty()) {
                log.warn("Relação do acervo ignorada (fora do catálogo ou com entidade inexistente): {} {} {}.",
                        origem, tipo, destino);
            } else if (relacoes.vincular(origem, regra.get(), destino, textoOuNulo(r, "descricao"))) {
                gravadas++;
            }
        }
        return gravadas;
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
