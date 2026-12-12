package br.historiaemgrafos.api.site;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Entrega o site (o React compilado) pela própria API, quando ele vem junto no .jar.
 *
 * No desenvolvimento quem entrega o site é o Vite (porta 5173) e aqui não há arquivo nenhum:
 * nada muda. Hospedada, a API serve os dois no mesmo endereço, então não precisa de CORS.
 */
@Configuration
public class ConfiguracaoDoSite implements WebMvcConfigurer {

    private static final String PAGINA = "index.html";

    private final String arquivos;

    public ConfiguracaoDoSite(@Value("${site.arquivos}") String arquivos) {
        this.arquivos = arquivos;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registro) {
        /* O endereço "/" não tem nome de arquivo; sem isto o Spring não procura a página. */
        registro.addViewController("/").setViewName("forward:/" + PAGINA);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        registro.addResourceHandler("/**")
                .addResourceLocations(arquivos)
                /* O navegador pergunta sempre se mudou: depois de publicar, ninguém vê a versão velha. */
                .setCacheControl(CacheControl.noCache())
                .resourceChain(false)
                .addResolver(new ArquivoOuPagina());
    }

    /**
     * Um arquivo que existe sai como ele é. /grafo e /personagens/PER-0001 não são arquivos: são telas
     * do React, então recebem a página e o React decide o que mostrar. Rotas /api e arquivos que
     * faltam (têm ponto no nome) continuam 404.
     */
    static class ArquivoOuPagina extends PathResourceResolver {

        @Override
        protected Resource getResource(String caminho, Resource pasta) throws IOException {
            Resource arquivo = super.getResource(caminho, pasta);
            if (arquivo != null) {
                return arquivo;
            }
            boolean daApi = caminho.equals("api") || caminho.startsWith("api/");
            boolean temExtensao = caminho.substring(caminho.lastIndexOf('/') + 1).contains(".");
            return daApi || temExtensao ? null : super.getResource(PAGINA, pasta);
        }
    }
}
