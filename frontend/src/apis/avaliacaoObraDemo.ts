export interface ResumoAvaliacaoObra {
  media: number | null
  total: number
  minhaNota: number | null
}

const totalExemplo = 10
const somaExemplo = 42
const notasPorObra = new Map<number, number>()

export function consultarAvaliacao(obraId: number): ResumoAvaliacaoObra {
  const minhaNota = notasPorObra.get(obraId) ?? null
  const total = totalExemplo + (minhaNota === null ? 0 : 1)

  return { media: (somaExemplo + (minhaNota ?? 0)) / total, total, minhaNota }
}

export function salvarAvaliacao(obraId: number, nota: number): ResumoAvaliacaoObra {
  notasPorObra.set(obraId, nota)
  return consultarAvaliacao(obraId)
}

export function removerAvaliacao(obraId: number): ResumoAvaliacaoObra {
  notasPorObra.delete(obraId)
  return consultarAvaliacao(obraId)
}
