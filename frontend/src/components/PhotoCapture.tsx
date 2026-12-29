import { useState } from 'react'
import { PhotoCropper } from './PhotoCropper'

type PhotoCaptureProps = {
  hasPhoto: boolean
  disabled: boolean
  /** Recibe la foto ya recortada y comprimida. */
  onPhoto: (photo: Blob) => void
}

/** Sacar la foto con la cámara, o elegirla de la galería, y encuadrar la cara. */
export function PhotoCapture({ hasPhoto, disabled, onPhoto }: PhotoCaptureProps) {
  const [file, setFile] = useState<File>()
  const [error, setError] = useState<string>()

  function choose(chosen?: File) {
    setError(undefined)
    setFile(chosen)
  }

  return (
    <div className="space-y-3">
      {/* capture abre directo la cámara del celular. En la computadora se ignora y elige un archivo. */}
      <FileButton
        label={hasPhoto ? 'Sacar otra foto' : 'Sacar foto'}
        capture="environment"
        disabled={disabled}
        onChoose={choose}
        className="min-h-14 bg-brand-orange text-lg"
      />
      <FileButton
        label="Elegir de la galería"
        disabled={disabled}
        onChoose={choose}
        className="min-h-12 border-2 border-brand-black"
      />
      {error && (
        <p role="alert" className="text-status-expired">
          {error}
        </p>
      )}
      {file && (
        <PhotoCropper
          file={file}
          onCrop={(photo) => {
            setFile(undefined)
            onPhoto(photo)
          }}
          onCancel={() => setFile(undefined)}
          onError={() => {
            setFile(undefined)
            setError('No se pudo abrir esa imagen. Probá con otra foto.')
          }}
        />
      )}
    </div>
  )
}

type FileButtonProps = {
  label: string
  capture?: 'environment'
  disabled: boolean
  onChoose: (file?: File) => void
  className: string
}

/** Campo de archivo con aspecto de botón. El campo real está oculto a la vista, pero recibe el foco. */
function FileButton({ label, capture, disabled, onChoose, className }: FileButtonProps) {
  return (
    <label
      className={`flex cursor-pointer items-center justify-center rounded-xl px-2 text-center font-bold text-brand-black focus-within:ring-2 focus-within:ring-brand-orange has-disabled:opacity-60 ${className}`}
    >
      {label}
      <input
        type="file"
        accept="image/*"
        capture={capture}
        disabled={disabled}
        onChange={(event) => {
          onChoose(event.target.files?.[0])
          event.target.value = '' // para que elegir dos veces el mismo archivo también avise
        }}
        className="sr-only"
      />
    </label>
  )
}
