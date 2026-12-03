import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import usuarioService from '../../services/UsuarioService';
import CardComponent from '../../components/Card/Card';
import './Perfil.css';

function formatarDataCadastro(dataIso) {
  if (!dataIso) return '—';
  const data = new Date(dataIso);
  if (Number.isNaN(data.getTime())) return '—';
  return data.toLocaleDateString('pt-BR', {
    day: '2-digit',
    month: 'long',
    year: 'numeric',
  });
}

function Perfil() {
  const navigate = useNavigate();

  const [usuarioNomeHeader, setUsuarioNomeHeader] = useState(
    localStorage.getItem('usuarioNome') || 'Usuário'
  );
  const usuarioInicial = usuarioNomeHeader.charAt(0).toUpperCase();

  const [carregando, setCarregando] = useState(true);
  const [erroCarregamento, setErroCarregamento] = useState('');

  const [nome, setNome] = useState('');
  const [email, setEmail] = useState('');
  const [criadoEm, setCriadoEm] = useState('');
  const [salvandoPerfil, setSalvandoPerfil] = useState(false);
  const [msgPerfil, setMsgPerfil] = useState({ tipo: '', texto: '' });

  const [senhaAtual, setSenhaAtual] = useState('');
  const [novaSenha, setNovaSenha] = useState('');
  const [confirmarSenha, setConfirmarSenha] = useState('');
  const [salvandoSenha, setSalvandoSenha] = useState(false);
  const [msgSenha, setMsgSenha] = useState({ tipo: '', texto: '' });

  useEffect(() => {
    carregarPerfil();
  }, []);

  const carregarPerfil = async () => {
    try {
      setCarregando(true);
      setErroCarregamento('');
      const resp = await usuarioService.buscarPerfil();
      const dados = resp?.data || {};

      setNome(dados.nome || '');
      setEmail(dados.email || '');
      setCriadoEm(dados.criadoEm || '');

      if (dados.nome) {
        localStorage.setItem('usuarioNome', dados.nome);
        setUsuarioNomeHeader(dados.nome);
      }
    } catch (err) {
      console.error('Erro ao carregar perfil:', err.response?.data || err.message);
      setErroCarregamento(
        err.response?.data?.message || 'Não foi possível carregar os dados do seu perfil.'
      );
    } finally {
      setCarregando(false);
    }
  };

  const handleSalvarPerfil = async (e) => {
    e.preventDefault();
    setMsgPerfil({ tipo: '', texto: '' });

    if (!nome.trim()) {
      setMsgPerfil({ tipo: 'erro', texto: 'Informe o seu nome.' });
      return;
    }

    try {
      setSalvandoPerfil(true);
      const resp = await usuarioService.atualizarPerfil(nome.trim());
      const nomeAtualizado = resp?.data?.nome || nome.trim();

      setNome(nomeAtualizado);
      localStorage.setItem('usuarioNome', nomeAtualizado);
      setUsuarioNomeHeader(nomeAtualizado);

      setMsgPerfil({ tipo: 'sucesso', texto: 'Perfil atualizado com sucesso!' });
    } catch (err) {
      console.error('Erro ao atualizar perfil:', err.response?.data || err.message);
      setMsgPerfil({
        tipo: 'erro',
        texto: err.response?.data?.message || 'Erro ao atualizar o perfil. Tente novamente.',
      });
    } finally {
      setSalvandoPerfil(false);
    }
  };

  const handleAlterarSenha = async (e) => {
    e.preventDefault();
    setMsgSenha({ tipo: '', texto: '' });

    if (novaSenha.length < 6) {
      setMsgSenha({ tipo: 'erro', texto: 'A nova senha deve ter no mínimo 6 caracteres.' });
      return;
    }

    if (novaSenha !== confirmarSenha) {
      setMsgSenha({ tipo: 'erro', texto: 'A nova senha e a confirmação não coincidem.' });
      return;
    }

    try {
      setSalvandoSenha(true);
      const resp = await usuarioService.alterarSenha(senhaAtual, novaSenha);

      setSenhaAtual('');
      setNovaSenha('');
      setConfirmarSenha('');
      setMsgSenha({
        tipo: 'sucesso',
        texto: resp?.data?.message || 'Senha alterada com sucesso!',
      });
    } catch (err) {
      console.error('Erro ao alterar senha:', err.response?.data || err.message);
      setMsgSenha({
        tipo: 'erro',
        texto: err.response?.data?.message || 'Não foi possível alterar a senha. Verifique a senha atual.',
      });
    } finally {
      setSalvandoSenha(false);
    }
  };

  const handleLogout = () => {
    localStorage.clear();
    navigate('/');
  };

  return (
    <div className="dashboard-layout d-flex text-white min-vh-100">

      <aside className="p-3 border-end border-secondary d-flex flex-column" style={{ width: '20%', backgroundColor: 'var(--secondary-color)' }}>
        <h3 className="text-primary font-weight-bold mb-4">Mercúrio</h3>
        <nav className="nav flex-column gap-2">
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/dashboard')}>Dashboard</button>
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/transacoes')}>Transações</button>
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/relatorios')}>Relatórios</button>
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/categorias')}>Categorias</button>
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/carteiras')}>Carteiras</button>
          <button className="btn btn-primary text-start w-100">Perfil</button>
        </nav>
      </aside>

      <main className="flex-grow-1 d-flex flex-column">

        <header className="p-3 border-secondary d-flex justify-content-between align-items-center" style={{ backgroundColor: 'transparent' }}>
          <h4 className="m-0">Perfil</h4>
          <div className="d-flex align-items-center gap-3">
            <div className="d-flex align-items-center gap-2">
              <div className="rounded-circle text-white d-flex align-items-center justify-content-center fw-bold" style={{ width: '2.3rem', height: '2.3rem' }}>
                {usuarioInicial}
              </div>
              <span>{usuarioNomeHeader}</span>
            </div>
            <button className="btn btn-danger btn-sm" onClick={handleLogout}>Sair</button>
          </div>
        </header>

        <div className="p-4 flex-grow-1">
          {erroCarregamento ? (
            <div className="alert alert-danger">{erroCarregamento}</div>
          ) : carregando ? (
            <div className="d-flex flex-column align-items-center justify-content-center py-5">
              <div className="spinner-border text-primary mb-3" role="status"></div>
              <p>Carregando informações do perfil...</p>
            </div>
          ) : (
            <>
              {/* Resumo da Conta */}
              <CardComponent variant="painel" className="mb-4">
                <div className="d-flex flex-wrap align-items-center justify-content-between gap-3">
                  <div className="d-flex align-items-center gap-3">
                    <div className="perfil-avatar-grande">
                      {usuarioInicial}
                    </div>
                    <div>
                      <h4 className="mb-1 fw-bold">{usuarioNomeHeader}</h4>
                      <div className="text-white-50">{email}</div>
                      {criadoEm && (
                        <small className="text-white-50 d-block mt-1">
                          Membro desde {formatarDataCadastro(criadoEm)}
                        </small>
                      )}
                    </div>
                  </div>

                  <button
                    className="btn btn-secondary btn-sm"
                    onClick={() => navigate('/carteiras')}
                  >
                    Gerenciar Carteiras
                  </button>
                </div>
              </CardComponent>

              <div className="row">
                {/* Dados Pessoais */}
                <div className="col-lg-6 mb-4">
                  <CardComponent variant="painel" title="Dados Pessoais" className="h-100">
                    <form onSubmit={handleSalvarPerfil} className="d-flex flex-column h-100">
                      <div className="mb-3">
                        <label className="form-label">Nome completo</label>
                        <input
                          type="text"
                          className="form-control campo-glass"
                          value={nome}
                          onChange={(e) => {
                            setNome(e.target.value);
                            setMsgPerfil({ tipo: '', texto: '' });
                          }}
                          maxLength={100}
                          required
                        />
                      </div>

                      <div className="mb-3">
                        <label className="form-label">E-mail</label>
                        <input
                          type="email"
                          className="form-control campo-glass"
                          value={email}
                          disabled
                        />
                        <small className="text-white-50">
                          O e-mail de acesso não pode ser alterado.
                        </small>
                      </div>

                      {msgPerfil.texto && (
                        <div className={`small mb-3 ${msgPerfil.tipo === 'sucesso' ? 'text-success' : 'text-danger'}`}>
                          {msgPerfil.texto}
                        </div>
                      )}

                      <div className="mt-auto">
                        <button type="submit" className="btn btn-primary w-100" disabled={salvandoPerfil}>
                          {salvandoPerfil ? 'Salvando...' : 'Salvar Alterações'}
                        </button>
                      </div>
                    </form>
                  </CardComponent>
                </div>

                {/* Segurança / Alterar Senha */}
                <div className="col-lg-6 mb-4">
                  <CardComponent variant="painel" title="Alterar Senha" className="h-100">
                    <form onSubmit={handleAlterarSenha} className="d-flex flex-column h-100">
                      <div className="mb-3">
                        <label className="form-label">Senha atual</label>
                        <input
                          type="password"
                          className="form-control campo-glass"
                          value={senhaAtual}
                          onChange={(e) => {
                            setSenhaAtual(e.target.value);
                            setMsgSenha({ tipo: '', texto: '' });
                          }}
                          placeholder="Digite sua senha atual"
                          required
                        />
                      </div>

                      <div className="mb-3">
                        <label className="form-label">Nova senha</label>
                        <input
                          type="password"
                          className="form-control campo-glass"
                          value={novaSenha}
                          onChange={(e) => {
                            setNovaSenha(e.target.value);
                            setMsgSenha({ tipo: '', texto: '' });
                          }}
                          placeholder="Mínimo de 6 caracteres"
                          required
                        />
                      </div>

                      <div className="mb-3">
                        <label className="form-label">Confirmar nova senha</label>
                        <input
                          type="password"
                          className="form-control campo-glass"
                          value={confirmarSenha}
                          onChange={(e) => {
                            setConfirmarSenha(e.target.value);
                            setMsgSenha({ tipo: '', texto: '' });
                          }}
                          placeholder="Repita a nova senha"
                          required
                        />
                      </div>

                      {msgSenha.texto && (
                        <div className={`small mb-3 ${msgSenha.tipo === 'sucesso' ? 'text-success' : 'text-danger'}`}>
                          {msgSenha.texto}
                        </div>
                      )}

                      <div className="mt-auto">
                        <button type="submit" className="btn btn-primary w-100" disabled={salvandoSenha}>
                          {salvandoSenha ? 'Alterando senha...' : 'Atualizar Senha'}
                        </button>
                      </div>
                    </form>
                  </CardComponent>
                </div>
              </div>
            </>
          )}
        </div>
      </main>
    </div>
  );
}

export default Perfil;