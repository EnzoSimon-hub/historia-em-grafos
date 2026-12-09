package br.historiaemgrafos.api.auditoria;

import java.util.List;

/** Quem lê a contribuição e as evidências e dá o veredito. Em produção, o Claude; nos testes, um falso. */
public interface Juiz {

    /** {@code evidencias} chegam na ordem da lista: a primeira é E1, a segunda E2… */
    Julgamento julgar(String contribuicao, List<Afirmacao> evidencias);
}
