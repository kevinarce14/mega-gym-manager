import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import type { Settings } from '../api/settings'
import { showApiError } from '../lib/formErrors'
import { useSaveSettings } from '../lib/useSettings'
import { Button } from './Button'
import { FormStatus } from './FormStatus'
import { TextField } from './TextField'

/** Un número entero escrito en un campo de texto, entre dos límites. */
const wholeNumber = (min: number, max: number) =>
  z
    .string()
    .trim()
    .refine((text) => /^\d+$/.test(text) && Number(text) >= min && Number(text) <= max, `Ingresá un número del ${min} al ${max}`)

// Mismos límites que SettingsData en el backend.
const thresholdsSchema = z
  .object({
    dueSoonDays: wholeNumber(0, 15),
    inactiveAfterMonths: wholeNumber(1, 24),
    reminderBeforeDays: wholeNumber(1, 15),
    reminderOverdueAfterDays: wholeNumber(1, 60),
    reminderOverdueUntilDays: wholeNumber(1, 60),
  })
  .refine((values) => Number(values.reminderOverdueUntilDays) >= Number(values.reminderOverdueAfterDays), {
    path: ['reminderOverdueUntilDays'],
    message: 'No puede ser menor que el campo anterior',
  })

type ThresholdsFormValues = z.infer<typeof thresholdsSchema>
type FieldName = keyof ThresholdsFormValues

const GROUPS: { title: string; fields: { name: FieldName; label: string }[] }[] = [
  {
    title: 'Estado de los socios',
    fields: [
      { name: 'dueSoonDays', label: '"Por vencer" cuando faltan estos días o menos' },
      { name: 'inactiveAfterMonths', label: '"Inactivo" después de estos meses sin pagar' },
    ],
  },
  {
    title: 'Recordatorios para hoy',
    fields: [
      { name: 'reminderBeforeDays', label: 'Avisar desde estos días antes de vencer' },
      { name: 'reminderOverdueAfterDays', label: 'Si no pagó, avisar desde estos días después de vencer' },
      { name: 'reminderOverdueUntilDays', label: 'Dejar de sugerirlo pasados estos días' },
    ],
  },
]

const FIELD_NAMES = GROUPS.flatMap(({ fields }) => fields.map(({ name }) => name))

export function ThresholdSettings({ settings }: { settings: Settings }) {
  const saveSettings = useSaveSettings()
  const [isSaved, setIsSaved] = useState(false)
  const {
    register,
    handleSubmit,
    setError,
    reset,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<ThresholdsFormValues>({
    resolver: zodResolver(thresholdsSchema),
    defaultValues: {
      dueSoonDays: String(settings.dueSoonDays),
      inactiveAfterMonths: String(settings.inactiveAfterMonths),
      reminderBeforeDays: String(settings.reminderBeforeDays),
      reminderOverdueAfterDays: String(settings.reminderOverdueAfterDays),
      reminderOverdueUntilDays: String(settings.reminderOverdueUntilDays),
    },
  })

  async function save(input: ThresholdsFormValues) {
    try {
      await saveSettings({
        ...settings,
        dueSoonDays: Number(input.dueSoonDays),
        inactiveAfterMonths: Number(input.inactiveAfterMonths),
        reminderBeforeDays: Number(input.reminderBeforeDays),
        reminderOverdueAfterDays: Number(input.reminderOverdueAfterDays),
        reminderOverdueUntilDays: Number(input.reminderOverdueUntilDays),
      })
      reset(input)
      setIsSaved(true)
    } catch (error) {
      showApiError(error, setError, FIELD_NAMES)
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit(save)} className="space-y-6 rounded-2xl bg-white p-5 text-neutral-900">
      {GROUPS.map(({ title, fields }) => (
        <fieldset key={title} className="space-y-4">
          <legend className="mb-3 text-lg font-bold">{title}</legend>
          {fields.map(({ name, label }) => (
            <TextField
              key={name}
              label={label}
              inputMode="numeric"
              autoComplete="off"
              error={errors[name]?.message}
              {...register(name)}
            />
          ))}
        </fieldset>
      ))}
      <FormStatus error={errors.root?.message} success={isSaved && !isDirty && 'Cambios guardados.'} />
      <Button type="submit" disabled={isSubmitting}>
        {isSubmitting ? 'Guardando…' : 'Guardar cambios'}
      </Button>
    </form>
  )
}
