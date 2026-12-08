import type { Obra, ObraDetalhada } from '../types/catalog'
import { fetchAutenticado } from './httpClient'

export async function listarObras(
  accessToken?: string,
  signal?: AbortSignal,
): Promise<Obra[]> {
  const response = await fetchAutenticado('/api/obras', { signal }, { opcional: true, accessToken })

  const data = await response.json().catch(() => null)

  if (!response.ok) {
    if (data && typeof data.mensagem === 'string') {
      throw new Error(data.mensagem)
    }
    else {
      throw new Error('Não foi possível carregar o catálogo.')
    }
  }

  if (!Array.isArray(data)) {
    throw new Error('Resposta do catálogo inválida.')
  }

  return data as Obra[]
}

export async function buscarDetalhesObra(obraId: number, signal: AbortSignal): Promise<ObraDetalhada> {
  const resposta = await fetchAutenticado(`/api/obras/${obraId}`, { signal }, { opcional: true })
  if (!resposta.ok) throw new Error('Não foi possível carregar os detalhes desta obra.')
  const dados = await resposta.json() as ObraDetalhada | null
  if (dados?.id !== obraId) throw new Error('Resposta de detalhes inválida.')
  return dados
}

export async function listarObrasBombando(signal: AbortSignal): Promise<{ obraId: number; espectadores: number }[]> {
  const response = await fetchAutenticado('/api/obras/bombando', { signal }, { opcional: true })
  if (!response.ok) throw new Error('Não foi possível carregar o ranking.')

  const dados = await response.json()
  if (!Array.isArray(dados)) throw new Error('Resposta do ranking inválida.')
  return dados
}
