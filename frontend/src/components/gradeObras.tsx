import { useState } from 'react'
import type { Obra } from '../types/catalog'
import Button from './button'
import ObraCard from './obraCard'
import ObraImagem from './obraImagem'

export type ItemGradeObras = { obra: Obra; detalhe?: string } | {
  obra: null
  id: number
  titulo: string
  posterUrl: string | null
  detalhe: string
}

const TAMANHO_PAGINA = 24

export default function GradeObras({ itens, mensagemVazia }: { itens: ItemGradeObras[]; mensagemVazia: string }) {
  const [limite, setLimite] = useState(TAMANHO_PAGINA)

  if (!itens.length) return <p role="status" className="text-(--uira-text-muted)">{mensagemVazia}</p>

  return <>
    <div className="grid grid-cols-1 gap-x-4 gap-y-6 min-[480px]:grid-cols-2 md:grid-cols-3 xl:grid-cols-4 2xl:grid-cols-5">
      {itens.slice(0, limite).map(item => item.obra
        ? <ObraCard key={item.obra.id} obra={item.obra} detalhe={item.detalhe} emGrade preservarParametros />
        : <article key={item.id} className="min-w-0 p-1">
            <ObraImagem src={item.posterUrl} alt="" className="aspect-video w-full rounded object-cover" />
            <h3 className="mt-2 line-clamp-2 text-sm leading-snug">{item.titulo}</h3>
            <p className="mt-1 text-xs text-(--uira-text-muted)">{item.detalhe}</p>
          </article>)}
    </div>
    {itens.length > limite && <div className="mt-8 flex justify-center">
      <Button type="button" onClick={() => setLimite(valor => valor + TAMANHO_PAGINA)}>Ver mais</Button>
    </div>}
  </>
}
