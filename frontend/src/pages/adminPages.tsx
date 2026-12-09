import { useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react'
import { useOutletContext } from 'react-router'
import {
  aprovarObraAdmin,
  aprovarSolicitacaoProdutor,
  listarObrasAprovacao,
  listarSolicitacoesProdutores,
  rejeitarObraAdmin,
  rejeitarSolicitacaoProdutor,
  requisitarAdmin,
  type ObraAdmin,
  type ObraAprovacaoAdmin,
  type ResultadosAdmin,
  type SolicitacaoProdutorAdmin,
  type StatusAprovacao,
  type UsuarioAdmin,
} from '../apis/adminApi'
import { listarGenerosDisponiveis, type GeneroItem } from '../apis/recomendacaoapi'
import Button from '../components/button'
import FormField from '../components/formField'
import ObraImagem from '../components/obraImagem'
import VideoRevisaoObra from '../components/videoRevisaoObra'

const painel = 'rounded-xl border border-(--uira-ghost-border) bg-(--uira-surface) p-4 sm:p-6'
const campo = 'w-full rounded-md border border-(--uira-input-border) bg-(--uira-input) px-3 py-2'
const grade = 'grid gap-4 sm:grid-cols-2'
const erroPadrao = 'Não foi possível concluir a operação.'
const mensagemErro = (erro: unknown) => erro instanceof Error ? erro.message : erroPadrao

const STATUS_FILTROS: ReadonlyArray<{ valor: StatusAprovacao; rotulo: string }> = [
  { valor: 'PENDENTE', rotulo: 'Pendentes' },
  { valor: 'APROVADO', rotulo: 'Aprovadas' },
  { valor: 'REJEITADO', rotulo: 'Rejeitadas' },
]

function formatarDataHora(iso: string | null): string | null {
  if (!iso) return null
  const data = new Date(iso)
  if (Number.isNaN(data.getTime())) return null
  return data.toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
}

function FormularioRejeicao({
  identificador,
  rotuloAlvo,
  ocupado,
  onConfirmar,
  onCancelar,
}: {
  identificador: string
  rotuloAlvo: string
  ocupado: boolean
  onConfirmar: (motivoRejeicao: string) => Promise<void>
  onCancelar: () => void
}) {
  const [motivo, setMotivo] = useState('')
  const [erroLocal, setErroLocal] = useState('')

  function enviar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const limpo = motivo.trim()
    if (!limpo) {
      setErroLocal('Informe o motivo da rejeição.')
      return
    }
    setErroLocal('')
    void onConfirmar(limpo)
  }

  return (
    <form onSubmit={enviar} className="mt-3 space-y-2 rounded-lg border border-(--uira-ghost-border) bg-(--uira-bg)/40 p-3">
      <label htmlFor={identificador} className="block text-sm font-medium text-(--uira-label)">
        Motivo da rejeição para {rotuloAlvo}
      </label>
      <textarea
        id={identificador}
        name="motivoRejeicao"
        rows={2}
        value={motivo}
        onChange={event => {
          setMotivo(event.target.value)
          if (erroLocal) setErroLocal('')
        }}
        placeholder="Descreva o motivo da rejeição…"
        required
        className={campo}
      />
      {erroLocal && <p role="alert" className="text-xs text-red-300">{erroLocal}</p>}
      <div className="flex flex-wrap gap-2">
        <Button type="submit" size="form" disabled={ocupado}>Confirmar rejeição</Button>
        <Button type="button" variant="ghost" size="form" disabled={ocupado} onClick={onCancelar}>Cancelar</Button>
      </div>
    </form>
  )
}

