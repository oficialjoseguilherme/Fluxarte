import type { TipoMidia } from './midia'

export interface Obra {
  id: number
  titulo: string
  tituloOriginal: string | null
  duracao: string | null
  diretor: string | null
  sinopse: string | null
  anoProducao: number | null
  idiomaOriginal: string | null
  posterUrl: string | null
  bannerUrl: string | null
  detalhesUrl: string | null 
  dataInicioExibicao: string | null
  dataFimExibicao: string | null
  dataEntradaCatalogo?: string | null
  classificacaoIndicativa: string | null
  generos: string[]
  exibivel: boolean
}

export interface ObraDetalhada extends Obra {
  cinemateca?: DadosCinemateca | null
}

export interface DadosCinemateca {
  uf: string | null
  duracaoSegundos: number | null
  tags: string[] | null
  fichaTecnica: Record<string, string | null> | null
  programacao: ProgramacaoCinemateca[] | null
  videos: VideoComplementar[] | null
}

export interface ProgramacaoCinemateca {
  idExterno: number
  tipo: 'CATEGORIA' | 'SESSAO'
  titulo: string | null
  evento: string | null
  ano: number | null
  descricao: string | null
  inicio: string | null
  fim: string | null
}

export interface VideoComplementar {
  tipo: TipoMidia
  url: string | null
}

export interface CatalogSection {
  url: string;
  titulo: string;
  obras: Obra[];
}

export interface ItemRecomendacao {
  obraId: number
  tituloObra: string
  posterUrlObra: string | null
  classificacaoIndicativa: string | null
}

export interface PrateleiraRecomendacao {
  id: string
  titulo: string
  itens: ItemRecomendacao[]
}

export interface RecomendacaoHomeResponse {
  destaque: ItemRecomendacao | null
  prateleiras: PrateleiraRecomendacao[]
}
