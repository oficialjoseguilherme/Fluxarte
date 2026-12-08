import type { Midia, TipoMidia } from '../types/midia'
import { fetchAutenticado } from './httpClient'

export async function buscarMidiaPrincipal(
  obraId: number,
  accessToken?: string,
): Promise<Midia | null> {
  const midias = await consultarMidias(obraId, { tipo: 'PRINCIPAL', accessToken })
  return midias[0] ?? null
}

export function listarMidiasDaObra(obraId: number, signal: AbortSignal): Promise<Midia[]> {
  return consultarMidias(obraId, { signal })
}

async function consultarMidias(obraId: number, { tipo, accessToken, signal }: {
  tipo?: TipoMidia
  accessToken?: string
  signal?: AbortSignal
}): Promise<Midia[]> {
  const response = await fetchAutenticado(
    `/api/midias/obra/${obraId}${tipo ? `?tipo=${tipo}` : ''}`,
    { signal },
    { opcional: true, accessToken },
  )

  if (!tipo && response.status === 404) return []

  const data = await response.json().catch(() => null)

  if (!response.ok) {
    if (data && typeof data.mensagem === 'string') {
      throw new Error(data.mensagem)
    }
    else {
      throw new Error('Não foi possível carregar o vídeo.')
    }
  }

  if (!Array.isArray(data)) {
    throw new Error('Resposta de mídia inválida.')
  }

  return data as Midia[]
}
