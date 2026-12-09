package br.historiaemgrafos.api.usuario;

import br.historiaemgrafos.api.erro.ConflitoException;
import br.historiaemgrafos.api.erro.ErroDeCampo;
import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Cadastro e conferência de senha das contas. */
@Service
public class UsuarioService {

    public static final String LOGIN_EM_USO = "Esse login já existe. Escolha outro.";

    private final UsuarioRepository repository;
    private final ValidadorDeCampos validador;
    private final Clock relogio;
    private final PasswordEncoder codificador = new BCryptPasswordEncoder();
    /** Conferido quando o login não existe, para as duas falhas levarem o mesmo tempo. */
    private final String hashFicticio = codificador.encode(UUID.randomUUID().toString());

    public UsuarioService(UsuarioRepository repository, ValidadorDeCampos validador, Clock relogio) {
        this.repository = repository;
        this.validador = validador;
        this.relogio = relogio;
    }

    public UsuarioResposta cadastrar(CadastroEntrada entrada) {
        validador.validar(entrada, CadastroEntrada.ORDEM, errosDaSenha(entrada.senha()));
        if (repository.buscar(entrada.login()).isPresent()) {
            throw loginEmUso();
        }
        Usuario novo = new Usuario(entrada.login(), entrada.nome(), codificador.encode(entrada.senha()),
                Papel.NOVATO, relogio.instant());
        try {
            return UsuarioResposta.de(repository.inserir(novo));
        } catch (DataIntegrityViolationException e) {
            throw loginEmUso();
        }
    }

    public List<UsuarioResposta> listar() {
        return repository.todos().stream().map(UsuarioResposta::de).toList();
    }

    /** O usuário, se login e senha conferem. O BCrypt roda sempre, exista o login ou não. */
    public Optional<Usuario> autenticar(String login, String senha) {
        Optional<Usuario> usuario = repository.buscar(login.trim().toLowerCase(Locale.ROOT));
        boolean confere = codificador.matches(senha, usuario.map(Usuario::hashSenha).orElse(hashFicticio));
        return confere ? usuario : Optional.empty();
    }

    private static Map<String, String> errosDaSenha(String senha) {
        Map<String, String> erros = new LinkedHashMap<>();
        if (senha != null && !senha.isBlank()) {
            int bytes = senha.getBytes(StandardCharsets.UTF_8).length;
            if (senha.length() < 8 || bytes > 72) {
                erros.put("senha", "deve ter de 8 a 72 caracteres");
            }
        }
        return erros;
    }

    private static ConflitoException loginEmUso() {
        return new ConflitoException(LOGIN_EM_USO, List.of(new ErroDeCampo("login", "já está em uso")));
    }
}
