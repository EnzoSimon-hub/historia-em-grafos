import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach, vi } from 'vitest';
import { instancias } from './cytoscapeFalso';

/* O Cytoscape desenha em <canvas>, que o jsdom não tem: nos testes ele é trocado pelo falso. */
vi.mock('cytoscape', () => import('./cytoscapeFalso'));

afterEach(() => {
  cleanup();
  localStorage.clear();
  instancias.length = 0;
});

/* O jsdom ainda não implementa showModal()/close() do <dialog>. */
if (typeof HTMLDialogElement !== 'undefined') {
  if (!HTMLDialogElement.prototype.showModal) {
    HTMLDialogElement.prototype.showModal = function showModal() { this.open = true; };
  }
  if (!HTMLDialogElement.prototype.close) {
    HTMLDialogElement.prototype.close = function close() { this.open = false; };
  }
}