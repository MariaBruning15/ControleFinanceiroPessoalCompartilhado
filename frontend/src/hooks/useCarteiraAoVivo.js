import { useState, useEffect, useRef } from 'react';
import carteiraService from '../services/CarteiraService';

const ESPERA_INICIAL_MS = 2000;
const ESPERA_MAXIMA_MS = 30000;

/**
 * Conecta ao canal em tempo real (SSE) da carteira e devolve:
 *  - conectado:  true enquanto a conexão está aberta
 *  - online:     membros com a carteira aberta agora [{ usuarioId, nome }]
 *  - atividades: últimas ações dos membros [{ acao, tipo, descricao, valor, usuarioNome, ... }]
 *
 * Callbacks opcionais:
 *  - onTransacao(evento): chamado a cada transação criada/editada/removida por qualquer membro
 *  - onReconectar():      chamado quando a conexão volta depois de uma queda
 *                         (eventos podem ter sido perdidos, então vale recarregar os dados)
 *
 * Segurança: a cada conexão o hook pede um ticket de uso único (POST autenticado com Bearer).
 * Como o ticket é consumido na primeira conexão, a reconexão automática do EventSource não
 * serviria (reaproveitaria um ticket já usado); por isso a reconexão é feita aqui, com um
 * ticket novo e espera crescente (backoff).
 */
export default function useCarteiraAoVivo(walletId, { onTransacao, onReconectar } = {}) {
  const [conectado, setConectado] = useState(false);
  const [online, setOnline] = useState([]);
  const [atividades, setAtividades] = useState([]);

  // Guarda os callbacks mais recentes sem reabrir a conexão a cada render
  const callbacks = useRef({});
  callbacks.current = { onTransacao, onReconectar };

  useEffect(() => {
    if (!walletId || !localStorage.getItem('token')) return undefined;

    let encerrado = false;
    let fonte = null;
    let temporizador = null;
    let espera = ESPERA_INICIAL_MS;
    let caiu = false;

    const agendarReconexao = () => {
      if (encerrado) return;
      caiu = true;
      setConectado(false);
      temporizador = setTimeout(conectar, espera);
      espera = Math.min(espera * 2, ESPERA_MAXIMA_MS);
    };

    async function conectar() {
      if (encerrado) return;

      let ticket;
      try {
        const resposta = await carteiraService.emitirTicketEventos(walletId);
        ticket = resposta.data.ticket;
      } catch (erro) {
        agendarReconexao();
        return;
      }
      if (encerrado) return;

      fonte = new EventSource(carteiraService.urlEventos(walletId, ticket));

      fonte.onopen = () => {
        espera = ESPERA_INICIAL_MS;
        setConectado(true);
        if (caiu) {
          caiu = false;
          callbacks.current.onReconectar?.();
        }
      };

      fonte.onerror = () => {
        // Descarta esta conexão (o ticket dela já foi gasto) e tenta de novo com ticket novo.
        fonte.close();
        agendarReconexao();
      };

      fonte.addEventListener('presenca', (e) => {
        try {
          setOnline(JSON.parse(e.data));
        } catch (erro) {
          console.error('Evento de presença inválido:', erro);
        }
      });

      fonte.addEventListener('transacao', (e) => {
        try {
          const evento = JSON.parse(e.data);
          setAtividades((anteriores) => [evento, ...anteriores].slice(0, 5));
          callbacks.current.onTransacao?.(evento);
        } catch (erro) {
          console.error('Evento de transação inválido:', erro);
        }
      });
    }

    conectar();

    return () => {
      encerrado = true;
      clearTimeout(temporizador);
      if (fonte) fonte.close();
      setConectado(false);
      setOnline([]);
      setAtividades([]);
    };
  }, [walletId]);

  return { conectado, online, atividades };
}
