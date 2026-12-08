import { useEffect, useSyncExternalStore } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { cadastrar, resetarCadastro } from '../actions/authActions'
import { cadastroStore } from '../stores/cadastroStore'
import Button from '../components/button'
import FormField from '../components/formField'
import AuthLayout from '../components/authLayout'

const perfis = [
  { valor: 'ESPECTADOR', rotulo: 'Espectador' },
  { valor: 'PRODUTOR', rotulo: 'Produtor' },
] as const
export default function CadastroPage() {
  const navigate = useNavigate()
  const {enviando, sucesso, erro} = useSyncExternalStore(
    cadastroStore.subscribe,
    cadastroStore.getSnapshot,
  )

  useEffect(() => {
      resetarCadastro()

      return () => {
        resetarCadastro()
      }
  },[])

  useEffect(() => {
  if (sucesso) {
    navigate('/login', {
      replace: true,
      state: {
        mensagem: 'Cadastro realizado! Entre com sua conta.',
      },
    })
  }
}, [sucesso, navigate])

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const dados = new FormData(event.currentTarget)
    void cadastrar({
      nome: dados.get('nome') as string,
      email: dados.get('email') as string,
      senha: dados.get('senha') as string,
      dataNascimento: dados.get('dataNascimento') as string,
      tipoUsuario: dados.get('tipoUsuario') === 'PRODUTOR' ? 'PRODUTOR' : 'ESPECTADOR',
    })
  }
  return (
    <AuthLayout width="cadastro">
          <h1 className="text-3xl font-bold mb-4">Crie sua conta</h1>
          <form onSubmit={handleSubmit} 
                className="mt-6 flex flex-col gap-4" >
            <FormField id="name" label="Nome"
                type="text"
                name="nome"
                required
                maxLength={225}
                autoComplete="name"
                placeholder="Seu nome"
               />
            <FormField id="email" label="Email"
                type="email"
                name="email"
                required
                maxLength={225}
                autoComplete="email"
                placeholder="seu@email.com"
               />
            <div>
              <FormField id="password" label="Senha"
                type="password"
                name="senha"
                required
                minLength={8}
                maxLength={72}
                autoComplete="new-password"
                placeholder="Mínimo 8 caracteres"
               />
              <FormField id="birthday" label="Data de Nascimento" labelClassName="mt-4"
                  type="date"
                  name="dataNascimento"
                  required
                  placeholder="Enter your birthday"
                 />
            </div>
            <fieldset>
              <legend className="mb-1 text-sm font-medium text-(--uira-label)">Tipo de perfil</legend>
              <div className="grid grid-cols-2 gap-2">
                {perfis.map(({ valor, rotulo }) => (
                  <label key={valor} className="flex cursor-pointer items-center gap-2 rounded-md border border-(--uira-input-border) bg-(--uira-input) px-3 py-2 text-sm has-checked:border-(--uira-accent)">
                    <input type="radio" name="tipoUsuario" value={valor}
                      defaultChecked={valor === 'ESPECTADOR'} required className="accent-(--uira-accent)" />
                    {rotulo}
                  </label>
                ))}
              </div>
              <p className="mt-1.5 text-xs text-gray-400">
                Perfis de produtor passam por aprovação administrativa; enquanto aguardam, o acesso funciona como espectador.
              </p>
            </fieldset>
            {erro && <p role="alert" className="text-red-500 text-sm mt-2">{erro}</p>}
            <Button type="submit" size="form" fullWidth disabled={enviando}>
              {enviando ? 'Cadastrando…' : 'Cadastrar'}
            </Button>
          </form>
          <p className="text-sm text-gray-400 mt-4">
            Já tem uma conta?{' '}
            <Link to="/login" className="text-(--uira-link) hover:underline">
              Faça login
            </Link>
          </p>
        </AuthLayout>
  );
}
