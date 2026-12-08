import { apiUrl, lerTokens, requisitarRenovacao } from './httpClient'

export interface LoginRequest {
  email: string
  senha: string
}

export interface TokenResponse {
  accessToken: string
  refreshToken?: string
  tipo: string
}

export async function login(
  request: LoginRequest,
): Promise<TokenResponse> {
  const response = await fetch(apiUrl('/api/auth/login'), {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      'X-Uira-Session': 'cookie',
    },
    body: JSON.stringify(request),
  })

  const data = await response.json().catch(() => null)

  if (!response.ok) {
    if (data && typeof data.mensagem === 'string') {
      throw new Error(data.mensagem)
    }
    else {
      throw new Error('Não foi possível entrar.')
    }
  }

  return lerTokens(data)
}

export function renovar(refreshToken?: string): Promise<TokenResponse | null> {
  return requisitarRenovacao(refreshToken)
}

export async function logout(refreshToken?: string): Promise<void> {
  const temRefreshToken = typeof refreshToken === 'string' && refreshToken.trim().length > 0
  const headers: Record<string, string> = temRefreshToken
    ? { 'Content-Type': 'application/json' }
    : { 'X-Uira-Session': 'cookie' }

  const response = await fetch(apiUrl('/api/auth/logout'), {
    method: 'POST',
    credentials: 'include',
    headers,
    body: temRefreshToken ? JSON.stringify({ refreshToken }) : undefined,
    signal: AbortSignal.timeout(10_000),
  })

  if (!response.ok) {
    throw new Error('Não foi possível encerrar a sessão.')
  }
}

export interface registerRequest {
  nome: string
  email: string
  senha: string
  dataNascimento: string
  tipoUsuario: 'ESPECTADOR' | 'PRODUTOR'
}

export async function register(request: registerRequest): Promise<void> {
  const response = await fetch(apiUrl('/api/auth/registrar'), {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(request),
  })
  if (!response.ok) {
    const erro = await response.json().catch(() => null)
    const primeiroErro = Array.isArray(erro?.erros) ? erro.erros[0]?.mensagem : null
    if (typeof primeiroErro === 'string' && primeiroErro) {
      throw new Error(primeiroErro)
    }
    if (erro && erro.mensagem && typeof erro.mensagem === 'string') {
      throw new Error(erro.mensagem)
    }
    else {
      throw new Error('Erro desconhecido ao registrar usuário')
    }
  }
}
