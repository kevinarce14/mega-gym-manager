import { useState } from 'react'
import type { Member } from '../api/members'
import { isDemo } from '../lib/demo'
import { BlobImage } from './BlobImage'
import { MemberAvatar } from './MemberAvatar'
import { PhotoCropper } from './PhotoCropper'

/** Qué hacer con la foto al guardar: una imagen = cargarla, null = borrarla, undefined = dejarla como está. */
export type PhotoChange = Blob | null | undefined

type PhotoFieldProps = {
  member?: Member
  consent: boolean
  onConsentChange: (consent: boolean) => void
  change: PhotoChange
  onChange: (change: PhotoChange) => void
}

/** Foto del socio en el formulario. Sin su consentimiento no se puede cargar, y si lo retira se borra. */
export function PhotoField({ member, consent, onConsentChange, change, onChange }: PhotoFieldProps) {
  const [file, setFile] = useState<File>()
  const [error, setError] = useState<string>()
  const savedMember = member?.hasPhoto ? member : undefined
  const hasPhoto = change instanceof Blob || (change === undefined && savedMember !== undefined)

  // La demo online la usa cualquiera: el backend tampoco acepta fotos (ver DemoRestrictions).
  if (isDemo()) {
    return <p className="rounded-xl bg-neutral-100 p-3 text-neutral-700">En la demo no se pueden cargar fotos.</p>
  }

  function choose(chosen?: File) {
    setError(undefined)
    setFile(chosen)
  }

  return (
    <fieldset className="space-y-3">
      <legend className="mb-1 font-medium">Foto (opcional)</legend>
      <label className="flex min-h-11 items-center gap-3">
        <input
          type="checkbox"
          checked={consent}
          onChange={(event) => onConsentChange(event.target.checked)}
          className="size-6 shrink-0 accent-brand-orange"
        />
        El socio aceptó que guardemos su foto
      </label>

      {!consent && savedMember && (
        <p role="status" className="rounded-xl bg-amber-100 p-3 text-amber-900">
          Sin su permiso no podemos conservarla: <strong>al guardar se borra la foto</strong>.
        </p>
      )}

      {consent && (
        <div className="flex items-center gap-4">
          {change instanceof Blob ? (
            <BlobImage blob={change} alt="Foto elegida" className="size-28 shrink-0 rounded-2xl object-cover" />
          ) : (
            hasPhoto && savedMember && <MemberAvatar member={savedMember} className="size-28 text-3xl" />
          )}
          <div className="min-w-0 flex-1 space-y-2">
            {/* capture abre directo la cámara del celular. En la computadora se ignora y elige un archivo. */}
            <FileButton label={hasPhoto ? 'Sacar otra foto' : 'Sacar foto'} capture="environment" onChoose={choose} />
            <FileButton label="Elegir de la galería" onChoose={choose} />
            {hasPhoto && (
              <button
                type="button"
                onClick={() => onChange(savedMember ? null : undefined)}
                className="min-h-11 w-full font-medium text-status-expired underline"
              >
                Quitar foto
              </button>
            )}
          </div>
        </div>
      )}
      {consent && change === null && (
        <p role="status" className="text-sm text-neutral-600">
          La foto se borra al guardar.
        </p>
      )}
      {error && (
        <p role="alert" className="text-sm text-status-expired">
          {error}
        </p>
      )}

      {file && (
        <PhotoCropper
          file={file}
          onCrop={(photo) => {
            onChange(photo)
            setFile(undefined)
          }}
          onCancel={() => setFile(undefined)}
          onError={() => {
            setFile(undefined)
            setError('No se pudo abrir esa imagen. Probá con otra foto.')
          }}
        />
      )}
    </fieldset>
  )
}

type FileButtonProps = {
  label: string
  capture?: 'environment'
  onChoose: (file?: File) => void
}

/** Campo de archivo con aspecto de botón. El campo real está oculto a la vista, pero recibe el foco. */
function FileButton({ label, capture, onChoose }: FileButtonProps) {
  return (
    <label className="flex min-h-12 cursor-pointer items-center justify-center rounded-xl border-2 border-brand-black px-2 text-center font-bold focus-within:ring-2 focus-within:ring-brand-orange">
      {label}
      <input
        type="file"
        accept="image/*"
        capture={capture}
        onChange={(event) => {
          onChoose(event.target.files?.[0])
          event.target.value = '' // para que elegir dos veces el mismo archivo también avise
        }}
        className="sr-only"
      />
    </label>
  )
}
