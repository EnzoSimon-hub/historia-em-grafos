package br.historiaemgrafos.api.auditoria;

import br.historiaemgrafos.api.contribuicao.Parecer;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A trava contra alucinação e instrução injetada: a IA só pode citar evidências que o
 * código buscou. Ids fora da lista são descartados; CONFIRMADO/CONTRADITO sem nenhuma
 * evidência válida viram SEM_DADOS.
 */
public final class ConferirEvidencias {

    static final String SEM_EVIDENCIA = "A IA não apontou evidência verificável.";
    private static final Set<String> DECISIVOS = Set.of("CONFIRMADO", "CONTRADITO");

    private ConferirEvidencias() {
    }

    public static Parecer aplicar(Julgamento j, List<Afirmacao> lista, Map<String, String> entidades, Instant quando) {
        Set<String> citados = new LinkedHashSet<>(j.evidencias() == null ? List.of() : j.evidencias());
        List<Parecer.Evidencia> validas = citados.stream()
                .map(id -> evidencia(id, lista))
                .filter(e -> e != null)
                .toList();
        String veredito = j.veredito();
        if (!DECISIVOS.contains(veredito) && !"SEM_DADOS".equals(veredito)) {
            veredito = "SEM_DADOS";
        }
        if (DECISIVOS.contains(veredito) && validas.isEmpty()) {
            return new Parecer("SEM_DADOS", SEM_EVIDENCIA, List.of(), entidades, quando);
        }
        return new Parecer(veredito, j.explicacao(), validas, entidades, quando);
    }

    private static Parecer.Evidencia evidencia(String id, List<Afirmacao> lista) {
        if (id == null || !id.matches("E[1-9][0-9]*")) {
            return null;
        }
        int indice = Integer.parseInt(id.substring(1)) - 1;
        if (indice >= lista.size()) {
            return null;
        }
        Afirmacao a = lista.get(indice);
        return new Parecer.Evidencia(id, a.emTexto(), a.referencia(), a.url());
    }
}
