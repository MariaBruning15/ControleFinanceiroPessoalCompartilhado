import { Navigate } from 'react-router-dom';

// Lê o "exp" do JWT só para evitar mostrar telas protegidas com token vencido.
// IMPORTANTE: isto é conveniência de UX. A segurança real é a validação da assinatura no backend.
function tokenVigente() {
  const token = localStorage.getItem('token');
  if (!token) return false;

  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const { exp } = JSON.parse(atob(payload));
    return typeof exp === 'number' && exp * 1000 > Date.now();
  } catch (e) {
    return false;
  }
}

export function PrivateRoute({ children }) {
  if (!tokenVigente()) {
    localStorage.clear();
    return <Navigate to="/" replace />;
  }
  return children;
}
