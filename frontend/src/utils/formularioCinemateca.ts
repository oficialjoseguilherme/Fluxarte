export const formatoDuracao = /^([0-9]+)min([0-5]?[0-9])seg$/
export const modeloLinkVideo = 'https://eduplay.rnp.br/portal/video/embed/videoId'

export function montarRegistroCinemateca(dados: FormData, categorias: number[], sessoes: number[]) {
  const texto = (campo: string) => String(dados.get(campo) ?? '').trim()
  const numero = (campo: string) => Number(texto(campo))
  const opcional = (campo: string) => texto(campo) || null
  const linkVideo = (campo: string) => {
    const valor = opcional(campo)
    return valor === modeloLinkVideo ? null : valor
  }
  const duracao = texto('duracao')
  const partesDuracao = formatoDuracao.exec(duracao)
  const tags = (campo: string) => texto(campo).split(',').map(tag => tag.trim()).filter(Boolean)
  const marcado = (campo: string) => dados.has(campo)
  const horario = (campo: string) => {
    const valor = opcional(campo)
    return valor?.length === 16 ? `${valor}:00` : valor
  }
  const evento = (prefixo: string) => ({
    statusPublicacao: texto(`${prefixo}.evento.statusPublicacao`),
  })

  return {
    titulo: texto('titulo'),
    sinopse: texto('sinopse'),
    tags: tags('tags'),
    ano: numero('ano'),
    classificacaoIndicativa: texto('classificacaoIndicativa'),
    duracao,
    uf: texto('uf').toUpperCase(),
    linkVideoFilme: linkVideo('linkVideoFilme'),
    linkVideoDirecao: linkVideo('linkVideoDirecao'),
    linkVideoTrailer: linkVideo('linkVideoTrailer'),
    linkFormVotacao: opcional('linkFormVotacao'),
    imagemFile: texto('imagemFile'),
    direcao: texto('direcao'),
    roteiro: texto('roteiro'),
    fotografia: texto('fotografia'),
    edicao: texto('edicao'),
    arte: texto('arte'),
    trilha: texto('trilha'),
    som: texto('som'),
    elenco: texto('elenco'),
    produtora: texto('produtora'),
    miniBioDiretor: texto('miniBioDiretor'),
    statusPublicacao: texto('statusPublicacao'),
    posicao: numero('posicao'),
    complementoFichaTecnica: texto('complementoFichaTecnica'),
    inicioVotacao: horario('inicioVotacao'),
    fimVotacao: horario('fimVotacao'),
    exibirEmCinemateca: true,
    categorias: categorias.map(chave => {
      const prefixo = `categoria.${chave}`
      return {
        titulo: texto(`${prefixo}.titulo`),
        evento: { ...evento(prefixo), ano: numero(`${prefixo}.evento.ano`) },
        statusPublicacao: texto(`${prefixo}.statusPublicacao`),
        competitiva: marcado(`${prefixo}.competitiva`),
        paralela: marcado(`${prefixo}.paralela`),
        descricao: texto(`${prefixo}.descricao`),
        tags: tags(`${prefixo}.tags`).join(','),
        posicao: numero(`${prefixo}.posicao`),
      }
    }),
    sessoes: sessoes.map(chave => {
      const prefixo = `sessao.${chave}`
      return {
        titulo: texto(`${prefixo}.titulo`),
        evento: evento(prefixo),
        statusPublicacao: texto(`${prefixo}.statusPublicacao`),
        inicio: horario(`${prefixo}.inicio`),
        fim: horario(`${prefixo}.fim`),
        dentroHorarioExibicao: marcado(`${prefixo}.dentroHorarioExibicao`),
      }
    }),
    generos: dados.getAll('generos').map(String),
    duracaoSegundos: partesDuracao ? Number(partesDuracao[1]) * 60 + Number(partesDuracao[2]) : null,
  }
}

export type RegistroCinemateca = ReturnType<typeof montarRegistroCinemateca>
export type ValoresCinemateca = Record<string, string | number | boolean | string[] | null>

export function valoresIniciaisCinemateca(obra: RegistroCinemateca): ValoresCinemateca {
  const { categorias, sessoes, tags, ...campos } = obra
  const valores: ValoresCinemateca = { ...campos, tags: tags.join(',') }

  function incluirProgramacao(
    prefixo: string,
    { evento, ...item }: RegistroCinemateca['categorias'][number] | RegistroCinemateca['sessoes'][number],
  ) {
    for (const [nome, valor] of Object.entries(item)) valores[`${prefixo}.${nome}`] = valor
    for (const [nome, valor] of Object.entries(evento)) valores[`${prefixo}.evento.${nome}`] = valor
  }

  categorias.forEach((categoria, indice) => incluirProgramacao(`categoria.${indice}`, categoria))
  sessoes.forEach((sessao, indice) => incluirProgramacao(`sessao.${categorias.length + indice}`, sessao))
  return valores
}
