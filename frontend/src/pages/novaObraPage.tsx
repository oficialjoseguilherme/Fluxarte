import { useEffect, useState, useSyncExternalStore, type FormEvent, type ReactNode } from 'react'
import { Navigate } from 'react-router'
import { cadastrarObra, type ObraCadastradaResponse } from '../apis/produtorApi'
import {
  listarEstadosDisponiveis,
  listarGenerosDisponiveis,
  type EstadoItem,
  type GeneroItem,
} from '../apis/recomendacaoapi'
import Button from '../components/button'
import FormField, { type FormFieldProps } from '../components/formField'
import { authStore } from '../stores/authStore'
import { adicionarObraEmRevisao } from '../stores/listaRevisao'
import {
  CLASSIFICACOES_INDICATIVAS,
  URL_PORTAL_EDUPLAY,
  URL_TUTORIAL_EDUPLAY,
  criarRegistroRevisaoLocal,
  modeloLinkVideo,
  montarPayloadCadastroObra,
} from '../utils/formularioCinemateca'
import { ehAdmin, identificarProdutor } from '../utils/perfilUsuario'

const campoClassName = 'w-full rounded-md border border-(--uira-input-border) bg-(--uira-input) px-3 py-2 text-(--uira-text) focus-visible:outline-2 focus-visible:outline-(--uira-accent)'
const grade = 'grid gap-4 sm:grid-cols-2'
const anoAtual = new Date().getFullYear()

function Secao({ id, titulo, children }: { id: string; titulo: string; children: ReactNode }) {
  return <section aria-labelledby={id} className="space-y-4 rounded-xl border border-(--uira-ghost-border) bg-(--uira-surface) p-4 sm:p-6">
    <h2 id={id} className="text-xl font-bold">{titulo}</h2>
    {children}
  </section>
}

function Campo({ name, ...props }: Omit<FormFieldProps, 'id' | 'name'> & { name: string }) {
  return <FormField {...props} id={name} name={name} />
}

function CampoImagem({ name, label }: { name: 'poster' | 'banner'; label: string }) {
  const [preview, setPreview] = useState<string | null>(null)
  useEffect(() => {
    if (preview) return () => URL.revokeObjectURL(preview)
  }, [preview])

  return <div className="space-y-2">
    <Campo
      name={name}
      label={label}
      type="file"
      accept="image/png,image/jpeg"
      aria-describedby="imagens-dica"
      onChange={evento => {
        const arquivo = evento.currentTarget.files?.[0]
        setPreview(arquivo?.size && arquivo.size <= 1024 * 1024 ? URL.createObjectURL(arquivo) : null)
      }}
    />
    {preview && <img src={preview} alt={`Prévia de ${name === 'poster' ? 'pôster' : 'banner'}`} className="max-h-36 max-w-full rounded object-contain" />}
  </div>
}

function CampoLongo({ name, label, dica }: { name: string; label: string; dica?: string }) {
  return <div className="space-y-1">
    <label htmlFor={name} className="block text-sm font-medium text-(--uira-label)">{label}</label>
    {dica && <p id={`${name}-dica`} className="text-xs text-(--uira-text-muted)">{dica}</p>}
    <textarea id={name} name={name} rows={3}
      aria-describedby={dica ? `${name}-dica` : undefined}
      className={campoClassName} />
  </div>
}

function OpcaoGenero({ id, rotulo }: { id: string; rotulo: string }) {
  return <label className="flex min-w-0 cursor-pointer items-center gap-2 text-sm text-(--uira-label)">
    <input name="generos" value={id} type="checkbox" className="size-4 shrink-0 accent-(--uira-accent)" />
    <span>{rotulo}</span>
  </label>
}

