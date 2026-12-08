import { login, logout, register } from '../apis/authapi'
import type { LoginRequest, registerRequest } from '../apis/authapi'
import { renovarSessaoSingleFlight } from '../apis/httpClient'
import { dispatcher } from '../dispatchers/dispatcher'
import { authStore } from '../stores/authStore'
import { cadastroStore } from '../stores/cadastroStore'

export async function renovarSessao(): Promise<void> {
  await renovarSessaoSingleFlight()
}

export async function sair(): Promise<void> {
  const refreshToken = authStore.getSnapshot().tokens?.refreshToken
  try {
    await logout(refreshToken)
  } catch {
    // Garante limpeza local mesmo se a chamada falhar.
  } finally {
    dispatcher.dispatch({ type: 'LOGOUT' })
  }
}

export async function entrar(dados: LoginRequest): Promise<void> {
  if (authStore.getSnapshot().enviando) return

  dispatcher.dispatch({ type: 'LOGIN_INICIADO' })

  let tokens

  try {
    tokens = await login(dados)
  } catch (error) {
    dispatcher.dispatch({
      type: 'LOGIN_FALHOU',
      mensagem:
          error instanceof Error
              ? error.message
              : 'Não foi possível entrar.',
    })

    return
  }

  dispatcher.dispatch({
    type: 'LOGIN_SUCESSO',
    tokens,
  })
}

export function resetarLogin(): void {
  dispatcher.dispatch({ type: 'LOGIN_RESETADO' })
}

// Entra no catalogo sem conta: nao ha token, so a marca de visitante no store
export function entrarComoVisitante(): void {
  dispatcher.dispatch({ type: 'VISITANTE_ENTROU' })
}

export async function cadastrar(dados: registerRequest): Promise<void> {
  if (cadastroStore.getSnapshot().enviando) return

  dispatcher.dispatch({ type: 'CADASTRO_INICIADO' })

  try {
    await register(dados)
  } catch (error) {
    dispatcher.dispatch({
      type: 'CADASTRO_FALHOU',
      mensagem:
          error instanceof Error
              ? error.message
              : 'Não foi possível realizar o cadastro.',
    })

    return
  }

  dispatcher.dispatch({ type: 'CADASTRO_SUCESSO' })
}

export function resetarCadastro(): void {
  dispatcher.dispatch({ type: 'CADASTRO_RESETADO' })
}