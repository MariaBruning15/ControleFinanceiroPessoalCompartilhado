import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import categoriaService from '../../services/CategoriaService';
import CardComponent from '../../components/Card/Card';
import './Categorias.css';

function Categorias() {
  const navigate = useNavigate();

  const usuarioNome = localStorage.getItem('usuarioNome') || 'Usuário';
  const usuarioInicial = usuarioNome.charAt(0).toUpperCase();

  const [categorias, setCategorias] = useState([]);
  const [carregando, setCarregando] = useState(true);
  const [salvando, setSalvando] = useState(false);

  const [nome, setNome] = useState('');
  const [tipo, setTipo] = useState('RECEITA');
  const [erro, setErro] = useState('');

  useEffect(() => {
    carregarCategorias();
  }, []);

  const carregarCategorias = async () => {
    try {
      setCarregando(true);
      const resp = await categoriaService.listar();
      setCategorias(Array.isArray(resp?.data) ? resp.data : []);
    } catch (erro) {
      console.error('Erro ao carregar categorias:', erro);
    } finally {
      setCarregando(false);
    }
  };

  const handleCriarCategoria = async (e) => {
    e.preventDefault();
    setErro('');

    if (!nome.trim()) {
      setErro('Informe um nome para a categoria.');
      return;
    }

    try {
      setSalvando(true);
      await categoriaService.criar({ nome: nome.trim(), tipo });
      setNome('');
      setTipo('RECEITA');
      await carregarCategorias();
    } catch (erroReq) {
      const dadosErro = erroReq.response?.data;
      console.error('Erro ao criar categoria:', dadosErro || erroReq.message);
      setErro(dadosErro?.message || 'Erro ao criar categoria. Verifique os dados e tente novamente.');
    } finally {
      setSalvando(false);
    }
  };

  const handleRemoverCategoria = async (categoria) => {
    if (!window.confirm(`Remover a categoria "${categoria.nome}"?`)) {
      return;
    }
    try {
      await categoriaService.remover(categoria.id);
      await carregarCategorias();
    } catch (erroReq) {
      const dadosErro = erroReq.response?.data;
      alert(dadosErro?.message || 'Não foi possível remover essa categoria.');
    }
  };

  const handleLogout = () => {
    localStorage.clear();
    navigate('/');
  };

  const categoriasReceita = categorias.filter((c) => c.tipo === 'RECEITA');
  const categoriasDespesa = categorias.filter((c) => c.tipo === 'DESPESA');

  return (
    <div className="dashboard-layout d-flex text-white min-vh-100">

      <aside className="p-3 border-end border-secondary d-flex flex-column" style={{ width: '20%', backgroundColor: 'var(--secondary-color)' }}>
        <h3 className="text-primary font-weight-bold mb-4">Mercúrio</h3>
        <nav className="nav flex-column gap-2">
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/dashboard')}>Dashboard</button>
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/transacoes')}>Transações</button>
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/relatorios')}>Relatórios</button>
          <button className="btn btn-primary text-start w-100" onClick={() => navigate('/categorias')}>Categorias</button>
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/carteiras')}>Carteiras</button>
          <button className="btn btn-secondary text-start w-100" onClick={() => navigate('/perfil')}>Perfil</button>
        </nav>
      </aside>

      <main className="flex-grow-1 d-flex flex-column">

        <header className="p-3 border-secondary d-flex justify-content-between align-items-center" style={{ backgroundColor: 'transparent' }}>
          <h4 className="m-0">Categorias</h4>
          <div className="d-flex align-items-center gap-3">
            <div className="d-flex align-items-center gap-2">
              <div className="rounded-circle text-white d-flex align-items-center justify-content-center fw-bold" style={{ width: '2.3rem', height: '2.3rem' }}>
                {usuarioInicial}
              </div>
              <span>{usuarioNome}</span>
            </div>
            <button className="btn btn-danger btn-sm" onClick={handleLogout}>Sair</button>
          </div>
        </header>

        <div className="p-4 flex-grow-1">
          <div className="row">
            <div className="col-lg-4 mb-4">
              <CardComponent variant="painel" title="Nova Categoria" className="h-100">
                <form onSubmit={handleCriarCategoria}>
                  <div className="mb-3">
                    <label className="form-label">Nome</label>
                    <input
                      type="text"
                      className="form-control campo-glass"
                      value={nome}
                      onChange={(e) => setNome(e.target.value)}
                      placeholder="Ex: Alimentação, Salário..."
                    />
                  </div>
                  <div className="mb-3">
                    <label className="form-label">Tipo</label>
                    <select className="form-select campo-glass" value={tipo} onChange={(e) => setTipo(e.target.value)}>
                      <option value="RECEITA">Receita</option>
                      <option value="DESPESA">Despesa</option>
                    </select>
                  </div>
                  {erro && <div className="text-danger mb-3 small">{erro}</div>}
                  <button type="submit" className="btn btn-primary w-100" disabled={salvando}>
                    {salvando ? 'Salvando...' : 'Adicionar Categoria'}
                  </button>
                </form>
              </CardComponent>
            </div>

            <div className="col-lg-8 mb-4">
              <CardComponent variant="painel" title="Categorias Cadastradas" className="h-100">
                {carregando ? (
                  <div className="d-flex flex-column align-items-center justify-content-center py-5">
                    <div className="spinner-border text-primary mb-3" role="status"></div>
                    <p>Carregando categorias...</p>
                  </div>
                ) : categorias.length === 0 ? (
                  <p className="text-white-50 text-center py-4 mb-0">Nenhuma categoria cadastrada ainda.</p>
                ) : (
                  <div className="row g-4">
                    <div className="col-md-6">
                      <h6 className="text-success">Receitas</h6>
                      <ul className="list-group list-group-flush mb-0">
                        {categoriasReceita.length === 0 && (
                          <li className="list-group-item bg-transparent text-white-50 border-secondary px-0">Nenhuma</li>
                        )}
                        {categoriasReceita.map((cat) => (
                          <li key={cat.id} className="list-group-item bg-transparent text-white d-flex justify-content-between align-items-center border-secondary px-0">
                            {cat.nome}
                            <button className="btn btn-sm btn-danger" onClick={() => handleRemoverCategoria(cat)}>
                              Remover
                            </button>
                          </li>
                        ))}
                      </ul>
                    </div>
                    <div className="col-md-6 categorias-coluna-divisoria">
                      <h6 className="text-danger">Despesas</h6>
                      <ul className="list-group list-group-flush mb-0">
                        {categoriasDespesa.length === 0 && (
                          <li className="list-group-item bg-transparent text-white-50 border-secondary px-0">Nenhuma</li>
                        )}
                        {categoriasDespesa.map((cat) => (
                          <li key={cat.id} className="list-group-item bg-transparent text-white d-flex justify-content-between align-items-center border-secondary px-0">
                            {cat.nome}
                            <button className="btn btn-sm btn-danger" onClick={() => handleRemoverCategoria(cat)}>
                              Remover
                            </button>
                          </li>
                        ))}
                      </ul>
                    </div>
                  </div>
                )}
              </CardComponent>
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}

export default Categorias;