import { useId, useRef, useState } from 'react'
import { consultarAvaliacao, removerAvaliacao, salvarAvaliacao } from '../apis/avaliacaoObraDemo'

const notas = Array.from({ length: 10 }, (_, indice) => (indice + 1) / 2)
const estrelas = [1, 2, 3, 4, 5]
const contornoEstrela = 'M12 2.5 15 8.5l6.6 1-4.8 4.7 1.1 6.6-5.9-3.1-5.9 3.1 1.1-6.6L2.4 9.5l6.6-1Z'
const formatoMedia = new Intl.NumberFormat('pt-BR', {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
})

export default function AvaliacaoObra({ obraId }: { obraId: number }) {
  const grupoId = useId()
  const primeiraNota = useRef<HTMLInputElement>(null)
  const [{ media, total, minhaNota }, setResumo] = useState(() => consultarAvaliacao(obraId))
  const [previa, setPrevia] = useState<number | null>(null)
  const notaExibida = previa ?? minhaNota ?? 0

  function removerNota() {
    setResumo(removerAvaliacao(obraId))
    primeiraNota.current?.focus()
  }

  return (
    <section className="mt-6 space-y-3 text-sm" aria-labelledby={grupoId}>
      <div>
        <h3 id={grupoId} className="font-semibold">Avaliações</h3>
        <p className="text-neutral-400">Dados de demonstração</p>
        <p className="mt-1 text-neutral-200" aria-live="polite">
          {media === null ? 'Ainda sem avaliações' : `${formatoMedia.format(media)} de 5 · ${total} avaliações`}
        </p>
      </div>
      <fieldset>
        <legend className="mb-1 text-neutral-200">Sua avaliação</legend>
        <div
          className="relative inline-flex rounded-sm align-middle focus-within:outline-2 focus-within:outline-offset-4 focus-within:outline-neutral-400"
          onPointerLeave={() => setPrevia(null)}
        >
          {estrelas.map(estrela => (
            <svg key={estrela} viewBox="0 0 24 24" aria-hidden="true" className="size-8 p-0.5">
              <path d={contornoEstrela} strokeWidth="1.6" strokeLinejoin="round" className="fill-none stroke-neutral-500" />
              {notaExibida > estrela - 1 && (
                <path
                  d={contornoEstrela}
                  strokeWidth="1.6"
                  strokeLinejoin="round"
                  className={`fill-amber-400 stroke-amber-400 drop-shadow-[0_0_4px_rgb(251_191_36_/_0.4)] ${notaExibida < estrela ? '[clip-path:inset(0_50%_0_0)]' : ''}`}
                />
              )}
            </svg>
          ))}
          <div className="rating rating-half absolute! inset-0 [--size:2rem]!">
            {notas.map(nota => (
              <input
                key={nota}
                ref={nota === 0.5 ? primeiraNota : undefined}
                type="radio"
                name={grupoId}
                value={nota}
                aria-label={`${nota.toLocaleString('pt-BR')} de 5 estrelas`}
                checked={nota === minhaNota}
                onPointerEnter={event => { if (event.pointerType === 'mouse') setPrevia(nota) }}
                onChange={() => {
                  setPrevia(null)
                  setResumo(salvarAvaliacao(obraId, nota))
                }}
                className="opacity-0!"
              />
            ))}
          </div>
        </div>
      </fieldset>
      {minhaNota !== null && (
        <button type="button" onClick={removerNota} className="cursor-pointer text-neutral-300 underline hover:text-white">
          Remover minha avaliação
        </button>
      )}
    </section>
  )
}
