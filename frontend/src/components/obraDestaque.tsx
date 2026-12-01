import { useState } from 'react';
import { Link } from 'react-router';
import type { Obra } from '../types/catalog';
import ClassificacaoBadge from './classificacaoBadge';

export function ObraDestaque({ item }: { item: Obra }) {
  const [failedSource, setFailedSource] = useState<string | null>(null);
  const src  = item.bannerUrl ?? item.posterUrl;
  const year = item.anoProducao;
  const actionClass = 'inline-flex items-center gap-2 rounded px-5 py-3 font-bold transition-opacity hover:opacity-75 focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-white';
  return (
    <section className="relative isolate flex min-h-[80vh] items-center overflow-hidden bg-neutral-900 sm:min-h-screen">
      {src && failedSource !== src && <img src={src} alt="Foto" onError={() => setFailedSource(src)} className="absolute inset-0 -z-20 h-full w-full object-cover" />}
      <div aria-hidden="true" className="absolute inset-0 -z-10 bg-[linear-gradient(to_top,var(--uira-bg)_0%,transparent_42%),linear-gradient(to_right,rgb(0_0_0_/_0.72)_0%,rgb(0_0_0_/_0.40)_37%,transparent_82%)]" />
      <div className="w-full px-4 pb-24 pt-36 sm:px-8 sm:pb-36">
        <h1 className="max-w-3xl text-4xl font-bold sm:text-6xl">{item.titulo}</h1>
        <div className="mt-4 flex flex-wrap items-center gap-4 font-bold">
          <ClassificacaoBadge classificacao={item.classificacaoIndicativa} />
          {year && <span>{year}</span>}
        </div>
        <p className="mt-4 max-w-xl text-base text-neutral-300 sm:text-xl">{item.sinopse ? (item.sinopse.length > 250 ? `${item.sinopse.slice(0, 247)}…` : item.sinopse) : 'Sinopse indisponível.'}</p>
        <div className="mt-5 flex flex-wrap gap-3">
          <Link to={`/assistir/${item.id}`} className={`${actionClass} bg-(--uira-primary) text-(--uira-on-primary)`}>Assistir</Link>
          <Link to={{ search: `?obra=${item.id}` }} state={{ abertoPeloCatalogo: true }} className={`${actionClass} border border-(--uira-ghost-border) bg-(--uira-ghost-bg) text-(--uira-ghost-text)`}>ⓘ Mais informações</Link>
          <Link to={`/meu-uira/add/${item.id}`} className={`${actionClass} bg-(--uira-secondary) text-(--uira-on-secondary)`}>+ Minha lista</Link>
        </div>
        {!!item.generos.length && <p className="mt-4 max-w-xl text-sm text-neutral-400"><strong>Gêneros: </strong>{item.generos.join(', ')}</p>}
      </div>
    </section>
  );
}
