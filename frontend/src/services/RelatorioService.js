
import BaseService from './BaseService';

class RelatorioService extends BaseService {
  constructor() {
    super('/carteiras');
  }

  async resumoMensal(walletId, mes) {
    const query = mes ? `?mes=${encodeURIComponent(mes)}` : '';

    return await this.api.get(
      `${this.endPoint}/${walletId}/relatorios/mensal${query}`
    );
  }

  async analisarComIA(walletId, mes) {
  const query = mes ? `?mes=${encodeURIComponent(mes)}` : '';

  return await this.api.post(
    `${this.endPoint}/${walletId}/relatorios/analise-ia${query}`
  );
}

}

const relatorioService = new RelatorioService();

export default relatorioService;
