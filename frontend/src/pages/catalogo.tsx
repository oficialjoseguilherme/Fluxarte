import { useEffect, useId, useMemo, useState, useSyncExternalStore } from 'react'
import { Navigate, useLocation, useNavigate, useSearchParams } from 'react-router'
import { carregarCatalogo } from '../actions/catalogoActions'
import { criarSecoes } from '../apis/catalogoDados'
import { listarGenerosPreferidos, listarObrasInteresse } from '../apis/recomendacaoapi'
import { authStore } from '../stores/authStore'
import { catalogoStore } from '../stores/catalogoStore'
import { ObraDestaque } from '../components/obraDestaque'
import ObraRowList from '../components/obraRowList'
import { CatalogoSkeleton } from '../components/catalogoSkeleton'
import { CatalogoErro } from '../components/catalogoErro'
import ObraModal from '../components/obraModal'
import ObraModalHero from '../components/obraModalHero'
import ObraInfo from '../components/obraInfo'
import ModalOnboarding from '../components/modalOnboarding'

export default function CatalogoPage() {
  const { tokens, visitante } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const { obras, destaque, prateleiras, carregando, erro } = useSyncExternalStore(catalogoStore.subscribe, catalogoStore.getSnapshot)
  const accessToken = tokens?.accessToken
  const temAcesso = !!accessToken || visitante
  const sections = useMemo(() => criarSecoes(obras, prateleiras), [obras, prateleiras])
  const [searchParams, setSearchParams] = useSearchParams()
  const location = useLocation()
  const navigate = useNavigate()
  const obraEmRevisao = location.state?.obraEmRevisao === true
  const tituloId = useId()
  const obraId = Number(searchParams.get('obra'))
  const obraSelecionada = useMemo(() => obras.find(obra => obra.id === obraId) ?? null, [obras, obraId])
  const [onboardingEstado, setOnboardingEstado] = useState<{ token: string; precisa: boolean } | null>(null)

  const verificandoOnboarding = Boolean(accessToken) && onboardingEstado?.token !== accessToken
  const precisaOnboarding = Boolean(accessToken) && onboardingEstado !== null && onboardingEstado.token === accessToken && onboardingEstado.precisa

  useEffect(() => {
    if (obraEmRevisao) window.scrollTo(0, 0)
  }, [obraEmRevisao])

  useEffect(() => {
    if (!temAcesso) return

    let ativo = true

    if (!accessToken) {
      void carregarCatalogo({ forcar: true, incluirRecomendacoes: false })
      return () => { ativo = false }
    }

    void Promise.all([
      listarGenerosPreferidos(accessToken),
      listarObrasInteresse(accessToken),
    ])
      .then(([generos, obrasInteresse]) => {
        if (!ativo) return
        const precisa = generos.length === 0 && obrasInteresse.length === 0
        setOnboardingEstado({ token: accessToken, precisa })
        void carregarCatalogo({ forcar: true, incluirRecomendacoes: !precisa })
      })
      .catch(() => {
        if (!ativo) return
        setOnboardingEstado({ token: accessToken, precisa: false })
        void carregarCatalogo({ forcar: true })
      })

    return () => { ativo = false }
  }, [temAcesso, accessToken])

  if (!temAcesso) return <Navigate to="/login" replace />

  function fecharObra() {
    if (location.state?.abertoPeloCatalogo) navigate(-1)
    else setSearchParams(params => { params.delete('obra'); return params }, { replace: true })
  }

  return <>
    {obraEmRevisao && <div
      className="fixed inset-x-4 top-[68px] z-[60] mx-auto flex w-fit max-w-full items-center gap-3 rounded-lg border border-green-400/40 bg-(--uira-surface) px-4 py-3 text-sm shadow-lg">
      <p role="status" className="font-medium text-green-300">Sua obra foi adicionada à lista de revisão.</p>
      <button type="button" aria-label="Fechar confirmação" className="shrink-0 text-lg leading-none text-(--uira-text-muted) hover:text-(--uira-text)"
        onClick={() => void navigate({ pathname: location.pathname, search: location.search, hash: location.hash },
          { replace: true, state: null, preventScrollReset: true })}>×</button>
    </div>}
    {verificandoOnboarding || carregando ? <CatalogoSkeleton /> : erro ? <CatalogoErro mensagem={erro} onRetry={() => void carregarCatalogo({ forcar: true, incluirRecomendacoes: !precisaOnboarding })} /> : <>
      {destaque ? <ObraDestaque item={destaque} /> : <h1 className="px-4 pb-10 pt-32 text-4xl font-bold sm:px-8">Acervo Uirá</h1>}
      {obras.length > 0 ? <ObraRowList sections={sections} overlap={!!destaque} /> : <p role="status" className="px-4 pb-20 text-neutral-400 sm:px-8">Nenhuma obra disponível no catálogo.</p>}
    </>}
    <ObraModal aberto={!!obraSelecionada} onFechar={fecharObra} tituloId={tituloId}>
      {obraSelecionada && <><ObraModalHero obra={obraSelecionada} tituloId={tituloId} /><ObraInfo obra={obraSelecionada} /></>}
    </ObraModal>
    {precisaOnboarding && accessToken && obras.length > 0 && (
      <ModalOnboarding
        accessToken={accessToken}
        obras={obras}
        onConcluido={() => {
          setOnboardingEstado({ token: accessToken, precisa: false })
          void carregarCatalogo({ forcar: true, incluirRecomendacoes: true })
        }}
      />
    )}
  </>
}
