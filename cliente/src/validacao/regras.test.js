import { describe, expect, it } from 'vitest';
import {
  paraEntradaEvento, paraEntradaLocal, paraEntradaPersonagem, validarEvento, validarLocal, validarPersonagem,
  validarRelacao, valoresDoLocal, valoresDoPersonagem, paraEntradaRelacao
} from './regras';

const ANO = 2026;
const personagem = (extras) => ({ nome: 'Ana Bolena', dinastia: '', regiao: '', nascimento: '', morte: '', ...extras });

describe('validarPersonagem', () => {
  it('nome vazio é obrigatório; 1 ou 121 caracteres ficam fora da faixa', () => {
    expect(validarPersonagem(personagem({ nome: '' }), ANO)).toEqual({ nome: 'é obrigatório' });
    expect(validarPersonagem(personagem({ nome: '   ' }), ANO)).toEqual({ nome: 'é obrigatório' });
    expect(validarPersonagem(personagem({ nome: 'A' }), ANO)).toEqual({ nome: 'deve ter entre 2 e 120 caracteres' });
    expect(validarPersonagem(personagem({ nome: 'A'.repeat(121) }), ANO))
      .toEqual({ nome: 'deve ter entre 2 e 120 caracteres' });
    expect(validarPersonagem(personagem({ nome: ' Ana ' }), ANO)).toEqual({});
  });

  it('dinastia e região com 81 caracteres passam do máximo', () => {
    expect(validarPersonagem(personagem({ dinastia: 'x'.repeat(81), regiao: 'y'.repeat(81) }), ANO)).toEqual({
      dinastia: 'deve ter no máximo 80 caracteres',
      regiao: 'deve ter no máximo 80 caracteres'
    });
    expect(validarPersonagem(personagem({ dinastia: 'x'.repeat(80) }), ANO)).toEqual({});
  });

  it('ano vazio é aceito e vira null', () => {
    expect(validarPersonagem(personagem(), ANO)).toEqual({});
    expect(paraEntradaPersonagem(personagem())).toMatchObject({ nascimento: null, morte: null });
  });

  it('ano com casas decimais ou texto não é inteiro; negativo é aceito', () => {
    expect(validarPersonagem(personagem({ nascimento: '1491.5', morte: 'abc' }), ANO)).toEqual({
      nascimento: 'deve ser um número inteiro',
      morte: 'deve ser um número inteiro'
    });
    expect(validarPersonagem(personagem({ nascimento: '-500', morte: '-450' }), ANO)).toEqual({});
    expect(paraEntradaPersonagem(personagem({ nascimento: ' -500 ' }))).toMatchObject({ nascimento: -500 });
  });

  it('anos fora de -3000 até o ano atual são recusados', () => {
    expect(validarPersonagem(personagem({ nascimento: '-3001', morte: '2027' }), ANO)).toEqual({
      nascimento: 'deve estar entre -3000 e 2026',
      morte: 'deve estar entre -3000 e 2026'
    });
    expect(validarPersonagem(personagem({ nascimento: '-3000', morte: '2026' }), ANO)).toEqual({});
  });

  it('morte antes do nascimento é recusada', () => {
    expect(validarPersonagem(personagem({ nascimento: '1509', morte: '1457' }), ANO))
      .toEqual({ morte: 'não pode ser anterior ao nascimento' });
  });

  it('usa o ano corrente quando não recebe o ano', () => {
    const proximo = String(new Date().getFullYear() + 1);
    expect(validarPersonagem(personagem({ morte: proximo }))).toHaveProperty('morte');
  });
});

describe('conversões de personagem', () => {
  it('paraEntradaPersonagem apara os textos e troca opcionais vazios por null', () => {
    expect(paraEntradaPersonagem({ nome: ' Ana Bolena ', dinastia: ' Casa Tudor ', regiao: '  ', nascimento: '1501', morte: '' }))
      .toEqual({ nome: 'Ana Bolena', dinastia: 'Casa Tudor', regiao: null, nascimento: 1501, morte: null });
  });

  it('valoresDoPersonagem prepara o formulário a partir da API', () => {
    expect(valoresDoPersonagem({ id: 'PER-0001', nome: 'Henrique VII', dinastia: null, nascimento: 1457, morte: null, regiao: 'Inglaterra' }))
      .toEqual({ nome: 'Henrique VII', dinastia: '', regiao: 'Inglaterra', nascimento: '1457', morte: '', fonte: '' });
  });
});

