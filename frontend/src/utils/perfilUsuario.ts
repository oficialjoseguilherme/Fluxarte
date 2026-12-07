function lerPerfil(accessToken?: string): { role?: unknown; sub?: unknown } | null {
  const payload = accessToken?.split('.')[1]
  if (!payload) return null

  try {
    const base64 = payload.replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(atob(base64))
  } catch {
    return null
  }
}

export function ehProdutor(accessToken?: string): boolean {
  return lerPerfil(accessToken)?.role === 'PRODUTOR'
}

export function identificarProdutor(accessToken?: string): string | null {
  const perfil = lerPerfil(accessToken)
  return perfil?.role === 'PRODUTOR' && typeof perfil.sub === 'string' && perfil.sub ? perfil.sub : null
}
