package br.historiaemgrafos.api.erro;

import org.neo4j.driver.exceptions.ServiceUnavailableException;
import org.neo4j.driver.exceptions.SessionExpiredException;
import org.springframework.dao.DataAccessResourceFailureException;

/**
 * Diz se uma falha foi causada pelo Neo4j estar fora do ar. O Spring Data Neo4j raramente
 * entrega a exceção do driver diretamente: ela vem embrulhada (TransactionSystemException,
 * TransientDataAccessResourceException...), por isso a cadeia de causas inteira é examinada.
 */
public final class BancoIndisponivel {

    private BancoIndisponivel() {
    }

    public static boolean causou(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (atual instanceof ServiceUnavailableException
                    || atual instanceof SessionExpiredException
                    || atual instanceof DataAccessResourceFailureException) {
                return true;
            }
            if (atual.getCause() == atual) break;
        }
        return false;
    }
}
