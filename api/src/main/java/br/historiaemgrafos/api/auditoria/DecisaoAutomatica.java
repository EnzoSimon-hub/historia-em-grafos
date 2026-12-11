package br.historiaemgrafos.api.auditoria;

import br.historiaemgrafos.api.configuracao.Configuracao;
import br.historiaemgrafos.api.configuracao.ConfiguracaoService;
import br.historiaemgrafos.api.contribuicao.ContribuicaoProposta;
import br.historiaemgrafos.api.contribuicao.ContribuicaoService;
import br.historiaemgrafos.api.contribuicao.Parecer;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Decide, na mesma requisição da proposta, se a IA audita: lê a configuração do painel e reserva
 * uma vaga do limite diário. Desligada ou sem vaga, a contribuição já nasce com o parecer
 * "indisponível" explicando o porquê (sem isso a fila mostraria "Auditando…" para sempre).
 * Fica fora do Auditor para que auditarDepois passe pelo proxy do @Async.
 */
@Component
public class DecisaoAutomatica {

    private final ConfiguracaoService configuracoes;
    private final ContribuicaoService contribuicoes;
    private final Auditor auditor;
    private final Clock relogio;

    public DecisaoAutomatica(ConfiguracaoService configuracoes, ContribuicaoService contribuicoes, Auditor auditor,
                             Clock relogio) {
        this.configuracoes = configuracoes;
        this.contribuicoes = contribuicoes;
        this.auditor = auditor;
        this.relogio = relogio;
    }

    @EventListener
    public void aoPropor(ContribuicaoProposta proposta) {
        Configuracao configuracao = configuracoes.ler();
        if (!configuracao.auditoriaAutomatica()) {
            contribuicoes.salvarParecer(proposta.id(), Parecer.indisponivel(Auditor.DESLIGADA, relogio.instant()));
        } else if (!configuracoes.reservarAuditoria()) {
            contribuicoes.salvarParecer(proposta.id(), Parecer.indisponivel(
                    Auditor.LIMITE_ATINGIDO.formatted(configuracao.limiteDiario()), relogio.instant()));
        } else {
            auditor.auditarDepois(proposta.id());
        }
    }
}
