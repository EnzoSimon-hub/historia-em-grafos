package br.historiaemgrafos.api.relacao;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** /api/relacoes: catálogo, consulta, criação e remoção de relações, com o acervo de exemplo (19 relações). */
class RelacaoTest extends TesteDeIntegracao {

    private ResultActions vincular(String origem, String tipo, String destino, String descricao) throws Exception {
        String json = "{\"origem\":\"" + origem + "\",\"tipo\":\"" + tipo + "\",\"destino\":\"" + destino + "\""
                + (descricao == null ? "" : ",\"descricao\":\"" + descricao + "\"") + "}";
        return mvc.perform(put("/api/relacoes").with(curador()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions desvincular(String origem, String tipo, String destino) throws Exception {
        return mvc.perform(delete("/api/relacoes").with(curador())
                .param("origem", origem).param("tipo", tipo).param("destino", destino));
    }

    @Test
    void listaOsTiposDoCatalogo() throws Exception {
        mvc.perform(get("/api/relacoes/tipos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(15)))
            .andExpect(jsonPath("$[0].tipo").value("PAI_DE"))
            .andExpect(jsonPath("$[0].origem").value("Personagem"))
            .andExpect(jsonPath("$[0].destino").value("Personagem"));
    }

    @Test
    void listaTodasAsDezenoveRelacoes() throws Exception {
        mvc.perform(get("/api/relacoes"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(19)))
            .andExpect(jsonPath("$[0].tipo").value("ALIOU_SE_COM"));
    }

    @Test
    void relacoesDeUmaEntidade() throws Exception {
        mvc.perform(get("/api/relacoes").param("entidade", "PER-0001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.tipo == 'PAI_DE')].destino.id", hasItem("PER-0002")))
            .andExpect(jsonPath("$[?(@.tipo == 'PAI_DE')].origem.entidade", hasItem("Personagem")))
            .andExpect(jsonPath("$[?(@.tipo == 'PARTICIPOU_DA')].destino.id", hasItem("EVE-0001")))
            .andExpect(jsonPath("$[?(@.tipo == 'GOVERNOU')].destino.id", hasItem("LOC-0001")))
            .andExpect(jsonPath("$[?(@.tipo == 'GOVERNOU')].destino.entidade", hasItem("Local")));
        /* Como destino: Henrique VIII aparece com o PAI_DE que vem de Henrique VII. */
        mvc.perform(get("/api/relacoes").param("entidade", "PER-0002"))
            .andExpect(jsonPath("$[?(@.tipo == 'PAI_DE')].origem.nome", hasItem("Henrique VII")));
    }

    @Test
    void entidadeInexistente404() throws Exception {
        mvc.perform(get("/api/relacoes").param("entidade", "PER-9999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Não existe entidade com id PER-9999."));
    }

    @Test
    void criaRelacao201EDepoisAparece() throws Exception {
        vincular("PER-0003", "VIVEU_EM", "LOC-0001", "Viveu na corte inglesa.")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.origem.id").value("PER-0003"))
            .andExpect(jsonPath("$.tipo").value("VIVEU_EM"))
            .andExpect(jsonPath("$.destino.entidade").value("Local"))
            .andExpect(jsonPath("$.descricao").value("Viveu na corte inglesa."));
        mvc.perform(get("/api/relacoes").param("entidade", "LOC-0001"))
            .andExpect(jsonPath("$[?(@.tipo == 'VIVEU_EM')].origem.id", hasItem("PER-0003")));
    }

    @Test
    void repetirTrocaDescricao200() throws Exception {
        vincular("PER-0003", "VIVEU_EM", "LOC-0001", "Primeira.").andExpect(status().isCreated());
        vincular("PER-0003", "VIVEU_EM", "LOC-0001", "Segunda.")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.descricao").value("Segunda."));
        mvc.perform(get("/api/relacoes").param("entidade", "PER-0003"))
            .andExpect(jsonPath("$[?(@.tipo == 'VIVEU_EM')]", hasSize(1)));
    }

    @Test
    void governouNosDoisPares() throws Exception {
        vincular("PER-0002", "GOVERNOU", "PER-0006", null).andExpect(status().isCreated());
        vincular("PER-0002", "GOVERNOU", "LOC-0003", null).andExpect(status().isCreated());

        desvincular("PER-0002", "GOVERNOU", "PER-0006").andExpect(status().isNoContent());

        mvc.perform(get("/api/relacoes").param("entidade", "PER-0002"))
            .andExpect(jsonPath("$[?(@.tipo == 'GOVERNOU')].destino.id", hasItem("LOC-0003")))
            .andExpect(jsonPath("$[?(@.tipo == 'GOVERNOU')].destino.id", not(hasItem("PER-0006"))));
    }

    @Test
    void recusaTipoForaDoCatalogo() throws Exception {
        vincular("PER-0002", "CASOU_COM", "PER-0006", null)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("tipo"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("não está no catálogo de relações"));
    }

    @Test
    void recusaOrigemIgualDestino() throws Exception {
        vincular("PER-0002", "LUTOU_CONTRA", "PER-0002", null)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("destino"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("deve ser diferente da origem"));
    }

    @Test
    void recusaParNaoPermitido() throws Exception {
        vincular("EVE-0001", "GOVERNOU", "LOC-0001", null)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("tipo"))
            .andExpect(jsonPath("$.erros[0].mensagem")
                    .value("GOVERNOU liga Personagem → Personagem ou Personagem → Local, não Evento → Local"));
    }

    @Test
    void pontaInexistente404() throws Exception {
        vincular("PER-9999", "PAI_DE", "PER-0002", null)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Não existe entidade com id PER-9999."));
        vincular("PER-0002", "PAI_DE", "PER-9999", null).andExpect(status().isNotFound());
    }

    @Test
    void descricaoLonga400() throws Exception {
        vincular("PER-0003", "VIVEU_EM", "LOC-0001", "x".repeat(301))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("descricao"));
    }

    @Test
    void camposObrigatorios400() throws Exception {
        mvc.perform(put("/api/relacoes").with(curador()).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros", hasSize(3)))
            .andExpect(jsonPath("$.erros[0].campo").value("origem"))
            .andExpect(jsonPath("$.erros[1].campo").value("tipo"))
            .andExpect(jsonPath("$.erros[2].campo").value("destino"));
    }

    @Test
    void excluiRelacao204() throws Exception {
        desvincular("PER-0001", "PAI_DE", "PER-0002").andExpect(status().isNoContent());
        mvc.perform(get("/api/relacoes").param("entidade", "PER-0001"))
            .andExpect(jsonPath("$[?(@.tipo == 'PAI_DE')]", hasSize(0)));
        mvc.perform(get("/api/relacoes")).andExpect(jsonPath("$", hasSize(18)));
    }

    @Test
    void excluirInexistente404() throws Exception {
        desvincular("PER-0001", "PAI_DE", "PER-0006")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Não existe a relação PER-0001 -[PAI_DE]-> PER-0006."));
    }

    @Test
    void escritasSemToken401() throws Exception {
        mvc.perform(put("/api/relacoes").contentType(MediaType.APPLICATION_JSON)
                .content("{\"origem\":\"PER-0003\",\"tipo\":\"VIVEU_EM\",\"destino\":\"LOC-0001\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/relacoes").param("origem", "PER-0001").param("tipo", "PAI_DE").param("destino", "PER-0002"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/relacoes")).andExpect(jsonPath("$", hasSize(19)));
    }
}
