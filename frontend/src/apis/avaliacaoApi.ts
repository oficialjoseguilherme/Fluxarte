import { fetchAutenticado } from './httpClient'

export interface ResumoAvaliacaoObra {
  media: number | null
  total: number
  minhaNota: number | null
}

export interface OpcoesAvaliacaoApi {
  signal?: AbortSignal
  accessToken?: string
}

interface RespostaAvaliacaoApi {
  media?: unknown
  total?: unknown
  minhaNota?: unknown
  mensagem?: unknown
}

function lerNumeroOpcional(valor: unknown): number | null {
  if (valor === null || valor === undefined || valor === '') return null
  const numero = typeof valor === 'number' ? valor : Number(valor)
  return Number.isFinite(numero) ? numero : null
}

function normalizarResumo(dados: RespostaAvaliacaoApi | null): ResumoAvaliacaoObra {
  if (!dados || typeof dados !== 'object') {
    throw new Error('Resposta de avaliações inválida.')
  }
  const totalBruto = Number(dados.total)
  const total = Number.isFinite(totalBruto) && totalBruto >= 0 ? totalBruto : 0
  return {
    media: lerNumeroOpcional(dados.media),
    total,
    minhaNota: lerNumeroOpcional(dados.minhaNota),
  }
}

function extrairMensagemErro(dados: RespostaAvaliacaoApi | null, fallback: string): string {
  return typeof dados?.mensagem === 'string' && dados.mensagem.trim()
    ? dados.mensagem.trim()
    : fallback
}

export async function consultarAvaliacaoObra(
  obraId: number,
  opcoes: OpcoesAvaliacaoApi = {},
): Promise<ResumoAvaliacaoObra> {
  const response = await fetchAutenticado(
    `/api/obras/${obraId}/avaliacoes/resumo`,
    { signal: opcoes.signal },
    { opcional: true, accessToken: opcoes.accessToken },
  )

  const dados = (await response.json().catch(() => null)) as RespostaAvaliacaoApi | null
  if (!response.ok) {
    throw new Error(extrairMensagemErro(dados, 'Não foi possível carregar as avaliações.'))
  }

  return normalizarResumo(dados)
}

export async function salvarAvaliacaoObra(
  obraId: number,
  nota: number,
  opcoes: OpcoesAvaliacaoApi = {},
): Promise<ResumoAvaliacaoObra> {
  const response = await fetchAutenticado(
    `/api/obras/${obraId}/avaliacoes`,
    {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ nota }),
      signal: opcoes.signal,
    },
    { accessToken: opcoes.accessToken },
  )

  const dados = (await response.json().catch(() => null)) as RespostaAvaliacaoApi | null
  if (response.status === 401 || response.status === 403) {
    throw new Error('Entre na sua conta para avaliar esta obra.')
  }
  if (!response.ok) {
    throw new Error(extrairMensagemErro(dados, 'Não foi possível salvar sua avaliação.'))
  }

  return normalizarResumo(dados)
}

export async function removerAvaliacaoObra(
  obraId: number,
  opcoes: OpcoesAvaliacaoApi = {},
): Promise<ResumoAvaliacaoObra> {
  const response = await fetchAutenticado(
    `/api/obras/${obraId}/avaliacoes`,
    {
      method: 'DELETE',
      signal: opcoes.signal,
    },
    { accessToken: opcoes.accessToken },
  )

  const dados = (await response.json().catch(() => null)) as RespostaAvaliacaoApi | null
  if (response.status === 401 || response.status === 403) {
    throw new Error('Entre na sua conta para remover sua avaliação.')
  }
  if (!response.ok) {
    throw new Error(extrairMensagemErro(dados, 'Não foi possível remover sua avaliação.'))
  }

  return normalizarResumo(dados)
}
