import { readFileSync } from 'node:fs'
import { parseArgs } from 'node:util'

const { values, positionals } = parseArgs({
  allowPositionals: true,
  options: {
    aplicar: { type: 'boolean' },
    'mapa-obras': { type: 'string' },
    'base-imagens': { type: 'string' },
  },
})
if (positionals.length !== 1) {
  throw new Error('Uso: node scripts/cinemateca-importar.mjs <json> [--mapa-obras <json>] [--base-imagens <url>] [--aplicar]')
}
const ler = caminho => JSON.parse(readFileSync(caminho, 'utf8').replace(/^\uFEFF/, ''))
const obras = ler(positionals[0])
const ids = new Set()
const ehId = id => Number.isSafeInteger(id) && id > 0
for (const obra of obras) {
  if (!ehId(obra.id) || ids.has(obra.id) || typeof obra.titulo !== 'string' || !obra.titulo.trim()
      || !Array.isArray(obra.generos) || !Array.isArray(obra.tags)
      || !Array.isArray(obra.categorias) || !Array.isArray(obra.sessoes)) {
    throw new Error('Obra inválida ou repetida: ' + obra.id)
  }
  ids.add(obra.id)
}
if (!ids.size) throw new Error('A Cinemateca está vazia.')
const mapa = values['mapa-obras'] ? ler(values['mapa-obras']) : {}
for (const [externo, interno] of Object.entries(mapa)) {
  if (!ids.has(Number(externo)) || (interno !== null && !ehId(interno))) {
    throw new Error('Correspondência inválida: ' + externo)
  }
}
const base = values['base-imagens'] ? new URL(values['base-imagens']) : null
if (base && (base.protocol !== 'https:' || !base.pathname.endsWith('/') || base.search || base.hash || base.username || base.password)) {
  throw new Error('Informe uma URL HTTPS de diretório para --base-imagens.')
}
const entrada = obras.map(registro => ({
  registro,
  poster: base && typeof registro.imagemFile === 'string' && registro.imagemFile.trim()
    ? new URL(encodeURIComponent(registro.imagemFile.trim()), base).href : null,
}))
const sqlJson = valor => "convert_from(decode('" + Buffer.from(JSON.stringify(valor)).toString('hex') + "','hex'),'UTF8')::jsonb"
const modelo = readFileSync(new URL('../db/importar-cinemateca.sql', import.meta.url), 'utf8')
process.stdout.write(modelo.replace('__ENTRADA__', () => sqlJson(entrada))
  .replace('__MAPA__', () => sqlJson(mapa))
  .replace('__APLICAR__', () => values.aplicar ? 'true' : 'false'))