function FormularioObra({
  produtorId,
  accessToken,
}: {
  produtorId: string | null
  accessToken: string
}) {
  const [chaveFormulario, setChaveFormulario] = useState(0)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  const [obraEnviada, setObraEnviada] = useState<ObraCadastradaResponse | null>(null)
  const [estados, setEstados] = useState<EstadoItem[]>([])
  const [generos, setGeneros] = useState<GeneroItem[]>([])
  const [carregandoOpcoes, setCarregandoOpcoes] = useState(true)
  const [erroOpcoes, setErroOpcoes] = useState<string | null>(null)

  useEffect(() => {
    let ativo = true

    Promise.all([
      listarEstadosDisponiveis(accessToken),
      listarGenerosDisponiveis(accessToken),
    ])
      .then(([listaEstados, listaGeneros]) => {
        if (!ativo) return
        setEstados(listaEstados)
        setGeneros(listaGeneros)
        setErroOpcoes(listaEstados.length === 0 && listaGeneros.length === 0
          ? 'Não foi possível carregar estados e gêneros disponíveis.'
          : null)
      })
      .catch(falha => {
        if (!ativo) return
        setErroOpcoes(falha instanceof Error ? falha.message : 'Não foi possível carregar estados e gêneros.')
      })
      .finally(() => {
        if (ativo) setCarregandoOpcoes(false)
      })

    return () => {
      ativo = false
    }
  }, [accessToken])

  async function enviarObra(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (enviando) return

    const formData = new FormData(event.currentTarget)
    const ufsValidas = new Set(estados.map(item => item.sigla))
    const generosValidos = new Set(generos.map(item => item.id))
    const { payload, erroValidacao } = montarPayloadCadastroObra(formData, { ufsValidas, generosValidos })
    if (erroValidacao || !payload) {
      setErro(erroValidacao ?? 'Preencha os campos obrigatórios e confira os valores informados.')
      return
    }

    const imagens: { poster?: File; banner?: File } = {}
    for (const campo of ['poster', 'banner'] as const) {
      const imagem = formData.get(campo)
      if (!(imagem instanceof File) || !imagem.name) continue
      const rotulo = campo === 'poster' ? 'pôster' : 'banner'
      if (!imagem.size || imagem.size > 1024 * 1024) {
        setErro(`Envie um arquivo de ${rotulo} de até 1 MB.`)
        return
      }
      if (imagem.type && imagem.type !== 'image/png' && imagem.type !== 'image/jpeg') {
        setErro(`Envie um arquivo PNG ou JPEG para o ${rotulo}.`)
        return
      }
      imagens[campo] = imagem
    }

    setEnviando(true)
    setErro(null)
    try {
      const criada = await cadastrarObra(payload, imagens, { accessToken })
      if (produtorId) {
        try {
          adicionarObraEmRevisao(produtorId, criarRegistroRevisaoLocal({
            titulo: criada.titulo,
            sinopse: criada.sinopse ?? '',
            ano: criada.anoProducao ?? anoAtual,
            classificacaoIndicativa: criada.classificacaoIndicativa ?? payload.classificacaoIndicativa,
            uf: payload.estadoOrigem ?? '',
            direcao: criada.diretor ?? '',
            linkVideoFilme: payload.linkVideoEduplay ?? null,
            linkVideoTrailer: payload.linkVideoTrailer ?? null,
            linkVideoDirecao: payload.linkVideoDirecao ?? null,
            duracaoSegundos: payload.duracaoSegundos ?? null,
            generos: criada.generos ?? payload.generos ?? [],
          }))
        } catch {
          // Ignora indisponibilidade de armazenamento local após persistência no servidor.
        }
      }
      setObraEnviada(criada)
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } catch (falha) {
      setErro(falha instanceof Error ? falha.message : 'Não foi possível cadastrar a obra.')
    } finally {
      setEnviando(false)
    }
  }

  function iniciarNovoCadastro() {
    setObraEnviada(null)
    setErro(null)
    setChaveFormulario(anterior => anterior + 1)
  }

  return <div className="mx-auto w-full max-w-5xl px-4 pb-16 pt-24 sm:px-7">
    <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 className="text-3xl font-bold sm:text-4xl">Nova obra</h1>
        <p className="mt-1 text-sm text-(--uira-text-muted)">
          Cadastre sua obra audiovisual vinculada ao EduPlay para análise e publicação no catálogo.
        </p>
      </div>
      <div className="flex flex-wrap gap-2">
        <Button to="/catalogo" variant="ghost" size="form">Voltar ao catálogo</Button>
      </div>
    </div>

    {obraEnviada ? (
      <section role="status" className="space-y-4 rounded-xl border border-green-400/40 bg-(--uira-surface) p-6">
        <h2 className="text-xl font-bold text-green-300">
          {obraEnviada.statusAprovacao === 'APROVADO'
            ? 'Obra cadastrada com sucesso'
            : 'Obra enviada para a fila de aprovação'}
        </h2>
        <p className="text-sm text-(--uira-text)">
          {obraEnviada.statusAprovacao === 'APROVADO'
            ? `A obra "${obraEnviada.titulo}" foi cadastrada no sistema.`
            : `A obra "${obraEnviada.titulo}" foi cadastrada e entrou na fila de aprovação do administrador. Assim que for aprovada, ela ficará visível no catálogo.`}
        </p>
        <div className="flex flex-wrap gap-3 pt-1">
          <Button type="button" size="form" onClick={iniciarNovoCadastro}>Cadastrar outra obra</Button>
          <Button to="/catalogo" variant="secondary" size="form">Voltar ao catálogo</Button>
        </div>
      </section>
    ) : (
      <form
        key={chaveFormulario}
        onSubmit={enviarObra}
        onInvalid={() => setErro('Preencha os campos obrigatórios e confira os valores destacados.')}
        onChange={() => { if (erro) setErro(null) }}
        className="space-y-5"
      >
        <Secao id="identificacao" titulo="Identificação">
          <div className={grade}>
            <Campo name="titulo" label="Título" required maxLength={225} pattern={'.*\\S.*'} />
            <Campo name="tituloOriginal" label="Título original (opcional)" maxLength={225} />
            <Campo name="diretor" label="Direção" maxLength={500} />
            <Campo name="idiomaOriginal" label="Idioma original" maxLength={10} placeholder="pt-BR" />
          </div>
          <CampoLongo name="sinopse" label="Sinopse" />
          <div className={grade}>
            <Campo name="anoProducao" label="Ano de produção" type="number" min={1800} max={anoAtual} required />
            <div className="space-y-1">
              <label htmlFor="estadoOrigem" className="block text-sm font-medium text-(--uira-label)">
                Estado de origem (UF)
              </label>
              <select
                id="estadoOrigem"
                name="estadoOrigem"
                defaultValue=""
                disabled={carregandoOpcoes && estados.length === 0}
                className={campoClassName}
              >
                <option value="">
                  {carregandoOpcoes && estados.length === 0 ? 'Carregando estados…' : 'Não informado'}
                </option>
                {estados.map(uf => (
                  <option key={uf.sigla} value={uf.sigla}>{uf.sigla} — {uf.nome}</option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <label htmlFor="classificacaoIndicativa" className="block text-sm font-medium text-(--uira-label)">
                Classificação indicativa
              </label>
              <select
                id="classificacaoIndicativa"
                name="classificacaoIndicativa"
                className={campoClassName}
                defaultValue=""
                required
              >
                <option value="" disabled>Selecione a classificação</option>
                {CLASSIFICACOES_INDICATIVAS.map(([valor, rotulo]) => (
                  <option key={valor} value={valor}>{rotulo}</option>
                ))}
              </select>
            </div>
            <div>
              <Campo
                name="duracaoMinutos"
                label="Duração (em minutos)"
                type="number"
                min={0.1}
                step="any"
                placeholder="Ex.: 20"
                aria-describedby="duracao-dica"
              />
              <p id="duracao-dica" className="mt-1 text-xs text-(--uira-text-muted)">
                Convertida automaticamente para segundos ao enviar.
              </p>
            </div>
          </div>
          <fieldset className="space-y-2">
            <legend className="mb-2 text-sm font-semibold">Gêneros</legend>
            {erroOpcoes && <p role="alert" className="text-xs text-red-300">{erroOpcoes}</p>}
            <div className="grid grid-cols-2 gap-x-3 gap-y-2 rounded-md border border-(--uira-ghost-border) p-3 md:grid-cols-4">
              {carregandoOpcoes && generos.length === 0 ? (
                <p className="col-span-full text-xs text-(--uira-text-muted)">Carregando gêneros disponíveis…</p>
              ) : (
                generos.map(genero => (
                  <OpcaoGenero key={genero.id} id={genero.id} rotulo={genero.rotulo} />
                ))
              )}
            </div>
          </fieldset>
        </Secao>

        <Secao id="midias" titulo="Vídeos no EduPlay e imagens">
          <div className="space-y-3 rounded-lg border border-(--uira-ghost-border) bg-(--uira-bg)/50 p-4 text-sm">
            <p className="text-(--uira-text)">
              Os vídeos devem ser publicados previamente no <strong>EduPlay (RNP)</strong>. Depois do upload,
              cole abaixo os links do vídeo no domínio <code>eduplay.rnp.br</code>.
            </p>
            <div className="flex flex-wrap gap-2">
              <a
                href={URL_PORTAL_EDUPLAY}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center justify-center rounded-md bg-(--uira-accent) px-3 py-2 text-sm font-semibold text-white transition hover:opacity-90"
              >
                Abrir portal EduPlay
              </a>
              <a
                href={URL_TUTORIAL_EDUPLAY}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center justify-center rounded-md border border-(--uira-ghost-border) bg-(--uira-secondary) px-3 py-2 text-sm font-semibold text-(--uira-text) transition hover:bg-(--uira-ghost-bg)"
              >
                Assistir tutorial de upload no EduPlay
              </a>
            </div>
            <p id="midias-link-formato" className="text-xs text-(--uira-text-muted)">
              Exemplo de link aceito: <code>{modeloLinkVideo}</code> (substitua <code>videoId</code> pelo código do seu vídeo).
            </p>
          </div>
          <div className={grade}>
            <Campo
              name="linkVideoEduplay"
              label="Link do filme no EduPlay"
              type="url"
              placeholder={modeloLinkVideo}
              aria-describedby="midias-link-formato"
            />
            <Campo
              name="linkVideoTrailer"
              label="Link do trailer no EduPlay (opcional)"
              type="url"
              placeholder={modeloLinkVideo}
              aria-describedby="midias-link-formato"
            />
            <Campo
              name="linkVideoDirecao"
              label="Link do vídeo da direção no EduPlay (opcional)"
              type="url"
              placeholder={modeloLinkVideo}
              aria-describedby="midias-link-formato"
            />
            <p id="imagens-dica" className="text-sm text-(--uira-text-muted) sm:col-span-2">Imagens PNG ou JPEG de até 1 MB por arquivo.</p>
            <CampoImagem name="poster" label="Pôster / capa (opcional)" />
            <CampoImagem name="banner" label="Banner (opcional)" />
            <Campo name="detalhesUrl" label="Link de detalhes ou site oficial (opcional)" type="url" placeholder="https://..." />
          </div>
        </Secao>

        <Secao id="exibicao" titulo="Janela de exibição (opcional)">
          <div className={grade}>
            <Campo name="dataInicioExibicao" label="Início da exibição" type="datetime-local" step={1} />
            <Campo name="dataFimExibicao" label="Fim da exibição" type="datetime-local" step={1} />
          </div>
        </Secao>

        <div className="flex flex-wrap items-center gap-4">
          <Button type="submit" size="form" disabled={enviando}>
            {enviando ? 'Enviando obra…' : 'Enviar obra para aprovação'}
          </Button>
          {erro && <p role="alert" className="text-sm text-red-300">{erro}</p>}
        </div>
      </form>
    )}
  </div>
}

export default function NovaObraPage() {
  const { tokens } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const accessToken = tokens?.accessToken
  const produtorId = identificarProdutor(accessToken)
  const podeCadastrar = Boolean(produtorId || ehAdmin(accessToken))

  if (!accessToken || !podeCadastrar) return <Navigate to="/catalogo" replace />

  return (
    <FormularioObra
      key={produtorId ?? 'admin'}
      produtorId={produtorId}
      accessToken={accessToken}
    />
  )
}
