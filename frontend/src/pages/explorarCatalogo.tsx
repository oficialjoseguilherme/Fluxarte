import { useEffect, useMemo } from 'react'
import { Link, useSearchParams } from 'react-router'
import { useConsulta } from '../actions/useConsulta'
import { listarObras, listarObrasBombando } from '../apis/catalogoapi'
import { listarGenerosDisponiveis } from '../apis/recomendacaoapi'
import BuscaErro from '../components/buscaErro'
import BuscaSkeleton from '../components/buscaSkeleton'
import Button from '../components/button'
import GradeObras, { type ItemGradeObras } from '../components/gradeObras'
import ModalObraDaGrade from '../components/modalObraDaGrade'
import type { Obra } from '../types/catalog'
import { formatarData, formatarGenero } from '../utils/obraFormatacao'

const compararTexto = new Intl.Collator('pt-BR', { sensitivity: 'base', numeric: true }).compare
const consultarObras = (signal: AbortSignal) => listarObras(undefined, signal)
const consultarGeneros = (signal: AbortSignal) => listarGenerosDisponiveis(undefined, signal)

async function consultarBombando(signal: AbortSignal): Promise<ItemGradeObras[]> {
  const [obras, ranking] = await Promise.all([consultarObras(signal), listarObrasBombando(signal)])
  const porId = new Map(obras.filter(obra => obra.exibivel).map(obra => [obra.id, obra]))
  return ranking.flatMap(({ obraId, espectadores }) => {
    const obra = porId.get(obraId)
    return obra ? [{ obra, detalhe: espectadores === 1 ? '1 espectador' : `${espectadores} espectadores` }] : []
  })
}

function PaginaComGrade({ titulo, descricao, carregando, erro, repetir, itens, mensagemVazia }: {
  titulo: string
  descricao?: string
  carregando: boolean
  erro: string | null
  repetir: () => void
  itens: ItemGradeObras[]
  mensagemVazia: string
}) {
  return <section aria-labelledby="titulo-grade-catalogo" aria-busy={carregando} className="px-4 pb-16 pt-28 sm:px-8">
    <h1 id="titulo-grade-catalogo" className="mb-4 text-3xl font-bold sm:text-4xl">{titulo}</h1>
    {descricao && <p className="mb-6 text-(--uira-text-muted)">{descricao}</p>}
    {carregando ? <BuscaSkeleton />
      : erro ? <BuscaErro mensagem={erro} onRetry={repetir} />
        : <>
          <GradeObras itens={itens} mensagemVazia={mensagemVazia} />
          <ModalObraDaGrade itens={itens} />
        </>}
  </section>
}

export function BombandoPage() {
  const { dados, erro, carregando, repetir } = useConsulta(consultarBombando)
  return <PaginaComGrade
    titulo="Bombando"
    descricao="As obras mais vistas no Uirá nos últimos 30 dias."
    itens={dados ?? []}
    mensagemVazia="Ainda não há visualizações para o ranking dos últimos 30 dias."
    carregando={carregando} erro={erro ? 'Tente carregar o ranking novamente.' : null} repetir={repetir}
  />
}

export function LancamentoPage() {
  const { dados, erro, carregando, repetir } = useConsulta(consultarObras)
  const itens = (dados ?? []).filter(obra => obra.exibivel).flatMap(obra => {
    const estreia = formatarData(obra.dataInicioExibicao)
    if (estreia && obra.dataInicioExibicao) {
      return [{ obra, estreia: obra.dataInicioExibicao, detalhe: `Estreia no Uirá · ${estreia}` }]
    }
    return obra.anoProducao ? [{ obra, estreia: '', detalhe: `Ano de produção · ${obra.anoProducao}` }] : []
  }).sort((a, b) => b.estreia.localeCompare(a.estreia) ||
    (!a.estreia ? (b.obra.anoProducao ?? 0) - (a.obra.anoProducao ?? 0) : 0) ||
    compararTexto(a.obra.titulo, b.obra.titulo) || b.obra.id - a.obra.id)

  return <PaginaComGrade
    titulo="Lançamento"
    itens={itens}
    mensagemVazia="Nenhuma obra com data de estreia ou ano de produção está disponível."
    carregando={carregando} erro={erro ? 'Tente carregar os lançamentos novamente.' : null} repetir={repetir}
  />
}

