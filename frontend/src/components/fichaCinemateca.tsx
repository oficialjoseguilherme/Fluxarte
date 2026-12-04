import type { DadosCinemateca } from '../types/cinemateca'
import Button from './button'
import { urlHttps } from '../utils/urlHttps'

const creditos = {
  roteiro: 'Roteiro', fotografia: 'Fotografia', edicao: 'Edição', arte: 'Arte',
  trilha: 'Trilha', som: 'Som', elenco: 'Elenco', produtora: 'Produtora',
  miniBioDiretor: 'Minibiografia da direção', complementoFichaTecnica: 'Créditos complementares',
}

function horario(valor: string) {
  const [data, hora] = valor.split('T')
  return `${data.split('-').reverse().join('/')} às ${hora.slice(0, 5)}`
}

export default function FichaCinemateca({ dados }: { dados: DadosCinemateca }) {
  const ficha = Object.entries(creditos).flatMap(([campo, titulo]) => {
    const valor = dados.fichaTecnica[campo]
    return valor ? [{ titulo, valor }] : []
  })
  const extras = dados.videos.flatMap(video => {
    const href = urlHttps(video.url)
    return href && video.tipo !== 'PRINCIPAL' ? [{ href, tipo: video.tipo }] : []
  })
  const votacao = urlHttps(dados.linkVotacao)
  return <div className="space-y-6 px-6 pb-10 text-sm sm:px-12">
    {!!ficha.length && <section className="space-y-3 border-t border-white/15 pt-5">
      <h3 className="text-lg font-bold">Ficha técnica</h3>
      <dl className="grid gap-3 sm:grid-cols-2">
        {ficha.map(({ titulo, valor }) => <div key={titulo}>
          <dt className="text-neutral-400">{titulo}</dt>
          <dd className="whitespace-pre-line">{valor}</dd>
        </div>)}
      </dl>
    </section>}
    {!!dados.programacao.length && <section className="space-y-3 border-t border-white/15 pt-5">
      <h3 className="text-lg font-bold">Festival e sessões</h3>
      <ul className="space-y-4">
        {dados.programacao.map(item => <li key={`${item.tipo}-${item.idExterno}`}>
          <p className="font-semibold">{item.titulo}</p>
          <p className="text-neutral-400">
            {[item.evento, item.ano, item.competitiva && 'Competitiva', item.paralela && 'Paralela'].filter(Boolean).join(' · ')}
          </p>
          {item.descricao && <p className="mt-1 whitespace-pre-line">{item.descricao}</p>}
          {item.tags && <p className="text-neutral-400">{item.tags}</p>}
          {item.inicio && <p>Início {horario(item.inicio)}</p>}
          {item.fim && <p>Fim {horario(item.fim)}</p>}
          {item.dentroHorarioExibicao != null && <p className="text-neutral-400">
            {item.dentroHorarioExibicao ? 'Em horário de exibição' : 'Fora do horário de exibição'}
          </p>}
        </li>)}
      </ul>
    </section>}
    {!!extras.length && <section className="space-y-3 border-t border-white/15 pt-5">
      <h3 className="text-lg font-bold">Vídeos</h3>
      <div className="flex flex-wrap gap-2">
        {extras.map(({ href, tipo }) => <Button key={href} href={href} variant="secondary">
          {tipo === 'TRAILER' ? 'Ver trailer' : 'Ver vídeo da direção'}
        </Button>)}
      </div>
    </section>}
    {(votacao || dados.inicioVotacao || dados.fimVotacao) && <section className="space-y-2 border-t border-white/15 pt-5">
      <h3 className="text-lg font-bold">Votação</h3>
      {dados.inicioVotacao && <p>Início {horario(dados.inicioVotacao)}</p>}
      {dados.fimVotacao && <p>Fim {horario(dados.fimVotacao)}</p>}
      {votacao && <Button href={votacao} variant="secondary">Abrir votação</Button>}
    </section>}
    <details className="border-t border-white/15 pt-5">
      <summary className="cursor-pointer font-semibold">Dados do acervo</summary>
      <dl className="mt-3 grid gap-3 sm:grid-cols-2">
        <div><dt className="text-neutral-400">Origem</dt><dd>Guarnicê</dd></div>
        <div><dt className="text-neutral-400">ID de origem</dt><dd>{dados.idExterno}</dd></div>
        <div><dt className="text-neutral-400">Publicação na origem</dt><dd>{dados.statusPublicacao === 'PUBLICO' ? 'Pública' : 'Privada'}</dd></div>
        <div><dt className="text-neutral-400">Na Cinemateca</dt><dd>{dados.exibirEmCinemateca ? 'Sim' : 'Não'}</dd></div>
        {dados.posicao != null && <div><dt className="text-neutral-400">Posição no acervo</dt><dd>{dados.posicao}</dd></div>}
        {dados.imagemFile && <div><dt className="text-neutral-400">Arquivo de imagem</dt><dd className="break-all">{dados.imagemFile}</dd></div>}
      </dl>
    </details>
  </div>
}
