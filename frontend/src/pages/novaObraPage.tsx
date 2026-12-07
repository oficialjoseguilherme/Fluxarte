import { createContext, useContext, useRef, useState, useSyncExternalStore, type FormEvent, type ReactNode } from 'react'
import { Navigate, useSearchParams } from 'react-router'
import Button from '../components/button'
import FormField, { type FormFieldProps } from '../components/formField'
import { authStore } from '../stores/authStore'
import { adicionarObraEmRevisao, listarObrasEmRevisao } from '../stores/listaRevisao'
import { exemploCinemateca, exemploCinematecaId } from '../utils/exemploCinemateca'
import { formatoDuracao, modeloLinkVideo, montarRegistroCinemateca, valoresIniciaisCinemateca, type RegistroCinemateca, type ValoresCinemateca } from '../utils/formularioCinemateca'
import { identificarProdutor } from '../utils/perfilUsuario'

const campoClassName = 'w-full rounded-md border border-(--uira-input-border) bg-(--uira-input) px-3 py-2 text-(--uira-text) focus-visible:outline-2 focus-visible:outline-(--uira-accent)'
const grade = 'grid gap-4 sm:grid-cols-2'
const dicaTags = 'Separe as tags por vírgulas, como em tag1,tag2,tag3.'
const ValoresIniciais = createContext<ValoresCinemateca>({})
const ufs = [
  'AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA',
  'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO',
]

const classificacoes = [
  ['LIVRE', 'Livre'], ['DEZ', '10 anos'], ['DOZE', '12 anos'], ['QUATORZE', '14 anos'],
  ['DEZESSEIS', '16 anos'], ['DEZOITO', '18 anos'],
]

const generos = [
  'Animação', 'Aventura', 'Comédia', 'Documentário', 'Drama', 'Experimental', 'Expositivo',
  'Ficcionado', 'Ficção', 'Ficção científica', 'Infantil', 'Institucional', 'Meio ambiente',
  'Participativo', 'Policial', 'Romance', 'Stop motion', 'Terror', 'Videoarte', 'Videoclipe',
]

const creditos = [
  ['direcao', 'Direção'], ['roteiro', 'Roteiro'], ['fotografia', 'Fotografia'], ['edicao', 'Edição'],
  ['arte', 'Arte'], ['trilha', 'Trilha sonora'], ['som', 'Som'], ['elenco', 'Elenco'],
  ['produtora', 'Produtora'],
]

function Secao({ id, titulo, children }: { id: string; titulo: string; children: ReactNode }) {
  return <section aria-labelledby={id} className="space-y-4 rounded-xl border border-(--uira-ghost-border) bg-(--uira-surface) p-4 sm:p-6">
    <h2 id={id} className="text-xl font-bold">{titulo}</h2>
    {children}
  </section>
}

function Campo({ name, defaultValue, ...props }: Omit<FormFieldProps, 'id' | 'name'> & { name: string }) {
  const valor = useContext(ValoresIniciais)[name]
  const inicial = typeof valor === 'string' || typeof valor === 'number' ? valor : defaultValue
  return <FormField {...props} id={name} name={name} defaultValue={inicial} />
}

function CampoUf() {
  const valorInicial = useContext(ValoresIniciais).uf
  const [uf, setUf] = useState(() => typeof valorInicial === 'string' ? valorInicial.toUpperCase() : '')
  return <div>
    <FormField id="uf" name="uf" label="UF ou código de origem" list="ufs-cinemateca" value={uf}
      autoCapitalize="characters" onChange={event => setUf(event.target.value.toUpperCase())} />
    <datalist id="ufs-cinemateca">{ufs.map(uf => <option key={uf} value={uf} />)}</datalist>
  </div>
}

function CampoLongo({ name, label, dica }: { name: string; label: string; dica?: string }) {
  const valor = useContext(ValoresIniciais)[name]
  return <div className="space-y-1">
    <label htmlFor={name} className="block text-sm font-medium text-(--uira-label)">{label}</label>
    {dica && <p id={`${name}-dica`} className="text-xs text-(--uira-text-muted)">{dica}</p>}
    <textarea id={name} name={name} rows={3} defaultValue={typeof valor === 'string' ? valor : undefined}
      aria-describedby={dica ? `${name}-dica` : undefined}
      className={campoClassName} />
  </div>
}

