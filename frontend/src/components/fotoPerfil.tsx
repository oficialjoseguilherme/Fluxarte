import { useEffect, useState } from 'react'
import { acompanharFotoPerfil, buscarFotoPerfil } from '../apis/perfilApi'

export default function FotoPerfil({ accessToken, className, alt = '' }: { accessToken?: string; className: string; alt?: string }) {
  const [foto, setFoto] = useState<{ token: string; url: string } | null>(null)

  useEffect(() => {
    if (!accessToken) return
    const token = accessToken
    let requisicao: AbortController | undefined
    let url: string | undefined

    function carregar() {
      requisicao?.abort()
      const atual = new AbortController()
      requisicao = atual
      void buscarFotoPerfil(token, atual.signal).then(blob => {
        if (atual.signal.aborted) return
        if (url) URL.revokeObjectURL(url)
        url = blob ? URL.createObjectURL(blob) : undefined
        setFoto(url ? { token, url } : null)
      }).catch(() => {})
    }

    const parar = acompanharFotoPerfil(carregar)
    carregar()
    return () => {
      parar()
      requisicao?.abort()
      if (url) URL.revokeObjectURL(url)
    }
  }, [accessToken])

  return <img src={foto && foto.token === accessToken ? foto.url : '/Kick.png'} alt={alt} className={className} />
}
