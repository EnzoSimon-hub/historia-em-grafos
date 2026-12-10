package br.historiaemgrafos.api.participacao;

import br.historiaemgrafos.api.evento.EventoResposta;

/** Uma participação vista pelo personagem: o evento e a descrição da participação. */
public record ParticipacaoResposta(EventoResposta evento, String descricao, String fonte, String autor) {
}