describe('validarEvento e validarRelacao', () => {
  it('evento: nome obrigatório, data até 40, descrição até 500', () => {
    expect(validarEvento({ nome: '', data: '', descricao: '' })).toEqual({ nome: 'é obrigatório' });
    expect(validarEvento({ nome: 'Bosworth', data: 'd'.repeat(41), descricao: 'x'.repeat(501) })).toEqual({
      data: 'deve ter no máximo 40 caracteres',
      descricao: 'deve ter no máximo 500 caracteres'
    });
    expect(validarEvento({ nome: 'Bosworth', data: 'd'.repeat(40), descricao: 'x'.repeat(500) })).toEqual({});
  });

  it('vínculo: descrição até 300', () => {
    const relacao = { origem: 'PER-0001', tipo: 'PAI_DE', destino: 'PER-0002', descricao: '' };
    expect(validarRelacao({ ...relacao, descricao: 'x'.repeat(301) })).toEqual({ descricao: 'deve ter no máximo 300 caracteres' });
    expect(validarRelacao(relacao)).toEqual({});
    expect(validarRelacao({ origem: '', tipo: '', destino: '', descricao: '' }))
      .toEqual({ origem: 'é obrigatório', tipo: 'é obrigatório', destino: 'é obrigatório' });
    expect(paraEntradaRelacao({ ...relacao, descricao: '  ' })).toEqual({ ...relacao, descricao: null });
  });

  it('paraEntradaEvento apara e troca opcionais vazios por null', () => {
    expect(paraEntradaEvento({ nome: ' Bosworth ', data: '', descricao: ' Fim da guerra. ' }))
      .toEqual({ nome: 'Bosworth', data: null, descricao: 'Fim da guerra.' });
  });
});

describe('locais', () => {
  it('nome obrigatório, tipo até 40 e descrição até 500 caracteres', () => {
    expect(validarLocal({ nome: '', tipo: 'x'.repeat(41), descricao: '' }))
      .toEqual({ nome: 'é obrigatório', tipo: 'deve ter no máximo 40 caracteres' });
    expect(validarLocal({ nome: 'York', tipo: 'x'.repeat(40), descricao: 'x'.repeat(501) }))
      .toEqual({ descricao: 'deve ter no máximo 500 caracteres' });
    expect(validarLocal({ nome: 'Y', tipo: '', descricao: '' })).toEqual({ nome: 'deve ter entre 2 e 120 caracteres' });
  });

  it('formulário → corpo da API (aparado, vazio vira null) e de volta', () => {
    expect(paraEntradaLocal({ nome: '  York ', tipo: ' ', descricao: 'Cidade murada' }))
      .toEqual({ nome: 'York', tipo: null, descricao: 'Cidade murada' });
    expect(valoresDoLocal({ id: 'LOC-0002', nome: 'York', tipo: null, descricao: null }))
      .toEqual({ nome: 'York', tipo: '', descricao: '', fonte: '' });
  });
});

describe('fonte', () => {
  it('obrigatória para quem não é curador, até 300 caracteres', async () => {
    const { validarFonte, paraEntradaLocal } = await import('./regras');
    expect(validarFonte('', true)).toEqual({ fonte: 'é obrigatória' });
    expect(validarFonte('', false)).toEqual({});
    expect(validarFonte('x'.repeat(301), false)).toEqual({ fonte: 'deve ter no máximo 300 caracteres' });
    expect(paraEntradaLocal({ nome: 'York', tipo: '', descricao: '', fonte: ' Ives ' })).toEqual({
      nome: 'York', tipo: null, descricao: null, fonte: 'Ives'
    });
  });
});
