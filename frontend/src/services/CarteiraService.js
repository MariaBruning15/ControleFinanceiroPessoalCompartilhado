import BaseService from './BaseService';

class CarteiraService extends BaseService {
  constructor() {
    super('/carteiras');
  }

  async listar() {
    return await this.api.get(this.endPoint);
  }

  async criar(dados) {
    return await this.api.post(this.endPoint, dados);
  }

  // ----- Compartilhamento (membros da carteira) -----

  async listarMembros(id) {
    return await this.api.get(`${this.endPoint}/${id}/members`);
  }

  async adicionarMembro(id, email, papel) {
    return await this.api.post(`${this.endPoint}/${id}/members`, { email, papel });
  }

  async alterarPapel(id, usuarioId, papel) {
    return await this.api.patch(`${this.endPoint}/${id}/members/${usuarioId}`, { papel });
  }

  async removerMembro(id, usuarioId) {
    return await this.api.delete(`${this.endPoint}/${id}/members/${usuarioId}`);
  }

  // Canal em tempo real (SSE), em 2 passos:
  //  1) POST autenticado (Bearer) pede um ticket de uso único (vale 30 s);
  //  2) o EventSource usa o ticket na URL, pois não consegue enviar cabeçalhos.
  // Assim nem o JWT nem o id do usuário aparecem na URL.
  async emitirTicketEventos(id) {
    return await this.api.post(`${this.endPoint}/${id}/eventos/ticket`);
  }

  urlEventos(id, ticket) {
    return `${this.api.defaults.baseURL}${this.endPoint}/${id}/eventos?ticket=${encodeURIComponent(ticket)}`;
  }

  async remover(id) {
    return await this.api.delete(`${this.endPoint}/${id}`);
  }
}

const carteiraService = new CarteiraService();

export default carteiraService;
