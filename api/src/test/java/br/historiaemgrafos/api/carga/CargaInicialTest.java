package br.historiaemgrafos.api.carga;

import br.historiaemgrafos.api.evento.EventoRepository;
import br.historiaemgrafos.api.local.LocalRepository;
import br.historiaemgrafos.api.relacao.RelacaoRepository;
import br.historiaemgrafos.api.participacao.ParticipacaoRepository;
import br.historiaemgrafos.api.personagem.PersonagemRepository;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.exceptions.ServiceUnavailableException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.data.neo4j.core.Neo4jClient;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A API precisa subir mesmo com o Neo4j desligado; outras falhas na subida continuam visíveis. */
class CargaInicialTest {

    private final PersonagemRepository repository = mock(PersonagemRepository.class);
    private final EventoRepository eventos = mock(EventoRepository.class);
    private final ParticipacaoRepository participacoes = mock(ParticipacaoRepository.class);
    private final LocalRepository locais = mock(LocalRepository.class);
    private final RelacaoRepository relacoes = mock(RelacaoRepository.class);
    private final MarcadorDeCarga marcador = mock(MarcadorDeCarga.class);
    private final Neo4jClient neo4j = mock(Neo4jClient.class);
    private final CargaInicial carga =
            new CargaInicial(repository, eventos, participacoes, locais, relacoes, marcador, neo4j, JsonMapper.builder().build(), "../servidor/acervo-inicial.json");

    @Test
    void bancoDesligadoNaSubidaNaoDerrubaAAplicacao() {
        when(neo4j.query(anyString())).thenThrow(new TransientDataAccessResourceException(
                "Unable to connect", new ServiceUnavailableException("Unable to connect to localhost:7687")));

        assertThatCode(() -> carga.run(null)).doesNotThrowAnyException();
    }

    /* Os testes rodam a partir de api/; o caminho configurado é relativo à raiz do repositório.
       A carga precisa achar o arquivo dos dois lugares (IDE, java -jar da raiz, mvnw em api/). */
    @Test
    void achaOAcervoMesmoComAAPIIniciadaDentroDeApi() {
        PersonagemRepository repo = mock(PersonagemRepository.class);
        when(repo.count()).thenReturn(0L);
        when(participacoes.vincular(anyString(), anyString(), any())).thenReturn(true);
        CargaInicial daRaiz = new CargaInicial(repo, eventos, participacoes, locais, relacoes, marcador, neo4j, JsonMapper.builder().build(), "servidor/acervo-inicial.json");

        assertThat(daRaiz.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(6, 4, 6, 3, 0));
    }

    @Test
    void acervoInexistenteNaoDerrubaASubida() {
        when(repository.count()).thenReturn(0L);
        CargaInicial semArquivo = new CargaInicial(repository, eventos, participacoes, locais, relacoes, marcador, mock(Neo4jClient.class, RETURNS_DEEP_STUBS),
                JsonMapper.builder().build(), "nao-existe/acervo.json");

        assertThatCode(() -> semArquivo.run(null)).doesNotThrowAnyException();
        assertThat(semArquivo.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(0, 0, 0, 0, 0));
    }

    @Test
    void outraFalhaNaSubidaContinuaAparecendo() {
        when(neo4j.query(anyString())).thenThrow(new IllegalStateException("constraint inválida"));

        assertThatThrownBy(() -> carga.run(null)).isInstanceOf(IllegalStateException.class);
    }
}
