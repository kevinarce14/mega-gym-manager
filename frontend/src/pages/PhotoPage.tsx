import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useLocation, useNavigate, useParams } from 'react-router'
import { registerPhotoConsent, type PhotoConsentInput } from '../api/consents'
import { deleteMemberPhoto, uploadMemberPhoto, type Member } from '../api/members'
import { AskPhotoConsent, type AskStep } from '../components/AskPhotoConsent'
import { BackLink } from '../components/BackLink'
import { Button } from '../components/Button'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberAvatar } from '../components/MemberAvatar'
import { PhotoCapture } from '../components/PhotoCapture'
import { isDemo } from '../lib/demo'
import { consentText } from '../lib/photoConsent'
import { useGoBack } from '../lib/useGoBack'
import { useMember } from '../lib/useMember'
import { useMemberCache } from '../lib/useMemberCache'

const POLL_EVERY = 3000

/**
 * Permiso y foto del socio. En el alta va entre los datos y el pago (state.toPayment); desde la ficha,
 * vuelve a ella al terminar.
 */
export function PhotoPage() {
  const { id = '' } = useParams()
  const [step, setStep] = useState<AskStep>('choose')
  // Mientras se muestra el QR se vuelve a pedir la ficha, para enterarse de lo que respondió.
  const memberQuery = useMember(id, step === 'qr' ? POLL_EVERY : undefined)
  const member = memberQuery.data

  // Llegó una decisión nueva (por el QR o por la hoja): deja de preguntar y vuelve al principio.
  const decision = member?.photoConsent?.createdAt
  const [lastDecision, setLastDecision] = useState(decision)
  if (decision !== lastDecision) {
    setLastDecision(decision)
    setStep('choose')
  }

  return (
    <>
      <BackLink to={`/socios/${id}`} />
      <h1 className="mb-4 text-2xl font-bold">Foto del socio</h1>
      {memberQuery.isPending && <p className="text-neutral-400">Cargando ficha…</p>}
      {/* Si ya se ve la ficha, una falla suelta mientras espera la respuesta no la tapa. */}
      {memberQuery.isError && !member && (
        <ErrorMessage error={memberQuery.error} onRetry={() => void memberQuery.refetch()} />
      )}
      {member && (
        // key: con una decisión nueva se descarta lo que estaba abierto.
        <PhotoSteps
          key={decision ?? 'sin-decision'}
          member={member}
          step={step}
          onStepChange={setStep}
        />
      )}
    </>
  )
}

type PhotoStepsProps = {
  member: Member
  step: AskStep
  onStepChange: (step: AskStep) => void
}

