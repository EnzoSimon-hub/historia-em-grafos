package br.historiaemgrafos.api.relacao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** O catálogo de relações da proposta (seção 6.4), sem banco. */
class CatalogoTest {

    @Test
    void temAsQuinzeRegrasDaProposta() {
        assertThat(Catalogo.regras()).hasSize(15);
        assertThat(Catalogo.regras().getFirst())
                .isEqualTo(new RegraDoCatalogo("PAI_DE", "Personagem", "Personagem", "RELACIONADO_A"));
    }

    @Test
    void governouVaiParaArestasDiferentesConformeODestino() {
        assertThat(Catalogo.regraPara("GOVERNOU", "Personagem", "Local"))
                .get().extracting(RegraDoCatalogo::aresta).isEqualTo("LIGADO_A_LOCAL");
        assertThat(Catalogo.regraPara("GOVERNOU", "Personagem", "Personagem"))
                .get().extracting(RegraDoCatalogo::aresta).isEqualTo("RELACIONADO_A");
        assertThat(Catalogo.regrasDo("GOVERNOU")).hasSize(2);
    }

    @Test
    void parForaDoCatalogoNaoTemRegra() {
        assertThat(Catalogo.regraPara("NASCEU_EM", "Evento", "Local")).isEmpty();
        assertThat(Catalogo.conhece("CASOU_COM")).isFalse();
        assertThat(Catalogo.conhece("CONTEM")).isTrue();
    }

    @Test
    void soAsArestasGenericasGuardamOTipo() {
        assertThat(Catalogo.regraPara("CONTEM", "Local", "Local").get().guardaTipo()).isFalse();
        assertThat(Catalogo.regraPara("PARTICIPOU_DA", "Personagem", "Evento").get().guardaTipo()).isFalse();
        assertThat(Catalogo.regraPara("CAUSOU", "Evento", "Evento").get().guardaTipo()).isTrue();
        assertThat(Catalogo.regraPara("NASCEU_EM", "Personagem", "Local").get().guardaTipo()).isTrue();
    }
}
