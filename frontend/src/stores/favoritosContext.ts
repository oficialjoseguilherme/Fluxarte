import { createContext } from 'react'
import type { Obra } from '../types/catalog'

export type ListaFavoritos =
  | { estado: 'carregando' | 'erro' }
  | { estado: 'pronta'; obras: Obra[] }

export const FavoritosContext = createContext<{
  lista: ListaFavoritos
  pendentes: ReadonlySet<number>
  tentarNovamente: () => void
  atualizar: (obra: Obra, salvar: boolean) => Promise<void>
} | null>(null)
