package br.historiaemgrafos.api.personagem;

import br.historiaemgrafos.api.TesteDeIntegracao;
import br.historiaemgrafos.api.carga.CargaInicial;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CriacaoPersonagemTest extends TesteDeIntegracao {

    @Autowired
    PersonagemRepository repository;

    @Autowired
    CargaInicial cargaInicial;

    @BeforeEach
    void restauraAcervo() {
        repository.deleteAll();
        cargaInicial.carregarSeVazio();
    }

    private ResultActions postar(String json) throws Exception {
        return mvc.perform(post("/api/personagens").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void criaPersonagemValido() throws Exception {
        postar("""
                {"nome":"Jaime I","dinastia":"Casa Stuart","nascimento":1566,"morte":1625,"regiao":"Escócia"}""")
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/personagens/PER-0007")))
            .andExpect(jsonPath("$.id").value("PER-0007"))
            .andExpect(jsonPath("$.nome").value("Jaime I"))
            .andExpect(jsonPath("$.morte").value(1625));

        mvc.perform(get("/api/personagens/PER-0007"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regiao").value("Escócia"));
    }

    @Test
    void ignoraIdEnviadoNoCorpo() throws Exception {
        postar("""
                {"id":"PER-0001","nome":"Jaime I"}""")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("PER-0007"));

        mvc.perform(get("/api/personagens/PER-0001"))
            .andExpect(jsonPath("$.nome").value("Henrique VII"));
    }

    @Test
    void idNaoReaproveitaNumeroDeRemovido() throws Exception {
        repository.deleteById("PER-0003");

        postar("""
                {"nome":"Jaime I"}""")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("PER-0007"));
    }

    @Test
    void aparaEspacosEOpcionalVazioViraNull() throws Exception {
        postar("""
                {"nome":"  Ana Bolena  ","dinastia":"  "}""")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nome").value("Ana Bolena"))
            .andExpect(jsonPath("$.dinastia").value(nullValue()));
    }

    @Test
    void nomeSoComEspacosEMorteAntesDoNascimentoListaOsDoisErros() throws Exception {
        postar("""
                {"nome":"   ","nascimento":1600,"morte":1500}""")
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.title").value("Dados inválidos"))
            .andExpect(jsonPath("$.detail").value("A requisição tem 2 campo(s) inválido(s)."))
            .andExpect(jsonPath("$.instance").value("/api/personagens"))
            .andExpect(jsonPath("$.erros", hasSize(2)))
            .andExpect(jsonPath("$.erros[0].campo").value("nome"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("é obrigatório"))
            .andExpect(jsonPath("$.erros[1].campo").value("morte"))
            .andExpect(jsonPath("$.erros[1].mensagem").value("não pode ser anterior ao nascimento"));

        mvc.perform(get("/api/personagens")).andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    void anoForaDaFaixa() throws Exception {
        postar("""
                {"nome":"Sargão","nascimento":-5000}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("nascimento"))
            .andExpect(jsonPath("$.erros[0].mensagem", startsWith("deve estar entre -3000 e ")));
    }

    @Test
    void anoDecimalDevolve400() throws Exception {
        postar("""
                {"nome":"Jaime I","nascimento":1491.5}""")
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.title").value("Corpo da requisição inválido"));

        mvc.perform(get("/api/personagens")).andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    void anoTextoDevolve400() throws Exception {
        postar("""
                {"nome":"Jaime I","nascimento":"abc"}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Corpo da requisição inválido"));
    }

    @Test
    void jsonMalformadoDevolve400() throws Exception {
        postar("{\"nome\":")
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.title").value("Corpo da requisição inválido"))
            .andExpect(jsonPath("$.detail").value("O corpo deve ser um JSON válido, com números nos campos de ano."));
    }

    @Test
    void contentTypeErradoDevolve415() throws Exception {
        mvc.perform(post("/api/personagens").contentType(MediaType.TEXT_PLAIN).content("Jaime I"))
            .andExpect(status().isUnsupportedMediaType())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.title").value("Tipo de conteúdo não suportado"))
            .andExpect(jsonPath("$.detail").value("Envie o corpo como application/json."));
    }
}
