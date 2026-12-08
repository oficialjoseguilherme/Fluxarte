import { useEffect, useId, useRef, useState, useSyncExternalStore } from 'react'
import {
  consultarAvaliacaoObra,
  removerAvaliacaoObra,
  salvarAvaliacaoObra,
  type ResumoAvaliacaoObra,
} from '../apis/avaliacaoApi'
import { authStore } from '../stores/authStore'

const notas = Array.from({ length: 10 }, (_, indice) => (indice + 1) / 2)
const estrelas = [1, 2, 3, 4, 5]
const contornoEstrela = 'M12 2.5 15 8.5l6.6 1-4.8 4.7 1.1 6.6-5.9-3.1-5.9 3.1 1.1-6.6L2.4 9.5l6.6-1Z'
const formatoMedia = new Intl.NumberFormat('pt-BR', {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
})

interface EstadoConsultaAvaliacao {
  chave: string
  resumo: ResumoAvaliacaoObra | null
  erro: string | null
}

function EstrelasVisualizacao({ valor }: { valor: number }) {
  return (
    <>
      {estrelas.map(estrela => (
        <svg key={estrela} viewBox="0 0 24 24" aria-hidden="true" className="size-8 p-0.5">
          <path d={contornoEstrela} strokeWidth="1.6" strokeLinejoin="round" className="fill-none stroke-[#737373]" />
          {valor > estrela - 1 && (
            <path
              d={contornoEstrela}
              strokeWidth="1.6"
              strokeLinejoin="round"
              className={`fill-amber-400 stroke-amber-400 drop-shadow-[0_0_4px_rgb(251_191_36_/_0.4)] ${valor < estrela ? '[clip-path:inset(0_50%_0_0)]' : ''}`}
            />
          )}
        </svg>
      ))}
    </>
  )
}

export default function AvaliacaoObra({ obraId }: { obraId: number }) {
  const grupoId = useId()
  const primeiraNota = useRef<HTMLInputElement>(null)
  const { tokens, visitante } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const accessToken = tokens?.accessToken
  const podeAvaliar = Boolean(accessToken) && !visitante
  const chaveConsulta = `${obraId}:${accessToken ?? ''}`

  const [consulta, setConsulta] = useState<EstadoConsultaAvaliacao | null>(null)
  const [salvando, setSalvando] = useState(false)
  const [erroAcao, setErroAcao] = useState<{ chave: string; mensagem: string } | null>(null)
  const [previa, setPrevia] = useState<number | null>(null)

  useEffect(() => {
    const controller = new AbortController()

    consultarAvaliacaoObra(obraId, { signal: controller.signal, accessToken })
      .then(dados => {
        if (!controller.signal.aborted) {
          setConsulta({ chave: chaveConsulta, resumo: dados, erro: null })
        }
      })
      .catch((falha: unknown) => {
        if (!controller.signal.aborted) {
          setConsulta({
            chave: chaveConsulta,
            resumo: null,
            erro: falha instanceof Error ? falha.message : 'Não foi possível carregar as avaliações.',
          })
        }
      })

    return () => {
      controller.abort()
    }
  }, [obraId, accessToken, chaveConsulta])

  const carregando = consulta?.chave !== chaveConsulta
  const resumo = carregando ? null : consulta.resumo
  const erro = (erroAcao?.chave === chaveConsulta ? erroAcao.mensagem : null) ?? (carregando ? null : consulta.erro)

  const minhaNota = resumo?.minhaNota ?? null
  const media = resumo?.media ?? null
  const total = resumo?.total ?? 0
  const notaExibida = podeAvaliar
    ? (previa ?? minhaNota ?? 0)
    : (media !== null ? Math.round(media * 2) / 2 : 0)

  async function avaliar(nota: number) {
    if (!podeAvaliar || salvando) return
    setPrevia(null)
    setSalvando(true)
    setErroAcao(null)
    try {
      const atualizado = await salvarAvaliacaoObra(obraId, nota, { accessToken })
      setConsulta({ chave: chaveConsulta, resumo: atualizado, erro: null })
    } catch (falha: unknown) {
      setErroAcao({
        chave: chaveConsulta,
        mensagem: falha instanceof Error ? falha.message : 'Não foi possível salvar sua avaliação.',
      })
    } finally {
      setSalvando(false)
    }
  }

  async function removerNota() {
    if (!podeAvaliar || salvando) return
    setSalvando(true)
    setErroAcao(null)
    try {
      const atualizado = await removerAvaliacaoObra(obraId, { accessToken })
      setConsulta({ chave: chaveConsulta, resumo: atualizado, erro: null })
      primeiraNota.current?.focus()
    } catch (falha: unknown) {
      setErroAcao({
        chave: chaveConsulta,
        mensagem: falha instanceof Error ? falha.message : 'Não foi possível remover sua avaliação.',
      })
    } finally {
      setSalvando(false)
    }
  }

  const textoResumo = carregando
    ? 'Carregando avaliações…'
    : media === null
      ? 'Sem avaliações'
      : `${formatoMedia.format(media)} de 5 · ${total} ${total === 1 ? 'avaliação' : 'avaliações'}`

  return (
    <section className="mt-6 space-y-3 text-sm" aria-labelledby={grupoId}>
      <div>
        <h3 id={grupoId} className="font-semibold text-neutral-100">Avaliações</h3>
        <p className="mt-1 text-neutral-200" aria-live="polite">
          {textoResumo}
        </p>
      </div>

      {podeAvaliar ? (
        <>
          <fieldset disabled={carregando || salvando}>
            <legend className="mb-1 text-neutral-200">
              {minhaNota !== null ? `Sua avaliação (${formatoMedia.format(minhaNota)} de 5)` : 'Sua avaliação'}
            </legend>
            <div
              className="relative inline-flex rounded-sm align-middle focus-within:outline-2 focus-within:outline-offset-4 focus-within:outline-neutral-400"
              onPointerLeave={() => setPrevia(null)}
            >
              <EstrelasVisualizacao valor={notaExibida} />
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
                    disabled={carregando || salvando}
                    onPointerEnter={event => {
                      if (event.pointerType === 'mouse' && !carregando && !salvando) {
                        setPrevia(nota)
                      }
                    }}
                    onChange={() => {
                      void avaliar(nota)
                    }}
                    className="opacity-0!"
                  />
                ))}
              </div>
            </div>
          </fieldset>

          {minhaNota !== null && (
            <button
              type="button"
              disabled={salvando}
              onClick={() => {
                void removerNota()
              }}
              className="cursor-pointer text-neutral-300 underline hover:text-white disabled:cursor-not-allowed disabled:opacity-50"
            >
              Remover minha avaliação
            </button>
          )}
        </>
      ) : (
        <div className="space-y-1">
          <div
            className="inline-flex align-middle"
            role="img"
            aria-label={media === null ? 'Sem avaliações' : `Média ${formatoMedia.format(media)} de 5 estrelas`}
          >
            <EstrelasVisualizacao valor={notaExibida} />
          </div>
          <p className="text-xs text-neutral-400">Entre na sua conta para avaliar esta obra.</p>
        </div>
      )}

      {erro && (
        <p role="alert" className="text-xs text-red-300">
          {erro}
        </p>
      )}
    </section>
  )
}
