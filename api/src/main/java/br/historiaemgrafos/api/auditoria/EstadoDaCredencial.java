package br.historiaemgrafos.api.auditoria;

import br.historiaemgrafos.api.configuracao.ModeloDaAuditoria;

/** Resultado do botão "Testar credencial" do painel. Nunca carrega a chave nem o erro cru. */
public enum EstadoDaCredencial {
    FUNCIONANDO("Credencial funcionando: %s acessível."),
    SEM_CREDENCIAL("Nenhuma credencial do Claude nesta máquina. Configure ANTHROPIC_API_KEY (ou ant auth login) "
            + "no ambiente da API e reinicie."),
    RECUSADA("A Anthropic recusou a credencial (inválida, revogada ou sem permissão)."),
    MODELO_INDISPONIVEL("A credencial funciona, mas %s não está disponível para esta conta."),
    SEM_CONEXAO("Sem conexão com a Anthropic agora. Tente de novo em instantes.");

    private final String texto;

    EstadoDaCredencial(String texto) {
        this.texto = texto;
    }

    /** A frase para o curador; %s vira o nome do modelo testado. */
    public String mensagem(ModeloDaAuditoria modelo) {
        return texto.contains("%s") ? texto.formatted(modelo.nome()) : texto;
    }
}
