package br.historiaemgrafos.api.personagem;

import br.historiaemgrafos.api.erro.DadosInvalidosException;
import br.historiaemgrafos.api.erro.ErroDeCampo;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Valida a entrada inteira de uma vez e devolve todos os problemas juntos:
 * as anotações do {@link PersonagemEntrada} mais as regras de ano.
 * Cada campo aparece no máximo uma vez, na ordem dos campos do recurso.
 */
@Component
public class ValidadorPersonagem {

    static final int ANO_MINIMO = -3000;
    private static final List<String> ORDEM = List.of("nome", "dinastia", "nascimento", "morte", "regiao");
    private static final String OBRIGATORIO = "é obrigatório";

    private final Validator validator;

    public ValidadorPersonagem(Validator validator) {
        this.validator = validator;
    }

    public void validar(PersonagemEntrada entrada) {
        Map<String, String> erros = new LinkedHashMap<>();

        for (ConstraintViolation<PersonagemEntrada> v : validator.validate(entrada)) {
            String campo = v.getPropertyPath().toString();
            /* Nome em branco também viola o tamanho mínimo; "é obrigatório" é o motivo que importa. */
            if (!OBRIGATORIO.equals(erros.get(campo))) {
                erros.put(campo, v.getMessage());
            }
        }

        int anoAtual = Year.now().getValue();
        String faixa = "deve estar entre " + ANO_MINIMO + " e " + anoAtual;
        if (foraDaFaixa(entrada.nascimento(), anoAtual)) erros.put("nascimento", faixa);
        if (foraDaFaixa(entrada.morte(), anoAtual)) erros.put("morte", faixa);
        else if (entrada.nascimento() != null && entrada.morte() != null && entrada.morte() < entrada.nascimento()) {
            erros.put("morte", "não pode ser anterior ao nascimento");
        }

        if (!erros.isEmpty()) {
            List<ErroDeCampo> lista = new ArrayList<>();
            erros.forEach((campo, mensagem) -> lista.add(new ErroDeCampo(campo, mensagem)));
            lista.sort(Comparator.comparingInt(e -> ORDEM.indexOf(e.campo())));
            throw new DadosInvalidosException(lista);
        }
    }

    private static boolean foraDaFaixa(Integer ano, int anoAtual) {
        return ano != null && (ano < ANO_MINIMO || ano > anoAtual);
    }
}
