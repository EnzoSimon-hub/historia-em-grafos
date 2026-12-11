package br.historiaemgrafos.api.configuracao;

import java.util.Arrays;
import java.util.Optional;

/**
 * Os modelos que o curador pode escolher para a IA auditora, na ordem da tela.
 * O custo é uma estimativa de uma auditoria típica (~2 mil tokens de entrada e ~1 mil de saída).
 * O Haiku 5.5 não aceita o parâmetro de fallback do servidor; Sonnet e Opus aceitam.
 */
public enum ModeloDaAuditoria {
    HAIKU_5_5("claude-haiku-5-5", "Claude Haiku 5.5", 0.0007, false),
    SONNET_5_5("claude-sonnet-5-5", "Claude Sonnet 5.5", 0.014, true),
    OPUS_5_5("claude-opus-5-5", "Claude Opus 5.5", 0.028, true);

    public static final ModeloDaAuditoria PADRAO = HAIKU_5_5;

    private final String id;
    private final String nome;
    private final double custoEstimadoUsd;
    private final boolean aceitaFallback;

    ModeloDaAuditoria(String id, String nome, double custoEstimadoUsd, boolean aceitaFallback) {
        this.id = id;
        this.nome = nome;
        this.custoEstimadoUsd = custoEstimadoUsd;
        this.aceitaFallback = aceitaFallback;
    }

    public String id() { return id; }
    public String nome() { return nome; }
    public double custoEstimadoUsd() { return custoEstimadoUsd; }
    public boolean aceitaFallback() { return aceitaFallback; }

    public static Optional<ModeloDaAuditoria> porId(String id) {
        return Arrays.stream(values()).filter(m -> m.id.equals(id)).findFirst();
    }
}