function FilaAprovacaoObras({ onAtualizado, acaoVideo }: {
  onAtualizado: () => void
  acaoVideo: (obra: ObraAprovacaoAdmin) => ReactNode
}) {
  const token = useOutletContext<string>()
  const [status, setStatus] = useState<StatusAprovacao>('PENDENTE')
  const [versao, setVersao] = useState(0)
  const [itens, setItens] = useState<ObraAprovacaoAdmin[]>([])
  const [chaveConcluida, setChaveConcluida] = useState('')
  const [ocupadoId, setOcupadoId] = useState<number | null>(null)
  const [rejeitandoId, setRejeitandoId] = useState<number | null>(null)
  const [erro, setErro] = useState('')
  const [mensagem, setMensagem] = useState('')

  const chaveCarregamento = `obras-aprovacao:${status}:${versao}`
  const carregando = chaveConcluida !== chaveCarregamento

  useEffect(() => {
    const controller = new AbortController()
    void listarObrasAprovacao(token, status, controller.signal)
      .then(lista => {
        if (!controller.signal.aborted) {
          setItens(lista)
          setErro('')
        }
      })
      .catch(falha => {
        if (!controller.signal.aborted) {
          setItens([])
          setErro(mensagemErro(falha))
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setChaveConcluida(chaveCarregamento)
      })
    return () => controller.abort()
  }, [token, status, versao, chaveCarregamento])

  async function aprovar(obra: ObraAprovacaoAdmin) {
    setOcupadoId(obra.id)
    setErro('')
    setMensagem('')
    try {
      await aprovarObraAdmin(token, obra.id)
      setRejeitandoId(null)
      setMensagem(`Obra "${obra.titulo}" aprovada e publicada no catálogo.`)
      setVersao(v => v + 1)
      onAtualizado()
    } catch (falha) {
      setErro(mensagemErro(falha))
    } finally {
      setOcupadoId(null)
    }
  }

  async function rejeitar(obra: ObraAprovacaoAdmin, motivoRejeicao: string) {
    setOcupadoId(obra.id)
    setErro('')
    setMensagem('')
    try {
      await rejeitarObraAdmin(token, obra.id, motivoRejeicao)
      setRejeitandoId(null)
      setMensagem(`Obra "${obra.titulo}" rejeitada.`)
      setVersao(v => v + 1)
      onAtualizado()
    } catch (falha) {
      setErro(mensagemErro(falha))
    } finally {
      setOcupadoId(null)
    }
  }

  return (
    <section className={painel}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-bold">Fila de aprovação de obras</h2>
        <div className="flex flex-wrap items-center gap-2">
          {STATUS_FILTROS.map(filtro => (
            <Button
              key={filtro.valor}
              type="button"
              size="form"
              variant={status === filtro.valor ? 'primary' : 'secondary'}
              disabled={ocupadoId !== null}
              onClick={() => {
                setStatus(filtro.valor)
                setRejeitandoId(null)
                setMensagem('')
                setErro('')
              }}
            >
              {filtro.rotulo}
            </Button>
          ))}
          <Button
            type="button"
            size="form"
            variant="ghost"
            disabled={ocupadoId !== null}
            onClick={() => setVersao(v => v + 1)}
          >
            Atualizar
          </Button>
        </div>
      </div>

      {mensagem && <p role="status" className="mt-3 text-sm text-green-300">{mensagem}</p>}
      {erro && <p role="alert" className="mt-3 text-sm text-red-300">{erro}</p>}

      {carregando ? (
        <p role="status" className="mt-4 text-sm">Carregando fila de obras…</p>
      ) : itens.length > 0 ? (
        <ul className="mt-4 divide-y divide-(--uira-ghost-border)">
          {itens.map(obra => {
            const detalhes = [obra.diretor, obra.anoProducao, obra.classificacaoIndicativa].filter(Boolean).join(' · ')
            const ocupado = ocupadoId === obra.id
            return (
              <li key={obra.id} className="py-3">
                {(obra.posterUrl || obra.bannerUrl) && (
                  <div className="mb-3 flex flex-wrap items-start gap-3">
                    {obra.posterUrl && <ObraImagem src={obra.posterUrl} alt={`Pôster de ${obra.titulo}`} accessToken={token} className="h-24 max-w-full rounded object-contain" />}
                    {obra.bannerUrl && <ObraImagem src={obra.bannerUrl} alt={`Banner de ${obra.titulo}`} accessToken={token} className="h-24 max-w-full rounded object-contain" />}
                  </div>
                )}
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="min-w-0 flex-1 space-y-1">
                    <p className="break-words font-semibold">{obra.titulo}</p>
                    {detalhes && <p className="break-words text-sm text-(--uira-text-muted)">{detalhes}</p>}
                    {obra.sinopse && (
                      <p className="line-clamp-2 text-sm text-(--uira-text-muted)">{obra.sinopse}</p>
                    )}
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {acaoVideo(obra)}
                    {status === 'PENDENTE' && <>
                      <Button
                        type="button"
                        size="form"
                        disabled={ocupadoId !== null}
                        aria-label={`Aprovar ${obra.titulo}`}
                        onClick={() => void aprovar(obra)}
                      >
                        {ocupado ? 'Processando…' : 'Aprovar'}
                      </Button>
                      <Button
                        type="button"
                        size="form"
                        variant="ghost"
                        disabled={ocupadoId !== null}
                        aria-label={`Rejeitar ${obra.titulo}`}
                        onClick={() => setRejeitandoId(atual => atual === obra.id ? null : obra.id)}
                      >
                        Rejeitar
                      </Button>
                    </>}
                  </div>
                </div>
                {status === 'PENDENTE' && rejeitandoId === obra.id && (
                  <FormularioRejeicao
                    identificador={`motivo-rejeicao-obra-${obra.id}`}
                    rotuloAlvo={obra.titulo}
                    ocupado={ocupado}
                    onConfirmar={motivo => rejeitar(obra, motivo)}
                    onCancelar={() => setRejeitandoId(null)}
                  />
                )}
              </li>
            )
          })}
        </ul>
      ) : (
        <p className="mt-4 text-sm text-(--uira-text-muted)">
          Nenhuma obra com status {STATUS_FILTROS.find(item => item.valor === status)?.rotulo.toLowerCase()}.
        </p>
      )}
    </section>
  )
}

function FilaAprovacaoProdutores({ onAtualizado }: { onAtualizado: () => void }) {
  const token = useOutletContext<string>()
  const [status, setStatus] = useState<StatusAprovacao>('PENDENTE')
  const [versao, setVersao] = useState(0)
  const [itens, setItens] = useState<SolicitacaoProdutorAdmin[]>([])
  const [chaveConcluida, setChaveConcluida] = useState('')
  const [ocupadoId, setOcupadoId] = useState<number | null>(null)
  const [rejeitandoId, setRejeitandoId] = useState<number | null>(null)
  const [erro, setErro] = useState('')
  const [mensagem, setMensagem] = useState('')

  const chaveCarregamento = `produtores-aprovacao:${status}:${versao}`
  const carregando = chaveConcluida !== chaveCarregamento

  useEffect(() => {
    const controller = new AbortController()
    void listarSolicitacoesProdutores(token, status, controller.signal)
      .then(lista => {
        if (!controller.signal.aborted) {
          setItens(lista)
          setErro('')
        }
      })
      .catch(falha => {
        if (!controller.signal.aborted) {
          setItens([])
          setErro(mensagemErro(falha))
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setChaveConcluida(chaveCarregamento)
      })
    return () => controller.abort()
  }, [token, status, versao, chaveCarregamento])

  async function aprovar(item: SolicitacaoProdutorAdmin) {
    setOcupadoId(item.id)
    setErro('')
    setMensagem('')
    try {
      await aprovarSolicitacaoProdutor(token, item.id)
      setRejeitandoId(null)
      const nome = item.usuarioNome ?? item.usuarioEmail ?? `#${item.id}`
      setMensagem(`Solicitação de ${nome} aprovada. Usuário promovido a produtor.`)
      setVersao(v => v + 1)
      onAtualizado()
    } catch (falha) {
      setErro(mensagemErro(falha))
    } finally {
      setOcupadoId(null)
    }
  }

  async function rejeitar(item: SolicitacaoProdutorAdmin, motivoRejeicao: string) {
    setOcupadoId(item.id)
    setErro('')
    setMensagem('')
    try {
      await rejeitarSolicitacaoProdutor(token, item.id, motivoRejeicao)
      setRejeitandoId(null)
      const nome = item.usuarioNome ?? item.usuarioEmail ?? `#${item.id}`
      setMensagem(`Solicitação de ${nome} rejeitada.`)
      setVersao(v => v + 1)
      onAtualizado()
    } catch (falha) {
      setErro(mensagemErro(falha))
    } finally {
      setOcupadoId(null)
    }
  }

  return (
    <section className={painel}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-bold">Solicitações para produtor</h2>
        <div className="flex flex-wrap items-center gap-2">
          {STATUS_FILTROS.map(filtro => (
            <Button
              key={filtro.valor}
              type="button"
              size="form"
              variant={status === filtro.valor ? 'primary' : 'secondary'}
              disabled={ocupadoId !== null}
              onClick={() => {
                setStatus(filtro.valor)
                setRejeitandoId(null)
                setMensagem('')
                setErro('')
              }}
            >
              {filtro.rotulo}
            </Button>
          ))}
          <Button
            type="button"
            size="form"
            variant="ghost"
            disabled={ocupadoId !== null}
            onClick={() => setVersao(v => v + 1)}
          >
            Atualizar
          </Button>
        </div>
      </div>

      {mensagem && <p role="status" className="mt-3 text-sm text-green-300">{mensagem}</p>}
      {erro && <p role="alert" className="mt-3 text-sm text-red-300">{erro}</p>}

      {carregando ? (
        <p role="status" className="mt-4 text-sm">Carregando solicitações de produtor…</p>
      ) : itens.length > 0 ? (
        <ul className="mt-4 divide-y divide-(--uira-ghost-border)">
          {itens.map(item => {
            const nome = item.usuarioNome ?? 'Usuário sem nome'
            const dataSolicitacao = formatarDataHora(item.solicitadoEm)
            const resumo = [item.usuarioEmail, dataSolicitacao ? `Solicitado em ${dataSolicitacao}` : null].filter(Boolean).join(' · ')
            const ocupado = ocupadoId === item.id
            return (
              <li key={item.id} className="py-3">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="min-w-0 flex-1 space-y-1">
                    <p className="break-words font-semibold">{nome}</p>
                    {resumo && <p className="break-words text-sm text-(--uira-text-muted)">{resumo}</p>}
                    {item.justificativa && (
                      <p className="break-words text-sm text-(--uira-text)">
                        <span className="text-(--uira-text-muted)">Justificativa: </span>
                        {item.justificativa}
                      </p>
                    )}
                    {item.motivoRejeicao && (
                      <p className="break-words text-sm text-red-300">
                        Motivo da rejeição: {item.motivoRejeicao}
                      </p>
                    )}
                  </div>
                  {status === 'PENDENTE' && (
                    <div className="flex flex-wrap gap-2">
                      <Button
                        type="button"
                        size="form"
                        disabled={ocupadoId !== null}
                        aria-label={`Aprovar ${nome}`}
                        onClick={() => void aprovar(item)}
                      >
                        {ocupado ? 'Processando…' : 'Aprovar'}
                      </Button>
                      <Button
                        type="button"
                        size="form"
                        variant="ghost"
                        disabled={ocupadoId !== null}
                        aria-label={`Rejeitar ${nome}`}
                        onClick={() => setRejeitandoId(atual => atual === item.id ? null : item.id)}
                      >
                        Rejeitar
                      </Button>
                    </div>
                  )}
                </div>
                {status === 'PENDENTE' && rejeitandoId === item.id && (
                  <FormularioRejeicao
                    identificador={`motivo-rejeicao-produtor-${item.id}`}
                    rotuloAlvo={nome}
                    ocupado={ocupado}
                    onConfirmar={motivo => rejeitar(item, motivo)}
                    onCancelar={() => setRejeitandoId(null)}
                  />
                )}
              </li>
            )
          })}
        </ul>
      ) : (
        <p className="mt-4 text-sm text-(--uira-text-muted)">
          Nenhuma solicitação de produtor com status {STATUS_FILTROS.find(item => item.valor === status)?.rotulo.toLowerCase()}.
        </p>
      )}
    </section>
  )
}

interface RegistroResumo {
  id: string | number
  nome: string
  detalhe: string
  ativo: boolean
  protegida?: boolean
}

interface GestaoProps<T> {
  recurso: 'obras' | 'usuarios'
  titulo: string
  rotuloBusca: string
  gatilhoAtualizacao?: number
  resumir: (registro: T) => RegistroResumo
  acoesAdicionais?: (registro: T) => ReactNode
  editor: (registro: T, salvar: (dados: unknown) => Promise<void>, cancelar: () => void, ocupado: boolean) => ReactNode
}

function Gestao<T>({ recurso, titulo, rotuloBusca, gatilhoAtualizacao = 0, resumir, acoesAdicionais, editor }: GestaoProps<T>) {
  const token = useOutletContext<string>()
  const [consulta, setConsulta] = useState('')
  const [pagina, setPagina] = useState(0)
  const [versao, setVersao] = useState(0)
  const [resultado, setResultado] = useState<ResultadosAdmin<T> | null>(null)
  const [chaveConcluida, setChaveConcluida] = useState('')
  const [ocupado, setOcupado] = useState(false)
  const [erro, setErro] = useState('')
  const [mensagem, setMensagem] = useState('')
  const [edicao, setEdicao] = useState<T | null>(null)
  const areaEdicao = useRef<HTMLDivElement>(null)
  const chaveCarregamento = `${recurso}:${consulta}:${pagina}:${versao}:${gatilhoAtualizacao}`
  const carregando = chaveConcluida !== chaveCarregamento

  useEffect(() => {
    if (edicao) areaEdicao.current?.focus()
  }, [edicao])

  useEffect(() => {
    const controller = new AbortController()
    const busca = new URLSearchParams({ q: consulta, pagina: String(pagina) })
    void requisitarAdmin<ResultadosAdmin<T>>(token, `${recurso}?${busca}`, { signal: controller.signal })
      .then(dados => { if (!controller.signal.aborted) { setResultado(dados); setErro('') } })
      .catch(falha => { if (!controller.signal.aborted) { setResultado(null); setErro(mensagemErro(falha)) } })
      .finally(() => { if (!controller.signal.aborted) setChaveConcluida(chaveCarregamento) })
    return () => controller.abort()
  }, [token, recurso, consulta, pagina, versao, gatilhoAtualizacao, chaveCarregamento])

  function buscar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const termo = String(new FormData(event.currentTarget).get('q') ?? '').trim()
    setEdicao(null)
    setMensagem('')
    setPagina(0)
    setConsulta(termo)
    setVersao(v => v + 1)
  }

  async function editar(id: RegistroResumo['id']) {
    setOcupado(true)
    setErro('')
    setMensagem('')
    try {
      setEdicao(await requisitarAdmin<T>(token, `${recurso}/${id}`))
    } catch (falha) {
      setErro(mensagemErro(falha))
    } finally {
      setOcupado(false)
    }
  }

  async function alterar(id: RegistroResumo['id'], caminho: string, metodo: 'PUT' | 'PATCH', dados: unknown, retorno: string) {
    setOcupado(true)
    setErro('')
    setMensagem('')
    try {
      await requisitarAdmin<T>(token, `${recurso}/${id}${caminho}`, { method: metodo, body: JSON.stringify(dados) })
      setEdicao(null)
      setMensagem(retorno)
      setVersao(v => v + 1)
    } catch (falha) {
      setErro(mensagemErro(falha))
    } finally {
      setOcupado(false)
    }
  }

  function alterarAtividade(item: RegistroResumo) {
    if (item.ativo && !window.confirm(`Desativar ${item.nome}? O histórico será preservado.`)) return
    void alterar(item.id, '/atividade', 'PATCH', { ativo: !item.ativo },
      item.ativo ? 'Registro desativado.' : 'Registro reativado.')
  }

  return <section className={painel}>
    <h2 className="text-xl font-bold">{titulo}</h2>
    <form onSubmit={buscar} className="mt-4 flex flex-wrap items-end gap-2">
      <FormField id={`buscar-${recurso}`} name="q" label={rotuloBusca} type="search" wrapperClassName="min-w-0 flex-1" />
      <Button type="submit" size="form" disabled={ocupado}>Buscar</Button>
    </form>
    {mensagem && <p role="status" className="mt-3 text-sm text-green-300">{mensagem}</p>}
    {erro && <p role="alert" className="mt-3 text-sm text-red-300">{erro}</p>}
    {edicao && <div ref={areaEdicao} tabIndex={-1}>
      {editor(edicao, dados => alterar(resumir(edicao).id, '', 'PUT', dados, 'Alterações salvas.'),
        () => { setEdicao(null); setErro('') }, ocupado)}
    </div>}
    {carregando ? <p role="status" className="mt-4 text-sm">Carregando registros…</p> :
      resultado && (resultado.itens.length ? <ul className="mt-4 divide-y divide-(--uira-ghost-border)">
        {resultado.itens.map(registro => {
          const item = resumir(registro)
          return <li key={item.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
            <div className="min-w-0"><p className="break-words font-semibold">{item.nome}</p>
              <p className="break-words text-sm text-(--uira-text-muted)">{item.detalhe}</p></div>
            {item.protegida ? <span className="text-sm text-(--uira-text-muted)">Somente consulta</span> :
              <div className="flex flex-wrap gap-2">
                {acoesAdicionais?.(registro)}
                <Button variant="secondary" size="form" disabled={ocupado} aria-label={`Editar ${item.nome}`}
                  onClick={() => void editar(item.id)}>Editar</Button>
                <Button variant="ghost" size="form" disabled={ocupado}
                  aria-label={`${item.ativo ? 'Excluir' : 'Reativar'} ${item.nome}`}
                  onClick={() => alterarAtividade(item)}>{item.ativo ? 'Excluir' : 'Reativar'}</Button>
              </div>}
          </li>
        })}
      </ul> : <p className="mt-4 text-sm text-(--uira-text-muted)">Nenhum registro encontrado.</p>)}
    {!carregando && resultado && resultado.totalPaginas > 1 && <div className="mt-4 flex flex-wrap items-center gap-3">
      <Button size="form" variant="secondary" disabled={ocupado || pagina === 0} onClick={() => setPagina(p => p - 1)}>Anterior</Button>
      <span className="text-sm">Página {pagina + 1} de {resultado.totalPaginas}</span>
      <Button size="form" variant="secondary" disabled={ocupado || pagina + 1 >= resultado.totalPaginas} onClick={() => setPagina(p => p + 1)}>Próxima</Button>
    </div>}
  </section>
}

const texto = (dados: FormData, nome: string) => String(dados.get(nome) ?? '').trim()
const opcional = (dados: FormData, nome: string) => texto(dados, nome) || null

function EditorObra({ registro, salvar, cancelar, ocupado }: {
  registro: ObraAdmin; salvar: (dados: unknown) => Promise<void>; cancelar: () => void; ocupado: boolean
}) {
  const token = useOutletContext<string>()
  const [generos, setGeneros] = useState<GeneroItem[]>([])
  const { obra } = registro
  useEffect(() => {
    let ativo = true
    void listarGenerosDisponiveis(token).then(itens => { if (ativo) setGeneros(itens) }).catch(() => null)
    return () => { ativo = false }
  }, [token])

  function enviar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    void salvar({
      estadoOrigem: opcional(form, 'estadoOrigem')?.toUpperCase() ?? null,
      obra: {
        titulo: texto(form, 'titulo'),
        tituloOriginal: opcional(form, 'tituloOriginal'),
        diretor: opcional(form, 'diretor'),
        sinopse: opcional(form, 'sinopse'),
        anoProducao: opcional(form, 'anoProducao') === null ? null : Number(texto(form, 'anoProducao')),
        idiomaOriginal: opcional(form, 'idiomaOriginal'),
        posterUrl: opcional(form, 'posterUrl'),
        bannerUrl: opcional(form, 'bannerUrl'),
        detalhesUrl: opcional(form, 'detalhesUrl'),
        disponivel: form.has('disponivel'),
        status: registro.status,
        dataInicioExibicao: opcional(form, 'dataInicioExibicao'),
        dataFimExibicao: opcional(form, 'dataFimExibicao'),
        classificacaoIndicativa: texto(form, 'classificacaoIndicativa'),
        generos: generos.length ? form.getAll('generos').map(String) : obra.generos,
      },
    })
  }

  return <form key={obra.id} onSubmit={enviar} className="mt-4 space-y-4 rounded-lg border border-(--uira-ghost-border) p-4">
    <h3 className="font-bold">Editar obra</h3>
    <div className={grade}>
      <FormField id="admin-obra-titulo" name="titulo" label="Título" defaultValue={obra.titulo} maxLength={225} required pattern={'.*\\S.*'} />
      <FormField id="admin-obra-original" name="tituloOriginal" label="Título original" defaultValue={obra.tituloOriginal ?? ''} maxLength={225} />
      <FormField id="admin-obra-diretor" name="diretor" label="Direção" defaultValue={obra.diretor ?? ''} maxLength={200} />
      <FormField id="admin-obra-ano" name="anoProducao" label="Ano de produção" type="number" min={1800} max={new Date().getFullYear()} defaultValue={obra.anoProducao ?? ''} />
      <FormField id="admin-obra-idioma" name="idiomaOriginal" label="Idioma original" defaultValue={obra.idiomaOriginal ?? ''} maxLength={10} />
      <FormField id="admin-obra-estado" name="estadoOrigem" label="UF de origem" defaultValue={registro.estadoOrigem ?? ''} maxLength={2} />
      <label className="space-y-1 text-sm">Classificação indicativa
        <select className={campo} name="classificacaoIndicativa" defaultValue={obra.classificacaoIndicativa ?? 'LIVRE'}>
          {['LIVRE', 'DEZ', 'DOZE', 'QUATORZE', 'DEZESSEIS', 'DEZOITO'].map(valor => <option key={valor}>{valor}</option>)}
        </select>
      </label>
      <label className="flex items-center gap-2 text-sm"><input name="disponivel" type="checkbox" defaultChecked={registro.disponivel} /> Disponível para reprodução</label>
      <FormField id="admin-obra-poster" name="posterUrl" label="Link do pôster" defaultValue={obra.posterUrl ?? ''} />
      <FormField id="admin-obra-banner" name="bannerUrl" label="Link do banner" defaultValue={obra.bannerUrl ?? ''} />
      <FormField id="admin-obra-detalhes" name="detalhesUrl" label="Link dos detalhes" defaultValue={obra.detalhesUrl ?? ''} />
      <FormField id="admin-obra-inicio" name="dataInicioExibicao" label="Início de exibição" type="datetime-local" step={1} defaultValue={obra.dataInicioExibicao ?? ''} />
      <FormField id="admin-obra-fim" name="dataFimExibicao" label="Fim de exibição" type="datetime-local" step={1} defaultValue={obra.dataFimExibicao ?? ''} />
    </div>
    <label className="block space-y-1 text-sm">Sinopse
      <textarea name="sinopse" rows={3} defaultValue={obra.sinopse ?? ''} className={campo} />
    </label>
    {generos.length > 0 && <fieldset>
      <legend className="mb-2 text-sm font-semibold">Gêneros</legend>
      <div className="flex flex-wrap gap-3 text-sm">
        {generos.map(genero => <label key={genero.id} className="flex items-center gap-1">
          <input name="generos" type="checkbox" value={genero.id} defaultChecked={obra.generos.includes(genero.id)} /> {genero.rotulo}
        </label>)}
      </div>
    </fieldset>}
    <div className="flex flex-wrap gap-2">
      <Button type="submit" size="form" disabled={ocupado}>Salvar alterações</Button>
      <Button variant="ghost" size="form" disabled={ocupado} onClick={cancelar}>Cancelar</Button>
    </div>
  </form>
}

function EditorUsuario({ registro, salvar, cancelar, ocupado }: {
  registro: UsuarioAdmin; salvar: (dados: unknown) => Promise<void>; cancelar: () => void; ocupado: boolean
}) {
  function enviar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    void salvar({
      nome: texto(form, 'nome'),
      nomeExibicao: opcional(form, 'nomeExibicao'),
      email: texto(form, 'email'),
      dataNascimento: texto(form, 'dataNascimento'),
      estado: opcional(form, 'estado')?.toUpperCase() ?? null,
    })
  }
  return <form key={registro.id} onSubmit={enviar} className="mt-4 space-y-4 rounded-lg border border-(--uira-ghost-border) p-4">
    <h3 className="font-bold">Editar usuário</h3>
    <div className={grade}>
      <FormField id="admin-usuario-nome" name="nome" label="Nome" required defaultValue={registro.nome} pattern={'.*\\S.*'} maxLength={255} />
      <FormField id="admin-usuario-exibicao" name="nomeExibicao" label="Nome de exibição" defaultValue={registro.nomeExibicao ?? ''} maxLength={255} />
      <FormField id="admin-usuario-email" name="email" label="E-mail" type="email" required defaultValue={registro.email} maxLength={255} />
      <FormField id="admin-usuario-nascimento" name="dataNascimento" label="Data de nascimento" type="date" required defaultValue={registro.dataNascimento} />
      <FormField id="admin-usuario-estado" name="estado" label="UF" defaultValue={registro.estado ?? ''} maxLength={2} />
    </div>
    <div className="flex flex-wrap gap-2">
      <Button type="submit" size="form" disabled={ocupado}>Salvar alterações</Button>
      <Button variant="ghost" size="form" disabled={ocupado} onClick={cancelar}>Cancelar</Button>
    </div>
  </form>
}

