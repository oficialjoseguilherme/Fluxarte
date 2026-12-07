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
import Placeholder from './pages/placeholderpage'
import NovaObraPage from './pages/novaObraPage'
import MeuUira from './pages/meuUira'
import FavoritosProvider from './components/favoritosProvider'
import { NAV_ITEMS } from './utils/navItens'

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
        <Route element={<BuscaLayout />}>
          <Route path="/busca" element={<BuscaPage />} />
        </Route>
        <Route path="/assistir/:id" element={<PlayerPage />} />
        <Route path="/assistir" element={<Navigate to="/catalogo" replace />} />
        <Route element={<CatalogoLayout />}>
          <Route path="/catalogo" element={<Catalogo />} />
          <Route path="/obras/nova" element={<NovaObraPage />} />
          <Route path="/perfil" element={<PerfilPage />} />
          <Route path="/meu-uira" element={<MeuUira />} />
          {NAV_ITEMS.filter(item => item.path !== '/meu-uira').map(item => <Route key={item.path} path={item.path} element={<Placeholder title={item.label} />} />)}
          <Route path="/meu-uira/add/:id" element={<Navigate to="/meu-uira" replace />} />
        </Route>
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </FavoritosProvider>
  )
}
