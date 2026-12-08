import { useCallback } from 'react'
import { useConsulta } from '../actions/useConsulta'
import { buscarDetalhesObra } from '../apis/catalogoapi'
import type { Obra } from '../types/catalog'
import AvaliacaoObra from './avaliacaoObra'
import Button from './button'
import ClassificacaoBadge from './classificacaoBadge'
import ObraDadosComplementares from './obraDadosComplementares'
import { formatarDuracao, formatarGenero, periodoExibicao, textoDisponivel } from '../utils/obraFormatacao'

export default function ObraInfo({ obra }: { obra: Obra }) {
  const consultar = useCallback((signal: AbortSignal) => buscarDetalhesObra(obra.id, signal), [obra.id])
  const { dados, erro, carregando, repetir } = useConsulta(consultar)
  const resumo = dados ?? obra
  const duracao = textoDisponivel(resumo.duracao) ?? formatarDuracao(dados?.cinemateca?.duracaoSegundos)
  const detalhes = [
    { rotulo: 'Direção', valor: textoDisponivel(resumo.diretor) },
    { rotulo: 'Gêneros', valor: resumo.generos.map(formatarGenero).join(', ') || null },
    { rotulo: 'UF de origem', valor: textoDisponivel(dados?.cinemateca?.uf) },
    { rotulo: 'Título original', valor: resumo.tituloOriginal !== resumo.titulo ? textoDisponivel(resumo.tituloOriginal) : null },
    { rotulo: 'Idioma original', valor: textoDisponivel(resumo.idiomaOriginal) },
    { rotulo: 'Em exibição', valor: periodoExibicao(resumo.dataInicioExibicao, resumo.dataFimExibicao) },
  ].filter(detalhe => detalhe.valor)
  return <div className="space-y-6 px-6 pb-10 sm:px-12">
    <div className="grid gap-8 md:grid-cols-[2fr_1fr]">
      <div>
        <div className="flex flex-wrap items-center gap-3 text-neutral-300">
          {resumo.anoProducao != null && <span>{resumo.anoProducao}</span>}
          <ClassificacaoBadge classificacao={resumo.classificacaoIndicativa} />
          {duracao && <span>{duracao}</span>}
        </div>
        <p className="mt-4 leading-relaxed text-neutral-200">{textoDisponivel(resumo.sinopse) ?? 'Sinopse indisponível.'}</p>
        <AvaliacaoObra key={obra.id} obraId={obra.id} />
      </div>
      {detalhes.length > 0 && <dl className="space-y-3 text-sm">
        {detalhes.map(({ rotulo, valor }) => <div key={rotulo}>
          <dt className="inline text-neutral-400">{rotulo}: </dt><dd className="inline text-neutral-200">{valor}</dd>
        </div>)}
      </dl>}
    </div>
    {carregando && <p role="status" className="text-sm text-neutral-400">Carregando detalhes da obra…</p>}
    {erro && <div className="flex flex-wrap items-center gap-3 text-sm">
      <p role="alert" className="text-neutral-300">Não foi possível carregar os detalhes desta obra.</p>
      <Button variant="ghost" size="form" onClick={repetir}>Tentar novamente</Button>
    </div>}
    {dados && <ObraDadosComplementares obraId={obra.id} cinemateca={dados.cinemateca} />}
  </div>
}
