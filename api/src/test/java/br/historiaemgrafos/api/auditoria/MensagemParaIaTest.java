package br.historiaemgrafos.api.auditoria;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** "Eduardo IV — pai — Ricardo" dá para ler nos dois sentidos: para a IA, parentesco vai em frase. */
class MensagemParaIaTest {

    private static Afirmacao afirmacao(String sujeito, String propriedade, String rotulo, String valor, String referencia) {
        return new Afirmacao(sujeito, propriedade, rotulo, valor, referencia, "https://www.wikidata.org/wiki/Q1");
    }

    @Test
    void parentescoVaiSemDuploSentido() {
        String mensagem = JuizClaude.mensagem("Eduardo IV PAI_DE Henrique VIII", List.of(
                afirmacao("Eduardo IV", "P22", "pai", "Ricardo, 3.° Duque de Iorque", "Kindred Britain"),
                afirmacao("Eduardo IV", "P40", "descendência", "Eduardo V", null)));

        assertThat(mensagem)
                .contains("E1: O pai de Eduardo IV é Ricardo, 3.° Duque de Iorque [P22] (referência: Kindred Britain)\n")
                .contains("E2: Eduardo V é filho ou filha de Eduardo IV [P40]\n")
                .contains("<contribuicao>\nEduardo IV PAI_DE Henrique VIII\n</contribuicao>");
    }

    @Test
    void outrasPropriedadesSeguemNoFormatoDoWikidata() {
        assertThat(JuizClaude.mensagem("x", List.of(
                afirmacao("Ricardo III", "P20", "local de morte", "Bosworth Field", null))))
                .contains("E1: Ricardo III — local de morte — Bosworth Field [P20]\n");
    }

    @Test
    void aTelaContinuaMostrandoOFormatoDoWikidata() {
        assertThat(afirmacao("Eduardo IV", "P22", "pai", "Ricardo", null).emTexto())
                .isEqualTo("Eduardo IV — pai — Ricardo");
    }
}
