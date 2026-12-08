import { describe, expect, it } from 'vitest';
import { especiesDeDestino, tiposPermitidos } from './catalogo';
import { TIPOS_DO_CATALOGO as TIPOS } from '../testes/acervo';

describe('catálogo de relações', () => {
  it('tipos que um personagem pode originar, sem repetir GOVERNOU, na ordem do catálogo', () => {
    expect(tiposPermitidos(TIPOS, 'Personagem')).toEqual([
      'PAI_DE', 'LUTOU_CONTRA', 'ALIOU_SE_COM', 'GOVERNOU', 'NASCEU_EM', 'MORREU_EM', 'VIVEU_EM', 'PARTICIPOU_DA'
    ]);
  });

  it('tipos de evento e de local', () => {
    expect(tiposPermitidos(TIPOS, 'Evento')).toEqual(['CAUSOU', 'PRECEDEU', 'INSPIROU', 'REVERTEU']);
    expect(tiposPermitidos(TIPOS, 'Local')).toEqual(['HOUVE_A', 'CONTEM']);
  });

  it('espécies de destino de um tipo a partir de uma origem', () => {
    expect(especiesDeDestino(TIPOS, 'Personagem', 'GOVERNOU')).toEqual(['Personagem', 'Local']);
    expect(especiesDeDestino(TIPOS, 'Personagem', 'NASCEU_EM')).toEqual(['Local']);
    expect(especiesDeDestino(TIPOS, 'Evento', 'NASCEU_EM')).toEqual([]);
  });

  it('origem desconhecida não tem tipos', () => {
    expect(tiposPermitidos(TIPOS, undefined)).toEqual([]);
  });
});
