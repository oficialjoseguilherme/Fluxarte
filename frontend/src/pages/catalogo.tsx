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
  const tituloId = useId()
  const obraId = Number(searchParams.get('obra'))
  const obraSelecionada = useMemo(() => obras.find(obra => obra.id === obraId) ?? null, [obras, obraId])
  const [precisaOnboarding, setPrecisaOnboarding] = useState(false)

  useEffect(() => {
    if (temAcesso) void carregarCatalogo()
  }, [temAcesso])

  useEffect(() => {
    if (!accessToken) return
    void Promise.all([
      listarGenerosPreferidos(accessToken),
      listarObrasInteresse(accessToken),
    ]).then(([generos, obrasInteresse]) => {
      if (generos.length === 0 && obrasInteresse.length === 0) {
        setPrecisaOnboarding(true)
      }
    })
  }, [accessToken])

  if (!temAcesso) return <Navigate to="/login" replace />

  function fecharObra() {
    if (location.state?.abertoPeloCatalogo) navigate(-1)
    else setSearchParams(params => { params.delete('obra'); return params }, { replace: true })
  }

  return <>
    {carregando ? <CatalogoSkeleton /> : erro ? <CatalogoErro mensagem={erro} onRetry={() => void carregarCatalogo()} /> : <>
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
              setPrecisaOnboarding(false)
              void carregarCatalogo()
            }}
        />
    )}
  </>
}