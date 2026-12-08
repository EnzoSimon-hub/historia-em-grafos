package br.historiaemgrafos.api.seguranca;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Emite e confere os tokens JWT do curador.
 *
 * O token é assinado (HS256) com a chave da configuração local: quem não tem a chave não
 * consegue fabricar um token aceito, e qualquer alteração no conteúdo invalida a assinatura.
 * Dentro dele vão só o usuário (sub), quando foi emitido (iat) e até quando vale (exp).
 */
@Component
public class ServicoDeTokens {

    public static final String CONFIGURACAO_AUSENTE =
            "Configuração do curador ausente: crie api/config/local.properties a partir de "
            + "api/config/local.exemplo.properties (curador.usuario, curador.senha, token.chave).";

    /** O HS256 exige uma chave de pelo menos 256 bits. */
    private static final int TAMANHO_MINIMO = 32;

    private final SecretKey chave;
    private final Duration validade;
    private final Clock relogio;

    public ServicoDeTokens(ConfiguracaoDoToken configuracao, Clock relogio) {
        String texto = configuracao.chave();
        if (texto == null || texto.isBlank()) {
            throw new IllegalStateException(CONFIGURACAO_AUSENTE);
        }
        byte[] bytes = texto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < TAMANHO_MINIMO) {
            throw new IllegalStateException("token.chave deve ter pelo menos 32 caracteres.");
        }
        this.chave = Keys.hmacShaKeyFor(bytes);
        this.validade = configuracao.validade();
        this.relogio = relogio;
    }

    public Sessao emitir(String usuario) {
        Instant agora = relogio.instant();
        Instant expiraEm = agora.plus(validade);
        String token = Jwts.builder()
                .subject(usuario)
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiraEm))
                .signWith(chave, Jwts.SIG.HS256)
                .compact();
        return new Sessao(token, expiraEm);
    }

    /** Devolve o usuário do token, ou lança {@link TokenRecusado} dizendo por quê. */
    public String usuarioDo(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(chave)
                    .clock(() -> Date.from(relogio.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
        } catch (ExpiredJwtException e) {
            throw new TokenRecusado(TokenRecusado.Motivo.VENCIDO, e);
        } catch (JwtException | IllegalArgumentException e) {
            throw new TokenRecusado(TokenRecusado.Motivo.INVALIDO, e);
        }
    }
}
