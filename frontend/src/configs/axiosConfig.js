import axios from 'axios';

export const api = axios.create({
  baseURL: (process.env.REACT_APP_API_URL || 'http://localhost:8080').replace(/\/+$/, ''),
  headers: {
    'Content-Type': 'application/json',
  },
});


const ROTAS_PUBLICAS = ['/auth/login', '/auth/register', '/senha/esqueci-senha', '/senha/redefinir'];

api.interceptors.request.use(
  (config) => {
    const url = config.url || '';
    const ehPublica = ROTAS_PUBLICAS.some((r) => url.startsWith(r));
    const token = localStorage.getItem('token');
    if (token && !ehPublica) {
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

    if (status === 401 && !ehRotaPublica) {
      localStorage.clear();
      window.location.assign('/');
    }
    return Promise.reject(error);
  }
);

export default api;
