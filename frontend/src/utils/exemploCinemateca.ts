import type { RegistroCinemateca } from './formularioCinemateca'

export const exemploCinematecaId = 2510
export const exemploCinemateca = {
  "titulo": "Filme XYZ",
  "sinopse": "Teste",
  "tags": [
    "Teste"
  ],
  "ano": 2999,
  "classificacaoIndicativa": "LIVRE",
  "duracao": "",
  "uf": "Teste",
  "linkVideoFilme": "https://dados-guarnice.ufma.br/public/player?videoId=236180",
  "linkVideoDirecao": "https://eduplay.rnp.br/portal/video/embed/236180",
  "linkVideoTrailer": "https://eduplay.rnp.br/portal/video/embed/236180",
  "linkFormVotacao": null,
  "imagemFile": "img-62f82878c5c374bfaf0b88f85e5cf749-202504101091002.jpg",
  "direcao": "Teste",
  "roteiro": "Teste",
  "fotografia": "Teste",
  "edicao": "Teste",
  "arte": "Teste",
  "trilha": "Teste",
  "som": "Teste",
  "elenco": "Teste",
  "produtora": "Teste",
  "miniBioDiretor": "Teste",
  "statusPublicacao": "PUBLICO",
  "posicao": 2,
  "complementoFichaTecnica": "Teste",
  "inicioVotacao": null,
  "fimVotacao": null,
  "exibirEmCinemateca": true,
  "categorias": [
    {
      "titulo": "CATEGORIA BR A",
      "evento": {
        "ano": 2999,
        "statusPublicacao": "PRIVADO"
      },
      "statusPublicacao": "PUBLICO",
      "competitiva": false,
      "paralela": true,
      "descricao": "Descrição da categoria A",
      "tags": "BR A",
      "posicao": 1
    }
  ],
  "sessoes": [
    {
      "titulo": "sessao do primeiro dia",
      "evento": {
        "statusPublicacao": "PRIVADO"
      },
      "statusPublicacao": "PUBLICO",
      "inicio": "2026-08-20T00:00:00",
      "fim": "2026-08-20T23:59:00",
      "dentroHorarioExibicao": false
    }
  ],
  "generos": [],
  "duracaoSegundos": null
} satisfies RegistroCinemateca
