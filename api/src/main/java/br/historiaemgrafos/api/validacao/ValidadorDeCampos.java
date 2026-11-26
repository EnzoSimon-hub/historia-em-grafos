package br.historiaemgrafos.api.validacao;

import br.historiaemgrafos.api.erro.DadosInvalidosException;
import br.historiaemgrafos.api.erro.ErroDeCampo;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validação comum a todos os recursos: junta as violações das anotações do corpo
 * (Bean Validation) com as regras extras de cada recurso e devolve todos os problemas
 * de uma vez. Cada campo aparece no máximo uma vez, na ordem dos campos do recurso.
 */
@Component
public class ValidadorDeCampos {

    public static final String OBRIGATORIO = "é obrigatório";

    private final Validator validator;

    public ValidadorDeCampos(Validator validator) {
        this.validator = validator;
    }

    /** Sem regras extras. */
    public void validar(Object entrada, List<String> ordem) {
        validar(entrada, ordem, Map.of());
    }

    /**
     * @param ordem  ordem dos campos na resposta de erro
     * @param extras erros de regras que as anotações não expressam (campo → mensagem)
     * @throws DadosInvalidosException se houver qualquer erro
     */
    public void validar(Object entrada, List<String> ordem, Map<String, String> extras) {
        Map<String, String> erros = new LinkedHashMap<>();

        for (ConstraintViolation<Object> v : validator.validate(entrada)) {
            String campo = v.getPropertyPath().toString();
            /* Texto em branco também viola o tamanho mínimo; "é obrigatório" é o motivo que importa. */
            if (!OBRIGATORIO.equals(erros.get(campo))) {
                erros.put(campo, v.getMessage());
            }
        }
        erros.putAll(extras);

        if (!erros.isEmpty()) {
            List<ErroDeCampo> lista = new ArrayList<>();
            erros.forEach((campo, mensagem) -> lista.add(new ErroDeCampo(campo, mensagem)));
            lista.sort(Comparator.comparingInt(e -> ordem.indexOf(e.campo())));
            throw new DadosInvalidosException(lista);
        }
    }
}
