import { useEffect, useState, useSyncExternalStore, type ReactNode } from 'react'
import { renovarSessao } from '../actions/authActions'
import { authStore } from '../stores/authStore'
import { expiracaoAccessToken } from '../utils/perfilUsuario'

export default function SessaoAtiva({ children }: { children: ReactNode }) {
  const { tokens } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const [restaurando, setRestaurando] = useState(() => {
    const estado = authStore.getSnapshot()
    return !estado.tokens && !estado.visitante
  })

  useEffect(() => {
    const estado = authStore.getSnapshot()
    if (estado.tokens || estado.visitante) return
    let ativo = true
    void renovarSessao().catch(() => null).finally(() => {
      if (ativo) setRestaurando(false)
    })
    return () => { ativo = false }
  }, [])

  useEffect(() => {
    const expiracao = expiracaoAccessToken(tokens?.accessToken)
    if (expiracao === null) return
    const restante = expiracao - Date.now()
    const antecedencia = Math.min(30_000, Math.max(1_000, restante / 4))
    let ativo = true
    let timer: number
    function agendar(atraso: number) {
      timer = window.setTimeout(() => {
        void renovarSessao().catch(() => {
          if (ativo) agendar(15_000)
        })
      }, atraso)
    }
    agendar(Math.max(0, restante - antecedencia))
    return () => {
      ativo = false
      window.clearTimeout(timer)
    }
  }, [tokens?.accessToken])

  if (restaurando) {
    return <p role="status" className="px-6 py-8 text-(--uira-text)">Verificando sessão…</p>
  }

  return children
}
