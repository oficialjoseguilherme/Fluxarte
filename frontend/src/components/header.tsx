import { useSyncExternalStore, type ReactNode } from 'react'
import { FaPlus } from 'react-icons/fa'
import { NavLink } from 'react-router'
import { useScrolledPast } from '../actions/useScrolledPast'
import IconButton from './iconButton'
import Button from './button'
import { authStore } from '../stores/authStore'
import { NAV_ITEMS } from '../utils/navItens'
import { ehProdutor } from '../utils/perfilUsuario'

const NOTIFICATION_COUNT = 8


export default function Header({ campoBusca }: { campoBusca?: ReactNode }) {
  const scrolled = useScrolledPast()
  const { tokens, visitante } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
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
            {NAV_ITEMS.filter(item => !visitante || item.path !== '/meu-uira').map(item => <li key={item.path}><NavLink to={item.path} className={({ isActive }) => `block whitespace-nowrap rounded-full px-2 py-[7px] text-xs font-semibold transition-colors hover:bg-(--uira-ghost-bg) ${isActive ? 'bg-(--uira-ghost-bg) text-(--uira-text)' : 'text-(--uira-label)'}`}>{item.label}</NavLink></li>)}
          </ul>
        </nav>
      </div>
      {campoBusca && <div className="flex min-w-0 items-center gap-1 max-[760px]:col-span-2 max-[760px]:col-start-1 max-[760px]:row-start-2 max-[760px]:self-start">
        {adicionarObra}
        <div className="min-w-0 flex-1">{campoBusca}</div>
      </div>}
      <div className={`flex min-w-0 items-center gap-1 ${campoBusca ? 'max-[760px]:col-start-2 max-[760px]:row-start-1' : ''}`}>
        {!campoBusca && adicionarObra}
        {!campoBusca && <NavLink to="/busca" aria-label="Buscar" className="flex items-center rounded p-[6px] hover:opacity-80 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--uira-accent)"><svg aria-hidden="true" viewBox="0 0 24 24" className="h-6 w-6 fill-current"><path d="M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19zM9.5 14A4.5 4.5 0 1 1 14 9.5 4.5 4.5 0 0 1 9.5 14" /></svg></NavLink>}
        {visitante ? <Button to="/login" variant="primary" size="form">Entrar</Button> : <>
        <IconButton label={`Notificações (${NOTIFICATION_COUNT} não lidas)`} className="relative"><svg aria-hidden="true" viewBox="0 0 24 24" className="h-6 w-6 fill-current"><path d="M12 22a2 2 0 0 0 2-2h-4a2 2 0 0 0 2 2m6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4a1.5 1.5 0 0 0-3 0v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1z" /></svg><span aria-hidden="true" className="absolute right-0 top-0 h-[17px] min-w-[17px] rounded-full bg-(--uira-badge) px-1 text-(--uira-on-badge) text-center text-[11px] font-bold leading-[17px]">{NOTIFICATION_COUNT}</span></IconButton>
        <NavLink to="/perfil" aria-label="Minha Conta" className="flex items-center gap-[2px] pl-[10px] rounded hover:opacity-80 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--uira-accent)"><img src="/Kick.png" alt="" className="h-8 w-8 rounded" /><svg aria-hidden="true" viewBox="0 0 24 24" className="h-6 w-6 fill-current"><path d="m7 10 5 5 5-5z" /></svg></NavLink>
        </>}
      </div>
    </header>
  )
}
