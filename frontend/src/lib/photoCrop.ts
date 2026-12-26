// Recorte cuadrado de la foto. Todo se mide en píxeles de la imagen original, no de la pantalla:
// así el resultado no depende del tamaño con que se la muestra.

/** Lado de la foto que se guarda. Alcanza para reconocer una cara y pesa unos 50 KB. */
export const PHOTO_SIZE = 400
export const MAX_ZOOM = 4

export type ImageSize = { width: number; height: number }
/** Cuadrado elegido: su esquina superior izquierda y cuánto mide el lado. */
export type Crop = { x: number; y: number; side: number }

const clamp = (value: number, max: number) => Math.min(Math.max(value, 0), max)

/** El cuadrado más grande que entra, en el centro. */
export function initialCrop({ width, height }: ImageSize): Crop {
  const side = Math.min(width, height)
  return { x: (width - side) / 2, y: (height - side) / 2, side }
}

/** Mueve el cuadrado sin salirse de la imagen. */
export function moveCrop({ width, height }: ImageSize, crop: Crop, dx: number, dy: number): Crop {
  return {
    side: crop.side,
    x: clamp(crop.x + dx, width - crop.side),
    y: clamp(crop.y + dy, height - crop.side),
  }
}

/** Acerca o aleja manteniendo el mismo centro. zoom 1 = el cuadrado más grande posible. */
export function zoomCrop(size: ImageSize, crop: Crop, zoom: number): Crop {
  const side = Math.min(size.width, size.height) / zoom
  const offset = (crop.side - side) / 2
  return moveCrop(size, { x: crop.x, y: crop.y, side }, offset, offset)
}

/**
 * Dibuja el recorte en un canvas de 400×400 y lo exporta como JPEG. Como es una imagen nueva, no lleva
 * los datos ocultos de la original (EXIF), que pueden incluir la ubicación donde se sacó.
 */
export function renderCrop(image: HTMLImageElement, crop: Crop): Promise<Blob> {
  const canvas = document.createElement('canvas')
  canvas.width = canvas.height = PHOTO_SIZE
  const context = canvas.getContext('2d')
  if (!context) return Promise.reject(new Error('El navegador no permite procesar imágenes'))
  context.fillStyle = 'white' // JPEG no tiene transparencia: sin esto, el fondo de un PNG quedaría negro
  context.fillRect(0, 0, PHOTO_SIZE, PHOTO_SIZE)
  context.imageSmoothingQuality = 'high'
  context.drawImage(image, crop.x, crop.y, crop.side, crop.side, 0, 0, PHOTO_SIZE, PHOTO_SIZE)
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) => (blob ? resolve(blob) : reject(new Error('No se pudo exportar la imagen'))),
      'image/jpeg',
      0.85,
    )
  })
}
