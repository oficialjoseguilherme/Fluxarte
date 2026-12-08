import { useSyncExternalStore } from 'react'
import { Link, Navigate, NavLink, Outlet } from 'react-router'
import { authStore } from '../stores/authStore'
import { ehAdmin } from '../utils/perfilUsuario'
import BotaoSair from './botaoSair'

export default function AdminLayout() {
  const { tokens } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  if (!tokens) return <Navigate to="/login" replace />
  if (!ehAdmin(tokens.accessToken)) return <Navigate to="/catalogo" replace />

  return <div className="min-h-screen bg-(--uira-bg) text-(--uira-text)">
    <header className="border-b border-(--uira-ghost-border) bg-(--uira-surface)">
      <div className="mx-auto flex max-w-5xl flex-wrap items-center gap-x-8 gap-y-3 px-5 py-4">
        <Link to="/admin" className="flex items-center gap-3 font-bold">
          <img src="/uira-logo.png" alt="Uirá" className="h-9 w-12 object-contain" />
          Administração
        </Link>
        <nav aria-label="Administração" className="flex flex-wrap gap-2 text-sm">
          {[['/admin', 'Início'], ['/admin/obras', 'Gerenciar obras'], ['/admin/usuarios', 'Gerenciar usuários']].map(([rota, rotulo]) =>
            <NavLink key={rota} to={rota} end className={({isActive}) =>
              `rounded-md px-3 py-2 hover:bg-(--uira-ghost-bg) ${isActive ? 'bg-(--uira-secondary) font-semibold' : ''}`}>{rotulo}</NavLink>)}
        </nav>
        <BotaoSair className="ml-auto" />
      </div>
    </header>
    <main className="mx-auto max-w-5xl space-y-6 px-5 py-8">
      <Outlet context={tokens.accessToken} />
    </main>
  </div>
}
