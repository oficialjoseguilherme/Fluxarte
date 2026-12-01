import { useEffect, useRef, useState, useSyncExternalStore } from 'react'
import type { ReactNode } from 'react'
import { listarFavoritos, atualizarFavorito } from '../apis/favoritosApi'
import { authStore } from '../stores/authStore'
import { FavoritosContext } from '../stores/favoritosContext'
import type { ListaFavoritos } from '../stores/favoritosContext'
import type { Obra } from '../types/catalog'

const ordem = new Intl.Collator('pt-BR', { sensitivity: 'accent' })

function FavoritosDaConta({ token, children }: { token: string; children: ReactNode }) {
  const [lista, setLista] = useState<ListaFavoritos>({ estado: 'carregando' })
  const [tentativa, setTentativa] = useState(0)
  const [pendentes, setPendentes] = useState<ReadonlySet<number>>(new Set())
  const gravacoes = useRef(new Set<number>())

  useEffect(() => {
    const controller = new AbortController()
    void listarFavoritos(token, controller.signal).then(
      obras => { if (!controller.signal.aborted) setLista({ estado: 'pronta', obras }) },
      () => { if (!controller.signal.aborted) setLista({ estado: 'erro' }) },
    )
    return () => controller.abort()
  }, [token, tentativa])

  function tentarNovamente() {
    setLista({ estado: 'carregando' })
    setTentativa(valor => valor + 1)
  }

  async function atualizar(obra: Obra, salvar: boolean) {
    if (lista.estado !== 'pronta' || gravacoes.current.has(obra.id)) return
    gravacoes.current.add(obra.id)
    setPendentes(new Set(gravacoes.current))
    try {
      await atualizarFavorito(token, obra.id, salvar)
      setLista(atual => {
        if (atual.estado !== 'pronta') return atual
        const obras = atual.obras.filter(item => item.id !== obra.id)
        if (salvar) obras.push(obra)
        obras.sort((a, b) => ordem.compare(a.titulo, b.titulo) || a.id - b.id)
        return { estado: 'pronta', obras }
      })
    } finally {
      gravacoes.current.delete(obra.id)
      setPendentes(new Set(gravacoes.current))
    }
  }

  return <FavoritosContext.Provider value={{ lista, pendentes, tentarNovamente, atualizar }}>
    {children}
  </FavoritosContext.Provider>
}

export default function FavoritosProvider({ children }: { children: ReactNode }) {
  const { tokens } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const token = tokens?.accessToken
  if (!token) return children
  return <FavoritosDaConta key={token} token={token}>{children}</FavoritosDaConta>
}
