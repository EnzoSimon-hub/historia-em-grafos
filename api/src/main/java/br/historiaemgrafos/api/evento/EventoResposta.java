package br.historiaemgrafos.api.evento;

/** Representação JSON de um evento nas respostas da API. */
public record EventoResposta(String id, String nome, String data, String descricao) {

    public static EventoResposta de(Evento e) {
        return new EventoResposta(e.getId(), e.getNome(), e.getData(), e.getDescricao());
    }
}
