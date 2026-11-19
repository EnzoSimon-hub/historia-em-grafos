package br.historiaemgrafos.api.personagem;

/** Representação JSON de um personagem nas respostas da API. */
public record PersonagemResposta(
        String id,
        String nome,
        String dinastia,
        Integer nascimento,
        Integer morte,
        String regiao) {

    public static PersonagemResposta de(Personagem p) {
        return new PersonagemResposta(p.getId(), p.getNome(), p.getDinastia(),
                p.getNascimento(), p.getMorte(), p.getRegiao());
    }
}
