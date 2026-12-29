import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { deactivateMember, deleteMemberPhoto, type Member } from '../api/members'
import { useGoBack } from '../lib/useGoBack'

/** Botón "Dar de baja" con confirmación: es fácil tocarlo sin querer en el celular. */
export function DeactivateMember({ member }: { member: Member }) {
  const [isConfirming, setIsConfirming] = useState(false)
  const [deletePhoto, setDeletePhoto] = useState(true)
  const queryClient = useQueryClient()
  const goBack = useGoBack('/socios')

  const mutation = useMutation({
    mutationFn: async () => {
      // Primero la foto: si algo falla, el socio sigue en la lista y se puede reintentar.
      if (deletePhoto) await deleteMemberPhoto(member.id)
      await deactivateMember(member.id)
    },
    onSuccess: () => {
      queryClient.removeQueries({ queryKey: ['member-photo', member.id] })
      void queryClient.invalidateQueries({ queryKey: ['members', 'list'] })
      goBack()
    },
  })

  if (!isConfirming) {
    return (
      <button
        type="button"
        onClick={() => setIsConfirming(true)}
        className="min-h-12 w-full rounded-xl border border-neutral-600 font-medium text-neutral-300"
      >
        Dar de baja
      </button>
    )
  }

  return (
    <section aria-label="Confirmar baja" className="rounded-2xl bg-white p-5 text-neutral-900">
      <p className="font-bold">
        ¿Dar de baja a {member.firstName} {member.lastName}?
      </p>
      <p className="mt-1 text-neutral-600">
        Deja de aparecer en la lista, pero sus pagos se conservan.{' '}
        {member.dni
          ? 'Si vuelve, registralo con el mismo DNI y vas a poder reactivarlo.'
          : 'No tiene DNI cargado: si vuelve, no vas a poder reactivarlo. Conviene cargárselo antes.'}
      </p>
      {member.hasPhoto && (
        <label className="mt-3 flex min-h-11 items-center gap-3">
          <input
            type="checkbox"
            checked={deletePhoto}
            onChange={(event) => setDeletePhoto(event.target.checked)}
            className="size-6 shrink-0 accent-brand-orange"
          />
          Borrar también su foto
        </label>
      )}
      {member.hasPhoto && !deletePhoto && (
        <p role="status" className="mt-1 rounded-xl bg-amber-100 p-3 text-amber-900">
          El aviso que aceptan los socios promete borrarla al darse de baja.
        </p>
      )}
      {mutation.isError && (
        <p role="alert" className="mt-3 rounded-xl bg-red-100 p-3 text-red-800">
          {mutation.error.message}
        </p>
      )}
      <div className="mt-4 flex gap-3">
        {/* autoFocus: el navegador desplaza la página hasta acá, y Enter no da de baja por error. */}
        <button
          type="button"
          autoFocus
          onClick={() => setIsConfirming(false)}
          disabled={mutation.isPending}
          className="min-h-12 flex-1 rounded-xl border border-neutral-400 font-bold"
        >
          Cancelar
        </button>
        <button
          type="button"
          onClick={() => mutation.mutate()}
          disabled={mutation.isPending || mutation.isSuccess}
          className="min-h-12 flex-1 rounded-xl bg-status-expired font-bold text-white disabled:opacity-60"
        >
          {mutation.isPending ? 'Dando de baja…' : 'Sí, dar de baja'}
        </button>
      </div>
    </section>
  )
}
