// loginpage:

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
  const response = await fetch('/api/auth/login', {
    method: 'POST',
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

function lerTokens(data: { accessToken?: unknown; tipo?: unknown } | null): TokenResponse {
  if (typeof data?.accessToken !== 'string' || data.tipo !== 'Bearer') {
    throw new Error('Resposta de autenticação inválida.')
  }
  return {
    accessToken: data.accessToken,
    tipo: data.tipo,
  }
}

export async function renovar(): Promise<TokenResponse | null> {
  const response = await fetch('/api/auth/renovar', {
    method: 'POST',
    headers: { 'X-Uira-Session': 'cookie' },
    signal: AbortSignal.timeout(10_000),
  })
  if (response.status === 204 || response.status === 401) return null
  if (!response.ok) throw new Error('Não foi possível renovar a sessão.')
  return lerTokens(await response.json().catch(() => null))
}

// cadastropage:
export interface registerRequest {
  nome: string
  email: string
  senha: string
  dataNascimento: string
  tipoUsuario: 'ESPECTADOR' | 'PRODUTOR'
}

export async function register(request: registerRequest): Promise<void> {
  const response = await fetch('/api/auth/registrar', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(request),
  })
    if (!response.ok) {
        const erro = await response.json().catch(()=> null )
        if (erro && erro.mensagem && typeof erro.mensagem === 'string') {
            throw new Error(erro.mensagem)
        }
        else {
            throw new Error("Erro desconhecido ao registrar usuário")
        }
    }
}
