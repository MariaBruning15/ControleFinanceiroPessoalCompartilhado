import BaseService from './BaseService';

class AuthService extends BaseService {
  constructor() {
    super('/auth');
  }

  async login(email, senha) {
    const resposta = await this.api.post(`${this.endPoint}/login`, { email, senha });
    if (resposta.data && resposta.data.token) {
      localStorage.setItem('token', resposta.data.token);
      localStorage.setItem('usuarioId', resposta.data.id); // só para exibir/comparar na UI; NÃO autentica
      localStorage.setItem('usuarioNome', resposta.data.nome);
    }
    return resposta;
  }

  async cadastrar(nome, email, senha) {
    const resposta = await this.api.post(`${this.endPoint}/register`, {
      nome: nome,
      email: email,
      senha: senha
    });
    return resposta;
  }
}

const authService = new AuthService();

export default authService;
