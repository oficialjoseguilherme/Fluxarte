import { useCallback, useId } from 'react'
import { useConsulta } from '../actions/useConsulta'
import { buscarVideoParaRevisao } from '../apis/adminApi'
import type { Obra } from '../types/catalog'
import { resolverPlayerEduplay } from '../utils/eduplay'
import Button from './button'
import ObraModal from './obraModal'
import PlayerEduplay from './playerEduplay'

export default function VideoRevisaoObra({ obra, token, fechar }: { obra: Obra; token: string; fechar: () => void }) {
  const tituloId = useId()
  const consultar = useCallback((signal: AbortSignal) => buscarVideoParaRevisao(token, obra.id, signal), [obra.id, token])
  const { dados, carregando, erro, repetir } = useConsulta(consultar)
  const embed = resolverPlayerEduplay(dados?.eduplayEmbedUrl ?? null)
    ?? resolverPlayerEduplay(dados?.playerExternoUrl ?? null)
  const videoNativo = dados?.playerType === 'NATIVE' && /^https?:\/\//i.test(dados.cdnStreamUrl ?? '')
    ? dados.cdnStreamUrl
    : null

  return <ObraModal aberto onFechar={fechar} tituloId={tituloId}>
    <div className="space-y-4 px-5 pb-6 pt-14 sm:px-8">
      <h2 id={tituloId} className="text-2xl font-bold">{obra.titulo}</h2>
      {carregando ? <p role="status">Carregando vídeo para revisão…</p>
        : erro ? <div className="space-y-3">
          <p role="alert">Não foi possível carregar o vídeo para revisão.</p>
          <Button size="form" onClick={repetir}>Tentar novamente</Button>
        </div>
        : embed ? <div className="aspect-video overflow-hidden rounded-lg">
          <PlayerEduplay src={embed} titulo={obra.titulo} />
        </div>
        : videoNativo ? <video aria-label={`Vídeo de ${obra.titulo}`} src={videoNativo} controls className="aspect-video w-full rounded-lg bg-black" />
        : <p role="status">Esta obra não tem vídeo principal disponível para revisão.</p>}
    </div>
  </ObraModal>
}
