import { Route, Routes } from 'react-router';
import { Layout } from './componentes/Layout';
import { SoCurador } from './componentes/SoCurador';
import { NaoEncontrada } from './paginas/NaoEncontrada';
import { ListaPersonagens } from './paginas/ListaPersonagens';
import { FichaPersonagem } from './paginas/FichaPersonagem';
import { EdicaoPersonagem } from './paginas/EdicaoPersonagem';
import { ListaEventos } from './paginas/ListaEventos';
import { FichaEvento } from './paginas/FichaEvento';
import { EdicaoEvento } from './paginas/EdicaoEvento';
import { ListaLocais } from './paginas/ListaLocais';
import { FichaLocal } from './paginas/FichaLocal';
import { EdicaoLocal } from './paginas/EdicaoLocal';
import { NovaRelacao } from './paginas/NovaRelacao';
import { TelaGrafo } from './paginas/TelaGrafo';
import { Inicio } from './paginas/Inicio';
import { Painel } from './paginas/Painel';

/* Mapa de endereços → telas. Todas ficam dentro do Layout (cabeçalho e rodapé);
   as de criar, editar e nova relação ficam também dentro do SoCurador. */
export function Rotas() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Inicio />} />
        <Route path="grafo" element={<TelaGrafo />} />
        <Route path="painel" element={<Painel />} />
        <Route path="personagens" element={<ListaPersonagens />} />
        <Route path="personagens/novo" element={<SoCurador><EdicaoPersonagem /></SoCurador>} />
        <Route path="personagens/:id" element={<FichaPersonagem />} />
        <Route path="personagens/:id/editar" element={<SoCurador><EdicaoPersonagem /></SoCurador>} />
        <Route path="eventos" element={<ListaEventos />} />
        <Route path="eventos/novo" element={<SoCurador><EdicaoEvento /></SoCurador>} />
        <Route path="eventos/:id" element={<FichaEvento />} />
        <Route path="eventos/:id/editar" element={<SoCurador><EdicaoEvento /></SoCurador>} />
        <Route path="locais" element={<ListaLocais />} />
        <Route path="locais/novo" element={<SoCurador><EdicaoLocal /></SoCurador>} />
        <Route path="locais/:id" element={<FichaLocal />} />
        <Route path="locais/:id/editar" element={<SoCurador><EdicaoLocal /></SoCurador>} />
        <Route path="relacoes/nova" element={<SoCurador><NovaRelacao /></SoCurador>} />
        <Route path="*" element={<NaoEncontrada />} />
      </Route>
    </Routes>
  );
}