import { useEffect, useState, useSyncExternalStore } from 'react'
import { Link, Navigate } from 'react-router'
import {
  consultarMinhaSolicitacaoProdutor,
  solicitarProdutor,
  type SolicitacaoProdutorResponse,
} from '../apis/produtorApi'
import { carregarCatalogo } from '../actions/catalogoActions'
import {
  atualizarEstadoUsuario,
  atualizarGenerosPreferidos,
  atualizarRecomendacoes,
  buscarEstadoUsuario,
  listarEstadosDisponiveis,
  listarGenerosDisponiveis,
  listarGenerosPreferidos,
  type EstadoItem,
  type GeneroItem,
} from '../apis/recomendacaoapi'
import { authStore } from '../stores/authStore'
import { ehEspectador } from '../utils/perfilUsuario'
import Button from '../components/button'
import BotaoSair from '../components/botaoSair'
import HistoricoPerfil from '../components/historicoPerfil'
import EditarPerfil from '../components/editarPerfil'

interface EstadoSolicitacaoProdutor {
  token: string
  dados: SolicitacaoProdutorResponse | null
  erro: string | null
}

export default function PerfilPage() {
  const { tokens } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const accessToken = tokens?.accessToken
  const espectador = ehEspectador(accessToken)

  const [estado, setEstado] = useState('')
  const [estadosDisponiveis, setEstadosDisponiveis] = useState<EstadoItem[]>([])
  const [generosDisponiveis, setGenerosDisponiveis] = useState<GeneroItem[]>([])
  const [selecionados, setSelecionados] = useState<Set<string>>(new Set())
  const [tokenCarregado, setTokenCarregado] = useState<string | null>(null)
  const [salvando, setSalvando] = useState(false)
  const [mensagem, setMensagem] = useState<string | null>(null)

  const [estadoSolicitacao, setEstadoSolicitacao] = useState<EstadoSolicitacaoProdutor | null>(null)
  const [justificativaProdutor, setJustificativaProdutor] = useState('')
  const [enviandoSolicitacao, setEnviandoSolicitacao] = useState(false)
  const [erroEnvioSolicitacao, setErroEnvioSolicitacao] = useState<string | null>(null)
  const [mensagemSolicitacao, setMensagemSolicitacao] = useState<string | null>(null)

  const carregandoDados = Boolean(accessToken) && tokenCarregado !== accessToken
  const carregandoSolicitacao = Boolean(accessToken) && espectador && estadoSolicitacao?.token !== accessToken
  const solicitacaoAtual = estadoSolicitacao !== null && estadoSolicitacao.token === accessToken ? estadoSolicitacao : null
  const solicitacaoProdutor = solicitacaoAtual?.dados ?? null
  const erroSolicitacao = erroEnvioSolicitacao ?? solicitacaoAtual?.erro ?? null

  useEffect(() => {
    if (!accessToken) return
    let ativo = true
    void Promise.all([
      listarGenerosDisponiveis(accessToken),
      listarGenerosPreferidos(accessToken),
      listarEstadosDisponiveis(accessToken),
      buscarEstadoUsuario(accessToken),
    ])
      .then(([disponiveis, preferidos, estados, estadoAtual]) => {
        if (!ativo) return
        setGenerosDisponiveis(disponiveis)
        setSelecionados(new Set(preferidos))
        setEstadosDisponiveis(estados)
        setEstado(estadoAtual ?? '')
      })
      .finally(() => {
        if (ativo) setTokenCarregado(accessToken)
      })
    return () => { ativo = false }
  }, [accessToken])

  useEffect(() => {
    if (!accessToken || !espectador) return
    const controller = new AbortController()

    consultarMinhaSolicitacaoProdutor({ signal: controller.signal, accessToken })
      .then(dados => {
        if (!controller.signal.aborted) {
          setEstadoSolicitacao({ token: accessToken, dados, erro: null })
        }
      })
      .catch((falha: unknown) => {
        if (!controller.signal.aborted) {
          setEstadoSolicitacao({
            token: accessToken,
            dados: null,
            erro: falha instanceof Error ? falha.message : 'Não foi possível verificar sua solicitação.',
          })
        }
      })

    return () => { controller.abort() }
  }, [accessToken, espectador])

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
    if (!accessToken || carregandoDados) return
    setSalvando(true)
    setMensagem(null)
    try {
      const requisicoes: Promise<unknown>[] = [
        atualizarGenerosPreferidos(accessToken, Array.from(selecionados)),
      ]
      if (estado.trim()) {
        requisicoes.push(atualizarEstadoUsuario(accessToken, estado))
      }
      await Promise.all(requisicoes)
      try {
        await atualizarRecomendacoes(accessToken)
        void carregarCatalogo({ forcar: true, incluirRecomendacoes: true })
        setMensagem('Preferências e localização salvas com sucesso! Suas recomendações foram atualizadas.')
      } catch {
        setMensagem('Preferências salvas, mas não foi possível atualizar as recomendações agora.')
      }
    } catch {
      setMensagem('Não foi possível salvar suas preferências.')
    } finally {
      setSalvando(false)
    }
  }

  async function enviarSolicitacaoProdutor() {
    if (!accessToken || enviandoSolicitacao) return
    setEnviandoSolicitacao(true)
    setErroEnvioSolicitacao(null)
    setMensagemSolicitacao(null)
    try {
      const criada = await solicitarProdutor(justificativaProdutor, { accessToken })
      setEstadoSolicitacao({ token: accessToken, dados: criada, erro: null })
      setJustificativaProdutor('')
      setMensagemSolicitacao('Solicitação enviada! Nossa equipe analisará seu pedido.')
    } catch (falha: unknown) {
      setErroEnvioSolicitacao(falha instanceof Error ? falha.message : 'Não foi possível enviar sua solicitação.')
    } finally {
      setEnviandoSolicitacao(false)
    }
  }

  return (
    <div className="min-h-screen w-full bg-zinc-950 px-6 py-28 text-(--uira-text) sm:px-12">
      <div className="mx-auto max-w-3xl">
        <EditarPerfil accessToken={accessToken} />
        <h2 className="text-3xl font-bold">Preferências e Recomendações</h2>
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
            disabled={carregandoDados}
            onChange={e => setEstado(e.target.value)}
            className="mt-2 w-full max-w-xs rounded-lg border border-neutral-700 bg-(--uira-input) px-4 py-2.5 text-sm text-(--uira-text) focus:border-(--uira-accent) focus:outline-none disabled:opacity-60"
          >
            <option value="">Selecione seu estado</option>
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
          <Button onClick={salvar} disabled={carregandoDados || salvando}>
            {salvando ? 'Salvando...' : 'Salvar Preferências'}
          </Button>
          <Link to="/catalogo" className="text-sm text-neutral-400 hover:underline">
            Voltar ao catálogo
          </Link>
        </div>

        {espectador && (
          <section className="mt-12 border-t border-neutral-800 pt-8">
            <h2 className="text-base font-semibold text-neutral-200">Perfil de Produtor</h2>
            <p className="mt-1 text-sm text-neutral-400">
              Deseja cadastrar e publicar obras audiovisuais no catálogo Uirá? Solicite acesso como produtor.
            </p>

            {carregandoSolicitacao ? (
              <p className="mt-4 text-sm text-neutral-400">Verificando solicitação…</p>
            ) : solicitacaoProdutor?.status === 'PENDENTE' ? (
              <div role="status" className="mt-4 rounded-lg border border-amber-500/30 bg-amber-500/10 p-4 text-sm text-amber-200">
                Sua solicitação para virar produtor está em análise.
              </div>
            ) : solicitacaoProdutor?.status === 'APROVADO' ? (
              <div role="status" className="mt-4 rounded-lg border border-green-500/30 bg-green-500/10 p-4 text-sm text-green-300">
                Sua solicitação foi aprovada! Entre novamente na sua conta para atualizar seu acesso de produtor.
              </div>
            ) : (
              <div className="mt-4 space-y-3">
                {solicitacaoProdutor?.status === 'REJEITADO' && (
                  <div className="rounded-lg border border-red-500/30 bg-red-500/10 p-3 text-sm text-red-200">
                    <p>Sua solicitação anterior não foi aprovada.</p>
                    {solicitacaoProdutor.motivoRejeicao && (
                      <p className="mt-1 text-xs text-red-300">Motivo: {solicitacaoProdutor.motivoRejeicao}</p>
                    )}
                  </div>
                )}

                <div>
                  <label htmlFor="justificativa-produtor" className="block text-xs font-medium text-neutral-400">
                    Conte brevemente sobre suas produções ou vínculo audiovisual (opcional)
                  </label>
                  <textarea
                    id="justificativa-produtor"
                    rows={3}
                    maxLength={500}
                    value={justificativaProdutor}
                    onChange={e => setJustificativaProdutor(e.target.value)}
                    placeholder="Ex.: Sou realizador independente e gostaria de submeter curtas-metragens..."
                    className="mt-1.5 w-full rounded-lg border border-neutral-700 bg-(--uira-input) px-3.5 py-2.5 text-sm text-(--uira-text) placeholder:text-neutral-500 focus:border-(--uira-accent) focus:outline-none"
                  />
                </div>

                <Button
                  type="button"
                  onClick={() => {
                    void enviarSolicitacaoProdutor()
                  }}
                  disabled={enviandoSolicitacao}
                >
                  {enviandoSolicitacao ? 'Enviando...' : 'Solicitar acesso de produtor'}
                </Button>
              </div>
            )}

            {mensagemSolicitacao && (
              <p role="status" className="mt-3 text-sm text-green-400">
                {mensagemSolicitacao}
              </p>
            )}
            {erroSolicitacao && (
              <p role="alert" className="mt-3 text-sm text-red-300">
                {erroSolicitacao}
              </p>
            )}
          </section>
        )}
      </div>
      <HistoricoPerfil accessToken={accessToken} />
      <div className="mx-auto mt-10 flex max-w-3xl justify-end border-t border-(--uira-ghost-border) pt-5">
        <BotaoSair />
      </div>
    </div>
  )
}
