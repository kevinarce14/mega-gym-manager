import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { fetchPhotoNotice } from '../api/consents'
import { ErrorMessage } from './ErrorMessage'
import { NoticeText } from './NoticeText'

/** "Ver el aviso": el mismo texto que lee el socio, por si pregunta. Se pide recién al abrirlo. */
export function ViewNotice() {
  const [isOpen, setIsOpen] = useState(false)
  const { data, error, refetch } = useQuery({
    queryKey: ['photo-notice'],
    queryFn: ({ signal }) => fetchPhotoNotice(signal),
    enabled: isOpen,
  })

  return (
    <details onToggle={(event) => setIsOpen(event.currentTarget.open)}>
      <summary className="min-h-11 cursor-pointer py-2 font-bold">Ver el aviso que acepta el socio</summary>
      {data && <NoticeText text={data.text} />}
      {error && <ErrorMessage error={error} onRetry={() => void refetch()} />}
      {!data && !error && <p className="text-neutral-600">Cargando…</p>}
    </details>
  )
}
