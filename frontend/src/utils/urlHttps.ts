export function urlHttps(valor?: string | null) {
  if (!valor) return undefined
  try {
    const url = new URL(valor)
    return url.protocol === 'https:' ? url.href : undefined
  } catch {
    return undefined
  }
}
