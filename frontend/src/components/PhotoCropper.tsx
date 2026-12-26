import { useCallback, useRef, useState, type PointerEvent } from 'react'
import { createPortal } from 'react-dom'
import { initialCrop, MAX_ZOOM, moveCrop, renderCrop, zoomCrop, type Crop, type ImageSize } from '../lib/photoCrop'
import { BlobImage } from './BlobImage'
import { Button } from './Button'

type PhotoCropperProps = {
  file: Blob
  /** Recibe la foto ya recortada y comprimida. */
  onCrop: (photo: Blob) => void
  onCancel: () => void
  /** El archivo no es una imagen que el navegador pueda abrir. */
  onError: () => void
}

/** Ventana para encuadrar la cara: se arrastra la foto y se acerca con la barra. */
export function PhotoCropper({ file, onCrop, onCancel, onError }: PhotoCropperProps) {
  const imageRef = useRef<HTMLImageElement>(null)
  const [size, setSize] = useState<ImageSize>()
  const [crop, setCrop] = useState<Crop>()
  const [isProcessing, setIsProcessing] = useState(false)

  // showModal() bloquea lo que está detrás, y Escape o "atrás" en Android la cierran.
  const openDialog = useCallback((dialog: HTMLDialogElement | null) => dialog?.showModal(), [])

  function drag(event: PointerEvent<HTMLDivElement>) {
    if (!event.currentTarget.hasPointerCapture(event.pointerId) || !size) return
    const { movementX, movementY } = event
    const frame = event.currentTarget.clientWidth
    // La foto sigue al dedo: el recorte se mueve al revés.
    setCrop((current) => {
      if (!current) return current
      const scale = current.side / frame // píxeles de la imagen por cada píxel de pantalla
      return moveCrop(size, current, -movementX * scale, -movementY * scale)
    })
  }

  async function confirm() {
    if (!imageRef.current || !crop) return
    setIsProcessing(true)
    try {
      onCrop(await renderCrop(imageRef.current, crop))
    } catch {
      onError()
    }
  }

  // En un portal: así la ventana queda fuera del <form> del socio, y Enter no lo envía.
  return createPortal(
    <dialog
      ref={openDialog}
      onClose={onCancel}
      aria-label="Encuadrar la foto"
      className="m-auto w-full max-w-sm rounded-2xl bg-white p-5 text-neutral-900 backdrop:bg-black/80"
    >
      <h2 className="text-lg font-bold">Encuadrá la cara</h2>
      <p className="mb-3 text-neutral-600">Arrastrá la foto para moverla.</p>
      <div
        onPointerDown={(event) => event.currentTarget.setPointerCapture(event.pointerId)}
        onPointerMove={drag}
        className="relative aspect-square w-full cursor-move touch-none overflow-hidden rounded-2xl bg-neutral-200 select-none"
      >
        <BlobImage
          blob={file}
          draggable={false}
          onLoad={({ currentTarget: image }) => {
            imageRef.current = image
            const loaded = { width: image.naturalWidth, height: image.naturalHeight }
            setSize(loaded)
            setCrop(initialCrop(loaded))
          }}
          onError={onError}
          className="absolute h-auto max-w-none"
          style={
            size && crop
              ? {
                  width: `${(size.width / crop.side) * 100}%`,
                  left: `${(-crop.x / crop.side) * 100}%`,
                  top: `${(-crop.y / crop.side) * 100}%`,
                }
              : { visibility: 'hidden' }
          }
        />
      </div>
      <label className="my-4 flex min-h-11 items-center gap-3 font-medium">
        Acercar
        <input
          type="range"
          min={1}
          max={MAX_ZOOM}
          step={0.05}
          defaultValue={1}
          disabled={!size}
          onChange={(event) => {
            const zoom = event.target.valueAsNumber
            if (size) setCrop((current) => current && zoomCrop(size, current, zoom))
          }}
          className="h-11 min-w-0 flex-1 accent-brand-orange"
        />
      </label>
      <div className="space-y-3">
        <Button onClick={() => void confirm()} disabled={!crop || isProcessing}>
          Usar esta foto
        </Button>
        <button
          type="button"
          onClick={onCancel}
          className="min-h-12 w-full rounded-xl border border-neutral-400 font-bold"
        >
          Cancelar
        </button>
      </div>
    </dialog>,
    document.body,
  )
}
