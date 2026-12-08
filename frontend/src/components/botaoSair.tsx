import { useState } from 'react'
import { FaSignOutAlt } from 'react-icons/fa'
import { useNavigate } from 'react-router'
import { sair } from '../actions/authActions'
import Button from './button'
import IconButton from './iconButton'

export default function BotaoSair({ compacto = false, className = '' }: { compacto?: boolean; className?: string }) {
  const navigate = useNavigate()
  const [saindo, setSaindo] = useState(false)
  const [erro, setErro] = useState(false)

  async function encerrarSessao() {
    if (saindo) return
    setSaindo(true)
    setErro(false)
    try {
      await sair()
    } catch {
      setErro(true)
      setSaindo(false)
      return
    }
    void navigate('/login', { replace: true })
  }

  return <div className={'relative shrink-0 ' + className}>
    {compacto ? <IconButton label={saindo ? 'Saindo' : 'Sair'} title="Sair" disabled={saindo}
      className="rounded disabled:opacity-50 focus-visible:outline-2 focus-visible:outline-(--uira-accent)"
      onClick={() => void encerrarSessao()}>
      <FaSignOutAlt aria-hidden="true" className="size-5" />
    </IconButton> :
      <Button size="form" variant="ghost" disabled={saindo} onClick={() => void encerrarSessao()}>
        {saindo ? 'Saindo…' : 'Sair'}
      </Button>}
    {erro && <p role="alert" className="absolute right-0 top-full z-10 mt-2 w-60 rounded-lg border border-(--uira-ghost-border) bg-(--uira-surface) p-3 text-sm text-red-300">
      Não foi possível sair. Tente novamente.
    </p>}
  </div>
}
