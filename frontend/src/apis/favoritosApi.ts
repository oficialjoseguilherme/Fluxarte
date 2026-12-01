import type { Obra } from '../types/catalog'

const url = '/api/usuarios/me/favoritos'

export async function listarFavoritos(token: string, signal: AbortSignal): Promise<Obra[]> {
  const response = await fetch(url, {
    headers: { Authorization: `Bearer ${token}` },
    signal,
  })
  if (!response.ok) throw new Error('Não foi possível carregar sua lista.')
  const dados = await response.json()
  if (!Array.isArray(dados)) throw new Error('Resposta da lista inválida.')
  return dados as Obra[]
}

export async function atualizarFavorito(token: string, obraId: number, salvar: boolean): Promise<void> {
  const response = await fetch(`${url}/${obraId}`, {
    headers: { Authorization: `Bearer ${token}` },
    method: salvar ? 'PUT' : 'DELETE',
  })
  if (!response.ok) throw new Error('Não foi possível atualizar sua lista.')
}
