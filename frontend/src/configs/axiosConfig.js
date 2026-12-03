import axios from 'axios';

export const api = axios.create({
  baseURL: (process.env.REACT_APP_API_URL || 'http://localhost:8080').replace(/\/+$/, ''),
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    const usuarioId = localStorage.getItem('usuarioId');

    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    if (usuarioId) {
      config.headers['X-Usuario-Id'] = usuarioId;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 403) {
      console.warn('Acesso negado ou token inválido.');
    }
    return Promise.reject(error);
  }
);

export default api;