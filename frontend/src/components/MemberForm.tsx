import { zodResolver } from '@hookform/resolvers/zod'
import { useState, type ReactNode } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { ApiError } from '../api/client'
import type { Member, MemberInput } from '../api/members'
import { formatPhone, todayIso } from '../lib/format'
import type { MemberDraft } from '../lib/memberDraft'
import { Button } from './Button'
import { PhotoField, type PhotoChange } from './PhotoField'
import { TextAreaField, TextField } from './TextField'

// Mismas reglas que MemberRequest en el backend. El formato del teléfono lo valida solo el backend,
// que sabe convertir todas las formas de escribirlo.
const memberSchema = (dniRequired: boolean) => z.object({
  firstName: z.string().trim().min(1, 'El nombre es obligatorio').max(80, 'El nombre es demasiado largo'),
  lastName: z.string().trim().min(1, 'El apellido es obligatorio').max(80, 'El apellido es demasiado largo'),
  phone: z.string().trim().min(1, 'El teléfono es obligatorio').max(30, 'El teléfono es demasiado largo'),
  dni: z
    .string()
    .refine((value) => !dniRequired || value.trim() !== '', { message: 'El DNI es obligatorio', abort: true })
    .refine(
      (value) => /^(\d{7,8})?$/.test(value.replace(/[.\s-]/g, '')),
      'El DNI tiene que tener 7 u 8 números, sin letras',
    ),
  // Las fechas AAAA-MM-DD se pueden comparar como texto.
  birthDate: z
    .string()
    .refine((value) => value < todayIso(), 'La fecha de nacimiento tiene que ser anterior a hoy'),
  email: z.union([z.literal(''), z.email('El email no tiene un formato válido')]),
  joinedAt: z.string().refine((value) => value <= todayIso(), 'La fecha de alta no puede ser futura'),
  notes: z.string().max(1000, 'Las notas no pueden superar los 1000 caracteres'),
})

type MemberFormValues = z.infer<ReturnType<typeof memberSchema>>

const OPTIONAL_FIELDS = ['birthDate', 'email', 'joinedAt', 'notes'] as const

type MemberFormProps = {
  /** El socio a editar. Sin él, el formulario es de alta. */
  member?: Member
  /** Datos para empezar el alta con algo ya completado. */
  draft?: MemberDraft
  submitLabel: string
  /** Guarda los datos. Si falla, el formulario muestra el error y conserva lo escrito. */
  onSubmit: (input: MemberInput, photo: PhotoChange) => Promise<void>
  /** Contenido extra debajo del mensaje de error, por ejemplo un botón para resolverlo. */
  errorAction?: ReactNode
}

export function MemberForm({ member, draft, submitLabel, onSubmit, errorAction }: MemberFormProps) {
  // Los socios cargados antes de que fuera obligatorio pueden no tenerlo: no se traba su edición.
  const dniRequired = !member || Boolean(member.dni)
  const [showMore, setShowMore] = useState(Boolean(member))
  const [photoConsent, setPhotoConsent] = useState(member?.photoConsent ?? false)
  const [photo, setPhoto] = useState<PhotoChange>()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<MemberFormValues>({
    resolver: zodResolver(memberSchema(dniRequired)),
    defaultValues: {
      firstName: member?.firstName ?? draft?.firstName ?? '',
      lastName: member?.lastName ?? draft?.lastName ?? '',
      phone: member ? formatPhone(member.phone) : '',
      dni: member?.dni ?? draft?.dni ?? '',
      birthDate: member?.birthDate ?? '',
      email: member?.email ?? '',
      joinedAt: member?.joinedAt ?? todayIso(),
      notes: member?.notes ?? '',
    },
  })

  async function save(values: MemberFormValues) {
    try {
      const input = {
        ...values,
        dni: values.dni.trim() || null,
        birthDate: values.birthDate || null,
        email: values.email || null,
        joinedAt: values.joinedAt || null,
        notes: values.notes.trim() || null,
        photoConsent,
      }
      await onSubmit(input, photo)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      setError('root', { message: error.message })
      for (const [field, message] of Object.entries(error.fieldErrors)) {
        if (field in values) setError(field as keyof MemberFormValues, { message })
        if (OPTIONAL_FIELDS.some((name) => name === field)) setShowMore(true)
      }
    }
  }

  return (
    <form
      noValidate
      onSubmit={handleSubmit(save, (invalid) => {
        // Si el error está en "Más datos", lo abre para que se vea.
        if (OPTIONAL_FIELDS.some((name) => invalid[name])) setShowMore(true)
      })}
      className="space-y-4 rounded-2xl bg-white p-5 text-neutral-900"
    >
      <TextField
        label="Nombre"
        autoComplete="off"
        autoCapitalize="words"
        error={errors.firstName?.message}
        {...register('firstName')}
      />
      <TextField
        label="Apellido"
        autoComplete="off"
        autoCapitalize="words"
        error={errors.lastName?.message}
        {...register('lastName')}
      />
      <TextField
        label="DNI"
        inputMode="numeric"
        autoComplete="off"
        error={errors.dni?.message}
        {...register('dni')}
      />
      <TextField
        label="Teléfono (WhatsApp)"
        type="tel"
        autoComplete="off"
        placeholder="11 3060-1712"
        error={errors.phone?.message}
        {...register('phone')}
      />

      <PhotoField
        member={member}
        consent={photoConsent}
        onConsentChange={setPhotoConsent}
        change={photo}
        onChange={setPhoto}
      />

      <details open={showMore} onToggle={(event) => setShowMore(event.currentTarget.open)}>
        <summary className="min-h-11 cursor-pointer py-2 font-bold">Más datos (opcionales)</summary>
        <div className="space-y-4 pt-2">
          <TextField
            label="Fecha de nacimiento"
            type="date"
            max={todayIso()}
            error={errors.birthDate?.message}
            {...register('birthDate')}
          />
          <TextField
            label="Email"
            type="email"
            autoComplete="off"
            error={errors.email?.message}
            {...register('email')}
          />
          <TextField
            label="Fecha de alta"
            type="date"
            max={todayIso()}
            error={errors.joinedAt?.message}
            {...register('joinedAt')}
          />
          <TextAreaField label="Notas" rows={3} error={errors.notes?.message} {...register('notes')} />
        </div>
      </details>

      <p className="text-sm text-neutral-600">
        Avisale al socio que sus datos se usan solo para administrar su cuota y enviarle recordatorios, y la foto,
        para reconocerlo.
      </p>

      {/* Junto al botón: es donde está mirando quien acaba de tocarlo. */}
      {errors.root && (
        <div role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          <p>{errors.root.message}</p>
          {errorAction}
        </div>
      )}
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Guardando…' : submitLabel}
      </Button>
    </form>
  )
}
