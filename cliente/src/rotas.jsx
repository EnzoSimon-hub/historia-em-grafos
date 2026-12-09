import { Route, Routes } from 'react-router';
import { Layout } from './componentes/Layout';
import { SoLogado } from './componentes/SoLogado';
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
import { Cadastro } from './paginas/Cadastro';
import { MinhasContribuicoes } from './paginas/MinhasContribuicoes';

/* Mapa de endereços → telas. Todas ficam dentro do Layout (cabeçalho e rodapé);
   as de criar, editar e nova relação ficam também dentro do SoLogado (qualquer conta). */
export function Rotas() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Inicio />} />
        <Route path="grafo" element={<TelaGrafo />} />
        <Route path="painel" element={<Painel />} />
        <Route path="cadastro" element={<Cadastro />} />
        <Route path="minhas-contribuicoes" element={<SoLogado><MinhasContribuicoes /></SoLogado>} />
        <Route path="personagens" element={<ListaPersonagens />} />
        <Route path="personagens/novo" element={<SoLogado><EdicaoPersonagem /></SoLogado>} />
        <Route path="personagens/:id" element={<FichaPersonagem />} />
        <Route path="personagens/:id/editar" element={<SoLogado><EdicaoPersonagem /></SoLogado>} />
        <Route path="eventos" element={<ListaEventos />} />
        <Route path="eventos/novo" element={<SoLogado><EdicaoEvento /></SoLogado>} />
        <Route path="eventos/:id" element={<FichaEvento />} />
        <Route path="eventos/:id/editar" element={<SoLogado><EdicaoEvento /></SoLogado>} />
        <Route path="locais" element={<ListaLocais />} />
        <Route path="locais/novo" element={<SoLogado><EdicaoLocal /></SoLogado>} />
        <Route path="locais/:id" element={<FichaLocal />} />
        <Route path="locais/:id/editar" element={<SoLogado><EdicaoLocal /></SoLogado>} />
        <Route path="relacoes/nova" element={<SoLogado><NovaRelacao /></SoLogado>} />
        <Route path="*" element={<NaoEncontrada />} />
      </Route>
    </Routes>
  );
}