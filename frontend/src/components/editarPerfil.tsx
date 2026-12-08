import { useCallback, useState, type FormEvent, type ReactNode } from 'react'
import { useNavigate } from 'react-router'
import { sair } from '../actions/authActions'
import { useConsulta } from '../actions/useConsulta'
import { atualizarEmail, atualizarFotoPerfil, atualizarSenha, buscarDadosPerfil } from '../apis/perfilApi'
import Button from './button'
import FormField from './formField'
import FotoPerfil from './fotoPerfil'

function Formulario({ titulo, botao, children, salvar }: {
  titulo: string
  botao: string
  children: ReactNode
  salvar: (dados: FormData) => Promise<string>
}) {
  const [enviando, setEnviando] = useState(false)
  const [retorno, setRetorno] = useState<{ texto: string; erro: boolean } | null>(null)

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    if (enviando) return
    const formulario = evento.currentTarget
    const dados = new FormData(formulario)
    setEnviando(true)
    setRetorno(null)
    try {
      const texto = await salvar(dados)
      formulario.querySelectorAll<HTMLInputElement>('input[type=password], input[type=file]').forEach(input => { input.value = '' })
      setRetorno({ texto, erro: false })
    } catch (erro) {
      setRetorno({ texto: erro instanceof Error ? erro.message : 'Não foi possível salvar a alteração.', erro: true })
    } finally {
      setEnviando(false)
    }
  }

  return <form onSubmit={enviar} className="rounded-lg border border-(--uira-ghost-border) bg-(--uira-surface) p-4">
    <h2 className="mb-4 text-lg font-semibold">{titulo}</h2>
    <fieldset disabled={enviando} className="space-y-3">
      {children}
      <Button type="submit" size="form">{enviando ? 'Salvando…' : botao}</Button>
    </fieldset>
    {retorno && <p role={retorno.erro ? 'alert' : 'status'} className={`mt-3 text-sm ${retorno.erro ? 'text-red-300' : 'text-green-400'}`}>{retorno.texto}</p>}
  </form>
}

export default function EditarPerfil({ accessToken }: { accessToken: string }) {
  const navegar = useNavigate()
  const consultar = useCallback((signal: AbortSignal) => buscarDadosPerfil(accessToken, signal), [accessToken])
  const { dados, carregando, erro, repetir } = useConsulta(consultar)

  return <section aria-labelledby="titulo-editar-perfil" className="mb-10">
    <h1 id="titulo-editar-perfil" className="mb-5 text-3xl font-bold">Editar perfil</h1>
    <div className="grid gap-4 sm:grid-cols-2">
      <div className="sm:col-span-2">
        <Formulario titulo="Foto de perfil" botao="Salvar foto" salvar={async dados => {
          const foto = dados.get('foto')
          if (!(foto instanceof File) || !foto.size) throw new Error('Selecione um arquivo de imagem.')
          if (foto.size > 1024 * 1024) throw new Error('Envie uma imagem de até 1 MB.')
          await atualizarFotoPerfil(foto, accessToken)
          return 'Foto de perfil atualizada.'
        }}>
          <div className="flex flex-wrap items-center gap-4">
            <FotoPerfil accessToken={accessToken} alt="Foto de perfil atual" className="size-16 shrink-0 rounded-full object-cover" />
            <div className="min-w-0 flex-1">
              <FormField id="perfil-foto" label="Nova foto de perfil" name="foto" type="file" accept="image/png,image/jpeg" aria-describedby="perfil-foto-requisitos" required />
              <p id="perfil-foto-requisitos" className="mt-1 text-xs text-(--uira-text-muted)">PNG ou JPEG, até 1 MB.</p>
            </div>
          </div>
        </Formulario>
      </div>
      {carregando && <p role="status">Carregando e-mail da conta…</p>}
      {erro && <div>
        <p role="alert" className="mb-3 text-sm text-red-300">Não foi possível carregar o e-mail da conta.</p>
        <Button type="button" onClick={repetir}>Tentar novamente</Button>
      </div>}
      {dados && <Formulario titulo="E-mail" botao="Salvar e-mail" salvar={async dadosFormulario => {
        const { email } = await atualizarEmail(String(dadosFormulario.get('email')), String(dadosFormulario.get('senhaAtual')), accessToken)
        return `E-mail atualizado para ${email}.`
      }}>
        <FormField id="perfil-email" label="E-mail" name="email" type="email" autoComplete="email" defaultValue={dados.email} maxLength={225} required />
        <FormField id="perfil-email-senha" label="Senha atual" name="senhaAtual" type="password" autoComplete="current-password" required />
      </Formulario>}
      <Formulario titulo="Senha" botao="Salvar senha" salvar={async dadosFormulario => {
        const senhaAtual = String(dadosFormulario.get('senhaAtual'))
        const novaSenha = String(dadosFormulario.get('novaSenha'))
        if (novaSenha !== dadosFormulario.get('confirmarSenha')) throw new Error('As novas senhas devem ser iguais.')
        if (new TextEncoder().encode(novaSenha).length > 72) throw new Error('A nova senha deve ter no máximo 72 bytes.')
        await atualizarSenha(senhaAtual, novaSenha, accessToken)
        try {
          await sair()
        } catch {
          return 'Senha atualizada. Use o botão Sair e entre novamente com a nova senha.'
        }
        void navegar('/login', { replace: true, state: { mensagem: 'Senha atualizada. Entre com a nova senha.' } })
        return 'Senha atualizada.'
      }}>
        <FormField id="perfil-senha-atual" label="Senha atual" name="senhaAtual" type="password" autoComplete="current-password" required />
        <FormField id="perfil-nova-senha" label="Nova senha" name="novaSenha" type="password" autoComplete="new-password" minLength={8} maxLength={72} required />
        <FormField id="perfil-confirmar-senha" label="Confirme a nova senha" name="confirmarSenha" type="password" autoComplete="new-password" minLength={8} maxLength={72} required />
      </Formulario>
    </div>
  </section>
}
