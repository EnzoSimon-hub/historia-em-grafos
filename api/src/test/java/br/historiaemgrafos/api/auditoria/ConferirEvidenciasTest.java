package br.historiaemgrafos.api.auditoria;

import br.historiaemgrafos.api.contribuicao.Parecer;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** A IA só pode citar evidências que o código buscou; o resto é descartado. */
class ConferirEvidenciasTest {

    private static final List<Afirmacao> LISTA = List.of(
            new Afirmacao("Henrique VIII", "P22", "pai", "Henrique VII", "Encyclopædia Britannica", "https://www.wikidata.org/wiki/Q38370"),
            new Afirmacao("Henrique VII", "P40", "filho", "Henrique VIII", null, "https://www.wikidata.org/wiki/Q81752"));

    private static Parecer aplicar(Julgamento j) {
        return ConferirEvidencias.aplicar(j, LISTA, Map.of(), Instant.EPOCH);
    }

    @Test
    void idInventadoViraSemDados() {
        Parecer p = aplicar(new Julgamento("CONFIRMADO", "confere", List.of("E9")));
        assertThat(p.veredito()).isEqualTo("SEM_DADOS");
        assertThat(p.explicacao()).isEqualTo("A IA não apontou evidência verificável.");
        assertThat(p.evidencias()).isEmpty();
    }

    @Test
    void idValidoMantem() {
        Parecer p = aplicar(new Julgamento("CONFIRMADO", "Wikidata confirma", List.of("E2")));
        assertThat(p.veredito()).isEqualTo("CONFIRMADO");
        assertThat(p.explicacao()).isEqualTo("Wikidata confirma");
        assertThat(p.evidencias()).singleElement().satisfies(e -> {
            assertThat(e.id()).isEqualTo("E2");
            assertThat(e.afirmacao()).isEqualTo("Henrique VII — filho — Henrique VIII");
            assertThat(e.url()).isEqualTo("https://www.wikidata.org/wiki/Q81752");
        });
    }

    @Test
    void misturaDeIdsFicaSoComOsValidos() {
        Parecer p = aplicar(new Julgamento("CONTRADITO", "diverge", List.of("E1", "E7", "E1")));
        assertThat(p.veredito()).isEqualTo("CONTRADITO");
        assertThat(p.evidencias()).extracting(Parecer.Evidencia::id).containsExactly("E1");
    }

    @Test
    void semDadosPassaDireto() {
        Parecer p = aplicar(new Julgamento("SEM_DADOS", "não decide", List.of()));
        assertThat(p.veredito()).isEqualTo("SEM_DADOS");
        assertThat(p.explicacao()).isEqualTo("não decide");
    }

    @Test
    void vereditoEstranhoViraSemDados() {
        assertThat(aplicar(new Julgamento("TALVEZ", "?", List.of("E1"))).veredito()).isEqualTo("SEM_DADOS");
    }
}
