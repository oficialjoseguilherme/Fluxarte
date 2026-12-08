export type TipoMidia = 'PRINCIPAL' | 'TRAILER' | 'VIDEO_DIRETOR'

// Igual ao MidiaStreamingResponse do backend
export interface Midia {
  id: number
  obraId: number
  tipoMidia: TipoMidia
  playerType: 'NATIVE' | 'EMBED'
  playerExternoUrl?: string | null
  eduplayEmbedUrl: string | null
  cdnStreamUrl: string | null
  resolucao: string | null
  formato: 'MP4' | 'HLS' | null
  duracaoSegundos: number | null
  thumbsSpriteUrl: string | null
}
