package br.historiaemgrafos.api.auditoria;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.Supplier;

/**
 * Respostas do Wikidata guardadas em disco (arquivo = SHA-256 da URL). O ensaio enche o
 * cache e a apresentação funciona mesmo com a rede ruim.
 */
public class CacheEmDisco {

    private final Path pasta;

    public CacheEmDisco(Path pasta) {
        this.pasta = pasta;
    }

    public String obter(String url, Supplier<String> buscar) {
        Path arquivo = pasta.resolve(hash(url) + ".json");
        try {
            if (Files.exists(arquivo)) {
                return Files.readString(arquivo, StandardCharsets.UTF_8);
            }
            String corpo = buscar.get();
            Files.createDirectories(pasta);
            Files.writeString(arquivo, corpo, StandardCharsets.UTF_8);
            return corpo;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String hash(String texto) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
