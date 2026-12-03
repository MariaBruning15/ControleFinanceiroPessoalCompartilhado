// Registra o service worker (public/service-worker.js).
// Só roda no build de produção (npm run build): em desenvolvimento o cache atrapalharia o hot-reload.
export function register() {
  if (process.env.NODE_ENV !== 'production' || !('serviceWorker' in navigator)) {
    return;
  }

  window.addEventListener('load', () => {
    navigator.serviceWorker
      .register(`${process.env.PUBLIC_URL}/service-worker.js`)
      .then((registro) => {
        console.info('Service worker registrado. Escopo:', registro.scope);
      })
      .catch((erro) => {
        console.error('Falha ao registrar o service worker:', erro);
      });
  });
}

export function unregister() {
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.ready
      .then((registro) => registro.unregister())
      .catch((erro) => console.error(erro.message));
  }
}
