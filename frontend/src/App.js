import './App.css'
import Login from './pages/Login/Login'
import Cadastro from './pages/Cadastro/Cadastro'
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import RecuperarSenha from './pages/RecuperarSenha/RecuperarSenha';
import RedefinirSenha from './pages/RedefinirSenha/RedefinirSenha';
import Dashboard from './pages/Dashboard/Dashboard';
import Categorias from './pages/Categorias/Categorias';
import Carteiras from './pages/Carteiras/Carteiras';
import Transacoes from './pages/Transacoes/Transacoes';
import Relatorios from './pages/Relatorios/Relatorios';
import Perfil from './pages/Perfil/Perfil';
import AlterarSenha from './pages/AlterarSenha/AlterarSenha';
import { PrivateRoute } from './routes/PrivateRouter';
import OfflineBanner from './components/OfflineBanner/OfflineBanner';

function App() {
  return (
    <BrowserRouter>
      <OfflineBanner />
      <Routes>
        <Route path="/" element={<Login />} />
        <Route path="/cadastro" element={<Cadastro />} />
        <Route path="/recuperar-senha" element={<RecuperarSenha />} />
        <Route path="/redefinir-senha" element={<RedefinirSenha />} />
        <Route path="/dashboard" element={<PrivateRoute><Dashboard /></PrivateRoute>} />
        <Route path="/categorias" element={<PrivateRoute><Categorias /></PrivateRoute>} />
        <Route path="/carteiras" element={<PrivateRoute><Carteiras /></PrivateRoute>} />
        <Route path="/transacoes" element={<PrivateRoute><Transacoes /></PrivateRoute>} />
        <Route path="/relatorios" element={<PrivateRoute><Relatorios /></PrivateRoute>} />
        <Route path="/perfil" element={<PrivateRoute><Perfil /></PrivateRoute>} />
        <Route path="/app/perfil/senha" element={<PrivateRoute><AlterarSenha /></PrivateRoute>} />
        <Route path="/redefinir-senha/:token" element={<RedefinirSenha />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App