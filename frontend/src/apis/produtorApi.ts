import type { Obra } from '../types/catalog'
import { fetchAutenticado } from './httpClient'

export type StatusAprovacao = 'PENDENTE' | 'APROVADO' | 'REJEITADO'
export type StatusObra = 'ATIVO' | 'INATIVO' | 'RASCUNHO'
export type ClassificacaoIndicativa = 'LIVRE' | 'DEZ' | 'DOZE' | 'QUATORZE' | 'DEZESSEIS' | 'DEZOITO'

export interface CadastroObraPayload {
  titulo: string
  tituloOriginal?: string | null
  diretor?: string | null
  sinopse?: string | null
  anoProducao?: number | null
  idiomaOriginal?: string | null
  detalhesUrl?: string | null
  disponivel?: boolean
  status: StatusObra
  dataInicioExibicao?: string | null
  dataFimExibicao?: string | null
  classificacaoIndicativa: ClassificacaoIndicativa
  generos?: string[]
  estadoOrigem?: string | null
  duracaoSegundos?: number | null
  linkVideoEduplay?: string | null
  linkVideoTrailer?: string | null
  linkVideoDirecao?: string | null
}

export interface ObraCadastradaResponse extends Obra {
  mediaAvaliacoes?: number | null
  totalAvaliacoes?: number
  statusAprovacao?: StatusAprovacao
}

export interface SolicitacaoProdutorResponse {
  id: number
  usuarioId: string
  usuarioNome: string | null
  usuarioEmail: string | null
  status: StatusAprovacao
  justificativa: string | null
  motivoRejeicao: string | null
  solicitadoEm: string | null
  avaliadoEm: string | null
  avaliadoPorId: string | null
}

export interface OpcoesProdutorApi {
  signal?: AbortSignal
  accessToken?: string
}

interface ErroRespostaApi {
  mensagem?: unknown
  detail?: unknown
  erros?: Array<{ nomeCampo?: unknown; mensagem?: unknown }>
}

function extrairMensagemErro(dados: ErroRespostaApi | null, fallback: string): string {
  if (Array.isArray(dados?.erros) && dados.erros.length > 0) {
    const detalhes = dados.erros
      .map(item => (typeof item?.mensagem === 'string' ? item.mensagem.trim() : ''))
      .filter(Boolean)
    if (detalhes.length > 0) return detalhes.join(' ')
  }
  if (typeof dados?.mensagem === 'string' && dados.mensagem.trim()) {
    return dados.mensagem.trim()
  }
  if (typeof dados?.detail === 'string' && dados.detail.trim()) {
    return dados.detail.trim()
  }
  return fallback
}

export async function cadastrarObra(
  payload: CadastroObraPayload,
  imagens: { poster?: File; banner?: File },
  opcoes: OpcoesProdutorApi = {},
): Promise<ObraCadastradaResponse> {
  const formulario = new FormData()
  formulario.set('obra', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  if (imagens.poster) formulario.set('poster', imagens.poster)
  if (imagens.banner) formulario.set('banner', imagens.banner)
  const response = await fetchAutenticado(
    '/api/obras',
    {
      method: 'POST',
      body: formulario,
      signal: opcoes.signal,
    },
    { accessToken: opcoes.accessToken },
  )

  if (response.status === 401 || response.status === 403) {
    throw new Error('Sua sessão não tem permissão para cadastrar obras. Faça login como produtor.')
  }

  const dados = (await response.json().catch(() => null)) as (ObraCadastradaResponse & ErroRespostaApi) | null
  if (!response.ok || !dados) {
    throw new Error(extrairMensagemErro(dados, 'Não foi possível cadastrar a obra.'))
  }

  return dados
}

export async function solicitarProdutor(
  justificativa?: string,
  opcoes: OpcoesProdutorApi = {},
): Promise<SolicitacaoProdutorResponse> {
  const texto = typeof justificativa === 'string' ? justificativa.trim() : ''
  const response = await fetchAutenticado(
    '/api/produtores/solicitacoes',
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ justificativa: texto || null }),
      signal: opcoes.signal,
    },
    { accessToken: opcoes.accessToken },
  )

  if (response.status === 401 || response.status === 403) {
    throw new Error('Entre novamente na sua conta para solicitar acesso de produtor.')
  }

  const dados = (await response.json().catch(() => null)) as (SolicitacaoProdutorResponse & ErroRespostaApi) | null
  if (!response.ok || !dados) {
    throw new Error(extrairMensagemErro(dados, 'Não foi possível enviar sua solicitação de produtor.'))
  }

  return dados
}

export async function consultarMinhaSolicitacaoProdutor(
  opcoes: OpcoesProdutorApi = {},
): Promise<SolicitacaoProdutorResponse | null> {
  const response = await fetchAutenticado(
    '/api/produtores/solicitacoes/minha',
    { signal: opcoes.signal },
    { accessToken: opcoes.accessToken },
  )

  if (response.status === 404) {
    return null
  }

  if (response.status === 401 || response.status === 403) {
    throw new Error('Entre novamente na sua conta para consultar sua solicitação.')
  }

  const dados = (await response.json().catch(() => null)) as (SolicitacaoProdutorResponse & ErroRespostaApi) | null
  if (!response.ok || !dados) {
    throw new Error(extrairMensagemErro(dados, 'Não foi possível consultar sua solicitação de produtor.'))
  }

  return dados
}
