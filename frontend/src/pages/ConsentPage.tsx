import { useMutation, useQuery } from '@tanstack/react-query'
import { useState, type FormEvent, type ReactNode } from 'react'
import { useLocation } from 'react-router'
import { ApiError } from '../api/client'
import { answerConsent, fetchConsentPage, type ConsentPage as ConsentPageData } from '../api/consents'
import { Button } from '../components/Button'
import { ErrorMessage } from '../components/ErrorMessage'
import { Logo } from '../components/Logo'
import { NoticeText } from '../components/NoticeText'
import { TextField } from '../components/TextField'

/** Lo que abre el socio con el QR, en su teléfono y sin login: lee el aviso y decide sobre su foto. */
export function ConsentPage() {
  const token = useLocation().hash.slice(1)
  const pageQuery = useQuery({
    queryKey: ['consent-page', token],
    queryFn: ({ signal }) => fetchConsentPage(token, signal),
    enabled: token !== '',
    staleTime: Infinity, // después de responder el código ya no sirve: no hay que volver a pedirlo
  })
  const isInvalid = !token || (pageQuery.error instanceof ApiError && pageQuery.error.status === 404)

  return (
    <div className="min-h-dvh">
      <header className="border-b-4 border-brand-orange bg-brand-black px-4 py-3">
        <Logo className="text-2xl" />
      </header>
      <main className="mx-auto max-w-md px-4 py-6">
        {isInvalid ? (
          <Message title="Este código ya no sirve">Venció o ya se usó. Pedí otro en el mostrador.</Message>
        ) : pageQuery.isError ? (
          <ErrorMessage error={pageQuery.error} onRetry={() => void pageQuery.refetch()} />
        ) : pageQuery.data ? (
          <ConsentForm key={token} token={token} page={pageQuery.data} />
        ) : (
          <p className="text-neutral-400">Cargando…</p>
        )}
      </main>
    </div>
  )
}

function ConsentForm({ token, page }: { token: string; page: ConsentPageData }) {
  const { firstName, minor, noticeVersion } = page
  const [hasAgreed, setHasAgreed] = useState(false)
  const [isDeclining, setIsDeclining] = useState(false)
  const [guardianName, setGuardianName] = useState('')
  const [dni, setDni] = useState('')
  const mutation = useMutation({
    mutationFn: (accepted: boolean) =>
      answerConsent(
        token,
        accepted
          ? { accepted, noticeVersion, dni, guardianName: minor ? guardianName : undefined }
          : { accepted, noticeVersion },
      ),
  })

  if (mutation.isSuccess) {
    return mutation.variables ? (
      <Message title="¡Listo, gracias!">
        La foto te la sacamos nosotros en el gimnasio. No tenés que hacer nada más: ya podés cerrar esta página.
      </Message>
    ) : (
      <Message title="Listo">No vamos a guardar ninguna foto. Ya podés cerrar esta página.</Message>
    )
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    mutation.mutate(true)
  }

  return (
    <form onSubmit={submit} className="space-y-4 rounded-2xl bg-white p-5 text-neutral-900">
      <h1 className="text-2xl font-bold">{minor ? `La foto de ${firstName}` : `Hola, ${firstName}`}</h1>
      {minor && (
        <p className="rounded-xl bg-amber-100 p-3 text-amber-900">
          {firstName} es menor de edad: tiene que responder su madre, su padre o su tutor. El aviso habla de la foto y
          los datos de {firstName}.
        </p>
      )}
      <NoticeText text={page.notice} />

      <label className="flex items-start gap-3 rounded-xl bg-neutral-100 p-3 font-medium">
        <input
          type="checkbox"
          required
          checked={hasAgreed}
          onChange={(event) => setHasAgreed(event.target.checked)}
          className="size-6 shrink-0 accent-brand-orange"
        />
        {minor
          ? `Soy la madre, el padre o el tutor de ${firstName}. Leí el aviso y acepto que guarden su foto.`
          : 'Leí el aviso y acepto que guarden mi foto.'}
      </label>
      {minor && (
        <TextField
          label="Tu nombre y apellido"
          required
          maxLength={160}
          autoComplete="name"
          value={guardianName}
          onChange={(event) => setGuardianName(event.target.value)}
        />
      )}
      <TextField
        label={minor ? 'Tu DNI (el del adulto)' : 'Tu DNI'}
        required
        maxLength={12}
        inputMode="numeric"
        autoComplete="off"
        value={dni}
        onChange={(event) => setDni(event.target.value)}
      />

      {mutation.isError && (
        <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          {mutation.error.message}
        </p>
      )}
      <Button type="submit" disabled={mutation.isPending}>
        Acepto
      </Button>
      {/* Se pregunta una sola vez, para evitar toques sin querer. Sin insistir: el permiso tiene que ser libre. */}
      {isDeclining ? (
        <section aria-label="Confirmar que no quiere foto" className="rounded-xl bg-neutral-100 p-4">
          <h2 className="text-lg font-bold">{minor ? `¿${firstName} sigue sin foto?` : '¿Seguís sin foto?'}</h2>
          <p className="mt-1">
            Es solo para {minor ? `reconocer a ${firstName} cuando viene` : 'reconocerte cuando venís'}. La ve únicamente
            el gimnasio y podés pedir que la borremos cuando quieras.
          </p>
          <div className="mt-4 flex gap-3">
            {/* autoFocus: el navegador desplaza la página hasta acá. */}
            <button
              type="button"
              autoFocus
              onClick={() => setIsDeclining(false)}
              disabled={mutation.isPending}
              className="min-h-12 flex-1 rounded-xl bg-brand-black font-bold text-white disabled:opacity-60"
            >
              Volver
            </button>
            <button
              type="button"
              onClick={() => mutation.mutate(false)}
              disabled={mutation.isPending}
              className="min-h-12 flex-1 rounded-xl border-2 border-brand-black font-bold disabled:opacity-60"
            >
              Sí, sin foto
            </button>
          </div>
        </section>
      ) : (
        <button
          type="button"
          onClick={() => setIsDeclining(true)}
          disabled={mutation.isPending}
          className="min-h-12 w-full font-medium underline disabled:opacity-60"
        >
          Prefiero que no
        </button>
      )}
    </form>
  )
}

function Message({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section role="status" className="rounded-2xl bg-white p-6 text-center text-neutral-900">
      <h1 className="text-2xl font-bold">{title}</h1>
      <p className="mt-2 text-lg">{children}</p>
    </section>
  )
}
