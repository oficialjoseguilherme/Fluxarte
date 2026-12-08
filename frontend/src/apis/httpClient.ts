import { dispatcher } from '../dispatchers/dispatcher'
import { authStore } from '../stores/authStore'
import type { TokenResponse } from './authapi'

export interface FetchAutenticadoOpcoes {
  opcional?: boolean
  accessToken?: string
}

export function apiUrl(path: string): string {
  if (/^https?:\/\//i.test(path)) return path
  const base = (
    typeof import.meta.env.VITE_API_BASE_URL === 'string'
      ? import.meta.env.VITE_API_BASE_URL
      : ''
  )
    .trim()
    .replace(/\/+$/, '')
  const caminho = path.startsWith('/') ? path : `/${path}`
  return `${base}${caminho}`
}

export function lerTokens(
  data: { accessToken?: unknown; refreshToken?: unknown; tipo?: unknown } | null,
): TokenResponse {
  if (typeof data?.accessToken !== 'string' || data.tipo !== 'Bearer') {
    throw new Error('Resposta de autenticação inválida.')
  }
  return typeof data.refreshToken === 'string' && data.refreshToken.length > 0
    ? { accessToken: data.accessToken, refreshToken: data.refreshToken, tipo: data.tipo }
    : { accessToken: data.accessToken, tipo: data.tipo }
}

export async function requisitarRenovacao(refreshToken?: string): Promise<TokenResponse | null> {
  const temRefreshToken = typeof refreshToken === 'string' && refreshToken.trim().length > 0
  const headers: Record<string, string> = temRefreshToken
    ? { 'Content-Type': 'application/json' }
    : { 'X-Uira-Session': 'cookie' }

  const response = await fetch(apiUrl('/api/auth/renovar'), {
    method: 'POST',
    credentials: 'include',
    headers,
    body: temRefreshToken ? JSON.stringify({ refreshToken }) : undefined,
    signal: AbortSignal.timeout(10_000),
  })

  if (response.status === 204 || response.status === 401) return null
  if (!response.ok) throw new Error('Não foi possível renovar a sessão.')
  return lerTokens(await response.json().catch(() => null))
}

let geracaoSessao = 0
dispatcher.register((action) => {
  if (
    action.type === 'LOGIN_SUCESSO' ||
    action.type === 'LOGOUT' ||
    action.type === 'SESSAO_ENCERRADA' ||
    action.type === 'VISITANTE_ENTROU'
  ) {
    geracaoSessao += 1
  }
})

let renovacaoEmCurso: Promise<TokenResponse | null> | null = null
let saidaEmCurso: Promise<void> | null = null

function sincronizarSessao<T>(executar: () => Promise<T>): Promise<T> {
  return typeof navigator !== 'undefined' && navigator.locks
    ? navigator.locks.request('uira-renovar-sessao', executar)
    : executar()
}

export function encerrarSessao(revogar: (refreshToken?: string) => Promise<void>): Promise<void> {
  if (saidaEmCurso) return saidaEmCurso

  saidaEmCurso = (async () => {
    await renovacaoEmCurso?.catch(() => null)
    await sincronizarSessao(() => revogar(authStore.getSnapshot().tokens?.refreshToken))
    dispatcher.dispatch({ type: 'LOGOUT' })
  })().finally(() => {
    saidaEmCurso = null
  })
  return saidaEmCurso
}

export function renovarSessaoSingleFlight(tokenExpirado?: string): Promise<TokenResponse | null> {
  if (saidaEmCurso) return Promise.resolve(null)
  const atual = authStore.getSnapshot().tokens
  if (tokenExpirado && atual?.accessToken && atual.accessToken !== tokenExpirado) {
    return Promise.resolve(atual)
  }

  if (renovacaoEmCurso) return renovacaoEmCurso

  const sessaoAnterior = atual
  const geracaoInicial = geracaoSessao

  const executar = async (): Promise<TokenResponse | null> => {
    const tokensAtuais = authStore.getSnapshot().tokens
    if (tokenExpirado && tokensAtuais?.accessToken && tokensAtuais.accessToken !== tokenExpirado) {
      return tokensAtuais
    }
    if (geracaoSessao !== geracaoInicial) {
      return authStore.getSnapshot().tokens
    }

    const novosTokens = await requisitarRenovacao(sessaoAnterior?.refreshToken)

    if (geracaoSessao !== geracaoInicial || authStore.getSnapshot().tokens !== sessaoAnterior) {
      return authStore.getSnapshot().tokens
    }

    if (novosTokens) {
      dispatcher.dispatch({ type: 'LOGIN_SUCESSO', tokens: novosTokens })
      return novosTokens
    }

    if (sessaoAnterior) {
      dispatcher.dispatch({ type: 'SESSAO_ENCERRADA' })
    }
    return null
  }

  renovacaoEmCurso = sincronizarSessao(executar).finally(() => {
    renovacaoEmCurso = null
  })

  return renovacaoEmCurso
}

function montarHeaders(initHeaders: HeadersInit | undefined, accessToken?: string): Headers {
  const headers = new Headers(initHeaders)
  if (accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`)
  }
  return headers
}

export async function fetchAutenticado(
  path: string,
  init: RequestInit = {},
  opcoes: FetchAutenticadoOpcoes = {},
): Promise<Response> {
  const url = apiUrl(path)
  const snapshotInicial = authStore.getSnapshot()
  const tokenInicial = snapshotInicial.tokens?.accessToken ?? opcoes.accessToken
  const credentials = init.credentials ?? 'include'

  const response = await fetch(url, {
    ...init,
    credentials,
    headers: montarHeaders(init.headers, tokenInicial),
  })

  if (response.status !== 401 || init.signal?.aborted) {
    return response
  }

  const estadoNo401 = authStore.getSnapshot()
  if (estadoNo401.visitante && !tokenInicial) {
    return response
  }
  if (opcoes.opcional && !tokenInicial) {
    return response
  }

  let novosTokens: TokenResponse | null
  try {
    novosTokens = await renovarSessaoSingleFlight(tokenInicial)
  } catch {
    if (tokenInicial && authStore.getSnapshot().tokens?.accessToken === tokenInicial) {
      dispatcher.dispatch({ type: 'SESSAO_ENCERRADA' })
    }
    return response
  }

  const novoAccessToken = novosTokens?.accessToken
  if (!novoAccessToken || init.signal?.aborted) {
    return response
  }

  return fetch(url, {
    ...init,
    credentials,
    headers: montarHeaders(init.headers, novoAccessToken),
  })
}
