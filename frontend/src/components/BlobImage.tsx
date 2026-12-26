import { useCallback, type ComponentProps } from 'react'

type BlobImageProps = Omit<ComponentProps<'img'>, 'src' | 'ref'> & { blob: Blob }

/** Muestra una imagen que está en memoria, con una URL temporal que se libera al dejar de usarla. */
export function BlobImage({ blob, alt = '', ...props }: BlobImageProps) {
  const showBlob = useCallback(
    (image: HTMLImageElement) => {
      const url = URL.createObjectURL(blob)
      image.src = url
      return () => URL.revokeObjectURL(url)
    },
    [blob],
  )
  return <img ref={showBlob} alt={alt} {...props} />
}
