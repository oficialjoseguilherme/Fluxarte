import { type ReactNode } from 'react'
import { useSearchParams } from 'react-router'
import { useConsulta } from '../actions/useConsulta'
import { listarObras, listarObrasBombando } from '../apis/catalogoapi'
import { listarGenerosDisponiveis } from '../apis/recomendacaoapi'
import BuscaErro from '../components/buscaErro'
import BuscaSkeleton from '../components/buscaSkeleton'
import GradeObras, { type ItemGradeObras } from '../components/gradeObras'
import ModalObraDaGrade from '../components/modalObraDaGrade'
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

function PaginaComGrade({ titulo, descricao, carregando, erro, repetir, itens, mensagemVazia, filtro, chaveGrade }: {
  titulo: string
  descricao?: string
  carregando: boolean
  erro: string | null
  repetir: () => void
  itens: ItemGradeObras[]
  mensagemVazia: string
  filtro?: ReactNode
  chaveGrade?: string
}) {
  return <section aria-labelledby="titulo-grade-catalogo" aria-busy={carregando} className="px-4 pb-16 pt-28 sm:px-8">
    <h1 id="titulo-grade-catalogo" className="mb-4 text-3xl font-bold sm:text-4xl">{titulo}</h1>
    {descricao && <p className="mb-6 text-(--uira-text-muted)">{descricao}</p>}
    {filtro}
    {carregando ? <BuscaSkeleton />
      : erro ? <BuscaErro mensagem={erro} onRetry={repetir} />
        : <>
          <GradeObras key={chaveGrade} itens={itens} mensagemVazia={mensagemVazia} />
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
  const rotulos = new Map(generos?.map(({ id, rotulo }) => [id, rotulo]))
  const obras = dados ?? []
  const opcoes = [...new Set(obras.flatMap(obra => obra.generos))]
    .map(id => ({ id, rotulo: rotulos.get(id) ?? formatarGenero(id) }))
    .sort((a, b) => compararTexto(a.rotulo, b.rotulo))
  const generoNaUrl = parametros.get('genero')
  const genero = opcoes.some(opcao => opcao.id === generoNaUrl) ? generoNaUrl ?? '' : ''
  const itens = obras
    .filter(obra => !genero || obra.generos.includes(genero))
    .sort((a, b) => compararTexto(a.titulo, b.titulo) || a.id - b.id)
    .map(obra => ({ obra }))

  function selecionarGenero(valor: string) {
    const novos = new URLSearchParams(parametros)
    novos.delete('obra')
    if (valor) novos.set('genero', valor)
    else novos.delete('genero')
    setParametros(novos)
  }

  return <PaginaComGrade
    titulo="Navegar por Gêneros"
    itens={itens} chaveGrade={genero}
    filtro={<label className="mb-6 flex flex-wrap items-center gap-3">
      Gênero
      <select
        value={genero}
        disabled={!opcoes.length}
        onChange={evento => selecionarGenero(evento.target.value)}
        className="rounded-md border border-(--uira-input-border) bg-(--uira-input) px-3 py-2 text-(--uira-text)"
      >
        <option value="">Todos os gêneros</option>
        {opcoes.map(({ id, rotulo }) => <option key={id} value={id}>{rotulo}</option>)}
      </select>
    </label>}
    mensagemVazia="Nenhuma obra encontrada."
    carregando={carregando} erro={erro ? 'Tente carregar o catálogo novamente.' : null} repetir={repetir}
  />
}
