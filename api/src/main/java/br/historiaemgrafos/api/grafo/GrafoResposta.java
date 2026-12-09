package br.historiaemgrafos.api.grafo;

import java.util.List;
import java.util.Map;

/**
 * O acervo inteiro pronto para desenhar (proposta, operação O10).
 *
 * É uma lista plana de nós e outra de arestas, ligadas pelos ids: o grafo tem ciclos
 * (Henrique VII → Inglaterra ← Henrique VIII ← Henrique VII), e listas planas não têm.
 */
public record GrafoResposta(List<No> nos, List<Aresta> arestas) {

    /** Uma entidade: espécie (Personagem, Evento ou Local), nome e os demais atributos. */
    public record No(String id, String entidade, String nome, Map<String, Object> atributos) {
    }

    /** Uma relação, apontando para os nós pelos ids. */
    public record Aresta(String origem, String tipo, String destino, String descricao, String fonte, String autor) {
    }
}
