package br.historiaemgrafos.api.contribuicao;

import br.historiaemgrafos.api.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Novato propõe; nada aparece ao público até o curador aprovar. */
class ContribuicaoTest extends TesteDeIntegracao {

    private static final String ANA_BOLENA =
            "{\"operacao\":\"CRIAR_PERSONAGEM\",\"dados\":{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives 2004\"}}";

    private ResultActions propor(RequestPostProcessor quem, String json) throws Exception {
        return mvc.perform(post("/api/contribuicoes").with(quem).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String proporOk(RequestPostProcessor quem, String json) throws Exception {
        return JsonPath.read(propor(quem, json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions aprovar(String id) throws Exception {
        return mvc.perform(post("/api/contribuicoes/" + id + "/aprovar").with(curador()));
    }

    private ResultActions recusar(String id, String motivo) throws Exception {
        return mvc.perform(post("/api/contribuicoes/" + id + "/recusar").with(curador())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"" + motivo + "\"}"));
    }

    @Test
    void novatoPropoeENaoApareceAoPublico() throws Exception {
        propor(novato("ana"), ANA_BOLENA)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("CON-0001"))
            .andExpect(jsonPath("$.estado").value("PENDENTE"))
            .andExpect(jsonPath("$.enviadaPor").value("ana"))
            .andExpect(jsonPath("$.fonte").value("Ives 2004"))
            .andExpect(jsonPath("$.dados.nome").value("Ana Bolena"));
        mvc.perform(get("/api/personagens").param("nome", "Bolena")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/contribuicoes/CON-0001")).andExpect(status().isUnauthorized());
    }

    @Test
    void aprovarPublicaComAutorDoNovato() throws Exception {
        String id = proporOk(novato("ana"), ANA_BOLENA);
        aprovar(id)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("APROVADA"))
            .andExpect(jsonPath("$.decididaPor").value("curador"));
        mvc.perform(get("/api/personagens").param("nome", "Bolena"))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].autor").value("ana"))
            .andExpect(jsonPath("$[0].fonte").value("Ives 2004"));
        mvc.perform(get("/api/historico").param("usuario", "ana").with(curador()))
            .andExpect(jsonPath("$[0].contribuicao").value(id));
        aprovar(id).andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Esta contribuição já foi decidida."));
    }

    @Test
    void recusarExigeMotivo() throws Exception {
        String id = proporOk(novato("ana"), ANA_BOLENA);
        recusar(id, "").andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros[0].campo").value("motivo"));
        recusar(id, "sem fonte confiável")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("RECUSADA"))
            .andExpect(jsonPath("$.motivo").value("sem fonte confiável"));
    }

    @Test
    void naoPropoeExclusao() throws Exception {
        propor(novato("ana"), "{\"operacao\":\"EXCLUIR_PERSONAGEM\",\"alvo\":\"PER-0001\",\"dados\":{}}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("operacao"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("não pode ser proposta"));
    }

    @Test
    void semFonteE400() throws Exception {
        propor(novato("ana"), "{\"operacao\":\"CRIAR_PERSONAGEM\",\"dados\":{\"nome\":\"Ana Bolena\"}}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("fonte"));
    }

    @Test
    void relacaoForaDoCatalogoE400NaHora() throws Exception {
        propor(novato("ana"), "{\"operacao\":\"VINCULAR_RELACAO\",\"dados\":{\"origem\":\"PER-0001\","
                + "\"tipo\":\"CAUSOU\",\"destino\":\"PER-0002\",\"fonte\":\"X\"}}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("tipo"));
    }

    @Test
    void limiteDePendentes() throws Exception {
        RequestPostProcessor ana = novato("ana");
        for (int i = 0; i < 20; i++) {
            propor(ana, ANA_BOLENA).andExpect(status().isCreated());
        }
        propor(ana, ANA_BOLENA)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Você já tem 20 contribuições esperando revisão."));
    }

    @Test
    void aprovarComAlvoSumidoContinuaPendente() throws Exception {
        String id = proporOk(novato("ana"), "{\"operacao\":\"EDITAR_PERSONAGEM\",\"alvo\":\"PER-0006\","
                + "\"dados\":{\"nome\":\"Maria Stuart\",\"fonte\":\"Fraser 1969\"}}");
        mvc.perform(delete("/api/personagens/PER-0006").with(curador())).andExpect(status().isNoContent());
        aprovar(id).andExpect(status().isNotFound());
        mvc.perform(get("/api/contribuicoes/" + id).with(curador()))
            .andExpect(jsonPath("$.estado").value("PENDENTE"));
    }

    @Test
    void edicaoMostraOEstadoAtual() throws Exception {
        String id = proporOk(novato("ana"), "{\"operacao\":\"EDITAR_PERSONAGEM\",\"alvo\":\"PER-0001\","
                + "\"dados\":{\"nome\":\"Henrique VII\",\"dinastia\":\"Tudor\",\"fonte\":\"Chrimes 1972\"}}");
        mvc.perform(get("/api/contribuicoes/" + id).with(curador()))
            .andExpect(jsonPath("$.atual.dinastia").value("Casa Tudor"))
            .andExpect(jsonPath("$.dados.dinastia").value("Tudor"));
    }

    @Test
    void novatoSoVeAsSuas() throws Exception {
        proporOk(novato("ana"), ANA_BOLENA);
        proporOk(novato("bia"), ANA_BOLENA);
        mvc.perform(get("/api/contribuicoes").with(novato("ana")))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].enviadaPor").value("ana"));
        mvc.perform(get("/api/contribuicoes/CON-0002").with(novato("ana"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/contribuicoes").with(curador())).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/contribuicoes").param("estado", "APROVADA").with(curador()))
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void contagemDoAutorNaFila() throws Exception {
        String primeira = proporOk(novato("ana"), ANA_BOLENA);
        aprovar(primeira).andExpect(status().isOk());
        String segunda = proporOk(novato("ana"), ANA_BOLENA);
        mvc.perform(get("/api/contribuicoes/" + segunda).with(curador()))
            .andExpect(jsonPath("$.aprovadasDoAutor").value(1))
            .andExpect(jsonPath("$.recusadasDoAutor").value(0));
    }
}