export function GenerosPage() {
  const [parametros, setParametros] = useSearchParams()
  const { dados, erro, carregando, repetir } = useConsulta(consultarObras)
  const { dados: generos } = useConsulta(consultarGeneros)
  const porGenero = useMemo(() => {
    const grupos = new Map<string, Obra[]>()
    for (const obra of dados ?? []) {
      for (const genero of new Set(obra.generos)) {
        const grupo = grupos.get(genero)
        if (grupo) grupo.push(obra)
        else grupos.set(genero, [obra])
      }
    }
    return grupos
  }, [dados])
  const rotulos = new Map(generos?.map(({ id, rotulo }) => [id, rotulo]))
  const opcoes = [...porGenero].map(([id, obras]) => ({
    id, rotulo: rotulos.get(id) ?? formatarGenero(id), total: obras.length,
  }))
    .sort((a, b) => compararTexto(a.rotulo, b.rotulo))
  const generoNaUrl = parametros.get('genero')
  const genero = opcoes.find(opcao => opcao.id === generoNaUrl)
  const itens = genero
    ? (porGenero.get(genero.id) ?? []).slice().sort((a, b) => compararTexto(a.titulo, b.titulo) || a.id - b.id).map(obra => ({ obra }))
    : []
  const obraDoLink = genero ? null : dados?.find(obra => obra.id === Number(parametros.get('obra')))

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [generoNaUrl])

  function parametrosDoGenero(valor?: string) {
    const novos = new URLSearchParams(parametros)
    novos.delete('obra')
    if (valor) novos.set('genero', valor)
    else novos.delete('genero')
    return novos
  }

  return <section aria-labelledby="titulo-generos" aria-busy={carregando} className="px-4 pb-16 pt-28 sm:px-8">
    <h1 id="titulo-generos" className="mb-6 text-3xl font-bold sm:text-4xl">{genero?.rotulo ?? 'Navegar por Gêneros'}</h1>
    {carregando ? <BuscaSkeleton />
      : erro ? <BuscaErro mensagem="Tente carregar o catálogo novamente." onRetry={repetir} />
      : genero ? <>
          <div className="mb-6 flex flex-wrap items-center gap-4">
            <Button to={{ search: parametrosDoGenero().toString() }} variant="ghost" size="form">Voltar aos gêneros</Button>
            <label className="flex flex-wrap items-center gap-2 text-sm">
              Mudar de gênero
              <select
                value={genero.id}
                onChange={evento => setParametros(parametrosDoGenero(evento.target.value))}
                className="max-w-full rounded-md border border-(--uira-input-border) bg-(--uira-input) px-3 py-2 text-(--uira-text)"
              >
                {opcoes.map(({ id, rotulo }) => <option key={id} value={id}>{rotulo}</option>)}
              </select>
            </label>
          </div>
          <GradeObras key={genero.id} itens={itens} mensagemVazia="Nenhuma obra encontrada para este gênero." />
        </>
      : opcoes.length ? <ul aria-label="Gêneros do catálogo" className="grid grid-cols-1 gap-4 min-[340px]:grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 2xl:grid-cols-5">
          {opcoes.map(({ id, rotulo, total }) => <li key={id} className="min-w-0">
            <Link
              to={{ search: parametrosDoGenero(id).toString() }}
              className="flex h-full min-h-24 items-center justify-between gap-3 rounded-lg border border-(--uira-ghost-border) bg-(--uira-surface) p-4 transition-colors hover:border-(--uira-accent) hover:bg-(--uira-secondary) focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--uira-accent)"
            >
              <span className="min-w-0 wrap-anywhere">
                <span className="block font-semibold sm:text-lg">{rotulo}</span>
                <span className="block text-sm text-(--uira-text-muted)">{total} {total === 1 ? 'obra' : 'obras'}</span>
              </span>
              <span aria-hidden="true" className="text-(--uira-accent)">→</span>
            </Link>
          </li>)}
        </ul>
      : <p role="status" className="text-(--uira-text-muted)">Nenhum gênero disponível no catálogo.</p>}
    <ModalObraDaGrade itens={obraDoLink ? [{ obra: obraDoLink }] : itens} />
  </section>
}
