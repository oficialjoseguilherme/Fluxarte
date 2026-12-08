import { useSyncExternalStore, type ReactNode } from 'react'
import { FaPlus } from 'react-icons/fa'
import { NavLink, useLocation } from 'react-router'
import { useScrolledPast } from '../actions/useScrolledPast'
import NotificacoesCabecalho from './notificacoesCabecalho'
import Button from './button'
import FotoPerfil from './fotoPerfil'
import { authStore } from '../stores/authStore'
import { NAV_ITEMS } from '../utils/navItens'
import { ehProdutor, identificarProdutor } from '../utils/perfilUsuario'



export default function Header({ campoBusca }: { campoBusca?: ReactNode }) {
  const scrolled = useScrolledPast()
  const location = useLocation()
  const { tokens, visitante } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const linksCatalogo = NAV_ITEMS.filter(item => !visitante || item.path !== '/meu-uira')
  const produtorId = identificarProdutor(tokens?.accessToken)
  const adicionarObra = ehProdutor(tokens?.accessToken) && (
    <NavLink to="/obras/nova" aria-label="Adicionar obra"
      className="flex shrink-0 items-center rounded p-[6px] hover:opacity-80 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--uira-accent)">
      <FaPlus aria-hidden="true" className="size-6" />
    </NavLink>
  )
  return (
    <header className={`fixed inset-x-0 top-0 z-[999] h-[56px] items-center gap-x-5 px-7 text-(--uira-text) transition-colors duration-200 motion-reduce:transition-none max-[760px]:px-[15px] ${scrolled || campoBusca ? 'bg-(--uira-bg)' : 'bg-linear-to-b from-(--uira-bg) to-transparent'} ${campoBusca ? 'grid grid-cols-[minmax(0,1fr)_280px_auto] max-[760px]:h-[108px] max-[760px]:grid-cols-[minmax(0,1fr)_auto] max-[760px]:grid-rows-[56px_52px]' : 'flex justify-between'}`}>
      <div className="flex min-w-0 flex-1 items-center gap-6">
        <NavLink to="/catalogo" aria-label="Uirá — início" className="flex shrink-0 items-center rounded focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--uira-accent)">
          <img src="/uira-logo.png" alt="Uirá" width={54} height={40} className="h-10 w-[54px] object-contain object-center" />
        </NavLink>
        <nav aria-label="Principal" className="min-w-0 overflow-hidden max-[820px]:hidden">
          <ul className="m-0 flex list-none items-center gap-1 p-0">
            {linksCatalogo.map(item => <li key={item.path}><NavLink to={item.path} className={({ isActive }) => `block whitespace-nowrap rounded-full px-2 py-[7px] text-xs font-semibold transition-colors hover:bg-(--uira-ghost-bg) ${isActive ? 'bg-(--uira-ghost-bg) text-(--uira-text)' : 'text-(--uira-label)'}`}>{item.label}</NavLink></li>)}
          </ul>
        </nav>
        <details key={location.key} className="relative hidden text-xs max-[820px]:block">
          <summary className="cursor-pointer rounded px-2 py-2 font-semibold focus-visible:outline-2 focus-visible:outline-(--uira-accent)">Catálogo</summary>
          <nav aria-label="Principal" className="absolute top-full left-0 mt-2 w-max rounded-lg border border-(--uira-ghost-border) bg-(--uira-surface) p-1 shadow-xl">
            <ul>
              {linksCatalogo.map(item => <li key={item.path}>
                <NavLink to={item.path} className={({ isActive }) => `block rounded px-3 py-2.5 font-semibold hover:bg-(--uira-ghost-bg) focus-visible:outline-2 focus-visible:outline-(--uira-accent) ${isActive ? 'bg-(--uira-ghost-bg)' : 'text-(--uira-label)'}`}>
                  {item.label}
                </NavLink>
              </li>)}
            </ul>
          </nav>
        </details>
      </div>
      {campoBusca && <div className="flex min-w-0 items-center gap-1 max-[760px]:col-span-2 max-[760px]:col-start-1 max-[760px]:row-start-2 max-[760px]:self-start">
        {adicionarObra}
        <div className="min-w-0 flex-1">{campoBusca}</div>
      </div>}
      <div className={`flex min-w-0 items-center gap-1 ${campoBusca ? 'max-[760px]:col-start-2 max-[760px]:row-start-1' : ''}`}>
        {!campoBusca && adicionarObra}
        {!campoBusca && <NavLink to="/busca" aria-label="Buscar" className="flex items-center rounded p-[6px] hover:opacity-80 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--uira-accent)"><svg aria-hidden="true" viewBox="0 0 24 24" className="h-6 w-6 fill-current"><path d="M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19zM9.5 14A4.5 4.5 0 1 1 14 9.5 4.5 4.5 0 0 1 9.5 14" /></svg></NavLink>}
        {visitante ? <Button to="/login" variant="primary" size="form">Entrar</Button> : <>
        <NotificacoesCabecalho key={`${location.key}:${produtorId ?? ''}`} produtorId={produtorId} />
        <NavLink to="/perfil" aria-label="Minha Conta" className="flex items-center gap-[2px] pl-[10px] rounded hover:opacity-80 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--uira-accent)"><FotoPerfil accessToken={tokens?.accessToken} className="h-8 w-8 rounded object-cover" /><svg aria-hidden="true" viewBox="0 0 24 24" className="h-6 w-6 fill-current"><path d="m7 10 5 5 5-5z" /></svg></NavLink>
        </>}
      </div>
    </header>
  )
}
