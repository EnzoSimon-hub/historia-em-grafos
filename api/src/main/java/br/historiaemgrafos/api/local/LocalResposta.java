package br.historiaemgrafos.api.local;

/** Representação JSON de um local nas respostas da API. */
public record LocalResposta(String id, String nome, String tipo, String descricao, String fonte, String autor) {

    public static LocalResposta de(Local l) {
        return new LocalResposta(l.getId(), l.getNome(), l.getTipo(), l.getDescricao(), l.getFonte(), l.getAutor());
    }
}
