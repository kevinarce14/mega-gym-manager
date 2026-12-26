import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { changePassword } from '../api/auth'
import { showApiError } from '../lib/formErrors'
import { Button } from './Button'
import { FormStatus } from './FormStatus'
import { TextField } from './TextField'

const passwordSchema = z
  .object({
    currentPassword: z.string().min(1, 'Ingresá la contraseña actual'),
    newPassword: z
      .string()
      .min(8, 'Tiene que tener 8 caracteres o más')
      .max(72, 'Puede tener hasta 72 caracteres'),
    repeatPassword: z.string(),
  })
  .refine((values) => values.newPassword === values.repeatPassword, {
    path: ['repeatPassword'],
    message: 'Las contraseñas no coinciden',
  })

type PasswordFormValues = z.infer<typeof passwordSchema>

const EMPTY = { currentPassword: '', newPassword: '', repeatPassword: '' }

export function PasswordSettings() {
  const [isSaved, setIsSaved] = useState(false)
  const {
    register,
    handleSubmit,
    setError,
    reset,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<PasswordFormValues>({ resolver: zodResolver(passwordSchema), defaultValues: EMPTY })

  async function save({ currentPassword, newPassword }: PasswordFormValues) {
    try {
      await changePassword({ currentPassword, newPassword })
      reset(EMPTY)
      setIsSaved(true)
    } catch (error) {
      showApiError(error, setError, ['currentPassword', 'newPassword'])
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit(save)} className="space-y-4 rounded-2xl bg-white p-5 text-neutral-900">
      <TextField
        label="Contraseña actual"
        type="password"
        autoComplete="current-password"
        error={errors.currentPassword?.message}
        {...register('currentPassword')}
      />
      <TextField
        label="Contraseña nueva"
        type="password"
        autoComplete="new-password"
        error={errors.newPassword?.message}
        {...register('newPassword')}
      />
      <TextField
        label="Repetir la contraseña nueva"
        type="password"
        autoComplete="new-password"
        error={errors.repeatPassword?.message}
        {...register('repeatPassword')}
      />
      <FormStatus
        error={errors.root?.message}
        success={isSaved && !isDirty && 'Contraseña cambiada. Usala la próxima vez que inicies sesión.'}
      />
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Guardando…' : 'Cambiar contraseña'}
      </Button>
    </form>
  )
}
