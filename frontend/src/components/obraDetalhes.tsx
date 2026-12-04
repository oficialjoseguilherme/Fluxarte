import { useEffect, useState, useSyncExternalStore } from 'react'
import { buscarDetalhesObra } from '../apis/catalogoapi'
import { authStore } from '../stores/authStore'
import type { Obra } from '../types/catalog'
import Button from './button'
import ObraInfo from './obraInfo'
import ObraModalHero from './obraModalHero'
import FichaCinemateca from './fichaCinemateca'

export default function ObraDetalhes({ obra, tituloId }: { obra: Obra; tituloId: string }) {
  const { tokens } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const token = tokens?.accessToken
  const [tentativa, setTentativa] = useState(0)
  const [resultado, setResultado] = useState<{ tentativa: number; obra: Obra | null }>()
  const atual = resultado?.tentativa === tentativa ? resultado : undefined
  const detalhes = atual?.obra ?? obra

  useEffect(() => {
    if (!token) return
    const controller = new AbortController()
    void buscarDetalhesObra(obra.id, token, controller.signal).then(
      dados => { if (!controller.signal.aborted) setResultado({ tentativa, obra: dados }) },
      () => { if (!controller.signal.aborted) setResultado({ tentativa, obra: null }) },
    )
    return () => controller.abort()
  }, [obra.id, token, tentativa])

  return <>
    <ObraModalHero obra={detalhes} tituloId={tituloId} />
    <ObraInfo obra={detalhes} />
    {token && !atual && <p role="status" className="px-6 pb-6 text-sm text-neutral-400 sm:px-12">
      Carregando ficha completa…
    </p>}
    {atual?.obra === null && <div className="space-y-2 px-6 pb-6 sm:px-12">
      <p role="alert">Não foi possível carregar a ficha completa.</p>
      <Button variant="secondary" onClick={() => setTentativa(valor => valor + 1)}>Tentar novamente</Button>
    </div>}
    {detalhes.cinemateca && <FichaCinemateca dados={detalhes.cinemateca} />}
  </>
}
