import type { CadastroObraPayload, ClassificacaoIndicativa } from '../apis/produtorApi'

export const formatoDuracao = /^([0-9]+)min([0-5]?[0-9])seg$/
export const modeloLinkVideo = 'https://eduplay.rnp.br/portal/video/embed/videoId'
export const URL_PORTAL_EDUPLAY = 'https://eduplay.rnp.br'
export const URL_TUTORIAL_EDUPLAY = 'https://eduplay.rnp.br/app/video/dac_ccnh_tutorial_upload_eduplay'

const PADRAO_CAMINHO_EDUPLAY = /^\/(?:portal|app)\/video\/(?:embed\/)?([A-Za-z0-9_-]+)\/?$/
const PADRAO_UF = /^[A-Z]{2}$/

export const CLASSIFICACOES_INDICATIVAS: ReadonlyArray<readonly [ClassificacaoIndicativa, string]> = [
  ['LIVRE', 'Livre'],
  ['DEZ', '10 anos'],
  ['DOZE', '12 anos'],
  ['QUATORZE', '14 anos'],
  ['DEZESSEIS', '16 anos'],
  ['DEZOITO', '18 anos'],
]

const CLASSIFICACOES_VALIDAS = new Set<string>(CLASSIFICACOES_INDICATIVAS.map(([valor]) => valor))

export function validarLinkEduplay(link: string): string | null {
  const limpo = link.trim()
  if (!limpo) return null
  if (limpo === modeloLinkVideo) {
    return 'Substitua o link de exemplo pelo endereço real do vídeo publicado no EduPlay.'
  }

  let uri: URL
  try {
    uri = new URL(limpo)
  } catch {
    return 'Informe uma URL válida do EduPlay.'
  }

  if ((uri.protocol !== 'https:' && uri.protocol !== 'http:') || uri.hostname.toLowerCase() !== 'eduplay.rnp.br') {
    return 'O link do vídeo deve pertencer ao domínio eduplay.rnp.br.'
  }

  const match = PADRAO_CAMINHO_EDUPLAY.exec(uri.pathname)
  if (!match || match[1].toLowerCase() === 'videoid') {
    return 'Use um link de vídeo válido do EduPlay (ex.: https://eduplay.rnp.br/portal/video/embed/123456).'
  }

  return null
}