function CampoPublicacao({ name, label }: { name: string; label: string }) {
  const valor = useContext(ValoresIniciais)[name]
  return <div className="space-y-1">
    <label htmlFor={name} className="block text-sm font-medium text-(--uira-label)">{label}</label>
    <select id={name} name={name} defaultValue={valor === 'PUBLICO' ? 'PUBLICO' : 'PRIVADO'} className={campoClassName}>
      <option value="PRIVADO">Privado</option>
      <option value="PUBLICO">Público</option>
    </select>
  </div>
}

function Opcao({ name, label, value }: { name: string; label: string; value?: string }) {
  const valor = useContext(ValoresIniciais)[name]
  const marcado = value === undefined ? valor === true : Array.isArray(valor) && valor.includes(value)
  return <label className="flex min-w-0 cursor-pointer items-center gap-2 text-sm text-(--uira-label)">
    <input name={name} value={value} type="checkbox" defaultChecked={marcado} className="size-4 shrink-0 accent-(--uira-accent)" />
    <span>{label}</span>
  </label>
}

function ItemProgramacao({ tipo, chave, indice, remover }: {
  tipo: 'categoria' | 'sessao'
  chave: number
  indice: number
  remover: () => void
}) {
  const prefixo = `${tipo}.${chave}`
  const titulo = `${tipo === 'categoria' ? 'Categoria' : 'Sessão'} ${indice + 1}`

  return <fieldset className="min-w-0 space-y-4 rounded-lg border border-(--uira-ghost-border) p-4">
    <legend className="px-2 font-semibold">{titulo}</legend>
    <div className={grade}>
      <Campo name={`${prefixo}.titulo`} label="Título" required />
      <CampoPublicacao name={`${prefixo}.statusPublicacao`} label="Status de publicação" />
      {tipo === 'categoria' && <Campo name={`${prefixo}.posicao`} label="Posição" type="number" min={0} required />}
    </div>
    <fieldset className="min-w-0 rounded-md border border-(--uira-ghost-border) p-3">
      <legend className="px-2 text-sm font-semibold">Evento</legend>
      <div className={grade}>
        {tipo === 'categoria' && <Campo name={`${prefixo}.evento.ano`} label="Ano do evento" type="number" min={1} required />}
        <CampoPublicacao name={`${prefixo}.evento.statusPublicacao`} label="Status de publicação do evento" />
      </div>
    </fieldset>
    {tipo === 'categoria' ? <>
      <div className="flex flex-wrap gap-x-5 gap-y-2">
        <Opcao name={`${prefixo}.competitiva`} label="Competitiva" />
        <Opcao name={`${prefixo}.paralela`} label="Paralela" />
      </div>
      <CampoLongo name={`${prefixo}.descricao`} label="Descrição" />
      <CampoLongo name={`${prefixo}.tags`} label="Tags da categoria" dica={dicaTags} />
    </> : <>
      <div className={grade}>
        <Campo name={`${prefixo}.inicio`} label="Início da sessão" type="datetime-local" step={1} required />
        <Campo name={`${prefixo}.fim`} label="Fim da sessão" type="datetime-local" step={1} required />
      </div>
      <Opcao name={`${prefixo}.dentroHorarioExibicao`} label="Dentro do horário de exibição" />
    </>}
    <Button type="button" variant="ghost" size="form" aria-label={`Remover ${titulo.toLowerCase()}`} onClick={remover}>Remover</Button>
  </fieldset>
}

