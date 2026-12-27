import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Navigate, useLocation, type Location } from 'react-router'
import { z } from 'zod'
import { login } from '../api/auth'
import { saveSession } from '../auth/session'
import { useSession } from '../auth/useSession'
import { Button } from '../components/Button'
import { TextField } from '../components/TextField'
import { DEMO_CREDENTIALS, isDemo } from '../lib/demo'

// Mismas reglas que LoginRequest en el backend.
const loginSchema = z.object({
  username: z
    .string()
    .trim()
    .min(1, 'El usuario es obligatorio')
    .max(50, 'El usuario no puede tener más de 50 caracteres'),
  password: z
    .string()
    .min(1, 'La contraseña es obligatoria')
    .max(72, 'La contraseña no puede tener más de 72 caracteres'),
})

export function LoginPage() {
  const { session, expired } = useSession()
  const location = useLocation()
  const [showPassword, setShowPassword] = useState(false)

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: { username: '', password: '' },
  })

  const loginMutation = useMutation({ mutationFn: login, onSuccess: saveSession })

  // Al guardar la sesión el componente se vuelve a dibujar y entra acá: va a donde quería ir.
  if (session) {
    const from = (location.state as { from?: Location } | null)?.from
    return <Navigate to={from ?? '/'} replace />
  }

  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col justify-center px-4 py-8">
      <h1 className="mb-8 text-center">
        <img src="/icons/logo.webp" alt="MEGA GYM" width={339} height={400} className="mx-auto h-52 w-auto" />
        <span className="mt-2 block text-neutral-400">Gestión de socios y cuotas</span>
      </h1>

      {isDemo() ? (
        <DemoEntry
          isPending={loginMutation.isPending}
          error={loginMutation.error}
          onEnter={() => loginMutation.mutate(DEMO_CREDENTIALS)}
        />
      ) : (
        <form
          noValidate
          onSubmit={handleSubmit((credentials) => loginMutation.mutate(credentials))}
          className="space-y-4 rounded-2xl bg-white p-5 text-neutral-900 shadow-lg"
        >
          {expired && !loginMutation.isError && (
            <p role="status" className="rounded-xl bg-amber-100 p-3 text-amber-900">
              Tu sesión venció. Iniciá sesión de nuevo.
            </p>
          )}
          {loginMutation.isError && (
            <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
              {loginMutation.error.message}
            </p>
          )}

          <TextField
            label="Usuario"
            autoComplete="username"
            autoCapitalize="none"
            spellCheck={false}
            error={errors.username?.message}
            {...register('username')}
          />
          <TextField
            label="Contraseña"
            type={showPassword ? 'text' : 'password'}
            autoComplete="current-password"
            error={errors.password?.message}
            {...register('password')}
          />
          <label className="flex min-h-11 items-center gap-3">
            <input
              type="checkbox"
              checked={showPassword}
              onChange={(event) => setShowPassword(event.target.checked)}
              className="size-5 accent-brand-orange"
            />
            Mostrar contraseña
          </label>

          <Button type="submit" disabled={loginMutation.isPending}>
            {loginMutation.isPending ? 'Ingresando…' : 'Ingresar'}
          </Button>
        </form>
      )}
    </main>
  )
}

type DemoEntryProps = {
  isPending: boolean
  error: Error | null
  onEnter: () => void
}

/** En la demo online se entra con un botón: no hay que pedirle usuario y contraseña a quien viene a mirar. */
function DemoEntry({ isPending, error, onEnter }: DemoEntryProps) {
  return (
    <section className="space-y-4 rounded-2xl bg-white p-5 text-neutral-900 shadow-lg">
      <h2 className="text-xl font-bold">Demo</h2>
      <p>
        Sistema para que el dueño de un gimnasio registre socios y pagos, vea quién debe y mande recordatorios
        por WhatsApp. Los 50 socios son inventados.
      </p>
      {error && (
        <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          {error.message}
        </p>
      )}
      <Button onClick={onEnter} disabled={isPending}>
        {isPending ? 'Preparando la demo…' : 'Entrar a la demo'}
      </Button>
      <p className="text-sm text-neutral-600">
        La primera vez puede tardar un par de minutos: el servidor se apaga cuando nadie lo usa.
      </p>
    </section>
  )
}
