import { useState, useEffect } from 'react';

/**
 * Faixa fixa no topo que aparece quando o navegador perde a conexão.
 * O app continua abrindo (casca guardada pelo service worker), mas os dados
 * financeiros vêm do servidor, então avisamos o usuário.
 */
function OfflineBanner() {
  const [online, setOnline] = useState(navigator.onLine);

  useEffect(() => {
    const aoFicarOnline = () => setOnline(true);
    const aoFicarOffline = () => setOnline(false);

    window.addEventListener('online', aoFicarOnline);
    window.addEventListener('offline', aoFicarOffline);
    return () => {
      window.removeEventListener('online', aoFicarOnline);
      window.removeEventListener('offline', aoFicarOffline);
    };
  }, []);

  if (online) return null;

  return (
    <div
      role="status"
      className="text-center text-white small fw-bold py-1 px-2"
      style={{ position: 'fixed', top: 0, left: 0, right: 0, zIndex: 2000, backgroundColor: '#b8860b' }}
    >
      Você está offline. Os dados podem estar desatualizados e novas alterações não serão salvas.
    </div>
  );
}

export default OfflineBanner;
