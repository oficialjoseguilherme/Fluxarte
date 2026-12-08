import { listarObras } from '../apis/catalogoapi'
import { buscarRecomendacoesHome } from '../apis/recomendacaoapi'
import { escolherDestaque } from '../apis/catalogoDados'
import { dispatcher } from '../dispatchers/dispatcher'
import { authStore } from '../stores/authStore'
import { catalogoStore } from '../stores/catalogoStore'
import type { Obra } from '../types/catalog'

export interface CarregarCatalogoOpcoes {
  forcar?: boolean
  incluirRecomendacoes?: boolean
}

let sequenciaRequisicao = 0

export async function carregarCatalogo(opcoes: CarregarCatalogoOpcoes = {}): Promise<void> {
  const { forcar = false, incluirRecomendacoes = true } = opcoes
  if (!forcar && catalogoStore.getSnapshot().carregando) return

  const { tokens, visitante } = authStore.getSnapshot()
  const accessToken = tokens?.accessToken
  if (!accessToken && !visitante) {
    dispatcher.dispatch({ type: 'CATALOGO_FALHOU', mensagem: 'Entre na sua conta para acessar o catálogo.' })
    return
  }

  const requisicaoId = ++sequenciaRequisicao
  dispatcher.dispatch({ type: 'CATALOGO_INICIADO' })
  try {
    const [obras, recomendacaoHome] = await Promise.all([
      listarObras(accessToken),
      accessToken && incluirRecomendacoes
        ? buscarRecomendacoesHome(accessToken).catch(() => null)
        : Promise.resolve(null),
    ])
    if (requisicaoId !== sequenciaRequisicao) return

    let destaque: Obra | null = null
    if (recomendacaoHome?.destaque) {
      destaque = obras.find(o => o.id === recomendacaoHome.destaque?.obraId) ?? null
    }
    if (!destaque) {
      destaque = escolherDestaque(obras)
    }
    dispatcher.dispatch({
      type: 'CATALOGO_SUCESSO',
      obras,
      destaque,
      prateleiras: recomendacaoHome?.prateleiras ?? [],
    })
  } catch (error) {
    if (requisicaoId !== sequenciaRequisicao) return
    dispatcher.dispatch({
      type: 'CATALOGO_FALHOU',
      mensagem: error instanceof Error ? error.message : 'Não foi possível carregar o catálogo.',
    })
  }
}
