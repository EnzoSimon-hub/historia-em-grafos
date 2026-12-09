package br.historiaemgrafos.api.personagem;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

/**
 * Nó :Personagem do grafo. O identificador (PER-0001) é gerado pela API,
 * não pelo banco, para manter o mesmo formato usado pelo front desde a Etapa 04.
 */
@Node("Personagem")
public class Personagem {

    @Id
    private String id;
    private String nome;
    private String dinastia;
    private Integer nascimento;
    private Integer morte;
    private String regiao;
    /** De onde veio a informação (livro, artigo, link). */
    private String fonte;
    /** Login de quem gravou os valores atuais. */
    private String autor;

    public Personagem() {
    }

    public Personagem(String id, String nome, String dinastia, Integer nascimento, Integer morte, String regiao) {
        this.id = id;
        this.nome = nome;
        this.dinastia = dinastia;
        this.nascimento = nascimento;
        this.morte = morte;
        this.regiao = regiao;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getDinastia() { return dinastia; }
    public void setDinastia(String dinastia) { this.dinastia = dinastia; }

    public Integer getNascimento() { return nascimento; }
    public void setNascimento(Integer nascimento) { this.nascimento = nascimento; }

    public Integer getMorte() { return morte; }
    public void setMorte(Integer morte) { this.morte = morte; }

    public String getRegiao() { return regiao; }
    public void setRegiao(String regiao) { this.regiao = regiao; }

    public String getFonte() { return fonte; }
    public void setFonte(String fonte) { this.fonte = fonte; }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
}
