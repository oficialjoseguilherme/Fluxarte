import { useEffect, useSyncExternalStore } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { entrar, entrarComoVisitante, resetarLogin } from '../actions/authActions'
import { authStore } from '../stores/authStore'
import Button from '../components/button'
import FormField from '../components/formField'
import AuthLayout from '../components/authLayout'
import { ehAdmin } from '../utils/perfilUsuario'

export default function LoginPage() {
    const navigate = useNavigate()
    const mensagem = useLocation().state?.mensagem
    const {enviando, erro, tokens} = useSyncExternalStore(
        authStore.subscribe,
        authStore.getSnapshot,
    )

    useEffect(() => {
        resetarLogin()

        return () => {
            resetarLogin()
        }
    },[])

    useEffect(() => {
        if (tokens) {
            navigate(ehAdmin(tokens.accessToken) ? '/admin' : '/catalogo', {
                replace: true,
                state: {
                    mensagem: 'Login realizado! Bem-vindo ao nosso catálogo.',
                },
            })
        }
    }, [tokens, navigate])

    function handleVisitante() {
        entrarComoVisitante()
        navigate('/catalogo', { replace: true })
    }

    function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        const dados = new FormData(event.currentTarget)
        void entrar({
            email: dados.get('email') as string,
            senha: dados.get('senha') as string,
        })
    }


    return (
        <AuthLayout width="login">
            <h1 className="text-3xl font-bold mb-4">Informe seus dados para <br /> entrar</h1>
            {typeof mensagem === 'string' && <p role="status" className="text-sm text-green-400">{mensagem}</p>}
            <p className="text-sm text-gray-400 mt-4">
                Ou crie uma conta.
            </p>
            <form onSubmit={handleSubmit} className="mt-6 flex flex-col gap-4" >
                <FormField wrapperClassName="mb-4" id="email" label="Email"
                           type="email"
                           name="email"
                           autoComplete="email"
                           required
                           placeholder="seu@email.com"
                />
                <FormField wrapperClassName="mb-4" id="password" label="Senha"
                           type="password"
                           name="senha"
                           autoComplete="current-password"
                           required
                           placeholder="Sua senha"
                />
                {erro && ( <p role="alert" className="mb-4 text-sm text-red-400"> {erro} </p> )}
                <Button type="submit" size="form" fullWidth disabled={enviando}>
                    {enviando ? 'Entrando…' : 'Entrar'}
                </Button>
            </form>
            <Button type="button" variant="secondary" size="form" fullWidth onClick={handleVisitante} className="mt-4">
                Entrar como visitante
            </Button>
            <p className="text-sm text-gray-400 mt-4">
                Não tem uma conta?{' '}
                <Link to="/register" className="text-(--uira-link) hover:underline">
                    Registre-se
                </Link>
            </p>
        </AuthLayout>
    );
}