export function montarPayloadCadastroObra(
  dados: FormData,
  opcoes?: { ufsValidas?: ReadonlySet<string>; generosValidos?: ReadonlySet<string> },
): {
  payload: CadastroObraPayload | null
  erroValidacao: string | null
} {
  const texto = (campo: string) => String(dados.get(campo) ?? '').trim()
  const opcional = (campo: string) => texto(campo) || null
  const horario = (campo: string) => {
    const valor = opcional(campo)
    return valor?.length === 16 ? `${valor}:00` : valor
  }
  const linkEduplay = (campo: string) => {
    const valor = opcional(campo)
    if (!valor || valor === modeloLinkVideo) return null
    return valor
  }

  const titulo = texto('titulo')
  if (!titulo) {
    return { payload: null, erroValidacao: 'O título da obra é obrigatório.' }
  }

  const classificacao = texto('classificacaoIndicativa')
  if (!CLASSIFICACOES_VALIDAS.has(classificacao)) {
    return { payload: null, erroValidacao: 'Selecione uma classificação indicativa válida.' }
  }

  const anoTexto = texto('anoProducao') || texto('ano')
  let anoProducao: number | null = null
  if (anoTexto) {
    const anoNumero = Number(anoTexto)
    const anoAtual = new Date().getFullYear()
    if (!Number.isInteger(anoNumero) || anoNumero < 1800 || anoNumero > anoAtual) {
      return {
        payload: null,
        erroValidacao: `O ano de produção deve estar entre 1800 e ${anoAtual}.`,
      }
    }
    anoProducao = anoNumero
  }

  const ufBruta = (texto('estadoOrigem') || texto('uf')).toUpperCase()
  const ufValida = !ufBruta
    || (opcoes?.ufsValidas && opcoes.ufsValidas.size > 0
      ? opcoes.ufsValidas.has(ufBruta)
      : PADRAO_UF.test(ufBruta))
  if (!ufValida) {
    return { payload: null, erroValidacao: 'Informe uma UF brasileira válida.' }
  }
  const estadoOrigem = ufBruta || null

  let duracaoSegundos: number | null = null
  const duracaoSegundosTexto = texto('duracaoSegundos')
  const duracaoMinutosTexto = texto('duracaoMinutos')
  if (duracaoSegundosTexto) {
    const valor = Number(duracaoSegundosTexto)
    if (!Number.isFinite(valor) || Math.round(valor) < 1) {
      return { payload: null, erroValidacao: 'A duração em segundos deve ser maior que zero.' }
    }
    duracaoSegundos = Math.round(valor)
  } else if (duracaoMinutosTexto) {
    const minutos = Number(duracaoMinutosTexto)
    if (!Number.isFinite(minutos) || minutos <= 0) {
      return { payload: null, erroValidacao: 'A duração em minutos deve ser maior que zero.' }
    }
    duracaoSegundos = Math.max(1, Math.round(minutos * 60))
  }

  const linkVideoEduplay = linkEduplay('linkVideoEduplay')
  const linkVideoTrailer = linkEduplay('linkVideoTrailer')
  const linkVideoDirecao = linkEduplay('linkVideoDirecao')

  for (const [rotulo, link] of [
    ['filme', linkVideoEduplay],
    ['trailer', linkVideoTrailer],
    ['vídeo da direção', linkVideoDirecao],
  ] as const) {
    if (!link) continue
    const erroLink = validarLinkEduplay(link)
    if (erroLink) {
      return { payload: null, erroValidacao: `Link do ${rotulo}: ${erroLink}` }
    }
  }

  const dataInicioExibicao = horario('dataInicioExibicao')
  const dataFimExibicao = horario('dataFimExibicao')
  if (dataInicioExibicao && dataFimExibicao && dataFimExibicao < dataInicioExibicao) {
    return {
      payload: null,
      erroValidacao: 'A data final de exibição não pode ser anterior à data de início.',
    }
  }

  const generos = dados
    .getAll('generos')
    .map(String)
    .filter(genero => (opcoes?.generosValidos && opcoes.generosValidos.size > 0
      ? opcoes.generosValidos.has(genero)
      : Boolean(genero.trim())))

  return {
    erroValidacao: null,
    payload: {
      titulo,
      tituloOriginal: opcional('tituloOriginal'),
      diretor: opcional('diretor') ?? opcional('direcao'),
      sinopse: opcional('sinopse'),
      anoProducao,
      idiomaOriginal: opcional('idiomaOriginal'),
      posterUrl: opcional('posterUrl'),
      bannerUrl: opcional('bannerUrl'),
      detalhesUrl: opcional('detalhesUrl'),
      disponivel: false,
      status: 'RASCUNHO',
      dataInicioExibicao,
      dataFimExibicao,
      classificacaoIndicativa: classificacao as ClassificacaoIndicativa,
      generos,
      estadoOrigem,
      duracaoSegundos,
      linkVideoEduplay,
      linkVideoTrailer,
      linkVideoDirecao,
    },
  }
}

