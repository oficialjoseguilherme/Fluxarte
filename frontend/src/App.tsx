import { Navigate, Route, Routes } from 'react-router'
import Catalogo from './pages/catalogo'
import AdminLayout from './components/adminLayout'
import { GerenciarObras, GerenciarUsuarios, InicioAdmin } from './pages/adminPages'
import CadastroPage from './pages/cadastropage'
import LoginPage from './pages/loginpage'
import PlayerPage from './pages/playerpage'
import PerfilPage from './pages/perfilpage'
import CatalogoLayout from './components/catalogoLayout'
import BuscaLayout from './components/buscaLayout'
import BuscaPage from './pages/busca'
import { BombandoPage, GenerosPage, LancamentoPage } from './pages/explorarCatalogo'
import NovaObraPage from './pages/novaObraPage'
import MeuUira from './pages/meuUira'
import FavoritosProvider from './components/favoritosProvider'
import AcessoPublico from './components/acessoPublico'

export default function App() {
  return (
    <FavoritosProvider>
      <Routes>
        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<InicioAdmin />} />
          <Route path="obras" element={<GerenciarObras />} />
          <Route path="usuarios" element={<GerenciarUsuarios />} />
        </Route>
        <Route path="/register" element={<CadastroPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<Navigate to="/catalogo" replace />} />
        <Route element={<AcessoPublico />}>
          <Route element={<BuscaLayout />}>
            <Route path="/busca" element={<BuscaPage />} />
          </Route>
          <Route path="/assistir/:id" element={<PlayerPage />} />
          <Route path="/assistir" element={<Navigate to="/catalogo" replace />} />
          <Route element={<CatalogoLayout />}>
            <Route path="/catalogo" element={<Catalogo />} />
            <Route path="/bombando" element={<BombandoPage />} />
            <Route path="/lancamento" element={<LancamentoPage />} />
            <Route path="/generos" element={<GenerosPage />} />
            <Route path="/em-breve" element={<Navigate to="/catalogo" replace />} />
          </Route>
        </Route>
        <Route element={<CatalogoLayout />}>
          <Route path="/obras/nova" element={<NovaObraPage />} />
          <Route path="/perfil" element={<PerfilPage />} />
          <Route path="/meu-uira" element={<MeuUira />} />
          <Route path="/meu-uira/add/:id" element={<Navigate to="/meu-uira" replace />} />
        </Route>
        <Route path="*" element={<Navigate to="/catalogo" replace />} />
      </Routes>
    </FavoritosProvider>
  )
}
