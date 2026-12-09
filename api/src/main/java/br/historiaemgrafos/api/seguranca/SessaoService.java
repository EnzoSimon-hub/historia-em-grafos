package br.historiaemgrafos.api.seguranca;

import br.historiaemgrafos.api.usuario.Usuario;
import br.historiaemgrafos.api.usuario.UsuarioService;
import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.stereotype.Service;

/**
 * Confere login e senha de qualquer conta (novato, confiável ou curador) e emite um token.
 * Usuário inexistente e senha errada dão a mesma resposta, no mesmo tempo.
 */
@Service
public class SessaoService {

    private final UsuarioService usuarios;
    private final ServicoDeTokens tokens;
    private final ValidadorDeCampos validador;

    public SessaoService(UsuarioService usuarios, ServicoDeTokens tokens, ValidadorDeCampos validador) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.validador = validador;
    }

    public SessaoResposta entrar(SessaoEntrada entrada) {
        validador.validar(entrada, SessaoEntrada.ORDEM);
        Usuario usuario = usuarios.autenticar(entrada.usuario(), entrada.senha())
                .orElseThrow(CredenciaisInvalidasException::new);
        Sessao sessao = tokens.emitir(usuario.login());
        return new SessaoResposta(usuario.login(), usuario.nome(), usuario.papel(), sessao.token(), sessao.expiraEm());
    }
}
