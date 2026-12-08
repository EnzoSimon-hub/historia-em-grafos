package br.historiaemgrafos.api.seguranca;

import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Confere usuário e senha do curador e, se baterem, emite um token.
 *
 * A senha configurada é guardada na memória só como hash BCrypt (calculado na subida);
 * o usuário é comparado em tempo constante, para a demora da resposta não revelar
 * quantas letras estavam certas.
 */
@Service
public class SessaoService {

    private final String usuario;
    private final String hashDaSenha;
    private final PasswordEncoder codificador = new BCryptPasswordEncoder();
    private final ServicoDeTokens tokens;
    private final ValidadorDeCampos validador;

    public SessaoService(CredencialDoCurador credencial, ServicoDeTokens tokens, ValidadorDeCampos validador) {
        if (credencial.usuario() == null || credencial.usuario().isBlank()
                || credencial.senha() == null || credencial.senha().isBlank()) {
            throw new IllegalStateException(ServicoDeTokens.CONFIGURACAO_AUSENTE);
        }
        /* O BCrypt só aceita até 72 bytes; acima disso a subida falharia com um erro em inglês. */
        if (credencial.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("curador.senha deve ter no máximo 72 bytes (72 letras sem acento).");
        }
        this.usuario = credencial.usuario();
        this.hashDaSenha = codificador.encode(credencial.senha());
        this.tokens = tokens;
        this.validador = validador;
    }

    public SessaoResposta entrar(SessaoEntrada entrada) {
        validador.validar(entrada, SessaoEntrada.ORDEM);
        boolean usuarioConfere = MessageDigest.isEqual(
                usuario.getBytes(StandardCharsets.UTF_8), entrada.usuario().getBytes(StandardCharsets.UTF_8));
        /* A senha é sempre conferida, mesmo com usuário errado: as duas falhas levam o mesmo tempo. */
        boolean senhaConfere = codificador.matches(entrada.senha(), hashDaSenha);
        if (!usuarioConfere || !senhaConfere) {
            throw new CredenciaisInvalidasException();
        }
        Sessao sessao = tokens.emitir(usuario);
        return new SessaoResposta(usuario, sessao.token(), sessao.expiraEm());
    }
}