export function InicioAdmin() {
  return <>
    <h1 className="text-3xl font-bold">Administração</h1>
    <div className="grid gap-4 sm:grid-cols-2">
      <Button to="/admin/obras" variant="secondary" className="border border-(--uira-ghost-border)">Gerenciar obras</Button>
      <Button to="/admin/usuarios" variant="secondary" className="border border-(--uira-ghost-border)">Gerenciar usuários</Button>
    </div>
  </>
}

export function GerenciarObras() {
  const token = useOutletContext<string>()
  const [atualizacaoCatalogo, setAtualizacaoCatalogo] = useState(0)
  const [obraEmPrevia, setObraEmPrevia] = useState<ObraAdmin['obra'] | null>(null)

  function acaoVideo(obra: ObraAdmin['obra']) {
    return <Button type="button" size="form" variant="ghost"
      aria-label={`Ir para o Vídeo de ${obra.titulo}`}
      onClick={() => setObraEmPrevia(obra)}>
      Ir para o Vídeo
    </Button>
  }

  return <>
    <h1 className="text-3xl font-bold">Gerenciar obras</h1>
    <FilaAprovacaoObras onAtualizado={() => setAtualizacaoCatalogo(v => v + 1)} acaoVideo={acaoVideo} />
    <Gestao<ObraAdmin>
      recurso="obras"
      titulo="Obras do catálogo"
      rotuloBusca="Buscar por título ou direção"
      gatilhoAtualizacao={atualizacaoCatalogo}
      acoesAdicionais={({ obra }) => acaoVideo(obra)}
      resumir={({ obra, status }) => ({
        id: obra.id,
        nome: obra.titulo,
        ativo: status === 'ATIVO',
        detalhe: [obra.diretor, obra.anoProducao, status === 'ATIVO' ? 'Ativa' : status === 'INATIVO' ? 'Desativada' : 'Rascunho'].filter(Boolean).join(' · '),
      })}
      editor={(registro, salvar, cancelar, ocupado) =>
        <EditorObra key={registro.obra.id} {...{ registro, salvar, cancelar, ocupado }} />}
    />
    {obraEmPrevia && <VideoRevisaoObra key={obraEmPrevia.id} obra={obraEmPrevia} token={token} fechar={() => setObraEmPrevia(null)} />}
  </>
}

export function GerenciarUsuarios() {
  const [atualizacaoUsuarios, setAtualizacaoUsuarios] = useState(0)

  return <>
    <h1 className="text-3xl font-bold">Gerenciar usuários</h1>
    <FilaAprovacaoProdutores onAtualizado={() => setAtualizacaoUsuarios(v => v + 1)} />
    <Gestao<UsuarioAdmin>
      recurso="usuarios"
      titulo="Usuários cadastrados"
      rotuloBusca="Buscar por nome ou e-mail"
      gatilhoAtualizacao={atualizacaoUsuarios}
      resumir={registro => ({
        id: registro.id,
        nome: registro.nome,
        ativo: registro.ativo,
        protegida: registro.tipoUsuario === 'ADMIN',
        detalhe: [registro.email, registro.tipoUsuario, registro.ativo ? 'Ativo' : 'Desativado'].join(' · '),
      })}
      editor={(registro, salvar, cancelar, ocupado) =>
        <EditorUsuario key={registro.id} {...{ registro, salvar, cancelar, ocupado }} />}
    />
  </>
}
