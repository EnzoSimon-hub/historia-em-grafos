/*
 * vis-network de mentira para os testes: o jsdom não tem <canvas>, e o que
 * interessa testar é o que a tela entrega à biblioteca e como reage aos cliques.
 * O preparar.js troca o pacote 'vis-network/standalone' por este arquivo.
 *
 *   const rede = ultimaInstancia();
 *   rede.dados.nodes.get()        // os nós que a tela mandou desenhar
 *   rede.opcoes.physics           // a física configurada
 *   act(() => rede.tocarNo('PER-0001'));
 *   rede.destruida                // true depois da limpeza do useEffect
 */

export const instancias = [];
export const ultimaInstancia = () => instancias.at(-1);

export class DataSet {
  constructor(itens = []) { this.itens = new Map(itens.map((item) => [item.id, { ...item }])); }
  get(id) { return id === undefined ? [...this.itens.values()] : this.itens.get(id) ?? null; }
  update(lista) {
    for (const parcial of [].concat(lista)) this.itens.set(parcial.id, { ...this.itens.get(parcial.id), ...parcial });
  }
}

export class Network {
  constructor(container, dados, opcoes) {
    this.container = container;
    this.dados = dados;
    this.opcoes = opcoes;
    this.destruida = false;
    this.ouvintes = [];
    /* O que a física teria calculado; o teste troca pelo desenho que quiser e chama acomodar(). */
    this.posicoes = {};
    this.enquadrou = false;
    instancias.push(this);
  }
  on(evento, fn) { this.ouvintes.push({ evento, fn }); }
  once(evento, fn) { this.on(evento, fn); }
  getPositions() { return structuredClone(this.posicoes); }
  moveNode(id, x, y) { this.posicoes[id] = { x, y }; }
  fit() { this.enquadrou = true; }
  getConnectedNodes(id) {
    return this.dados.edges.get()
      .filter((a) => a.from === id || a.to === id)
      .map((a) => (a.from === id ? a.to : a.from));
  }
  getConnectedEdges(id) {
    return this.dados.edges.get().filter((a) => a.from === id || a.to === id).map((a) => a.id);
  }
  destroy() { this.destruida = true; }
  clicar(parametros) {
    this.ouvintes.filter((o) => o.evento === 'click').forEach((o) => o.fn({ nodes: [], edges: [], ...parametros }));
  }
  /* A física terminou numa área deste tamanho (o jsdom não mede nada: tudo seria 0). */
  acomodar({ largura, altura }) {
    Object.defineProperties(this.container, { clientWidth: { value: largura }, clientHeight: { value: altura } });
    this.ouvintes.filter((o) => o.evento === 'stabilizationIterationsDone').forEach((o) => o.fn());
  }
  tocarNo(id) { this.clicar({ nodes: [id], edges: this.getConnectedEdges(id) }); }
  tocarAresta(id) { this.clicar({ edges: [id] }); }
  tocarFundo() { this.clicar({}); }
}
