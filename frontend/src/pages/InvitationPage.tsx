import { useMutation, useQuery } from '@tanstack/react-query'
import { Link, useLocation } from 'react-router'
import { ApiError } from '../api/client'
import { acceptInvitation, fetchInvitation } from '../api/employees'
import { ErrorMessage } from '../components/ErrorMessage'
import { FormStatus } from '../components/FormStatus'
import { GoogleSignInButton } from '../components/GoogleSignInButton'
import { GuestMessage, GuestPage } from '../components/GuestPage'
import { googleClientId } from '../lib/googleSignIn'

/** Lo que abre un empleado nuevo con el QR, en su teléfono: elige su cuenta de Google y espera la aprobación. */
export function InvitationPage() {
  const token = useLocation().hash.slice(1)
  const query = useQuery({
    queryKey: ['invitation', token],
    queryFn: ({ signal }) => fetchInvitation(token, signal),
    enabled: token !== '',
    staleTime: Infinity, // después de aceptar el código ya no sirve: no hay que volver a pedirlo
  })
  const isInvalid = !token || (query.error instanceof ApiError && query.error.status === 404)

  return (
    <GuestPage>
      {isInvalid ? (
        <GuestMessage title="Esta invitación ya no sirve">
          Venció o ya se usó. Pedile otra al dueño del gimnasio.
        </GuestMessage>
      ) : query.isError ? (
        <ErrorMessage error={query.error} onRetry={() => void query.refetch()} />
      ) : query.data ? (
        <AcceptInvitation key={token} token={token} name={query.data.employeeName} />
      ) : (
        <p className="text-neutral-400">Cargando…</p>
      )}
    </GuestPage>
  )
}

function AcceptInvitation({ token, name }: { token: string; name: string }) {
  const mutation = useMutation({ mutationFn: (credential: string) => acceptInvitation(token, credential) })

  if (mutation.isSuccess) {
    return (
      <>
        <GuestMessage title="¡Listo! Falta que te aprueben">
          Avisale al dueño del gimnasio. Cuando te apruebe, entrá con tu cuenta{' '}
          <strong className="break-words">{mutation.data.email}</strong>.
        </GuestMessage>
        <Link
          to="/login"
          className="mt-4 flex min-h-14 items-center justify-center rounded-xl bg-brand-orange px-4 text-lg font-bold text-brand-black"
        >
          Ir a iniciar sesión
        </Link>
      </>
    )
  }

  return (
    <section className="space-y-4 rounded-2xl bg-white p-5 text-neutral-900">
      <h1 className="text-2xl font-bold">Hola, {name}</h1>
      <p>Te invitaron a usar el sistema de MEGA GYM. Elegí la cuenta de Google con la que vas a entrar siempre.</p>
      <FormStatus error={mutation.error?.message} />
      {mutation.isPending && <p role="status">Registrando tu cuenta…</p>}
      {googleClientId() ? (
        <GoogleSignInButton
          onCredential={(credential) => mutation.mutate(credential)}
          failedMessage="No se pudo cargar el inicio con Google. Revisá tu conexión y volvé a abrir la invitación."
        />
      ) : (
        <p>El inicio con Google no está configurado. Avisale al dueño del gimnasio.</p>
      )}
    </section>
  )
}
