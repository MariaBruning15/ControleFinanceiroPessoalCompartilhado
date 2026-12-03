import axios from 'axios';

export const api = axios.create({
  baseURL: (process.env.REACT_APP_API_URL || 'http://localhost:8080').replace(/\/+$/, ''),
  headers: {
    'Content-Type': 'application/json',
  },
});

// Anexa o JWT. A identidade do usuário vem SOMENTE do token assinado pelo servidor
// (o cabeçalho X-Usuario-Id podia ser forjado por qualquer cliente e foi removido).
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const url = error.config?.url || '';
    const ehRotaPublica = url.startsWith('/auth/') || url.startsWith('/senha/');

    // Token ausente/expirado/inválido: encerra a sessão local e volta para o login.
    // (401 do próprio /auth/login significa "senha errada" e não deve redirecionar.)
    if (status === 401 && !ehRotaPublica) {
      localStorage.clear();
      window.location.assign('/');
    }
    return Promise.reject(error);
  }
);

export default api;
