import { useEffect, useId, useRef, useState } from 'react'
import { listarObrasEmRevisao } from '../stores/listaRevisao'
import IconButton from './iconButton'

const NOTIFICATION_COUNT = 8

function consultarRevisao(produtorId: string) {
  try {
    return listarObrasEmRevisao(produtorId)
  } catch {
    return null
  }
}

export default function NotificacoesCabecalho({ produtorId }: { produtorId: string | null }) {
  const id = useId()
  const area = useRef<HTMLDivElement>(null)
  const [aberto, setAberto] = useState(false)
  const [obras, setObras] = useState(() => produtorId ? consultarRevisao(produtorId) : null)
  const total = produtorId ? obras?.length ?? 0 : NOTIFICATION_COUNT

  useEffect(() => {
    if (!aberto) return
    function fecharAoClicarFora(event: PointerEvent) {
      if (event.target instanceof Node && !area.current?.contains(event.target)) setAberto(false)
    }
    function fecharAoPressionarEscape(event: KeyboardEvent) {
      if (event.key === 'Escape') setAberto(false)
    }
    document.addEventListener('pointerdown', fecharAoClicarFora)
    document.addEventListener('keydown', fecharAoPressionarEscape)
    return () => {
      document.removeEventListener('pointerdown', fecharAoClicarFora)
      document.removeEventListener('keydown', fecharAoPressionarEscape)
    }
  }, [aberto])

  function alternarRevisao() {
    if (!produtorId) return
    if (!aberto) setObras(consultarRevisao(produtorId))
    setAberto(!aberto)
  }

  return <div ref={area} className="relative">
    <IconButton label={produtorId ? 'Notificações' : `Notificações (${NOTIFICATION_COUNT} não lidas)`}
      aria-expanded={produtorId ? aberto : undefined} aria-controls={produtorId && aberto ? id : undefined}
      onClick={produtorId ? alternarRevisao : undefined}
      className="relative rounded focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--uira-accent)">
      <svg aria-hidden="true" viewBox="0 0 24 24" className="size-6 fill-current">
        <path d="M12 22a2 2 0 0 0 2-2h-4a2 2 0 0 0 2 2m6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4a1.5 1.5 0 0 0-3 0v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1z" />
      </svg>
      {total > 0 && <span aria-hidden="true"
        className="absolute right-0 top-0 h-[17px] min-w-[17px] rounded-full bg-(--uira-badge) px-1 text-center text-[11px] font-bold leading-[17px] text-(--uira-on-badge)">
        {total}
      </span>}
    </IconButton>
    {produtorId && aberto && <section id={id} aria-labelledby={`${id}-titulo`}
      className="absolute right-0 top-full mt-2 w-72 rounded-lg border border-(--uira-ghost-border) bg-(--uira-surface) p-4 text-(--uira-text) shadow-xl max-[760px]:fixed max-[760px]:inset-x-4 max-[760px]:top-14 max-[760px]:w-auto">
      <h2 id={`${id}-titulo`} className="font-bold">Lista de revisão</h2>
      {obras?.length ? <ul className="mt-2 max-h-64 divide-y divide-(--uira-ghost-border) overflow-y-auto text-sm">
        {obras.map(({ chave, obra }) => <li key={chave} className="break-words py-2">{obra.titulo}</li>)}
      </ul> : <p className="mt-2 text-sm text-(--uira-text-muted)">
        {obras ? 'Nenhuma obra na lista de revisão.' : 'Não foi possível carregar a lista neste navegador.'}
      </p>}
    </section>}
  </div>
}
