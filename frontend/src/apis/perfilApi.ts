import { fetchAutenticado } from './httpClient'

const rota = '/api/usuarios/me'
const eventosFoto = new EventTarget()

async function requisitar(path: string, init: RequestInit, accessToken: string) {
  const resposta = await fetchAutenticado(path, init, { accessToken })
  if (!resposta.ok) {
    const erro = await resposta.json().catch(() => null)
    throw new Error(erro?.erros?.[0]?.mensagem ?? erro?.mensagem ?? erro?.detail ?? 'Não foi possível atualizar o perfil.')
  }
  return resposta
}

export async function buscarDadosPerfil(accessToken: string, signal: AbortSignal): Promise<{ email: string }> {
  const resposta = await requisitar(rota, { signal }, accessToken)
  return resposta.json()
}

async function atualizarCredencial(campo: 'email' | 'senha', dados: object, accessToken: string) {
  return requisitar(`${rota}/${campo}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(dados),
  }, accessToken)
}

export async function atualizarEmail(email: string, senhaAtual: string, accessToken: string): Promise<{ email: string }> {
  const resposta = await atualizarCredencial('email', { email, senhaAtual }, accessToken)
  return resposta.json()
}

export async function atualizarSenha(senhaAtual: string, novaSenha: string, accessToken: string) {
  await atualizarCredencial('senha', { senhaAtual, novaSenha }, accessToken)
}

export async function buscarFotoPerfil(accessToken: string, signal: AbortSignal): Promise<Blob | null> {
  const resposta = await fetchAutenticado(`${rota}/foto`, { signal }, { accessToken })
  return resposta.ok ? resposta.blob() : null
}

export async function atualizarFotoPerfil(foto: File, accessToken: string) {
  const dados = new FormData()
  dados.set('foto', foto)
  await requisitar(`${rota}/foto`, { method: 'PUT', body: dados }, accessToken)
  eventosFoto.dispatchEvent(new Event('atualizada'))
}

export function acompanharFotoPerfil(atualizar: () => void) {
  eventosFoto.addEventListener('atualizada', atualizar)
  return () => eventosFoto.removeEventListener('atualizada', atualizar)
}
