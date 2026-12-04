import type { Obra } from '../types/catalog'
import Button from './button'
import ObraImagem from './obraImagem'
import FavoritoButton from './favoritoButton'
import { urlHttps } from '../utils/urlHttps'

export default function ObraModalHero({ obra, tituloId }: { obra: Obra; tituloId: string }) {
  const externo = urlHttps(obra.cinemateca?.videos.find(video => video.tipo === 'PRINCIPAL')?.url)
  return <div className="relative aspect-video min-h-[280px] w-full">
    <ObraImagem src={obra.bannerUrl ?? obra.posterUrl} alt="" eager className="absolute inset-0 h-full w-full object-cover" />
    <div className="absolute inset-0 bg-[linear-gradient(to_top,var(--uira-surface)_0%,transparent_60%)]" />
    <div className="absolute inset-x-0 bottom-0 px-6 pb-6 sm:px-12 sm:pb-10">
      <h2 id={tituloId} className="max-w-[80%] text-3xl font-bold sm:text-5xl">{obra.titulo}</h2>
      <div className="mt-5 flex flex-wrap gap-3">
        {obra.exibivel
          ? externo
            ? <Button href={externo} size="featured">Assistir</Button>
            : <Button to={`/assistir/${obra.id}`} size="featured">Assistir</Button>
          : <p className="self-center text-sm text-neutral-200">Indisponível no momento</p>}
        <FavoritoButton key={obra.id} obra={obra} size="featured" />
      </div>
    </div>
  </div>
}
