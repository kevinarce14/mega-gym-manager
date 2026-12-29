import { useState } from 'react'
import type { PhotoConsentInput } from '../api/consents'
import type { Member } from '../api/members'
import { isMinor } from '../lib/photoConsent'
import { Button } from './Button'
import { ConsentQr } from './ConsentQr'
import { PaperConsentForm } from './PaperConsentForm'
import { ViewNotice } from './ViewNotice'

export type AskStep = 'choose' | 'qr' | 'paper'

type AskPhotoConsentProps = {
  member: Member
  step: AskStep
  onStepChange: (step: AskStep) => void
  isSaving: boolean
  onSave: (input: PhotoConsentInput) => void
}

const optionClass = 'min-h-12 w-full rounded-xl border-2 border-brand-black px-4 font-bold disabled:opacity-60'

/** Pedir permiso para la foto: con el QR, con la hoja firmada, o anotar que no quiso. */
export function AskPhotoConsent({ member, step, onStepChange, isSaving, onSave }: AskPhotoConsentProps) {
  const minorByBirthDate = isMinor(member.birthDate)
  const [markedAsMinor, setMarkedAsMinor] = useState(false)
  const minor = minorByBirthDate || markedAsMinor
  const choose = () => onStepChange('choose')

  if (step === 'qr') return <ConsentQr member={member} minor={minor} onCancel={choose} />
  if (step === 'paper') {
    return <PaperConsentForm minor={minor} isSaving={isSaving} onSave={onSave} onCancel={choose} />
  }
  return (
    <div className="space-y-3">
      <p>Antes de sacarle la foto, tiene que dar su permiso.</p>
      {minorByBirthDate ? (
        <p className="font-semibold">Es menor de edad: tiene que aceptar un adulto responsable.</p>
      ) : (
        <label className="flex min-h-11 items-center gap-3">
          <input
            type="checkbox"
            checked={markedAsMinor}
            onChange={(event) => setMarkedAsMinor(event.target.checked)}
            className="size-6 shrink-0 accent-brand-orange"
          />
          Es menor de edad (acepta un adulto)
        </label>
      )}
      <Button onClick={() => onStepChange('qr')} disabled={isSaving}>
        Mostrar el código QR
      </Button>
      <button type="button" onClick={() => onStepChange('paper')} disabled={isSaving} className={optionClass}>
        {minor ? 'El adulto firmó la hoja' : 'El socio firmó la hoja'}
      </button>
      {member.photoConsent?.accepted !== false && (
        <button type="button" onClick={() => onSave({ accepted: false })} disabled={isSaving} className={optionClass}>
          El socio no quiso foto
        </button>
      )}
      {member.hasPhoto && (
        <p className="text-sm text-neutral-600">Si no quiere foto, la que está cargada se borra.</p>
      )}
      <ViewNotice />
    </div>
  )
}
