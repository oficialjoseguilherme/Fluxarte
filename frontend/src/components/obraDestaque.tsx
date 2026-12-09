import { useState } from 'react';
import { Link } from 'react-router';
import type { Obra } from '../types/catalog';
import { textoDisponivel } from '../utils/obraFormatacao';
import ClassificacaoBadge from './classificacaoBadge';
import FavoritoButton from './favoritoButton';

export function ObraDestaque({ item }: { item: Obra }) {
  const [failedSource, setFailedSource] = useState<string | null>(null);
  const src  = item.bannerUrl ?? item.posterUrl;
  const year = item.anoProducao;
  const duracao = textoDisponivel(item.duracao);
  const diretor = textoDisponivel(item.diretor);
  const actionClass = 'inline-flex items-center gap-2 rounded px-4 py-2 text-sm font-bold transition-opacity hover:opacity-75 focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-(--uira-accent)';
  return (
    <section className="relative isolate flex items-center overflow-hidden bg-(--uira-bg) text-(--uira-text)">
      {src && failedSource !== src && <img src={src} alt="Foto" onError={() => setFailedSource(src)} className="absolute inset-0 -z-20 h-full w-full object-cover" />}
      <div aria-hidden="true" className="absolute inset-0 -z-10 bg-[linear-gradient(to_top,var(--uira-bg)_0%,transparent_55%),linear-gradient(to_right,var(--uira-bg)_0%,color-mix(in_srgb,var(--uira-bg)_74%,transparent)_42%,transparent_90%)]" />
      <div className="w-full px-4 pb-8 pt-[88px] sm:px-7">
        <h1 className="max-w-3xl text-4xl font-bold sm:text-5xl">{item.titulo}</h1>
        <div className="mt-4 flex max-w-2xl flex-wrap items-center gap-x-4 gap-y-2 text-sm text-(--uira-text-muted)">
          <ClassificacaoBadge classificacao={item.classificacaoIndicativa} />
          {year && <span className="font-bold">{year}</span>}
          {duracao && <span>{duracao}</span>}
          {diretor && <span className="min-w-0 wrap-anywhere">Direção de {diretor}</span>}
        </div>
        <p className="mt-4 max-w-md text-sm leading-relaxed text-(--uira-text)">{item.sinopse ? (item.sinopse.length > 250 ? `${item.sinopse.slice(0, 247)}…` : item.sinopse) : 'Sinopse indisponível.'}</p>
        <div className="mt-5 flex flex-wrap gap-2.5">
          <Link to={`/assistir/${item.id}`} className={`${actionClass} bg-(--uira-primary) text-(--uira-on-primary)`}>Ir para o Vídeo</Link>
          <Link to={{ search: `?obra=${item.id}` }} state={{ abertoPeloCatalogo: true }} className={`${actionClass} bg-(--uira-secondary) text-(--uira-on-secondary)`}>ⓘ Mais informações</Link>
          <FavoritoButton key={item.id} obra={item} size="form" variant="ghost" className="text-sm" />
        </div>
        {!!item.generos.length && <p className="mt-4 max-w-xl text-xs text-(--uira-text-muted)"><strong className="text-(--uira-accent)">Gêneros: </strong>{item.generos.join(', ')}</p>}
      </div>
    </section>
  );
}
