import type { RegistroCinemateca } from '../utils/formularioCinemateca'

export interface EntradaRevisao {
  chave: string
  cadastradaEm: number
  obra: RegistroCinemateca
}

const prefixoUsuario = (usuarioId: string) => `uira:revisao:${usuarioId}:`

export function listarObrasEmRevisao(usuarioId: string): EntradaRevisao[] {
  const prefixo = prefixoUsuario(usuarioId)
  const entradas: EntradaRevisao[] = []
  for (const chave of Object.keys(localStorage)) {
    if (!chave.startsWith(prefixo)) continue
    try {
      const entrada: EntradaRevisao | null = JSON.parse(localStorage.getItem(chave) ?? 'null')
      if (entrada?.chave === chave && typeof entrada.cadastradaEm === 'number'
        && typeof entrada.obra?.titulo === 'string') entradas.push(entrada)
    } catch {
      continue
    }
  }
  return entradas.sort((a, b) => b.cadastradaEm - a.cadastradaEm)
}

export function adicionarObraEmRevisao(usuarioId: string, obra: RegistroCinemateca): EntradaRevisao {
  const codigo = crypto.getRandomValues(new Uint32Array(4)).join('-')
  const chave = prefixoUsuario(usuarioId) + codigo
  const entrada = { chave, cadastradaEm: Date.now(), obra }
  localStorage.setItem(chave, JSON.stringify(entrada))
  return entrada
}
