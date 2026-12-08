import { useCallback } from 'react'
import { useConsulta } from '../actions/useConsulta'
import { listarObras } from '../apis/catalogoapi'
import { listarMeuHistorico } from '../apis/historicoApi'
import { formatarData } from '../utils/obraFormatacao'
import BuscaSkeleton from './buscaSkeleton'
import Button from './button'
import GradeObras, { type ItemGradeObras } from './gradeObras'
import ModalObraDaGrade from './modalObraDaGrade'

export default function HistoricoPerfil({ accessToken }: { accessToken: string }) {
  const consultarHistorico = useCallback(async (signal: AbortSignal) => {
    const historico = await listarMeuHistorico({ accessToken, signal })
    const concluidos = historico.filter(item => item.concluido === true)
      .sort((a, b) => b.dataVisualizacao.localeCompare(a.dataVisualizacao) || b.id - a.id)
    const vistos = new Set<number>()
    const registros = concluidos.filter(item => {
      if (vistos.has(item.obraId)) return false
      vistos.add(item.obraId)
      return true
    })
    const catalogo = registros.length ? await listarObras(accessToken, signal).catch(() => null) : []
    const obrasPorId = new Map(catalogo?.map(obra => [obra.id, obra]))
    const itens = registros.map((registro): ItemGradeObras => {
      const obra = obrasPorId.get(registro.obraId)
      const data = formatarData(registro.dataVisualizacao)
      if (obra?.exibivel) {
        return {
          obra: { ...obra, posterUrl: obra.posterUrl ?? registro.posterUrlObra },
          detalhe: data ? `Visto em ${data}` : undefined,
        }
      }
      return {
        obra: null,
        id: registro.obraId,
        titulo: obra?.titulo ?? registro.tituloObra ?? 'Obra sem título',
        posterUrl: obra?.posterUrl ?? registro.posterUrlObra,
        detalhe: catalogo ? 'Indisponível no momento' : data ? `Visto em ${data}` : 'Visualização concluída',
      }
    })
    return { itens, falhaCatalogo: catalogo === null }
  }, [accessToken])
  const { dados, erro, carregando, repetir } = useConsulta(consultarHistorico)

  return <section aria-labelledby="titulo-historico" aria-busy={carregando} className="mx-auto mt-10 max-w-7xl border-t border-(--uira-ghost-border) pt-6">
    <h2 id="titulo-historico" className="mb-4 text-2xl font-bold">Histórico de filmes vistos</h2>
    {carregando && <BuscaSkeleton />}
    {(erro || dados?.falhaCatalogo) && <div className="mb-5">
      <p role="alert" className="mb-3 text-(--uira-text-muted)">
        {erro ? 'Não foi possível carregar o seu histórico.' : 'Não foi possível consultar a disponibilidade das obras do histórico.'}
      </p>
      <Button type="button" onClick={repetir}>Tentar novamente</Button>
    </div>}
    {dados && <>
      <GradeObras itens={dados.itens} mensagemVazia="Você ainda não tem filmes concluídos no histórico." />
      <ModalObraDaGrade itens={dados.itens} />
    </>}
  </section>
}
