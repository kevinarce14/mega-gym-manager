import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { z } from 'zod'
import type { Settings } from '../api/settings'
import { showApiError } from '../lib/formErrors'
import { hasOnlyKnownVariables, previewMessage } from '../lib/messagePreview'
import { useSaveSettings } from '../lib/useSettings'
import { Button } from './Button'
import { FormStatus } from './FormStatus'
import { TextAreaField, TextField } from './TextField'

const message = z
  .string()
  .trim()
  .min(1, 'El mensaje no puede quedar vacío')
  .max(500, 'El mensaje puede tener hasta 500 caracteres')
  .refine(hasOnlyKnownVariables, 'Revisá las llaves: solo se pueden usar {nombre}, {fecha}, {gimnasio} y {saldo}')

const messagesSchema = z.object({
  gymName: z
    .string()
    .trim()
    .min(1, 'El nombre del gimnasio es obligatorio')
    .max(80, 'El nombre puede tener hasta 80 caracteres'),
  beforeMessage: message,
  dueMessage: message,
  overdueMessage: message,
  balanceMessage: message,
})

type MessagesFormValues = z.infer<typeof messagesSchema>

const MESSAGES = [
  { name: 'beforeMessage', label: 'Antes de vencer' },
  { name: 'dueMessage', label: 'El día que vence' },
  { name: 'overdueMessage', label: 'Cuota vencida' },
  { name: 'balanceMessage', label: 'Saldo pendiente' },
] as const

/** Mensajes de WhatsApp, con la vista previa de cómo le llegan al socio. */
export function MessageSettings({ settings }: { settings: Settings }) {
  const saveSettings = useSaveSettings()
  const [isSaved, setIsSaved] = useState(false)
  const {
    register,
    handleSubmit,
    setError,
    reset,
    control,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<MessagesFormValues>({
    resolver: zodResolver(messagesSchema),
    defaultValues: {
      gymName: settings.gymName,
      beforeMessage: settings.beforeMessage,
      dueMessage: settings.dueMessage,
      overdueMessage: settings.overdueMessage,
      balanceMessage: settings.balanceMessage,
    },
  })
  const values = useWatch({ control })

  async function save(input: MessagesFormValues) {
    try {
      await saveSettings({ ...settings, ...input })
      reset(input) // lo guardado pasa a ser el punto de partida: isDirty vuelve a false
      setIsSaved(true)
    } catch (error) {
      showApiError(error, setError, Object.keys(messagesSchema.shape))
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit(save)} className="space-y-5 rounded-2xl bg-white p-5 text-neutral-900">
      <TextField
        label="Nombre del gimnasio"
        autoComplete="off"
        error={errors.gymName?.message}
        {...register('gymName')}
      />
      <p className="text-sm text-neutral-600">
        En los mensajes podés usar <strong>{'{nombre}'}</strong>, <strong>{'{fecha}'}</strong> (vencimiento),{' '}
        <strong>{'{gimnasio}'}</strong> y <strong>{'{saldo}'}</strong> (ya incluye el signo $). Se completan solos con
        los datos de cada socio.
      </p>
      {MESSAGES.map(({ name, label }) => (
        <div key={name}>
          <TextAreaField label={label} rows={4} error={errors[name]?.message} {...register(name)} />
          <p className="mt-2 rounded-xl bg-neutral-100 p-3 text-sm break-words whitespace-pre-line text-neutral-700">
            <strong>Así le llega:</strong> {previewMessage(values[name] ?? '', values.gymName ?? '')}
          </p>
        </div>
      ))}
      <FormStatus error={errors.root?.message} success={isSaved && !isDirty && 'Mensajes guardados.'} />
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Guardando…' : 'Guardar mensajes'}
      </Button>
    </form>
  )
}
