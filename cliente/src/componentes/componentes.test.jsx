import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { describe, expect, it, vi } from 'vitest';
import { Trilha } from './Trilha';
import { MensagemErro } from './MensagemErro';
import { Campo } from './Campo';
import { ConfirmarExclusao } from './ConfirmarExclusao';
import { BuscaPorNome } from './BuscaPorNome';
import { Carregando } from './Carregando';
import { ListaVazia } from './ListaVazia';
import { ErroDaApi } from '../api/cliente';

describe('Trilha', () => {
  it('liga todos os itens menos o último', () => {
    render(
      <MemoryRouter>
        <Trilha itens={[{ rotulo: 'Personagens', para: '/personagens' }, { rotulo: 'Henrique VII' }]} />
      </MemoryRouter>
    );
    const trilha = screen.getByRole('navigation', { name: 'Trilha de navegação' });
    expect(within(trilha).getByRole('link', { name: 'Personagens' })).toHaveAttribute('href', '/personagens');
    expect(within(trilha).queryByRole('link', { name: 'Henrique VII' })).not.toBeInTheDocument();
    expect(within(trilha).getByText('Henrique VII')).toBeInTheDocument();
  });
});

describe('Carregando e ListaVazia', () => {
  it('Carregando anuncia o texto como status', () => {
    render(<Carregando texto="Carregando personagens…" />);
    expect(screen.getByRole('status')).toHaveTextContent('Carregando personagens…');
  });

  it('ListaVazia mostra o texto e a ação', () => {
    render(<ListaVazia texto="Nenhum personagem encontrado."><button type="button">Mostrar todos</button></ListaVazia>);
    expect(screen.getByText('Nenhum personagem encontrado.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Mostrar todos' })).toBeInTheDocument();
  });
});

describe('MensagemErro', () => {
  it('mostra a mensagem e chama aoTentarDeNovo', async () => {
    const aoTentarDeNovo = vi.fn();
    render(<MensagemErro erro={new ErroDaApi('A API caiu.')} aoTentarDeNovo={aoTentarDeNovo} />);
    expect(screen.getByRole('alert')).toHaveTextContent('A API caiu.');
    await userEvent.click(screen.getByRole('button', { name: 'Tentar de novo' }));
    expect(aoTentarDeNovo).toHaveBeenCalledTimes(1);
  });

  it('sem callback não mostra o botão', () => {
    render(<MensagemErro erro={new ErroDaApi('A API caiu.')} />);
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
  });
});

describe('Campo', () => {
  it('liga ajuda e erro ao controle com aria-describedby e aria-invalid', () => {
    render(
      <Campo id="nome" rotulo="Nome" obrigatorio ajuda="Como é conhecido." erro="é obrigatório">
        <input type="text" />
      </Campo>
    );
    const controle = screen.getByLabelText(/Nome/);
    expect(controle).toHaveAttribute('id', 'nome');
    expect(controle).toHaveAttribute('aria-invalid', 'true');
    expect(controle).toHaveAccessibleDescription('Como é conhecido. é obrigatório');
  });

  it('sem erro o controle não fica inválido', () => {
    render(<Campo id="regiao" rotulo="Região"><input type="text" /></Campo>);
    expect(screen.getByLabelText('Região')).not.toHaveAttribute('aria-invalid');
  });
});

describe('ConfirmarExclusao', () => {
  const props = {
    titulo: 'Excluir Henrique VII?',
    texto: 'As participações dele em eventos também serão apagadas.'
  };

  it('aberto mostra o diálogo e confirma uma vez só', async () => {
    const aoConfirmar = vi.fn();
    const { rerender } = render(
      <ConfirmarExclusao {...props} aberto aoConfirmar={aoConfirmar} aoCancelar={() => {}} enviando={false} />
    );
    const dialogo = screen.getByRole('dialog', { name: 'Excluir Henrique VII?' });
    expect(dialogo).toHaveTextContent(props.texto);
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Excluir' }));
    expect(aoConfirmar).toHaveBeenCalledTimes(1);

    rerender(<ConfirmarExclusao {...props} aberto aoConfirmar={aoConfirmar} aoCancelar={() => {}} enviando />);
    const botao = within(screen.getByRole('dialog')).getByRole('button', { name: 'Excluindo…' });
    expect(botao).toBeDisabled();
    await userEvent.click(botao);
    expect(aoConfirmar).toHaveBeenCalledTimes(1);
  });

  it('Cancelar chama aoCancelar', async () => {
    const aoCancelar = vi.fn();
    render(<ConfirmarExclusao {...props} aberto aoConfirmar={() => {}} aoCancelar={aoCancelar} enviando={false} />);
    await userEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
    expect(aoCancelar).toHaveBeenCalledTimes(1);
  });

  it('fechado não mostra o diálogo', () => {
    render(<ConfirmarExclusao {...props} aberto={false} aoConfirmar={() => {}} aoCancelar={() => {}} />);
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
});

describe('BuscaPorNome', () => {
  it('envia o texto aparado e Limpar envia vazio', async () => {
    const aoBuscar = vi.fn();
    render(<BuscaPorNome rotulo="Buscar por nome" valorInicial="" aoBuscar={aoBuscar} />);
    expect(screen.queryByRole('button', { name: 'Limpar' })).not.toBeInTheDocument();
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por nome' }), '  Ana  ');
    await userEvent.click(screen.getByRole('button', { name: 'Buscar' }));
    expect(aoBuscar).toHaveBeenLastCalledWith('Ana');
    await userEvent.click(screen.getByRole('button', { name: 'Limpar' }));
    expect(aoBuscar).toHaveBeenLastCalledWith('');
    expect(screen.getByRole('searchbox')).toHaveValue('');
  });
});