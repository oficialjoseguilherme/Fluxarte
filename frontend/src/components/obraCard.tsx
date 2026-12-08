import { Link, useSearchParams } from 'react-router'
import type { Obra } from '../types/catalog'
import ObraImagem from './obraImagem'
import { OBRA_CARD_WIDTH } from '../utils/obraRowGeometry'

interface ObraCardProps {
  obra: Obra
  emGrade?: boolean
  preservarParametros?: boolean
  detalhe?: string
}

export default function ObraCard({ obra, emGrade = false, preservarParametros = false, detalhe }: ObraCardProps) {
  const [searchParams] = useSearchParams()
  const parametros = new URLSearchParams(preservarParametros ? searchParams : undefined)
  parametros.set('obra', String(obra.id))
  return <article className={`${emGrade ? 'min-w-0' : 'shrink-0'} p-1`} style={emGrade ? undefined : { width: OBRA_CARD_WIDTH }}>
    <Link
      to={{ search: `?${parametros}` }}
      state={preservarParametros ? { abertoPelaBusca: true } : { abertoPeloCatalogo: true }}
      aria-label={`${obra.titulo} — mais informações`}
      className="group/obra-card relative block rounded after:pointer-events-none after:absolute after:inset-0 after:rounded-[inherit] after:border-2 after:border-transparent after:transition-colors after:duration-200 hover:after:border-(--uira-accent) focus-visible:after:border-(--uira-accent) motion-reduce:after:transition-none"
    >
      <div className="relative overflow-hidden rounded bg-neutral-800">
        <ObraImagem src={obra.posterUrl} alt={`Pôster de ${obra.titulo}`} className="aspect-[16/9] w-full object-cover transition-transform duration-200 group-hover/obra-card:scale-105 group-focus-visible/obra-card:scale-105 motion-reduce:transition-none" />
        {!emGrade && <div className="absolute inset-x-0 bottom-0 bg-linear-to-t from-black via-black/70 to-transparent px-2 pt-5 pb-2 text-white">
          <h3 className="line-clamp-2 text-xs leading-snug">{obra.titulo}</h3>
        </div>}
      </div>
      {emGrade && <h3 className="mt-2 line-clamp-2 text-sm leading-snug">{obra.titulo}</h3>}
      {obra.duracao && <p className="mt-1 text-xs text-neutral-400">{obra.duracao}</p>}
      {detalhe && <p className="mt-1 text-xs text-(--uira-text-muted)">{detalhe}</p>}
    </Link>
  </article>
}
