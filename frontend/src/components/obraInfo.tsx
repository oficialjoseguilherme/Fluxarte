import type { Obra } from '../types/catalog'
import AvaliacaoObra from './avaliacaoObra'
import ClassificacaoBadge from './classificacaoBadge'
import { formatarGenero, periodoExibicao } from '../utils/obraFormatacao'

export default function ObraInfo({ obra }: { obra: Obra }) {
  const segundos = obra.cinemateca?.duracaoSegundos
  const duracao = segundos == null ? obra.duracao
    : [Math.floor(segundos / 60) && `${Math.floor(segundos / 60)} min`, segundos % 60 && `${segundos % 60} s`].filter(Boolean).join(' ')
  const detalhes = [
    { rotulo: 'Direção', valor: obra.diretor },
    { rotulo: 'Gêneros', valor: obra.generos.map(formatarGenero).join(', ') || null },
    { rotulo: 'UF', valor: obra.cinemateca?.uf },
    { rotulo: 'Rótulos do acervo', valor: obra.cinemateca?.rotulos.join(', ') },
    { rotulo: 'Tags', valor: obra.cinemateca?.tags.join(', ') },
    { rotulo: 'Título original', valor: obra.tituloOriginal !== obra.titulo ? obra.tituloOriginal : null },
    { rotulo: 'Idioma original', valor: obra.idiomaOriginal },
    { rotulo: 'Em exibição', valor: periodoExibicao(obra.dataInicioExibicao, obra.dataFimExibicao) },
  ].filter(detalhe => detalhe.valor)
  return <div className="grid gap-8 px-6 pb-10 sm:px-12 md:grid-cols-[2fr_1fr]">
    <div>
      <div className="flex flex-wrap items-center gap-3 text-neutral-300">
        {obra.anoProducao != null && <span>{obra.anoProducao}</span>}
        <ClassificacaoBadge classificacao={obra.classificacaoIndicativa} />
        {duracao && <span>{duracao}</span>}
      </div>
      <p className="mt-4 leading-relaxed text-neutral-200">{obra.sinopse ?? 'Sinopse indisponível.'}</p>
      <AvaliacaoObra key={obra.id} obraId={obra.id} />
    </div>
    {detalhes.length > 0 && <dl className="space-y-3 text-sm">
      {detalhes.map(detalhe => <div key={detalhe.rotulo}><dt className="inline text-neutral-500">{detalhe.rotulo}: </dt><dd className="inline text-neutral-200">{detalhe.valor}</dd></div>)}
    </dl>}
  </div>
}
