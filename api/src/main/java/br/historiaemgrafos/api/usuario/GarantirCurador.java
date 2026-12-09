package br.historiaemgrafos.api.usuario;

import br.historiaemgrafos.api.seguranca.CredencialDoCurador;
import br.historiaemgrafos.api.seguranca.ServicoDeTokens;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;

/**
 * A conta do curador continua vindo de api/config/local.properties (fora do Git).
 * Na subida, garante que existe um :Usuario com esse login, papel CURADOR e o hash da
 * senha configurada (troca o hash se a senha mudou). Não há rota para criar outro curador.
 */
@Component
@Order(2)
public class GarantirCurador implements ApplicationRunner {

    private final CredencialDoCurador credencial;
    private final UsuarioRepository repository;
    private final Clock relogio;
    private final PasswordEncoder codificador = new BCryptPasswordEncoder();

    public GarantirCurador(CredencialDoCurador credencial, UsuarioRepository repository, Clock relogio) {
        if (credencial.usuario() == null || credencial.usuario().isBlank()
                || credencial.senha() == null || credencial.senha().isBlank()) {
            throw new IllegalStateException(ServicoDeTokens.CONFIGURACAO_AUSENTE);
        }
        /* O BCrypt só aceita até 72 bytes; acima disso a subida falharia com um erro em inglês. */
        if (credencial.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("curador.senha deve ter no máximo 72 bytes (72 letras sem acento).");
        }
        this.credencial = credencial;
        this.repository = repository;
        this.relogio = relogio;
    }

    @Override
    public void run(ApplicationArguments args) {
        executar();
    }

    public void executar() {
        String login = credencial.usuario().trim().toLowerCase(Locale.ROOT);
        boolean emDia = repository.buscar(login)
                .filter(u -> u.papel() == Papel.CURADOR && codificador.matches(credencial.senha(), u.hashSenha()))
                .isPresent();
        if (!emDia) {
            repository.salvar(new Usuario(login, "Curador", codificador.encode(credencial.senha()),
                    Papel.CURADOR, relogio.instant()));
        }
    }
}
