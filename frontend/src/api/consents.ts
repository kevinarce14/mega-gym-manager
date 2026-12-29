import { apiRequest } from './client'

/** Una decisión del socio sobre su foto. Vale la última. */
export type PhotoConsent = {
  /** false = no quiso foto, o retiró su permiso. */
  accepted: boolean
  decidedOn: string
  /** PAPER = firmó la hoja, DIGITAL = desde su teléfono. null si no aceptó. */
  method: 'PAPER' | 'DIGITAL' | null
  guardianName: string | null
  guardianDni: string | null
  createdAt: string
}

/** Lo que registra el dueño: el socio firmó la hoja, o no quiere foto (si tenía una, se borra). */
export type PhotoConsentInput =
  | { accepted: false }
  | { accepted: true; signedOn: string; guardianName: string | null; guardianDni: string | null }

export function registerPhotoConsent(memberId: number, input: PhotoConsentInput) {
  return apiRequest<PhotoConsent>(`/api/members/${memberId}/photo-consents`, { method: 'POST', body: input })
}

/** Código del QR. Vence a los 15 minutos, sirve una vez y anula el anterior. */
export function createConsentLink(memberId: number, minor: boolean) {
  return apiRequest<{ token: string; minor: boolean }>(`/api/members/${memberId}/consent-links`, {
    method: 'POST',
    body: { minor },
  })
}

export function fetchPhotoNotice(signal?: AbortSignal) {
  return apiRequest<{ version: number; text: string }>('/api/photo-notice', { signal })
}

// ---------------------------------------------------------------- Lo que usa el socio, sin login

export type ConsentPage = {
  firstName: string
  /** true = tiene que responder un adulto. */
  minor: boolean
  gymName: string
  noticeVersion: number
  notice: string
}

export type ConsentAnswer = {
  accepted: boolean
  noticeVersion: number
  dni?: string
  guardianName?: string
}

export function fetchConsentPage(token: string, signal?: AbortSignal) {
  return apiRequest<ConsentPage>(`/api/public/consents/${encodeURIComponent(token)}`, { signal, anonymous: true })
}

export function answerConsent(token: string, answer: ConsentAnswer) {
  return apiRequest<void>(`/api/public/consents/${encodeURIComponent(token)}`, {
    method: 'POST',
    body: answer,
    anonymous: true,
  })
}