function PhotoSteps({ member, step, onStepChange }: PhotoStepsProps) {
  const navigate = useNavigate()
  const toPayment = Boolean((useLocation().state as { toPayment?: boolean } | null)?.toPayment)
  const goBack = useGoBack(`/socios/${member.id}`)
  const queryClient = useQueryClient()
  const refresh = useMemberCache()
  const [isAskingAgain, setIsAskingAgain] = useState(false)
  const [isWithdrawing, setIsWithdrawing] = useState(false)

  const consent = member.photoConsent
  const accepted = consent?.accepted === true

  function finish() {
    if (toPayment) void navigate(`/socios/${member.id}/pago`, { replace: true })
    else goBack()
  }

  const consentMutation = useMutation({
    mutationFn: (input: PhotoConsentInput) => registerPhotoConsent(member.id, input),
    onSuccess: (photoConsent) => {
      refresh({ ...member, photoConsent, hasPhoto: member.hasPhoto && photoConsent.accepted })
      if (!photoConsent.accepted) finish()
    },
  })

  /** Una imagen la carga o la reemplaza; null la borra. */
  const photoMutation = useMutation({
    mutationFn: (photo: Blob | null) =>
      photo ? uploadMemberPhoto(member.id, photo) : deleteMemberPhoto(member.id),
    onSuccess: (_, photo) => {
      if (photo) queryClient.setQueryData(['member-photo', member.id], photo)
      refresh({ ...member, hasPhoto: photo !== null })
      if (photo) finish()
    },
  })

  const isSaving = consentMutation.isPending || photoMutation.isPending
  const error = consentMutation.error ?? photoMutation.error
  const failedPhoto = photoMutation.isError ? photoMutation.variables : undefined

  return (
    <section className="space-y-4 rounded-2xl bg-white p-5 text-neutral-900">
      <div className="flex items-center gap-4">
        <MemberAvatar member={member} className="size-28 text-3xl" />
        <div className="min-w-0 flex-1">
          <p className="text-xl leading-tight font-bold break-words">
            {member.firstName} {member.lastName}
          </p>
          {consent && (
            <p role="status" className={accepted ? 'font-semibold text-green-800' : 'text-neutral-600'}>
              {accepted && '✓ '}
              {consentText(member)}
            </p>
          )}
        </div>
      </div>

      {member.hasPhoto && !consent && (
        <p className="rounded-xl bg-amber-100 p-3 text-amber-900">
          Tiene foto, pero <strong>falta registrar su permiso</strong>.
        </p>
      )}

      {error && (
        <div role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          <p>{error.message}</p>
          {failedPhoto && (
            <button
              type="button"
              onClick={() => photoMutation.mutate(failedPhoto)}
              className="min-h-11 font-bold underline"
            >
              Reintentar con la misma foto
            </button>
          )}
        </div>
      )}

      {accepted ? (
        <>
          {isDemo() ? (
            <p className="rounded-xl bg-neutral-100 p-3 text-neutral-700">En la demo no se pueden cargar fotos.</p>
          ) : (
            <PhotoCapture hasPhoto={member.hasPhoto} disabled={isSaving} onPhoto={(photo) => photoMutation.mutate(photo)} />
          )}
          {photoMutation.isPending && <p role="status">Guardando…</p>}
          {(isDemo() || member.hasPhoto || photoMutation.isError) && (
            <button type="button" onClick={finish} disabled={isSaving} className="min-h-12 w-full font-bold underline">
              {member.hasPhoto || isDemo() ? 'Continuar' : 'Seguir sin la foto'}
            </button>
          )}
          {member.hasPhoto && (
            <button
              type="button"
              onClick={() => photoMutation.mutate(null)}
              disabled={isSaving}
              className="min-h-11 w-full font-medium text-status-expired underline"
            >
              Quitar foto
            </button>
          )}
          {isWithdrawing ? (
            <div className="space-y-3 rounded-xl bg-neutral-100 p-3">
              <p>
                Queda anotado que ya no quiere foto{member.hasPhoto && ' y la foto se borra'}. Para volver a cargarla
                va a tener que aceptar otra vez.
              </p>
              <button
                type="button"
                onClick={() => consentMutation.mutate({ accepted: false })}
                disabled={isSaving}
                className="min-h-12 w-full rounded-xl bg-status-expired font-bold text-white disabled:opacity-60"
              >
                Sí, retiró su permiso
              </button>
              <button type="button" onClick={() => setIsWithdrawing(false)} className="min-h-11 w-full font-bold">
                Cancelar
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={() => setIsWithdrawing(true)}
              className="min-h-11 w-full text-neutral-600 underline"
            >
              El socio ya no quiere foto
            </button>
          )}
        </>
      ) : consent && !isAskingAgain ? (
        <>
          <Button onClick={finish}>Continuar</Button>
          <button
            type="button"
            onClick={() => setIsAskingAgain(true)}
            className="min-h-12 w-full font-medium underline"
          >
            Cambió de opinión
          </button>
        </>
      ) : (
        <AskPhotoConsent
          member={member}
          step={step}
          onStepChange={onStepChange}
          isSaving={isSaving}
          onSave={(input) => consentMutation.mutate(input)}
        />
      )}
    </section>
  )
}
