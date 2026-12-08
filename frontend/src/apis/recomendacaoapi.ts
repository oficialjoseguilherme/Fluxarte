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

export async function concluirOnboarding(
  accessToken: string,
  preferencias: { estado: string; generos: string[]; obraIds: number[] },
): Promise<void> {
  let response: Response
  try {
    response = await fetch('/api/usuarios/me/onboarding', {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${accessToken}`,
      },
      body: JSON.stringify(preferencias),
    })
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
