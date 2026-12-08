import { useCallback } from 'react'
import { useConsulta } from '../actions/useConsulta'
import { listarMidiasDaObra } from '../apis/midiaapi'
import type { DadosCinemateca, ProgramacaoCinemateca, VideoComplementar } from '../types/catalog'
import { textoDisponivel } from '../utils/obraFormatacao'
import Button from './button'

const creditos = [
  ['roteiro', 'Roteiro'],
  ['fotografia', 'Fotografia'],
  ['edicao', 'Edição'],
  ['arte', 'Arte'],
  ['trilha', 'Trilha sonora'],
  ['som', 'Som'],
  ['elenco', 'Elenco'],
  ['produtora', 'Produtora'],
] as const

const dataSessao = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short', timeZone: 'UTC' })

function formatarHorario(iso: string | null): string | null {
  if (!iso) return null
  // A API envia o horário da sessão em São Paulo como data e hora sem fuso.
  const data = new Date(`${iso}Z`)
  return Number.isNaN(data.getTime()) ? null : dataSessao.format(data)
}

function urlDeVideo(valor: string | null): string | null {
  if (!valor) return null
  try {
    const url = new URL(valor)
    return ['https:', 'http:'].includes(url.protocol) ? url.href : null
  } catch {
    return null
  }
}

function VideosComplementares({ videos }: { videos: VideoComplementar[] }) {
  const links = new Map<string, { url: string; rotulo: string }>()
  for (const video of videos) {
    const rotulo = video.tipo === 'TRAILER' ? 'Trailer' : video.tipo === 'VIDEO_DIRETOR' ? 'Vídeo da direção' : null
    const url = urlDeVideo(video.url)
    if (rotulo && url) links.set(`${video.tipo}:${url}`, { url, rotulo })
  }
  if (!links.size) return null

  return <section className="space-y-3">
    <h3 className="text-xl font-semibold">Vídeos complementares</h3>
    <ul className="flex flex-wrap gap-2">
      {[...links].map(([chave, { url, rotulo }]) => <li key={chave}>
        <Button href={url} target="_blank" rel="noreferrer" variant="ghost" size="form" className="inline-block">{rotulo}</Button>
      </li>)}
    </ul>
  </section>
}

function VideosDaObra({ obraId }: { obraId: number }) {
  const consultar = useCallback((signal: AbortSignal) => listarMidiasDaObra(obraId, signal), [obraId])
  const { dados, erro, carregando, repetir } = useConsulta(consultar)
  if (carregando) return <p role="status" className="text-sm text-neutral-400">Carregando vídeos complementares…</p>
  if (erro) return <div className="flex flex-wrap items-center gap-3 text-sm">
    <p role="alert" className="text-neutral-300">Não foi possível carregar os vídeos complementares.</p>
    <Button variant="ghost" size="form" onClick={repetir}>Tentar novamente</Button>
  </div>
  const videos = (dados ?? []).map(midia => ({
    tipo: midia.tipoMidia,
    url: midia.playerExternoUrl ?? midia.eduplayEmbedUrl ?? midia.cdnStreamUrl,
  }))
  return <VideosComplementares videos={videos} />
}

function MostrasESessoes({ programacao }: { programacao: ProgramacaoCinemateca[] }) {
  if (!programacao.length) return null

  return <section className="space-y-3">
    <h3 className="text-xl font-semibold">Mostras e sessões</h3>
    <ul className="divide-y divide-(--uira-ghost-border) rounded-lg border border-(--uira-ghost-border) px-4">
      {programacao.map(item => {
        const sessao = item.tipo === 'SESSAO'
        const titulo = textoDisponivel(item.titulo)
        const nomeEvento = textoDisponivel(item.evento)
        const evento = [nomeEvento !== titulo ? nomeEvento : null, item.ano].filter(Boolean).join(' · ')
        const inicio = sessao ? formatarHorario(item.inicio) : null
        const fim = sessao ? formatarHorario(item.fim) : null
        const horario = inicio && fim ? `${inicio} a ${fim}` : inicio ?? fim
        const descricao = textoDisponivel(item.descricao)

        return <li key={`${item.tipo}:${item.idExterno}`} className="space-y-1 py-3 text-sm">
          <p className="font-semibold text-neutral-200">{titulo ?? (sessao ? 'Sessão' : 'Mostra')}</p>
          {evento && <p className="text-neutral-400">{evento}</p>}
          {horario && <p className="text-neutral-400">{horario}</p>}
          {descricao && <p className="whitespace-pre-line text-neutral-300">{descricao}</p>}
        </li>
      })}
    </ul>
  </section>
}

export default function ObraDadosComplementares({ obraId, cinemateca }: {
  obraId: number
  cinemateca: DadosCinemateca | null | undefined
}) {
  if (!cinemateca) return <VideosDaObra obraId={obraId} />

  const ficha = cinemateca.fichaTecnica
  const tags = [...new Set((cinemateca.tags ?? []).map(textoDisponivel).filter(tag => tag !== null))]
  const fichaPreenchida = creditos.flatMap(([chave, rotulo]) => {
    const valor = textoDisponivel(ficha?.[chave])
    return valor ? [{ rotulo, valor }] : []
  })
  const complemento = textoDisponivel(ficha?.complementoFichaTecnica)
  const minibiografia = textoDisponivel(ficha?.miniBioDiretor)

  return <>
    {tags.length > 0 && <section className="space-y-2">
      <h3 className="text-xl font-semibold">Tags</h3>
      <ul className="flex flex-wrap gap-2 text-sm">
        {tags.map(tag => <li key={tag} className="wrap-anywhere rounded-full bg-(--uira-ghost-bg) px-3 py-1">{tag}</li>)}
      </ul>
    </section>}
    {(fichaPreenchida.length > 0 || complemento || minibiografia) && <section className="space-y-3">
      <h3 className="text-xl font-semibold">Ficha técnica</h3>
      <dl className="grid gap-x-6 gap-y-3 text-sm sm:grid-cols-2">
        {fichaPreenchida.map(({ rotulo, valor }) => <div key={rotulo}>
          <dt className="font-semibold text-neutral-200">{rotulo}</dt>
          <dd className="text-neutral-300">{valor}</dd>
        </div>)}
        {complemento && <div className="sm:col-span-2">
          <dt className="font-semibold text-neutral-200">Complemento</dt>
          <dd className="whitespace-pre-line text-neutral-300">{complemento}</dd>
        </div>}
        {minibiografia && <div className="sm:col-span-2">
          <dt className="font-semibold text-neutral-200">Minibiografia da direção</dt>
          <dd className="whitespace-pre-line text-neutral-300">{minibiografia}</dd>
        </div>}
      </dl>
    </section>}
    <MostrasESessoes programacao={cinemateca.programacao ?? []} />
    <VideosComplementares videos={cinemateca.videos ?? []} />
  </>
}
