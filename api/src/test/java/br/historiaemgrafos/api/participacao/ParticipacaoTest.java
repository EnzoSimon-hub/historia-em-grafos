package br.historiaemgrafos.api.participacao;

import br.historiaemgrafos.api.TesteDeIntegracao;
import br.historiaemgrafos.api.carga.CargaInicial;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Relação Personagem —PARTICIPOU_DA→ Evento, com as 6 participações do acervo de exemplo. */
class ParticipacaoTest extends TesteDeIntegracao {

    private ResultActions vincular(String personagem, String evento, String json) throws Exception {
        return mvc.perform(put("/api/personagens/" + personagem + "/eventos/" + evento).with(curador())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void listaEventosDoPersonagem() throws Exception {
        mvc.perform(get("/api/personagens/PER-0003/eventos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].evento.id").value("EVE-0004"))
            .andExpect(jsonPath("$[0].evento.nome").value("Derrota da Armada Espanhola"))
            .andExpect(jsonPath("$[1].evento.id").value("EVE-0003"));
    }

    @Test
    void listaParticipantesDoEvento() throws Exception {
        mvc.perform(get("/api/eventos/EVE-0001/participantes"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].personagem.id", containsInAnyOrder("PER-0001", "PER-0004")));
    }

    @Test
    void vinculaComDescricao() throws Exception {
        vincular("PER-0002", "EVE-0004", """
                {"descricao":"Observou de longe"}""")
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/personagens/PER-0002/eventos/EVE-0004")))
            .andExpect(jsonPath("$.evento.id").value("EVE-0004"))
            .andExpect(jsonPath("$.descricao").value("Observou de longe"));

        mvc.perform(get("/api/eventos/EVE-0004/participantes"))
            .andExpect(jsonPath("$", hasSize(2)));

        /* O Location do 201 precisa apontar para algo que se possa consultar. */
        mvc.perform(get("/api/personagens/PER-0002/eventos/EVE-0004"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.evento.id").value("EVE-0004"))
            .andExpect(jsonPath("$.descricao").value("Observou de longe"));
    }

    @Test
    void consultaUmaParticipacao() throws Exception {
        mvc.perform(get("/api/personagens/PER-0001/eventos/EVE-0001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.evento.nome").value("Batalha de Bosworth"))
            .andExpect(jsonPath("$.descricao").value(nullValue()));

        mvc.perform(get("/api/personagens/PER-0001/eventos/EVE-0002"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("O personagem PER-0001 não participa do evento EVE-0002."));
        mvc.perform(get("/api/personagens/PER-9999/eventos/EVE-0001"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Não existe personagem com id PER-9999."));
    }

    /* MERGE: vincular de novo o mesmo par atualiza a descrição e não cria uma segunda aresta. */
    @Test
    void vincularDeNovoAtualizaSemDuplicar() throws Exception {
        vincular("PER-0001", "EVE-0001", """
                {"descricao":"Venceu e foi coroado"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.descricao").value("Venceu e foi coroado"));

        mvc.perform(get("/api/personagens/PER-0001/eventos"))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].descricao").value("Venceu e foi coroado"));
    }

    @Test
    void vinculaSemCorpo() throws Exception {
        mvc.perform(put("/api/personagens/PER-0005/eventos/EVE-0001").with(curador()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.evento.id").value("EVE-0001"))
            .andExpect(jsonPath("$.descricao").value(nullValue()));
    }

    @Test
    void vinculoComPontaInexistente() throws Exception {
        vincular("PER-9999", "EVE-0001", "{}")
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Não existe personagem com id PER-9999."));
        vincular("PER-0001", "EVE-9999", "{}")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Não existe evento com id EVE-9999."));

        mvc.perform(get("/api/personagens/PER-9999/eventos"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Recurso não encontrado"));
        mvc.perform(get("/api/eventos/EVE-9999/participantes"))
            .andExpect(status().isNotFound());
    }

    @Test
    void descricaoLongaRecusada() throws Exception {
        vincular("PER-0001", "EVE-0002", "{\"descricao\":\"" + "x".repeat(301) + "\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Dados inválidos"))
            .andExpect(jsonPath("$.erros[0].campo").value("descricao"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("deve ter no máximo 300 caracteres"));

        mvc.perform(get("/api/personagens/PER-0001/eventos"))
            .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void desvincula() throws Exception {
        mvc.perform(delete("/api/personagens/PER-0001/eventos/EVE-0001").with(curador()))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/personagens/PER-0001/eventos"))
            .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(delete("/api/personagens/PER-0001/eventos/EVE-0001").with(curador()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("O personagem PER-0001 não participa do evento EVE-0001."));
    }

    /* O save() do Spring Data não pode apagar as participações ao alterar uma das pontas. */
    @Test
    void alterarEntidadesPreservaParticipacoes() throws Exception {
        mvc.perform(put("/api/personagens/PER-0001").with(curador()).contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Henrique VII de Inglaterra","dinastia":"Casa Tudor","nascimento":1457,"morte":1509}"""))
            .andExpect(status().isOk());
        mvc.perform(put("/api/eventos/EVE-0001").with(curador()).contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Batalha de Bosworth Field","data":"1485-08-22"}"""))
            .andExpect(status().isOk());

        mvc.perform(get("/api/personagens/PER-0001/eventos"))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].evento.nome").value("Batalha de Bosworth Field"));
    }

    @Test
    void excluirEventoRemoveParticipacoes() throws Exception {
        mvc.perform(delete("/api/eventos/EVE-0003").with(curador())).andExpect(status().isNoContent());

        mvc.perform(get("/api/personagens/PER-0006/eventos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void excluirPersonagemRemoveParticipacoes() throws Exception {
        mvc.perform(delete("/api/personagens/PER-0004").with(curador())).andExpect(status().isNoContent());

        mvc.perform(get("/api/eventos/EVE-0001/participantes"))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].personagem.id").value("PER-0001"));
    }

    /* O banco do aluno veio da Etapa 06: tem personagens, nenhum evento e nenhum registro de carga. */
    @Test
    void bancoComPersonagensESemEventosRecebeEventos() {
        neo4j.query("MATCH (n) WHERE n:Evento OR n:CargaInicial DETACH DELETE n").run();

        /* Sem marcadores, as relações gerais também são revistas: só HOUVE_A (Inglaterra → Bosworth),
           apagada junto com o evento, volta; as outras 12 já existiam e o MERGE não as duplica. */
        assertThat(cargaInicial.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(0, 4, 6, 0, 1));
    }
}
