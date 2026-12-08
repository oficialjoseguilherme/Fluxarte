import { fetchAutenticado } from './httpClient'

export interface RegistrarHistoricoPayload {
  obraId?: number
  midiaId: number
  tempoAssistidoSegundos?: number
  concluido?: boolean
}

export interface HistoricoVisualizacaoResponse {
  id: number
  obraId: number
  tituloObra: string | null
  posterUrlObra: string | null
  midiaId: number
  dataVisualizacao: string
  tempoAssistidoSegundos: number
  concluido: boolean
}

export interface OpcoesHistoricoApi {
  signal?: AbortSignal
  accessToken?: string
  keepalive?: boolean
}

export async function registrarHistoricoVisualizacao(
  payload: RegistrarHistoricoPayload,
  opcoes: OpcoesHistoricoApi = {},
): Promise<HistoricoVisualizacaoResponse | null> {
  const tempoAssistidoSegundos =
    typeof payload.tempoAssistidoSegundos === 'number' && Number.isFinite(payload.tempoAssistidoSegundos)
      ? Math.max(0, Math.floor(payload.tempoAssistidoSegundos))
      : 0

  const response = await fetchAutenticado(
    '/api/historico',
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        midiaId: payload.midiaId,
        tempoAssistidoSegundos,
        concluido: Boolean(payload.concluido),
      }),
      signal: opcoes.signal,
      keepalive: opcoes.keepalive,
    },
    { accessToken: opcoes.accessToken },
  )

  if (!response.ok) {
    const dados = (await response.json().catch(() => null)) as { mensagem?: unknown } | null
    throw new Error(
      typeof dados?.mensagem === 'string' && dados.mensagem.trim()
        ? dados.mensagem.trim()
        : 'Não foi possível registrar o histórico de visualização.',
    )
  }

  return (await response.json().catch(() => null)) as HistoricoVisualizacaoResponse | null
}

export async function listarMeuHistorico(
  opcoes: OpcoesHistoricoApi = {},
): Promise<HistoricoVisualizacaoResponse[]> {
  const response = await fetchAutenticado(
    '/api/historico',
    { signal: opcoes.signal },
    { accessToken: opcoes.accessToken },
  )

  if (!response.ok) {
    throw new Error('Não foi possível carregar o histórico de visualizações.')
  }

  const dados = await response.json().catch(() => null)
  return Array.isArray(dados) ? (dados as HistoricoVisualizacaoResponse[]) : []
}
