import type { Obra } from '../types/catalog'
import type { Midia } from '../types/midia'
import { fetchAutenticado } from './httpClient'
import type { ObraCadastradaResponse, SolicitacaoProdutorResponse, StatusAprovacao } from './produtorApi'

export type { StatusAprovacao }

export interface ObraAdmin {
  obra: Obra
  status: 'ATIVO' | 'INATIVO' | 'RASCUNHO'
  disponivel: boolean
  estadoOrigem: string | null
}

export interface UsuarioAdmin {
  id: string
  nome: string
  email: string
  nomeExibicao: string | null
  dataNascimento: string
  estado: string | null
  tipoUsuario: 'ADMIN' | 'PRODUTOR' | 'ESPECTADOR'
  ativo: boolean
}

export interface ResultadosAdmin<T> {
  itens: T[]
  pagina: number
  totalPaginas: number
}

export type SolicitacaoProdutorAdmin = SolicitacaoProdutorResponse
export type ObraAprovacaoAdmin = ObraCadastradaResponse

interface ErroRespostaAdmin {
  mensagem?: unknown
  erros?: Array<{ mensagem?: unknown }>
}

function extrairMensagemErroAdmin(dados: ErroRespostaAdmin | null): string {
  if (Array.isArray(dados?.erros) && dados.erros.length > 0) {
    const mensagens = dados.erros
      .map(item => (typeof item?.mensagem === 'string' ? item.mensagem.trim() : ''))
      .filter(Boolean)
    if (mensagens.length > 0) return mensagens.join(' ')
  }
  if (typeof dados?.mensagem === 'string' && dados.mensagem.trim()) {
    return dados.mensagem.trim()
  }
  return 'Não foi possível concluir a operação.'
}

export async function requisitarAdmin<T>(token: string, caminho: string, opcoes: RequestInit = {}): Promise<T> {
  const headers = new Headers(opcoes.headers)
  if (opcoes.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  const response = await fetchAutenticado(
    `/api/admin/${caminho}`,
    { ...opcoes, headers },
    { accessToken: token },
  )
  if (response.status === 403 || response.status === 401) {
    throw new Error('O acesso administrativo não está disponível para esta sessão.')
  }
  const dados = (await response.json().catch(() => null)) as (T & ErroRespostaAdmin) | null
  if (!response.ok) {
    throw new Error(extrairMensagemErroAdmin(dados))
  }
  return dados as T
}

export function listarSolicitacoesProdutores(
  token: string,
  status: StatusAprovacao = 'PENDENTE',
  signal?: AbortSignal,
): Promise<SolicitacaoProdutorAdmin[]> {
  const query = new URLSearchParams({ status })
  return requisitarAdmin<SolicitacaoProdutorAdmin[]>(token, `aprovacoes/produtores?${query}`, { signal })
}

export function aprovarSolicitacaoProdutor(
  token: string,
  id: number,
): Promise<SolicitacaoProdutorAdmin> {
  return requisitarAdmin<SolicitacaoProdutorAdmin>(token, `aprovacoes/produtores/${id}/aprovar`, {
    method: 'POST',
  })
}

export function rejeitarSolicitacaoProdutor(
  token: string,
  id: number,
  motivoRejeicao: string,
): Promise<SolicitacaoProdutorAdmin> {
  return requisitarAdmin<SolicitacaoProdutorAdmin>(token, `aprovacoes/produtores/${id}/rejeitar`, {
    method: 'POST',
    body: JSON.stringify({ motivoRejeicao: motivoRejeicao.trim() }),
  })
}

export function listarObrasAprovacao(
  token: string,
  status: StatusAprovacao = 'PENDENTE',
  signal?: AbortSignal,
): Promise<ObraAprovacaoAdmin[]> {
  const query = new URLSearchParams({ status })
  return requisitarAdmin<ObraAprovacaoAdmin[]>(token, `aprovacoes/obras?${query}`, { signal })
}

export function aprovarObraAdmin(
  token: string,
  obraId: number,
): Promise<ObraAprovacaoAdmin> {
  return requisitarAdmin<ObraAprovacaoAdmin>(token, `aprovacoes/obras/${obraId}/aprovar`, {
    method: 'POST',
  })
}

export function buscarVideoParaRevisao(token: string, obraId: number, signal: AbortSignal): Promise<Midia | null> {
  return requisitarAdmin<Midia | null>(token, `aprovacoes/obras/${obraId}/video`, { signal })
}

export function rejeitarObraAdmin(
  token: string,
  obraId: number,
  motivoRejeicao: string,
): Promise<ObraAprovacaoAdmin> {
  return requisitarAdmin<ObraAprovacaoAdmin>(token, `aprovacoes/obras/${obraId}/rejeitar`, {
    method: 'POST',
    body: JSON.stringify({ motivoRejeicao: motivoRejeicao.trim() }),
  })
}
