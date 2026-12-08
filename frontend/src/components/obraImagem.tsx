import { useEffect, useState } from 'react'
import { apiUrl, fetchAutenticado } from '../apis/httpClient'

export default function ObraImagem({ src, alt, className, eager = false, accessToken }: {
  src: string | null
  alt: string
  className: string
  eager?: boolean
  accessToken?: string
}) {
  const [failedSource, setFailedSource] = useState<string | null>(null)
  const [privada, setPrivada] = useState<{ origem: string; token: string; url: string } | null>(null)
  const rotaInterna = src && /^\/api\/obras\/\d+\/imagens\/(poster|banner)$/.test(src) ? src : null

  useEffect(() => {
    if (!rotaInterna || !accessToken) return
    const controller = new AbortController()
    let url: string | undefined
    void fetchAutenticado(rotaInterna, { signal: controller.signal }, { accessToken })
      .then(resposta => resposta.ok ? resposta.blob() : null)
      .then(imagem => {
        if (!imagem || controller.signal.aborted) return
        url = URL.createObjectURL(imagem)
        setPrivada({ origem: rotaInterna, token: accessToken, url })
      }).catch(() => {})
    return () => {
      controller.abort()
      if (url) URL.revokeObjectURL(url)
    }
  }, [rotaInterna, accessToken])

  const imagem = rotaInterna
    ? accessToken
      ? privada?.origem === rotaInterna && privada.token === accessToken ? privada.url : null
      : apiUrl(rotaInterna)
    : src
  if (!imagem || failedSource === imagem) {
    return <div role={alt ? 'img' : undefined} aria-label={alt || undefined} aria-hidden={!alt || undefined} className={`${className} flex items-center justify-center bg-neutral-800 p-3 text-center text-xs text-neutral-400`}>{alt ? 'Imagem indisponível' : null}</div>
  }
  return <img src={imagem} alt={alt} loading={eager ? 'eager' : 'lazy'} fetchPriority={eager ? 'high' : 'auto'} onError={() => setFailedSource(imagem)} className={className} />
}
