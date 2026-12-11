package br.historiaemgrafos.api.configuracao;

import br.historiaemgrafos.api.auditoria.EstadoDaCredencial;
import br.historiaemgrafos.api.auditoria.Juiz;
import br.historiaemgrafos.api.erro.DadosInvalidosException;
import br.historiaemgrafos.api.erro.ErroDeCampo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Os ajustes gerais (por enquanto, os da IA auditora). A propriedade auditoria.ativa só decide o
 * valor inicial: depois da primeira leitura, quem manda é o que o curador salvou no painel.
 */
@Service
public class ConfiguracaoService {

    /** O "dia" do limite diário é o de São Paulo, não o UTC do servidor. */
    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    static final int LIMITE_MINIMO = 1;
    static final int LIMITE_MAXIMO = 10_000;

    private final ConfiguracaoRepository repository;
    private final Juiz juiz;
    private final Clock relogio;
    private final boolean ativaInicial;

    public ConfiguracaoService(ConfiguracaoRepository repository, Juiz juiz, Clock relogio,
                               @Value("${auditoria.ativa:true}") boolean ativaInicial) {
        this.repository = repository;
        this.juiz = juiz;
        this.relogio = relogio;
        this.ativaInicial = ativaInicial;
    }

    public Configuracao ler() {
        return repository.ler(ativaInicial);
    }

    public Configuracao salvar(ConfiguracaoEntrada entrada, String login) {
        List<ErroDeCampo> erros = new ArrayList<>();
        if (entrada.auditoriaAutomatica() == null) erros.add(new ErroDeCampo("auditoriaAutomatica", "é obrigatório"));
        if (entrada.modelo() == null || entrada.modelo().isBlank()) {
            erros.add(new ErroDeCampo("modelo", "é obrigatório"));
        } else if (ModeloDaAuditoria.porId(entrada.modelo()).isEmpty()) {
            erros.add(new ErroDeCampo("modelo", "não está na lista de modelos"));
        }
        if (entrada.limiteDiario() == null) {
            erros.add(new ErroDeCampo("limiteDiario", "é obrigatório"));
        } else if (entrada.limiteDiario() < LIMITE_MINIMO || entrada.limiteDiario() > LIMITE_MAXIMO) {
            erros.add(new ErroDeCampo("limiteDiario", "deve estar entre " + LIMITE_MINIMO + " e " + LIMITE_MAXIMO));
        }
        if (!erros.isEmpty()) throw new DadosInvalidosException(erros);
        return repository.salvar(ativaInicial, entrada.auditoriaAutomatica(), entrada.modelo(),
                entrada.limiteDiario(), login, relogio.instant());
    }

    /** Quantas auditorias automáticas já rodaram hoje (dia de São Paulo). */
    public int usadasHoje() {
        return repository.usadas(ativaInicial, hoje());
    }

    /** Pega uma vaga do limite diário de auditorias automáticas; false quando o limite do dia acabou. */
    public boolean reservarAuditoria() {
        return repository.reservar(ativaInicial, hoje());
    }

    /** O modelo configurado; um id que saiu da lista cai no padrão. */
    public ModeloDaAuditoria modelo() {
        return ModeloDaAuditoria.porId(ler().modelo()).orElse(ModeloDaAuditoria.PADRAO);
    }

    /** Testa a credencial da IA contra o modelo configurado, sem gastar tokens. */
    public CredencialResposta testarCredencial() {
        ModeloDaAuditoria modelo = modelo();
        EstadoDaCredencial estado = juiz.testarCredencial(modelo);
        return new CredencialResposta(estado.name(), estado.mensagem(modelo));
    }

    String hoje() {
        return LocalDate.ofInstant(relogio.instant(), FUSO).toString();
    }
}
