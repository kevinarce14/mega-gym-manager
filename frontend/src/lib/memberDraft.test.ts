import { expect, test } from 'vitest'
import { draftFromSearch } from './memberDraft'

test.each([
  ['juan', { firstName: 'Juan' }],
  [' juan  pérez ', { firstName: 'Juan', lastName: 'Pérez' }],
  ['juan carlos pérez', { firstName: 'Juan Carlos', lastName: 'Pérez' }],
  ['30.111.222', { dni: '30.111.222' }],
])('"%s" completa los datos del socio nuevo', (search, draft) => {
  expect(draftFromSearch(search)).toEqual(draft)
})
