export interface DadosCinemateca {
  idExterno: number
  origem: string
  uf: string | null
  duracaoSegundos: number | null
  statusPublicacao: string
  exibirEmCinemateca: boolean
  posicao: number | null
  imagemFile: string | null
  tags: string[]
  rotulos: string[]
  fichaTecnica: Record<string, string>
  linkVotacao: string | null
  inicioVotacao: string | null
  fimVotacao: string | null
  programacao: ProgramacaoCinemateca[]
  videos: { tipo: 'PRINCIPAL' | 'TRAILER' | 'VIDEO_DIRETOR'; url: string }[]
}

export interface ProgramacaoCinemateca {
  idExterno: number
  tipo: 'CATEGORIA' | 'SESSAO'
  titulo: string
  statusPublicacao: string
  eventoIdExterno: number
  evento: string
  ano: number | null
  statusEvento: string
  competitiva: boolean | null
  paralela: boolean | null
  posicao: number | null
  descricao: string | null
  tags: string | null
  inicio: string | null
  fim: string | null
  dentroHorarioExibicao: boolean | null
}
