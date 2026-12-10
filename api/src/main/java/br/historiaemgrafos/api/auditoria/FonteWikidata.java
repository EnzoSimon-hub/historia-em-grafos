package br.historiaemgrafos.api.auditoria;

import java.util.List;

/** O que a auditoria precisa do Wikidata. Nos testes há uma versão falsa: nada sai para a rede. */
public interface FonteWikidata {

    /** Candidatos para um nome, já filtrados pela espécie (Personagem, Evento ou Local), em ordem de relevância. */
    List<Candidato> buscar(String nome, String especie);

    /**
     * Afirmações sobre as entidades: as diretas entre A e B (nos dois sentidos, se B existir)
     * e os valores das propriedades pedidas, em A e em B.
     */
    List<Afirmacao> afirmacoes(String qidA, String qidB, List<String> propriedades);
}
