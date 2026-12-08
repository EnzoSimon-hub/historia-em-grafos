import { beforeEach, describe, expect, it } from 'vitest';
import * as personagens from './personagens';
import * as eventos from './eventos';
import * as locais from './locais';
import * as relacoes from './relacoes';
import * as grafo from './grafo';
import { simularFetch } from '../testes/fetchFalso';

let chamadas;

/* Toda rota responde 200 com {} e registra o que recebeu. */
beforeEach(() => {
  chamadas = [];
  const registrar = (requisicao) => {
    chamadas.push(requisicao);
    return requisicao.metodo === 'DELETE' ? { status: 204 } : { corpo: {} };
  };
  simularFetch(new Proxy({}, { get: () => registrar }));
});

const ultima = () => chamadas.at(-1);

describe('personagens', () => {
  it('listar sem nome não manda query', async () => {
    await personagens.listar();
    await personagens.listar('');
    expect(chamadas.map((c) => c.url)).toEqual(['/api/personagens', '/api/personagens']);
  });

  it('listar com nome codifica a busca', async () => {
    await personagens.listar('Ana Bolena');
    expect(ultima()).toMatchObject({ metodo: 'GET', url: '/api/personagens?nome=Ana%20Bolena' });
  });

  it('buscar, criar, atualizar e remover usam o método e o endereço certos', async () => {
    await personagens.buscar('PER-0001');
    expect(ultima()).toMatchObject({ metodo: 'GET', url: '/api/personagens/PER-0001' });
    await personagens.criar({ nome: 'Ana' });
    expect(ultima()).toMatchObject({ metodo: 'POST', url: '/api/personagens', corpo: { nome: 'Ana' } });
    await personagens.atualizar('PER-0001', { nome: 'Ana' });
    expect(ultima()).toMatchObject({ metodo: 'PUT', url: '/api/personagens/PER-0001', corpo: { nome: 'Ana' } });
    await personagens.remover('PER-0001');
    expect(ultima()).toMatchObject({ metodo: 'DELETE', url: '/api/personagens/PER-0001' });
  });
});

describe('eventos', () => {
  it('as cinco operações usam /api/eventos', async () => {
    await eventos.listar('Bosworth');
    expect(ultima()).toMatchObject({ metodo: 'GET', url: '/api/eventos?nome=Bosworth' });
    await eventos.buscar('EVE-0001');
    expect(ultima()).toMatchObject({ metodo: 'GET', url: '/api/eventos/EVE-0001' });
    await eventos.criar({ nome: 'X' });
    expect(ultima()).toMatchObject({ metodo: 'POST', url: '/api/eventos', corpo: { nome: 'X' } });
    await eventos.atualizar('EVE-0001', { nome: 'X' });
    expect(ultima()).toMatchObject({ metodo: 'PUT', url: '/api/eventos/EVE-0001' });
    await eventos.remover('EVE-0001');
    expect(ultima()).toMatchObject({ metodo: 'DELETE', url: '/api/eventos/EVE-0001' });
  });
});

describe('locais', () => {
  it('lista com busca e exclui por /api/locais', async () => {
    await locais.listar('york');
    expect(ultima()).toMatchObject({ metodo: 'GET', url: '/api/locais?nome=york' });
    await locais.remover('LOC-0002');
    expect(ultima()).toMatchObject({ metodo: 'DELETE', url: '/api/locais/LOC-0002' });
  });
});

describe('relacoes e grafo', () => {
  it('catálogo, conexões de uma entidade, vincular, desvincular e grafo', async () => {
    await relacoes.tipos();
    expect(ultima()).toMatchObject({ metodo: 'GET', url: '/api/relacoes/tipos' });
    await relacoes.daEntidade('PER-0001');
    expect(ultima()).toMatchObject({ metodo: 'GET', url: '/api/relacoes?entidade=PER-0001' });
    const entrada = { origem: 'PER-0001', tipo: 'NASCEU_EM', destino: 'LOC-0001', descricao: null };
    await relacoes.vincular(entrada);
    expect(ultima()).toMatchObject({ metodo: 'PUT', url: '/api/relacoes', corpo: entrada });
    await relacoes.desvincular({ origem: 'PER-0001', tipo: 'NASCEU_EM', destino: 'LOC-0001' });
    expect(ultima()).toMatchObject({
      metodo: 'DELETE', url: '/api/relacoes?origem=PER-0001&tipo=NASCEU_EM&destino=LOC-0001'
    });
    await grafo.buscar();
    expect(ultima()).toMatchObject({ metodo: 'GET', url: '/api/grafo' });
  });
});