function FormularioObra({ exemplo, produtorId }: { exemplo?: RegistroCinemateca; produtorId: string }) {
  const totalCategorias = exemplo?.categorias.length ?? 0
  const totalSessoes = exemplo?.sessoes.length ?? 0
  const proximaChave = useRef(totalCategorias + totalSessoes)
  const [categorias, setCategorias] = useState(() => Array.from({ length: totalCategorias }, (_, indice) => indice))
  const [sessoes, setSessoes] = useState(() => Array.from({ length: totalSessoes }, (_, indice) => totalCategorias + indice))
  const [valores] = useState(() => exemplo ? valoresIniciaisCinemateca(exemplo) : {})
  const [resultado, setResultado] = useState<'sucesso' | 'invalido' | 'falha' | null>(null)
  const [listaRevisao, setListaRevisao] = useState(() => {
    try {
      return listarObrasEmRevisao(produtorId)
    } catch {
      return []
    }
  })

  function cadastrarObra(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (resultado === 'sucesso') return
    const obra = montarRegistroCinemateca(new FormData(event.currentTarget), categorias, sessoes)
    try {
      const entrada = adicionarObraEmRevisao(produtorId, obra)
      setListaRevisao(entradas => [entrada, ...entradas])
      setResultado('sucesso')
    } catch {
      setResultado('falha')
    }
  }

  return <ValoresIniciais.Provider value={valores}>
    <div className="mx-auto w-full max-w-5xl px-4 pb-16 pt-24 sm:px-7">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-3xl font-bold sm:text-4xl">Nova obra</h1>
          {exemplo && <p className="mt-1 text-sm text-(--uira-text-muted)">Exemplo de teste · {exemplo.titulo}</p>}
        </div>
        <div className="flex flex-wrap gap-2">
          {exemplo ? <Button to="/obras/nova" variant="secondary" size="form">Limpar exemplo</Button>
            : <Button to={`/obras/nova?exemplo=${exemploCinematecaId}`} variant="secondary" size="form">Preencher com exemplo</Button>}
          <Button to="/catalogo" variant="ghost" size="form">Voltar ao catálogo</Button>
        </div>
      </div>
      <form onSubmit={cadastrarObra} onInvalid={() => setResultado('invalido')}
        onChange={() => setResultado(null)} className="space-y-5">
        <Secao id="identificacao" titulo="Identificação">
          <Campo name="titulo" label="Título" required pattern={'.*\\S.*'} />
          <CampoLongo name="sinopse" label="Sinopse" />
          <div className={grade}>
            <Campo name="ano" label="Ano de produção" type="number" min={1} required />
            <CampoUf />
            <div className="space-y-1">
              <label htmlFor="classificacaoIndicativa" className="block text-sm font-medium text-(--uira-label)">Classificação indicativa</label>
              <select id="classificacaoIndicativa" name="classificacaoIndicativa" className={campoClassName}
                defaultValue={exemplo?.classificacaoIndicativa ?? ''} required>
                <option value="" disabled>Selecione a classificação</option>
                {classificacoes.map(([valor, rotulo]) => <option key={valor} value={valor}>{rotulo}</option>)}
              </select>
            </div>
            <div>
              <Campo name="duracao" label="Duração" pattern={formatoDuracao.source} placeholder="20min19seg" aria-describedby="duracao-formato" />
              <p id="duracao-formato" className="mt-1 text-xs text-(--uira-text-muted)">Use o formato XminXseg, como em 20min19seg.</p>
            </div>
          </div>
          <fieldset className="space-y-2">
            <legend className="mb-2 text-sm font-semibold">Gêneros normalizados</legend>
            <div className="grid grid-cols-2 gap-x-3 gap-y-2 rounded-md border border-(--uira-ghost-border) p-3 md:grid-cols-4">
              {generos.map(genero => <Opcao key={genero} name="generos" value={genero} label={genero} />)}
            </div>
          </fieldset>
          <CampoLongo name="tags" label="Tags da obra" dica={dicaTags} />
        </Secao>

        <Secao id="ficha-tecnica" titulo="Ficha técnica">
          <div className={grade}>
            {creditos.map(([nome, rotulo]) => <Campo key={nome} name={nome} label={rotulo} />)}
          </div>
          <CampoLongo name="miniBioDiretor" label="Minibiografia da direção" />
          <CampoLongo name="complementoFichaTecnica" label="Complemento da ficha técnica" />
        </Secao>

        <Secao id="midias" titulo="Capa e vídeos">
          <div className="space-y-1 text-sm">
            <a href="https://eduplay.rnp.br/app/video/dac_ccnh_tutorial_upload_eduplay" target="_blank" rel="noreferrer"
              className="text-(--uira-link) underline underline-offset-4">tutorial para adicionar um vídeo no Eduplay</a>
            <p id="midias-link-formato" className="text-(--uira-text-muted)">
              Substitua <code>videoId</code> pelo identificador do vídeo que deseja incluir.
            </p>
          </div>
          <div className={grade}>
            <Campo name="imagemFile" label="Nome do arquivo de imagem" defaultValue="guarnice-placeholder.png" />
            <Campo name="linkVideoFilme" label="Link do filme" type="url" defaultValue={modeloLinkVideo} aria-describedby="midias-link-formato" />
            <Campo name="linkVideoDirecao" label="Link do vídeo da direção" type="url" defaultValue={modeloLinkVideo} aria-describedby="midias-link-formato" />
            <Campo name="linkVideoTrailer" label="Link do trailer" type="url" defaultValue={modeloLinkVideo} aria-describedby="midias-link-formato" />
          </div>
        </Secao>

        <Secao id="publicacao" titulo="Publicação e votação">
          <div className={grade}>
            <CampoPublicacao name="statusPublicacao" label="Status de publicação da obra" />
            <Campo name="posicao" label="Posição no acervo" type="number" min={0} required />
            <Campo name="linkFormVotacao" label="Link do formulário de votação" type="url" />
            <Campo name="inicioVotacao" label="Início da votação" type="datetime-local" step={1} />
            <Campo name="fimVotacao" label="Fim da votação" type="datetime-local" step={1} />
          </div>
        </Secao>

        <Secao id="categorias" titulo="Categorias">
          {categorias.map((chave, indice) => <ItemProgramacao key={chave} tipo="categoria" chave={chave} indice={indice}
            remover={() => {
              setCategorias(itens => itens.filter(item => item !== chave))
              setResultado(null)
            }} />)}
          <Button type="button" variant="secondary" size="form" onClick={() => {
            const chave = proximaChave.current++
            setCategorias(itens => [...itens, chave])
            setResultado(null)
          }}>Adicionar categoria</Button>
        </Secao>

        <Secao id="sessoes" titulo="Sessões">
          {sessoes.map((chave, indice) => <ItemProgramacao key={chave} tipo="sessao" chave={chave} indice={indice}
            remover={() => {
              setSessoes(itens => itens.filter(item => item !== chave))
              setResultado(null)
            }} />)}
          <Button type="button" variant="secondary" size="form" onClick={() => {
            const chave = proximaChave.current++
            setSessoes(itens => [...itens, chave])
            setResultado(null)
          }}>Adicionar sessão</Button>
        </Secao>

        <div className="flex flex-wrap items-center gap-4">
          <Button type="submit" size="form" disabled={resultado === 'sucesso'}>Cadastrar Obras</Button>
          <p role="status" className="text-sm font-medium text-green-300">
            {resultado === 'sucesso' && 'Sua obra foi adicionada à lista de revisão.'}
          </p>
          {resultado === 'invalido' && <p role="alert" className="text-sm text-red-300">
            Preencha os campos obrigatórios e confira os valores destacados.
          </p>}
          {resultado === 'falha' && <p role="alert" className="text-sm text-red-300">
            Não foi possível salvar a obra neste navegador. Tente novamente.
          </p>}
        </div>
      </form>
      {listaRevisao.length > 0 && <details className="mt-6 rounded-xl border border-(--uira-ghost-border) bg-(--uira-surface) p-4 sm:p-6">
        <summary className="cursor-pointer font-bold">Lista de revisão local ({listaRevisao.length})</summary>
        <ul className="mt-3 space-y-2 text-sm text-(--uira-label)">
          {listaRevisao.map(({ chave, obra }) => <li key={chave}>{obra.titulo}</li>)}
        </ul>
      </details>}
    </div>
  </ValoresIniciais.Provider>
}

export default function NovaObraPage() {
  const { tokens } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot)
  const [parametros] = useSearchParams()
  const produtorId = identificarProdutor(tokens?.accessToken)
  if (!produtorId) return <Navigate to="/catalogo" replace />

  const exemplo = parametros.get('exemplo') === String(exemploCinematecaId) ? exemploCinemateca : undefined
  return <FormularioObra key={`${produtorId}:${exemplo ? 'exemplo' : 'nova'}`} exemplo={exemplo} produtorId={produtorId} />
}
