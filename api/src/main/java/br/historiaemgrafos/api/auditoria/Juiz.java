package br.historiaemgrafos.api.auditoria;

import br.historiaemgrafos.api.configuracao.ModeloDaAuditoria;

import java.util.List;

/** Quem lê a contribuição e as evidências e dá o veredito. Em produção, o Claude; nos testes, um falso. */
public interface Juiz {

    /** {@code evidencias} chegam na ordem da lista: a primeira é E1, a segunda E2… */
    Julgamento julgar(ModeloDaAuditoria modelo, String contribuicao, List<Afirmacao> evidencias);

    /** Confere se a credencial existe, é aceita e alcança o modelo, sem gastar tokens. */
    EstadoDaCredencial testarCredencial(ModeloDaAuditoria modelo);
}
