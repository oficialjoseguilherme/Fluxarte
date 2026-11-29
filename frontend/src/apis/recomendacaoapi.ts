import type { RecomendacaoHomeResponse } from '../types/catalog'

export async function buscarRecomendacoesHome(accessToken: string): Promise<RecomendacaoHomeResponse | null> {
  const response = await fetch('/api/recomendacoes/home', {
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  })
  if (!response.ok) return null
  return response.json().catch(() => null)
}

export async function atualizarGenerosPreferidos(accessToken: string, generos: string[]): Promise<string[]> {
  const response = await fetch('/api/usuarios/me/generos-preferidos', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${accessToken}`,
    },
    body: JSON.stringify({ generos }),
  })
  if (!response.ok) throw new Error('Não foi possível atualizar as preferências.')
  const data = await response.json().catch(() => null)
  return data?.generos ?? []
}

export async function listarGenerosPreferidos(accessToken: string): Promise<string[]> {
  const response = await fetch('/api/usuarios/me/generos-preferidos', {
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  })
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

export async function listarGenerosDisponiveis(accessToken: string): Promise<GeneroItem[]> {
  const response = await fetch('/api/generos', {
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  })
  if (!response.ok) return []
  const data = await response.json().catch(() => null)
  return Array.isArray(data) ? (data as GeneroItem[]) : []
}

export async function listarEstadosDisponiveis(accessToken: string): Promise<EstadoItem[]> {
  const response = await fetch('/api/estados', {
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  })
  if (!response.ok) return []
  const data = await response.json().catch(() => null)
  return Array.isArray(data) ? (data as EstadoItem[]) : []
}

export async function buscarEstadoUsuario(accessToken: string): Promise<string | null> {
  const response = await fetch('/api/usuarios/me', {
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  })
  if (!response.ok) return null
  const data = await response.json().catch(() => null)
  return typeof data?.estado === 'string' && data.estado.trim() ? data.estado.trim().toUpperCase() : null
}

export async function atualizarObrasInteresse(accessToken: string, obraIds: number[]): Promise<number[]> {
  const response = await fetch('/api/usuarios/me/obras-interesse', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${accessToken}`,
    },
    body: JSON.stringify({ obraIds }),
  })
  if (!response.ok) throw new Error('Não foi possível atualizar as obras de interesse.')
  const data = await response.json().catch(() => null)
  return data?.obraIds ?? []
}

export async function listarObrasInteresse(accessToken: string): Promise<number[]> {
  const response = await fetch('/api/usuarios/me/obras-interesse', {
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  })
  if (!response.ok) return []
  const data = await response.json().catch(() => null)
  return data?.obraIds ?? []
}

export async function atualizarEstadoUsuario(accessToken: string, estado: string): Promise<void> {
  const response = await fetch('/api/usuarios/me', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${accessToken}`,
    },
    body: JSON.stringify({ estado }),
  })
  if (!response.ok) throw new Error('Não foi possível salvar o estado.')
}
