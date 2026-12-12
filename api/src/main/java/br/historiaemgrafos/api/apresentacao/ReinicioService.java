package br.historiaemgrafos.api.apresentacao;

import br.historiaemgrafos.api.configuracao.ConfiguracaoEntrada;
import br.historiaemgrafos.api.configuracao.ConfiguracaoService;
import br.historiaemgrafos.api.configuracao.ModeloDaAuditoria;
import br.historiaemgrafos.api.contribuicao.ContribuicaoRepository;
import br.historiaemgrafos.api.erro.ConflitoException;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Volta o acervo ao ponto de começar a apresentação, depois de cada ensaio. Mexe só nas duas
 * relações da demonstração; o resto do acervo, as contas e as outras propostas ficam como estão.
 *
 *   a verdadeira (Ricardo III NASCEU_EM Fotheringhay Castle): some do acervo e da fila, porque
 *     a novata a envia ao vivo;
 *   a falsa (Eduardo IV PAI_DE Henrique VIII): volta a ser uma proposta pendente, com o parecer
 *     que já tinha.
 */
@Service
public class ReinicioService {

    static final String SEM_PREPARO = "Não achei os dados da apresentação: faltam o castelo, os personagens ou a "
            + "proposta “Eduardo IV, pai de Henrique VIII”. Nada foi mudado.";

    private static final String VERDADEIRA = "ricardo.id + '|NASCEU_EM|' + castelo.id";
    private static final String FALSA = "eduardo.id + '|PAI_DE|' + henrique.id";

    private static final String PERSONAGENS_E_PROPOSTA = """
            MATCH (ricardo:Personagem {nome: 'Ricardo III'}), (castelo:Local {nome: 'Fotheringhay Castle'}),
                  (eduardo:Personagem {nome: 'Eduardo IV'}), (henrique:Personagem {nome: 'Henrique VIII'})
            MATCH (falsa:Contribuicao {alvo: %s})
            WITH ricardo, castelo, eduardo, henrique, falsa ORDER BY falsa.id DESC LIMIT 1
            """.formatted(FALSA);

    /* Uma consulta só: ou muda tudo, ou não muda nada. Sem os dados, o MATCH não acha e nada roda. */
    private static final String REINICIAR = PERSONAGENS_E_PROPOSTA + """
            SET falsa.estado = 'PENDENTE'
            REMOVE falsa.decididaEm, falsa.decididaPor, falsa.motivo
            WITH ricardo, castelo, eduardo, henrique, falsa
            CALL (falsa) { MATCH (falsa)-[d:DECIDIDA_POR]->() DELETE d }
            CALL (ricardo, castelo) { MATCH (ricardo)-[r:LIGADO_A_LOCAL {tipo: 'NASCEU_EM'}]->(castelo) DELETE r }
            CALL (eduardo, henrique) { MATCH (eduardo)-[r:RELACIONADO_A {tipo: 'PAI_DE'}]->(henrique) DELETE r }
            CALL (ricardo, castelo) { MATCH (c:Contribuicao {alvo: %1$s}) DETACH DELETE c }
            CALL (ricardo, castelo, eduardo, henrique) {
                MATCH (h:Registro) WHERE h.alvo IN [%1$s, %2$s] DETACH DELETE h
            }
            RETURN falsa.id""".formatted(VERDADEIRA, FALSA);

    private final Neo4jClient neo4j;
    private final ContribuicaoRepository contribuicoes;
    private final ConfiguracaoService configuracoes;
    private final JsonMapper json;

    public ReinicioService(Neo4jClient neo4j, ContribuicaoRepository contribuicoes,
                           ConfiguracaoService configuracoes, JsonMapper json) {
        this.neo4j = neo4j;
        this.contribuicoes = contribuicoes;
        this.configuracoes = configuracoes;
        this.json = json;
    }

    public ReinicioResposta reiniciar(String curador) {
        String falsa = neo4j.query(REINICIAR).fetchAs(String.class).one()
                .orElseThrow(() -> new ConflitoException(SEM_PREPARO));
        configuracoes.salvar(new ConfiguracaoEntrada(false, ModeloDaAuditoria.SONNET_5_5.id(),
                configuracoes.ler().limiteDiario()), curador);
        String parecer = contribuicoes.buscar(falsa).orElseThrow().parecer();
        return new ReinicioResposta(parecer == null ? null : json.readTree(parecer).path("veredito").asString());
    }
}
