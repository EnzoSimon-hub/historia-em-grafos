package br.historiaemgrafos.api.usuario;

/**
 * Papéis de quem tem conta (proposta, seção 4, ampliada na Etapa 08):
 * NOVATO propõe mudanças para revisão; CONFIAVEL publica direto;
 * CURADOR publica, revisa a fila, promove pessoas e desfaz.
 */
public enum Papel {
    NOVATO, CONFIAVEL, CURADOR;

    public boolean publicaDireto() {
        return this != NOVATO;
    }
}
