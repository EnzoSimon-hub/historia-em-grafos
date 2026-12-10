/*
 * Validação no navegador, com as MESMAS regras e mensagens da API
 * (PersonagemEntrada, ValidadorPersonagem, EventoEntrada, LocalEntrada, RelacaoEntrada, SessaoEntrada).
 * Serve para avisar antes de enviar; a API continua validando de novo, e os
 * erros 400 dela aparecem nos mesmos campos.
 *
 * Os valores chegam como texto, do jeito que estão nos campos do formulário.
 */

export const ANO_MINIMO = -3000;
const OBRIGATORIO = 'é obrigatório';

const aparar = (texto) => (texto ?? '').trim();
const opcional = (texto) => aparar(texto) || null;

function validarNome(valor, erros) {
  const nome = aparar(valor);
  if (!nome) erros.nome = OBRIGATORIO;
  else if (nome.length < 2 || nome.length > 120) erros.nome = 'deve ter entre 2 e 120 caracteres';
}

function validarTamanho(campo, valor, maximo, erros) {
  if (aparar(valor).length > maximo) erros[campo] = `deve ter no máximo ${maximo} caracteres`;
}

export const MAXIMO_FONTE = 300;

/**
 * Fonte (livro, artigo, site): até 300 caracteres; obrigatória para novato e
 * confiável, opcional para o curador — a mesma regra da API.
 */
export function validarFonte(valor, obrigatoria) {
  const erros = {};
  if (obrigatoria && !aparar(valor)) erros.fonte = 'é obrigatória';
  else validarTamanho('fonte', valor, MAXIMO_FONTE, erros);
  return erros;
}

/** Junta a validação de um formulário com a da fonte. */
export const comFonte = (validar, obrigatoria) => (valores) => ({ ...validar(valores), ...validarFonte(valores.fonte, obrigatoria) });

/* A fonte só vai no corpo quando foi preenchida (o curador pode deixar em branco). */
const fonteDe = (valores) => (aparar(valores.fonte) ? { fonte: aparar(valores.fonte) } : {});
const textoDe = (valor) => (valor === null || valor === undefined ? '' : String(valor));

/** Ano vazio é aceito (data desconhecida); senão, inteiro entre -3000 e o ano atual. */
function validarAno(campo, valor, anoAtual, erros) {
  const texto = aparar(valor);
  if (!texto) return null;
  if (!/^-?\d+$/.test(texto)) {
    erros[campo] = 'deve ser um número inteiro';
    return null;
  }
  const ano = Number(texto);
  if (ano < ANO_MINIMO || ano > anoAtual) {
    erros[campo] = `deve estar entre ${ANO_MINIMO} e ${anoAtual}`;
    return null;
  }
  return ano;
}

export function validarPersonagem(valores, anoAtual = new Date().getFullYear()) {
  const erros = {};
  validarNome(valores.nome, erros);
  validarTamanho('dinastia', valores.dinastia, 80, erros);
  validarTamanho('regiao', valores.regiao, 80, erros);
  const nascimento = validarAno('nascimento', valores.nascimento, anoAtual, erros);
  const morte = validarAno('morte', valores.morte, anoAtual, erros);
  if (nascimento !== null && morte !== null && morte < nascimento) {
    erros.morte = 'não pode ser anterior ao nascimento';
  }
  return erros;
}

export function validarEvento(valores) {
  const erros = {};
  validarNome(valores.nome, erros);
  validarTamanho('data', valores.data, 40, erros);
  validarTamanho('descricao', valores.descricao, 500, erros);
  return erros;
}

/** Nova relação: origem, tipo e destino obrigatórios; descrição até 300 caracteres. */
export function validarRelacao(valores) {
  const erros = {};
  for (const campo of ['origem', 'tipo', 'destino']) {
    if (!aparar(valores[campo])) erros[campo] = OBRIGATORIO;
  }
  validarTamanho('descricao', valores.descricao, 300, erros);
  return erros;
}

/** Texto do formulário → corpo JSON aceito pela API. */
export function paraEntradaPersonagem(valores) {
  const ano = (texto) => (aparar(texto) ? Number(aparar(texto)) : null);
  return {
    nome: aparar(valores.nome),
    dinastia: opcional(valores.dinastia),
    regiao: opcional(valores.regiao),
    nascimento: ano(valores.nascimento),
    morte: ano(valores.morte),
    ...fonteDe(valores)
  };
}

/** Personagem vindo da API → texto para preencher o formulário de edição. */
export function valoresDoPersonagem(personagem) {
  const texto = (valor) => (valor === null || valor === undefined ? '' : String(valor));
  return {
    nome: texto(personagem.nome),
    dinastia: texto(personagem.dinastia),
    regiao: texto(personagem.regiao),
    nascimento: texto(personagem.nascimento),
    morte: texto(personagem.morte),
    fonte: texto(personagem.fonte)
  };
}

export function paraEntradaEvento(valores) {
  return { nome: aparar(valores.nome), data: opcional(valores.data), descricao: opcional(valores.descricao), ...fonteDe(valores) };
}

export function valoresDoEvento(evento) {
  return { nome: evento.nome ?? '', data: evento.data ?? '', descricao: evento.descricao ?? '', fonte: textoDe(evento.fonte) };
}

/** Login do curador: os dois campos são obrigatórios. */
export function validarLogin(valores) {
  const erros = {};
  if (!aparar(valores.usuario)) erros.usuario = OBRIGATORIO;
  if (!aparar(valores.senha)) erros.senha = OBRIGATORIO;
  return erros;
}

/* Mesmas regras da API (CadastroEntrada/UsuarioService), para avisar antes de enviar. */
export function validarCadastro(valores) {
  const erros = {};
  const login = aparar(valores.login).toLowerCase();
  if (!login) erros.login = OBRIGATORIO;
  else if (!/^[a-z0-9._]{3,30}$/.test(login)) erros.login = 'use de 3 a 30 letras minúsculas, números, ponto ou sublinhado';
  const nome = aparar(valores.nome);
  if (!nome) erros.nome = OBRIGATORIO;
  else if (nome.length < 2 || nome.length > 80) erros.nome = 'deve ter de 2 a 80 caracteres';
  const bytes = new TextEncoder().encode(valores.senha ?? '').length;
  if (!valores.senha) erros.senha = OBRIGATORIO;
  else if (bytes < 8 || bytes > 72) erros.senha = 'deve ter de 8 a 72 caracteres';
  return erros;
}

export function validarLocal(valores) {
  const erros = {};
  validarNome(valores.nome, erros);
  validarTamanho('tipo', valores.tipo, 40, erros);
  validarTamanho('descricao', valores.descricao, 500, erros);
  return erros;
}

export function paraEntradaLocal(valores) {
  return { nome: aparar(valores.nome), tipo: opcional(valores.tipo), descricao: opcional(valores.descricao), ...fonteDe(valores) };
}

export function valoresDoLocal(local) {
  return { nome: local.nome ?? '', tipo: local.tipo ?? '', descricao: local.descricao ?? '', fonte: textoDe(local.fonte) };
}

export function paraEntradaRelacao(valores) {
  return {
    origem: valores.origem, tipo: valores.tipo, destino: valores.destino, descricao: opcional(valores.descricao),
    ...fonteDe(valores)
  };
}
