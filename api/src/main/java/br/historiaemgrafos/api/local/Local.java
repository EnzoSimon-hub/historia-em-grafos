package br.historiaemgrafos.api.local;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

/**
 * Nó :Local do grafo (proposta, seção 6.3). O identificador (LOC-0001) é gerado pela API.
 * O tipo é texto livre ("Reino", "Cidade", "Província"); a hierarquia entre locais
 * (um reino que contém uma cidade) é uma relação CONTEM, não um campo.
 */
@Node("Local")
public class Local {

    @Id
    private String id;
    private String nome;
    private String tipo;
    private String descricao;
    /** De onde veio a informação (livro, artigo, link). */
    private String fonte;
    /** Login de quem gravou os valores atuais. */
    private String autor;

    public Local() {
    }

    public Local(String id, String nome, String tipo, String descricao) {
        this.id = id;
        this.nome = nome;
        this.tipo = tipo;
        this.descricao = descricao;
    }

    public String getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getFonte() { return fonte; }
    public void setFonte(String fonte) { this.fonte = fonte; }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
}
