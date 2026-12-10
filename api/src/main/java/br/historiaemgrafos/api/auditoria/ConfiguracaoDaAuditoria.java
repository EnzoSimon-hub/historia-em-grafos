package br.historiaemgrafos.api.auditoria;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;

/** Liga as peças de verdade da auditoria (Wikidata pela rede e Claude). Os testes trocam por falsos. */
@Configuration
@EnableAsync
public class ConfiguracaoDaAuditoria {

    @Bean
    FonteWikidata fonteWikidata(@Value("${auditoria.cache:}") String cache, JsonMapper json) {
        return new WikidataHttp(new CacheEmDisco(pasta(cache)), json);
    }

    @Bean
    Juiz juiz() {
        return new JuizClaude();
    }

    /** Sem caminho configurado: api/config/cache-wikidata, com a API iniciada da raiz ou de dentro de api/. */
    static Path pasta(String configurada) {
        if (configurada != null && !configurada.isBlank()) {
            return Path.of(configurada);
        }
        return Files.exists(Path.of("api", "pom.xml")) ? Path.of("api", "config", "cache-wikidata")
                : Path.of("config", "cache-wikidata");
    }
}
