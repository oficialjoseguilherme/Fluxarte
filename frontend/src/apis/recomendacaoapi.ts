import type { RecomendacaoHomeResponse } from '../types/catalog'
import { fetchAutenticado } from './httpClient'

export async function buscarRecomendacoesHome(accessToken: string): Promise<RecomendacaoHomeResponse | null> {
  const response = await fetchAutenticado('/api/recomendacoes/home', {}, { accessToken })
  if (!response.ok) return null
  return response.json().catch(() => null)
}

export async function atualizarGenerosPreferidos(accessToken: string, generos: string[]): Promise<string[]> {
  const response = await fetchAutenticado(
    '/api/usuarios/me/generos-preferidos',
    {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ generos }),
    },
    { accessToken },
  )
  if (!response.ok) throw new Error('Não foi possível atualizar as preferências.')
  const data = await response.json().catch(() => null)
  return data?.generos ?? []
}

export async function listarGenerosPreferidos(accessToken: string): Promise<string[]> {
  const response = await fetchAutenticado('/api/usuarios/me/generos-preferidos', {}, { accessToken })
  if (!response.ok) return []
  const data = await response.json().catch(() => null)
  return data?.generos ?? []
}

export interface GeneroItem {
  id: string
  rotulo: string
}

export interface EstadoItem {
  sigla: string
  nome: string
}

export async function listarGenerosDisponiveis(accessToken?: string, signal?: AbortSignal): Promise<GeneroItem[]> {
  const response = await fetchAutenticado('/api/generos', { signal }, { opcional: true, accessToken })
  if (!response.ok) return []
  const data = await response.json().catch(() => null)
  return Array.isArray(data) ? (data as GeneroItem[]) : []
}

export async function listarEstadosDisponiveis(accessToken: string): Promise<EstadoItem[]> {
  const response = await fetchAutenticado('/api/estados', {}, { accessToken })
  if (!response.ok) return []
  const data = await response.json().catch(() => null)
  return Array.isArray(data) ? (data as EstadoItem[]) : []
}

export async function buscarEstadoUsuario(accessToken: string): Promise<string | null> {
  const response = await fetchAutenticado('/api/usuarios/me', {}, { accessToken })
  if (!response.ok) return null
  const data = await response.json().catch(() => null)
  return typeof data?.estado === 'string' && data.estado.trim() ? data.estado.trim().toUpperCase() : null
}

export async function concluirOnboarding(
  accessToken: string,
  preferencias: { estado: string; generos: string[]; obraIds: number[] },
): Promise<void> {
  let response: Response
  try {
    response = await fetchAutenticado(
      '/api/usuarios/me/onboarding',
      {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(preferencias),
      },
      { accessToken },
    )
  } catch {
    throw new Error('Não foi possível conectar para salvar suas preferências. Tente novamente.')
  }

  if (response.ok) return
  if (response.status === 401 || response.status === 403) {
    throw new Error('Entre novamente na sua conta para salvar suas preferências.')
  }

  const data = await response.json().catch(() => null)
  throw new Error(typeof data?.mensagem === 'string'
    ? data.mensagem
    : 'Não foi possível salvar suas preferências. Tente novamente.')
}

export async function listarObrasInteresse(accessToken: string): Promise<number[]> {
  const response = await fetchAutenticado('/api/usuarios/me/obras-interesse', {}, { accessToken })
  if (!response.ok) return []
  const data = await response.json().catch(() => null)
  return data?.obraIds ?? []
}

export async function atualizarEstadoUsuario(accessToken: string, estado: string): Promise<void> {
  const response = await fetchAutenticado(
    '/api/usuarios/me',
    {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ estado }),
    },
    { accessToken },
  )
  if (!response.ok) throw new Error('Não foi possível salvar o estado.')
}

export async function atualizarRecomendacoes(accessToken: string): Promise<void> {
  const response = await fetchAutenticado(
    '/api/recomendacoes/atualizar',
    { method: 'POST' },
    { accessToken },
  )
  if (!response.ok) throw new Error('Não foi possível atualizar as recomendações.')
}
