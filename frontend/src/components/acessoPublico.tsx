import { useEffect, useSyncExternalStore } from 'react'
import { Outlet } from 'react-router'
import { entrarComoVisitante } from '../actions/authActions'
import { authStore } from '../stores/authStore'

export default function AcessoPublico() {
  const { tokens, visitante } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const temAcesso = Boolean(tokens?.accessToken || visitante)

  useEffect(() => {
    if (temAcesso) return
    const sessao = authStore.getSnapshot()
    if (!sessao.tokens && !sessao.visitante) entrarComoVisitante()
  }, [temAcesso])

  return temAcesso ? <Outlet /> : null
}
