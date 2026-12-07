import { useEffect, useState, useSyncExternalStore } from 'react'
import { Link, Navigate } from 'react-router'
import { authStore } from '../stores/authStore'
import {
  atualizarEstadoUsuario,
  atualizarGenerosPreferidos,
  buscarEstadoUsuario,
  listarEstadosDisponiveis,
  listarGenerosDisponiveis,
  listarGenerosPreferidos,
  type EstadoItem,
  type GeneroItem,
} from '../apis/recomendacaoapi'
import Button from '../components/button'

export default function PerfilPage() {
  const { tokens } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const accessToken = tokens?.accessToken
  const [estado, setEstado] = useState('MA')
  const [estadosDisponiveis, setEstadosDisponiveis] = useState<EstadoItem[]>([])
  const [generosDisponiveis, setGenerosDisponiveis] = useState<GeneroItem[]>([])
  const [selecionados, setSelecionados] = useState<Set<string>>(new Set())
  const [salvando, setSalvando] = useState(false)
  const [mensagem, setMensagem] = useState<string | null>(null)

  useEffect(() => {
    if (!accessToken) return
    void Promise.all([
      listarGenerosDisponiveis(accessToken),
      listarGenerosPreferidos(accessToken),
      listarEstadosDisponiveis(accessToken),
      buscarEstadoUsuario(accessToken),
    ]).then(([disponiveis, preferidos, estados, estadoAtual]) => {
      setGenerosDisponiveis(disponiveis)
      setSelecionados(new Set(preferidos))
      setEstadosDisponiveis(estados)
      if (estadoAtual) setEstado(estadoAtual)
    })
  }, [accessToken])

  if (!accessToken) return <Navigate to="/login" replace />

  function alternarGenero(id: string) {
    setSelecionados(prev => {
      const proximo = new Set(prev)
      if (proximo.has(id)) proximo.delete(id)
      else proximo.add(id)
      return proximo
    })
  }

  async function salvar() {
    if (!accessToken) return
    setSalvando(true)
    setMensagem(null)
    try {
      await Promise.all([
        atualizarGenerosPreferidos(accessToken, Array.from(selecionados)),
        atualizarEstadoUsuario(accessToken, estado),
      ])
      setMensagem('Preferências e localização salvas com sucesso! Suas recomendações foram atualizadas.')
    } catch {
      setMensagem('Não foi possível salvar suas preferências.')
    } finally {
      setSalvando(false)
    }
  }

  return (
    <main className="min-h-screen w-full bg-zinc-950 px-6 py-28 text-(--uira-text) sm:px-12">
      <div className="mx-auto max-w-3xl">
        <h1 className="text-3xl font-bold">Preferências e Recomendações</h1>
        <p className="mt-2 text-neutral-400">
          Personalize seu estado e gêneros favoritos para calibrar o motor de recomendações do catálogo Uirá.
        </p>

        {mensagem && (
          <div role="status" className="mt-4 rounded bg-neutral-800 p-3 text-sm text-green-400">
            {mensagem}
          </div>
        )}

        <section className="mt-8 border-b border-neutral-800 pb-8">
          <label htmlFor="perfil-estado" className="block text-sm font-semibold text-neutral-300">
            Seu Estado (para a prateleira "Cinema Perto de Você")
          </label>
          <select
            id="perfil-estado"
            value={estado}
            onChange={e => setEstado(e.target.value)}
            className="mt-2 w-full max-w-xs rounded-lg border border-neutral-700 bg-(--uira-input) px-4 py-2.5 text-sm text-(--uira-text) focus:border-(--uira-accent) focus:outline-none"
          >
            {estadosDisponiveis.map(uf => (
              <option key={uf.sigla} value={uf.sigla}>
                {uf.sigla} - {uf.nome}
              </option>
            ))}
          </select>
        </section>

        <section className="mt-8">
          <h2 className="text-base font-semibold text-neutral-200">Gêneros Favoritos</h2>
          <div className="mt-4 flex flex-wrap gap-2.5">
            {generosDisponiveis.map(({ id, rotulo }) => {
              const ativo = selecionados.has(id)
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => alternarGenero(id)}
                  className={`rounded-full px-4 py-2 text-sm font-semibold transition-colors duration-150 ${
                    ativo
                      ? 'bg-(--uira-primary) text-(--uira-on-primary)'
                      : 'bg-neutral-800 text-neutral-300 hover:bg-neutral-700'
                  }`}
                >
                  {rotulo}
                </button>
              )
            })}
          </div>
        </section>

        <div className="mt-8 flex items-center gap-4">
          <Button onClick={salvar} disabled={salvando}>
            {salvando ? 'Salvando...' : 'Salvar Preferências'}
          </Button>
          <Link to="/catalogo" className="text-sm text-neutral-400 hover:underline">
            Voltar ao catálogo
          </Link>
        </div>
      </div>
    </main>
  )
}
