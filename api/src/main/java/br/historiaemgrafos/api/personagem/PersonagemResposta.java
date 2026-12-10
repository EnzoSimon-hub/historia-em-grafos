package br.historiaemgrafos.api.personagem;

/** Representação JSON de um personagem nas respostas da API. */
public record PersonagemResposta(
        String id,
        String nome,
        String dinastia,
        Integer nascimento,
        Integer morte,
        String regiao,
        String fonte,
        String autor) {

    public static PersonagemResposta de(Personagem p) {
        return new PersonagemResposta(p.getId(), p.getNome(), p.getDinastia(),
                p.getNascimento(), p.getMorte(), p.getRegiao(), p.getFonte(), p.getAutor());
    }
}
