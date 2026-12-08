import type { Obra } from '../types/catalog'
import { fetchAutenticado } from './httpClient'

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
  const dados = await response.json().catch(() => null)
  if (!response.ok) {
    throw new Error(typeof dados?.mensagem === 'string' ? dados.mensagem : 'Não foi possível concluir a operação.')
  }
  return dados as T
}
