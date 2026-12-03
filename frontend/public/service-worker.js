/* Service worker do Mercúrio (escrito à mão, sem bibliotecas).
 *
 * Estratégias:
 *  - Casca do app (index.html, manifest, ícones e os arquivos principais do build):
 *    guardada na instalação, para o app abrir mesmo sem internet.
 *  - Arquivos estáticos (/static/*, fontes, imagens): cache primeiro, guardando o que for usado.
 *  - Navegação (qualquer rota do React, como /dashboard): tenta a rede; se estiver offline,
 *    entrega o index.html guardado e o React Router mostra a tela. Sem nada guardado, abre offline.html.
 *  - Chamadas à API (outra origem, ex.: localhost:8080) e métodos que não sejam GET:
 *    NÃO passam pelo cache — dados financeiros sempre vêm do servidor.
 *
 * Para publicar uma nova versão que invalide o cache antigo, aumente VERSAO.
 */
const VERSAO = 'v1';
const CACHE_CASCA = `mercurio-casca-${VERSAO}`;
const CACHE_ESTATICOS = `mercurio-estaticos-${VERSAO}`;

const CASCA = [
  '/',
  '/index.html',
  '/offline.html',
  '/manifest.json',
  '/icon-192.png',
  '/icon-512.png',
  '/icon-maskable-512.png',
  '/apple-touch-icon.png',
];

self.addEventListener('install', (evento) => {
  evento.waitUntil(
    (async () => {
      const cache = await caches.open(CACHE_CASCA);
      await cache.addAll(CASCA);

      // O build do CRA lista em asset-manifest.json os arquivos principais (main.*.js e main.*.css)
      try {
        const resposta = await fetch('/asset-manifest.json', { cache: 'no-cache' });
        const manifesto = await resposta.json();
        const principais = (manifesto.entrypoints || []).map((caminho) => `/${caminho}`);
        const estaticos = await caches.open(CACHE_ESTATICOS);
        await estaticos.addAll(principais);
      } catch (erro) {
        // Em desenvolvimento não existe asset-manifest.json; o cache dos estáticos se forma durante o uso
      }

      await self.skipWaiting();
    })()
  );
});

self.addEventListener('activate', (evento) => {
  evento.waitUntil(
    (async () => {
      const validos = [CACHE_CASCA, CACHE_ESTATICOS];
      const nomes = await caches.keys();
      await Promise.all(nomes.filter((n) => !validos.includes(n)).map((n) => caches.delete(n)));
      await self.clients.claim();
    })()
  );
});

self.addEventListener('fetch', (evento) => {
  const requisicao = evento.request;
  if (requisicao.method !== 'GET') return;

  const url = new URL(requisicao.url);
  if (url.origin !== self.location.origin) return; // API e outras origens: direto na rede

  // Navegação entre telas: rede primeiro, casca guardada se estiver offline
  if (requisicao.mode === 'navigate') {
    evento.respondWith(
      fetch(requisicao).catch(async () => {
        const casca = await caches.match('/index.html');
        return casca || (await caches.match('/offline.html'));
      })
    );
    return;
  }

  // Arquivos estáticos: cache primeiro; o que ainda não estiver guardado vem da rede e é guardado
  const estatico =
    url.pathname.startsWith('/static/') ||
    ['style', 'script', 'font', 'image'].includes(requisicao.destination);

  if (estatico) {
    evento.respondWith(
      caches.match(requisicao).then(
        (guardado) =>
          guardado ||
          fetch(requisicao).then((resposta) => {
            if (resposta.ok) {
              const copia = resposta.clone();
              caches.open(CACHE_ESTATICOS).then((cache) => cache.put(requisicao, copia));
            }
            return resposta;
          })
      )
    );
  }
});
