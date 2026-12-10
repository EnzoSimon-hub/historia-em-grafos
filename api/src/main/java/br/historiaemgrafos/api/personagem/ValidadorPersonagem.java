package br.historiaemgrafos.api.personagem;

import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Valida a entrada inteira de uma vez e devolve todos os problemas juntos:
 * as anotações do {@link PersonagemEntrada} mais as regras de ano.
 */
@Component
public class ValidadorPersonagem {

    static final int ANO_MINIMO = -3000;
    private static final List<String> ORDEM = List.of("nome", "dinastia", "nascimento", "morte", "regiao", "fonte");

    private final ValidadorDeCampos campos;

    public ValidadorPersonagem(ValidadorDeCampos campos) {
        this.campos = campos;
    }

    public void validar(PersonagemEntrada entrada) {
        Map<String, String> regrasDeAno = new HashMap<>();
        int anoAtual = Year.now().getValue();
        String faixa = "deve estar entre " + ANO_MINIMO + " e " + anoAtual;
        if (foraDaFaixa(entrada.nascimento(), anoAtual)) regrasDeAno.put("nascimento", faixa);
        if (foraDaFaixa(entrada.morte(), anoAtual)) regrasDeAno.put("morte", faixa);
        else if (entrada.nascimento() != null && entrada.morte() != null && entrada.morte() < entrada.nascimento()) {
            regrasDeAno.put("morte", "não pode ser anterior ao nascimento");
        }
        campos.validar(entrada, ORDEM, regrasDeAno);
    }

    private static boolean foraDaFaixa(Integer ano, int anoAtual) {
        return ano != null && (ano < ANO_MINIMO || ano > anoAtual);
    }
}
