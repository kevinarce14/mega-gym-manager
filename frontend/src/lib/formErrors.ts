import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from '../api/client'

/** Muestra en el formulario un error del backend: el mensaje general y el de cada campo que lo tenga. */
export function showApiError<T extends FieldValues>(error: unknown, setError: UseFormSetError<T>, fields: string[]) {
  if (!(error instanceof ApiError)) throw error
  setError('root', { message: error.message })
  for (const [field, message] of Object.entries(error.fieldErrors)) {
    if (fields.includes(field)) setError(field as Path<T>, { message })
  }
}
