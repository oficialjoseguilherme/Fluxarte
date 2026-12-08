import type { Obra } from '../types/catalog'
import { fetchAutenticado } from './httpClient'

const url = '/api/usuarios/me/favoritos'

export async function listarFavoritos(token: string, signal: AbortSignal): Promise<Obra[]> {
  const response = await fetchAutenticado(url, { signal }, { accessToken: token })
  if (!response.ok) throw new Error('Não foi possível carregar sua lista.')
  const dados = await response.json()
  if (!Array.isArray(dados)) throw new Error('Resposta da lista inválida.')
  return dados as Obra[]
}

export async function atualizarFavorito(token: string, obraId: number, salvar: boolean): Promise<void> {
  const response = await fetchAutenticado(
    `${url}/${obraId}`,
    { method: salvar ? 'PUT' : 'DELETE' },
    { accessToken: token },
  )
  if (!response.ok) throw new Error('Não foi possível atualizar sua lista.')
}
