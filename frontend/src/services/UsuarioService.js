import BaseService from './BaseService';

class UsuarioService extends BaseService {
  constructor() {
    super('/usuarios');
  }

  async buscarPerfil() {
    const resposta = await this.api.get(`${this.endPoint}/me`);
    return resposta;
  }

  async solicitarRecuperacaoSenha(email) {
    const resposta = await this.api.post('/senha/esqueci-senha', { email });
    return resposta;
  }

  async redefinirSenha(token, novaSenha) {
    const resposta = await this.api.post('/senha/redefinir', {
      token,
      novaSenha
    });
    return resposta;
  }

  async alterarSenha(senhaAtual, novaSenha) {
    const resposta = await this.api.patch(`${this.endPoint}/me/password`, {
      currentPassword: senhaAtual,
      newPassword: novaSenha
    });
    return resposta;
  }

  async atualizarPerfil(nome) {
    const resposta = await this.api.put(`${this.endPoint}/me`, { nome });
    return resposta;
  }
  
}



const usuarioService = new UsuarioService();

export default usuarioService;