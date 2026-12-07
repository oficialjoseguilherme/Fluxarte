import { useContext, useState } from 'react'
import { FavoritosContext } from '../stores/favoritosContext'
import type { Obra } from '../types/catalog'
import Button from './button'

export default function FavoritoButton({ obra, size, className, variant = 'secondary' }: {
  obra: Obra
  size?: 'action' | 'featured' | 'form'
  className?: string
  variant?: 'secondary' | 'ghost'
}) {
  const favoritos = useContext(FavoritosContext)
  const [erro, setErro] = useState<string | null>(null)
  const lista = favoritos?.lista
  const salvo = lista?.estado === 'pronta' && lista.obras.some(item => item.id === obra.id)
  const pendente = favoritos?.pendentes.has(obra.id)
  const rotulo = salvo ? 'Remover da lista' : '+ Minha lista'

  async function atualizar() {
    if (!favoritos) return
    if (lista?.estado === 'erro') {
      favoritos.tentarNovamente()
      return
    }
    setErro(null)
    try {
      await favoritos.atualizar(obra, !salvo)
    } catch {
      setErro('Não foi possível atualizar a lista. Tente novamente.')
    }
  }

  if (!favoritos) return null

  return <div className={className}>
    <Button
      variant={variant}
      size={size}
      disabled={pendente || !lista || lista.estado === 'carregando'}
      onClick={() => void atualizar()}
      aria-label={lista?.estado === 'erro' ? 'Tentar carregar a lista novamente' : `${rotulo} · ${obra.titulo}`}
      className="focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-white disabled:cursor-not-allowed disabled:opacity-50"
    >
      {pendente ? 'Salvando…' : lista?.estado === 'erro' ? 'Tentar carregar lista' : rotulo}
    </Button>
    {erro && <p role="alert" className="mt-1 text-sm text-(--uira-accent)">{erro}</p>}
  </div>
}
