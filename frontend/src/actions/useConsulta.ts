import { useEffect, useState } from 'react'

export function useConsulta<T>(consultar: (signal: AbortSignal) => Promise<T>) {
  const [tentativa, setTentativa] = useState(0)
  const [resultado, setResultado] = useState<{
    consultar: typeof consultar
    tentativa: number
    dados: T | null
    erro: boolean
  } | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    function concluir(dados: T | null, erro: boolean) {
      if (!controller.signal.aborted) setResultado({ consultar, tentativa, dados, erro })
    }
    void consultar(controller.signal).then(dados => concluir(dados, false), () => concluir(null, true))
    return () => controller.abort()
  }, [consultar, tentativa])

  const atual = resultado?.consultar === consultar && resultado.tentativa === tentativa ? resultado : null
  return {
    dados: atual?.dados ?? null,
    erro: atual?.erro ?? false,
    carregando: atual === null,
    repetir: () => setTentativa(valor => valor + 1),
  }
}
