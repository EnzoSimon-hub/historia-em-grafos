package br.historiaemgrafos.api.evento;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

/**
 * Nó :Evento do grafo. O identificador (EVE-0001) é gerado pela API.
 * A data é texto livre, para aceitar datas imprecisas ("1534", "c. 1204", "séc. XII").
 */
@Node("Evento")
public class Evento {

    @Id
    private String id;
    private String nome;
    private String data;
    private String descricao;

    public Evento() {
    }

    public Evento(String id, String nome, String data, String descricao) {
        this.id = id;
        this.nome = nome;
        this.data = data;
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

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }
}
