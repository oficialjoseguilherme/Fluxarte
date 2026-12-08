export function formatarGenero(genero: string): string {
  const limpo = genero.replace(/_/g, ' ')
  return limpo.charAt(0).toLocaleUpperCase('pt-BR') + limpo.slice(1).toLocaleLowerCase('pt-BR')
}

export function textoDisponivel(valor: string | null | undefined): string | null {
  const texto = valor?.trim()
  return texto && !/^(n\s*\/\s*a|-+)$/i.test(texto) ? texto : null
}

export function formatarDuracao(segundos: number | null | undefined): string | null {
  if (!segundos || !Number.isFinite(segundos) || segundos < 0) return null
  const minutos = Math.floor(segundos / 60)
  const resto = segundos % 60
  return [minutos && `${minutos} min`, resto && `${resto} s`].filter(Boolean).join(' ')
}

export function formatarData(iso: string | null): string | null {
  if (!iso) return null
  const data = new Date(iso)
  return Number.isNaN(data.getTime()) ? null : data.toLocaleDateString('pt-BR')
}

export function periodoExibicao(inicio: string | null, fim: string | null): string | null {
  const de = formatarData(inicio)
  const ate = formatarData(fim)
  if (de && ate) return `De ${de} até ${ate}`
  if (ate) return `Até ${ate}`
  if (de) return `A partir de ${de}`
  return null
}
