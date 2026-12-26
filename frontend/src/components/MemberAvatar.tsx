import { useQuery } from '@tanstack/react-query'
import { useCallback, useState } from 'react'
import { fetchMemberPhoto, type MemberSummary } from '../api/members'

type MemberAvatarProps = {
  member: Pick<MemberSummary, 'id' | 'firstName' | 'lastName' | 'hasPhoto'>
  className?: string
}

/**
 * Foto del socio. Si no tiene, o mientras carga, se ven sus iniciales.
 * Es decorativa para los lectores de pantalla: el nombre siempre está escrito al lado.
 */
export function MemberAvatar({ member, className = 'size-20 text-2xl' }: MemberAvatarProps) {
  return (
    <span
      aria-hidden
      className={`relative flex shrink-0 items-center justify-center overflow-hidden rounded-2xl bg-brand-black font-bold text-brand-orange ${className}`}
    >
      {member.firstName.charAt(0)}
      {member.lastName.charAt(0)}
      {member.hasPhoto && <MemberPhoto memberId={member.id} />}
    </span>
  )
}

/** Tapa las iniciales con la foto. La pide recién cuando está por verse: la lista puede tener más de 200. */
function MemberPhoto({ memberId }: { memberId: number }) {
  const [isNear, setIsNear] = useState(false)
  const { data: photo } = useQuery({
    // No empieza con "members": así, registrar un pago no vuelve a descargar todas las fotos.
    queryKey: ['member-photo', memberId],
    queryFn: ({ signal }) => fetchMemberPhoto(memberId, signal),
    enabled: isNear,
    staleTime: Infinity, // solo cambia al cargar otra
  })

  const watchPosition = useCallback((element: HTMLSpanElement) => {
    const observer = new IntersectionObserver(
      (entries) => {
        if (!entries.some((entry) => entry.isIntersecting)) return
        setIsNear(true)
        observer.disconnect()
      },
      { rootMargin: '300px' }, // un poco antes de que aparezca
    )
    observer.observe(element)
    return () => observer.disconnect()
  }, [])

  return (
    <span ref={watchPosition} className="absolute inset-0">
      {photo && <BlobImage blob={photo} />}
    </span>
  )
}

/** Muestra una imagen que está en memoria, con una URL temporal que se libera al dejar de usarla. */
function BlobImage({ blob }: { blob: Blob }) {
  const showBlob = useCallback(
    (image: HTMLImageElement) => {
      const url = URL.createObjectURL(blob)
      image.src = url
      return () => URL.revokeObjectURL(url)
    },
    [blob],
  )
  return <img ref={showBlob} alt="" className="size-full object-cover" />
}