export function montarRegistroCinemateca(dados: FormData, categorias: number[], sessoes: number[]) {
  const texto = (campo: string) => String(dados.get(campo) ?? '').trim()
  const numero = (campo: string) => Number(texto(campo))
  const opcional = (campo: string) => texto(campo) || null
  const linkVideo = (campo: string) => {
    const valor = opcional(campo)
    return valor === modeloLinkVideo ? null : valor
  }
  const duracao = texto('duracao')
  const partesDuracao = formatoDuracao.exec(duracao)
  const tags = (campo: string) => texto(campo).split(',').map(tag => tag.trim()).filter(Boolean)
  const marcado = (campo: string) => dados.has(campo)
  const horario = (campo: string) => {
    const valor = opcional(campo)
    return valor?.length === 16 ? `${valor}:00` : valor
  }
  const evento = (prefixo: string) => ({
    statusPublicacao: texto(`${prefixo}.evento.statusPublicacao`),
  })

  return {
    titulo: texto('titulo'),
    sinopse: texto('sinopse'),
    tags: tags('tags'),
    ano: numero('ano'),
    classificacaoIndicativa: texto('classificacaoIndicativa'),
    duracao,
    uf: texto('uf').toUpperCase(),
    linkVideoFilme: linkVideo('linkVideoFilme'),
    linkVideoDirecao: linkVideo('linkVideoDirecao'),
    linkVideoTrailer: linkVideo('linkVideoTrailer'),
    linkFormVotacao: opcional('linkFormVotacao'),
    imagemFile: texto('imagemFile'),
    direcao: texto('direcao'),
    roteiro: texto('roteiro'),
    fotografia: texto('fotografia'),
    edicao: texto('edicao'),
    arte: texto('arte'),
    trilha: texto('trilha'),
    som: texto('som'),
    elenco: texto('elenco'),
    produtora: texto('produtora'),
    miniBioDiretor: texto('miniBioDiretor'),
    statusPublicacao: texto('statusPublicacao'),
    posicao: numero('posicao'),
    complementoFichaTecnica: texto('complementoFichaTecnica'),
    inicioVotacao: horario('inicioVotacao'),
    fimVotacao: horario('fimVotacao'),
    exibirEmCinemateca: true,
    categorias: categorias.map(chave => {
      const prefixo = `categoria.${chave}`
      return {
        titulo: texto(`${prefixo}.titulo`),
        evento: { ...evento(prefixo), ano: numero(`${prefixo}.evento.ano`) },
        statusPublicacao: texto(`${prefixo}.statusPublicacao`),
        competitiva: marcado(`${prefixo}.competitiva`),
        paralela: marcado(`${prefixo}.paralela`),
        descricao: texto(`${prefixo}.descricao`),
        tags: tags(`${prefixo}.tags`).join(','),
        posicao: numero(`${prefixo}.posicao`),
      }
    }),
    sessoes: sessoes.map(chave => {
      const prefixo = `sessao.${chave}`
      return {
        titulo: texto(`${prefixo}.titulo`),
        evento: evento(prefixo),
        statusPublicacao: texto(`${prefixo}.statusPublicacao`),
        inicio: horario(`${prefixo}.inicio`),
        fim: horario(`${prefixo}.fim`),
        dentroHorarioExibicao: marcado(`${prefixo}.dentroHorarioExibicao`),
      }
    }),
    generos: dados.getAll('generos').map(String),
    duracaoSegundos: partesDuracao ? Number(partesDuracao[1]) * 60 + Number(partesDuracao[2]) : null,
  }
}

export type RegistroCinemateca = ReturnType<typeof montarRegistroCinemateca>
export type ValoresCinemateca = Record<string, string | number | boolean | string[] | null>

export function valoresIniciaisCinemateca(obra: RegistroCinemateca): ValoresCinemateca {
  const { categorias, sessoes, tags, ...campos } = obra
  const valores: ValoresCinemateca = { ...campos, tags: tags.join(',') }

  function incluirProgramacao(
    prefixo: string,
    { evento, ...item }: RegistroCinemateca['categorias'][number] | RegistroCinemateca['sessoes'][number],
  ) {
    for (const [nome, valor] of Object.entries(item)) valores[`${prefixo}.${nome}`] = valor
    for (const [nome, valor] of Object.entries(evento)) valores[`${prefixo}.evento.${nome}`] = valor
  }

  categorias.forEach((categoria, indice) => incluirProgramacao(`categoria.${indice}`, categoria))
  sessoes.forEach((sessao, indice) => incluirProgramacao(`sessao.${categorias.length + indice}`, sessao))
  return valores
}

export function criarRegistroRevisaoLocal(dados: {
  titulo: string
  sinopse: string
  ano: number
  classificacaoIndicativa: string
  uf: string
  direcao: string
  linkVideoFilme: string | null
  linkVideoTrailer: string | null
  linkVideoDirecao: string | null
  duracaoSegundos: number | null
  generos: string[]
}): RegistroCinemateca {
  return {
    titulo: dados.titulo,
    sinopse: dados.sinopse,
    tags: [],
    ano: dados.ano,
    classificacaoIndicativa: dados.classificacaoIndicativa,
    duracao: '',
    uf: dados.uf,
    linkVideoFilme: dados.linkVideoFilme,
    linkVideoDirecao: dados.linkVideoDirecao,
    linkVideoTrailer: dados.linkVideoTrailer,
    linkFormVotacao: null,
    imagemFile: '',
    direcao: dados.direcao,
    roteiro: '',
    fotografia: '',
    edicao: '',
    arte: '',
    trilha: '',
    som: '',
    elenco: '',
    produtora: '',
    miniBioDiretor: '',
    statusPublicacao: 'PENDENTE',
    posicao: 0,
    complementoFichaTecnica: '',
    inicioVotacao: null,
    fimVotacao: null,
    exibirEmCinemateca: false,
    categorias: [],
    sessoes: [],
    generos: dados.generos,
    duracaoSegundos: dados.duracaoSegundos,
  }
}
