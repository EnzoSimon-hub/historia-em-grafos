package br.historiaemgrafos.api.participacao;

import br.historiaemgrafos.api.personagem.PersonagemResposta;

/** Uma participação vista pelo evento: o personagem e a descrição da participação. */
public record ParticipanteResposta(PersonagemResposta personagem, String descricao, String fonte, String autor) {
}
