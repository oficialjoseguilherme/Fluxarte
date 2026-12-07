import { useCallback, useContext, useEffect, useId } from 'react'
import { Navigate, useSearchParams } from 'react-router'
import Button from '../components/button'
import FavoritoButton from '../components/favoritoButton'
import ObraCard from '../components/obraCard'
import ObraInfo from '../components/obraInfo'
import ObraModal from '../components/obraModal'
import ObraModalHero from '../components/obraModalHero'
import { FavoritosContext } from '../stores/favoritosContext'

export default function MeuUira() {
  const favoritos = useContext(FavoritosContext)
  const lista = favoritos?.lista
  const [params, setParams] = useSearchParams()
  const tituloId = useId()
  const obras = lista?.estado === 'pronta' ? lista.obras : []
  const obraSelecionada = obras.find(obra => obra.id === Number(params.get('obra')))

  const fecharObra = useCallback(() => {
    setParams(anteriores => {
      const proximos = new URLSearchParams(anteriores)
      proximos.delete('obra')
      return proximos
    }, { replace: true })
  }, [setParams])

  useEffect(() => {
    if (lista?.estado === 'pronta' && params.has('obra') && !obraSelecionada) fecharObra()
  }, [lista, params, obraSelecionada, fecharObra])

  if (!favoritos) return <Navigate to="/login" replace />

  return <section className="px-4 pb-16 pt-28 sm:px-8">
    <h1 className="mb-6 text-3xl font-bold sm:text-4xl">Meu Uirá</h1>
    {lista?.estado === 'carregando' && <p role="status" className="text-neutral-400">Carregando sua lista…</p>}
    {lista?.estado === 'erro' && <div className="space-y-3">
      <p role="alert">Não foi possível carregar sua lista.</p>
      <Button onClick={favoritos?.tentarNovamente}>Tentar novamente</Button>
    </div>}
    {lista?.estado === 'pronta' && (obras.length === 0 ? <div className="space-y-3">
      <p className="text-neutral-400">Sua lista ainda está vazia.</p>
      <Button to="/catalogo">Explorar catálogo</Button>
    </div> : (
      <ul className="grid grid-cols-2 gap-x-3 gap-y-6 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5">
        {obras.map(obra => <li key={obra.id} className="min-w-0">
          <ObraCard obra={obra} emGrade />
          {!obra.exibivel && <p className="px-1 text-sm text-neutral-400">Indisponível no momento</p>}
          <FavoritoButton obra={obra} className="mt-2 px-1 text-sm" />
        </li>)}
      </ul>
    ))}
    <ObraModal aberto={!!obraSelecionada} onFechar={fecharObra} tituloId={tituloId}>
      {obraSelecionada && <>
        <ObraModalHero key={obraSelecionada.id} obra={obraSelecionada} tituloId={tituloId} />
        <ObraInfo obra={obraSelecionada} />
      </>}
    </ObraModal>
  </section>
}
