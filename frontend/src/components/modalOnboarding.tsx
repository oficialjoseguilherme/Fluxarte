import { useEffect, useState } from 'react'
import type { Obra } from '../types/catalog'
import {
  buscarEstadoUsuario,
  concluirOnboarding,
  listarEstadosDisponiveis,
  listarGenerosDisponiveis,
  type EstadoItem,
  type GeneroItem,
} from '../apis/recomendacaoapi'
import Button from './button'
import ObraImagem from './obraImagem'

interface ModalOnboardingProps {
  accessToken: string
  obras: Obra[]
  onConcluido: () => void
}

export default function ModalOnboarding({ accessToken, obras, onConcluido }: ModalOnboardingProps) {
  const [estado, setEstado] = useState('')
  const [estadosDisponiveis, setEstadosDisponiveis] = useState<EstadoItem[]>([])
  const [generosDisponiveis, setGenerosDisponiveis] = useState<GeneroItem[]>([])
  const [generosSelecionados, setGenerosSelecionados] = useState<Set<string>>(new Set())
  const [filmesSelecionados, setFilmesSelecionados] = useState<Set<number>>(new Set())
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  useEffect(() => {
    let ativo = true
    void Promise.all([
      listarGenerosDisponiveis(accessToken),
      listarEstadosDisponiveis(accessToken),
      buscarEstadoUsuario(accessToken),
    ]).then(([generos, estados, estadoAtual]) => {
      if (!ativo) return
      setGenerosDisponiveis(generos)
      setEstadosDisponiveis(estados)
      if (estadoAtual) setEstado(estadoAtual)
    })
    return () => { ativo = false }
  }, [accessToken])

  function alternarGenero(id: string) {
    setGenerosSelecionados(prev => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  function alternarFilme(id: number) {
    setFilmesSelecionados(prev => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  async function concluir() {
    if (!estado || filmesSelecionados.size < 3 || salvando) return
    setSalvando(true)
    setErro(null)
    try {
      await concluirOnboarding(accessToken, {
        estado,
        generos: Array.from(generosSelecionados),
        obraIds: Array.from(filmesSelecionados),
      })
      onConcluido()
    } catch (falha) {
      setErro(falha instanceof Error ? falha.message : 'Não foi possível salvar suas preferências. Tente novamente.')
    } finally {
      setSalvando(false)
    }
  }

  const obrasAmostra = obras.slice(0, 18)

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 p-4 backdrop-blur-md">
      <div className="max-h-[90vh] w-full max-w-4xl overflow-y-auto rounded-2xl bg-zinc-900 p-6 text-white shadow-2xl sm:p-8">
        <header className="border-b border-neutral-800 pb-5">
          <h2 className="text-2xl font-bold sm:text-3xl">Personalize sua experiência no Uirá</h2>
          <p className="mt-1 text-sm text-neutral-400">
            Informe seu estado e selecione seus interesses.
          </p>
        </header>

        <section className="mt-6">
          <label htmlFor="select-estado" className="block text-sm font-semibold text-neutral-300">
            De qual estado você é?
          </label>
          <select
            id="select-estado"
            value={estado}
            onChange={e => setEstado(e.target.value)}
            className="mt-2 w-full max-w-xs rounded-lg border border-neutral-700 bg-neutral-800 px-4 py-2.5 text-sm text-white focus:border-red-600 focus:outline-none"
          >
            <option value="" disabled>
              Selecione seu estado
            </option>
            {estadosDisponiveis.map(uf => (
              <option key={uf.sigla} value={uf.sigla}>
                {uf.sigla} - {uf.nome}
              </option>
            ))}
          </select>
        </section>

        <section className="mt-6">
          <h3 className="text-sm font-semibold text-neutral-300">
            Quais gêneros mais prefere? (Opcional)
          </h3>
          <div className="mt-2.5 flex flex-wrap gap-2">
            {generosDisponiveis.map(g => {
              const ativo = generosSelecionados.has(g.id)
              return (
                <button
                  key={g.id}
                  type="button"
                  onClick={() => alternarGenero(g.id)}
                  className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                    ativo
                      ? 'bg-red-600 text-white'
                      : 'bg-neutral-800 text-neutral-300 hover:bg-neutral-700'
                  }`}
                >
                  {g.rotulo}
                </button>
              )
            })}
          </div>
        </section>

        <section className="mt-6">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-semibold text-neutral-300">
              Escolha pelo menos 3 obras do seu interesse:
            </h3>
            <span
              className={`text-xs font-semibold ${
                filmesSelecionados.size >= 3 ? 'text-green-400' : 'text-neutral-400'
              }`}
            >
              {filmesSelecionados.size}/3 selecionadas
            </span>
          </div>

          <div className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-6">
            {obrasAmostra.map(obra => {
              const selecionada = filmesSelecionados.has(obra.id)
              return (
                <div
                  key={obra.id}
                  onClick={() => alternarFilme(obra.id)}
                  className={`group relative cursor-pointer overflow-hidden rounded-lg border-2 transition-all duration-150 ${
                    selecionada
                      ? 'border-red-600 shadow-lg shadow-red-600/30'
                      : 'border-transparent hover:border-neutral-600'
                  }`}
                >
                  {obra.posterUrl ? (
                    <ObraImagem
                      src={obra.posterUrl}
                      alt={obra.titulo}
                      className="aspect-[2/3] w-full object-cover transition-transform group-hover:scale-105"
                    />
                  ) : (
                    <div className="flex aspect-[2/3] w-full items-center justify-center bg-neutral-800 p-2 text-center text-xs text-neutral-400">
                      {obra.titulo}
                    </div>
                  )}
                  <div
                    className={`absolute inset-0 flex flex-col justify-end p-2 transition-opacity ${
                      selecionada ? 'bg-red-950/60' : 'bg-gradient-to-t from-black/80 via-transparent'
                    }`}
                  >
                    <p className="line-clamp-2 text-xs font-bold leading-tight text-white drop-shadow">
                      {obra.titulo}
                    </p>
                  </div>
                  {selecionada && (
                    <div className="absolute right-2 top-2 flex h-5 w-5 items-center justify-center rounded-full bg-red-600 text-xs font-bold text-white shadow">
                      ✓
                    </div>
                  )}
                </div>
              )
            })}
          </div>
        </section>

        {erro && <p role="alert" className="mt-6 text-sm text-red-300">{erro}</p>}

        <footer className="mt-8 flex items-center justify-end gap-3 border-t border-neutral-800 pt-5">
          <Button onClick={concluir} disabled={!estado || filmesSelecionados.size < 3 || salvando}>
            {salvando ? 'Personalizando catálogo' : 'Concluir e Começar a Assistir'}
          </Button>
        </footer>
      </div>
    </div>
  )
}
