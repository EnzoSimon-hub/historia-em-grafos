import '@testing-library/jest-dom/vitest';
import { cleanup, configure } from '@testing-library/react';
import { afterEach, vi } from 'vitest';
import { instancias } from './visFalso';

/* A vis-network desenha em <canvas>, que o jsdom não tem: nos testes ela é trocada pela falsa. */
vi.mock('vis-network/standalone', () => import('./visFalso'));

/* findBy…/waitFor esperam até 1 s por padrão; com a suíte inteira rodando em paralelo,
   uma tela que faz duas consultas às vezes passa disso. 3 s tira a oscilação sem esconder erro. */
configure({ asyncUtilTimeout: 3000 });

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