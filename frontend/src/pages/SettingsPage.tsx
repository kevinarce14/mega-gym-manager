import type { ReactNode } from 'react'
import { useSearchParams } from 'react-router'
import type { Settings } from '../api/settings'
import { ErrorMessage } from '../components/ErrorMessage'
import { MessageSettings } from '../components/MessageSettings'
import { PasswordSettings } from '../components/PasswordSettings'
import { PillGroup } from '../components/PillGroup'
import { PriceSettings } from '../components/PriceSettings'
import { ThresholdSettings } from '../components/ThresholdSettings'
import { isDemo } from '../lib/demo'
import { useSettings } from '../lib/useSettings'

const SECTIONS = [
  { key: 'precios', label: 'Precios' },
  { key: 'mensajes', label: 'Mensajes' },
  { key: 'dias', label: 'Días y estados' },
  { key: 'clave', label: 'Contraseña' },
]

export function SettingsPage() {
  // En la demo online todos comparten el usuario, así que no se puede cambiar la contraseña.
  const sections = isDemo() ? SECTIONS.filter(({ key }) => key !== 'clave') : SECTIONS
  const [searchParams, setSearchParams] = useSearchParams()
  const selected = sections.find(({ key }) => key === searchParams.get('ver'))?.key ?? 'precios'

  return (
    <>
      <h1 className="text-2xl font-bold">Configuración</h1>
      <PillGroup
        label="Elegir sección"
        items={sections}
        selected={selected}
        onSelect={(key) => setSearchParams({ ver: key }, { replace: true })}
      />
      <div className="mt-3">
        {selected === 'precios' && <PriceSettings />}
        {selected === 'mensajes' && (
          <WithSettings>{(settings) => <MessageSettings settings={settings} />}</WithSettings>
        )}
        {selected === 'dias' && (
          <WithSettings>{(settings) => <ThresholdSettings settings={settings} />}</WithSettings>
        )}
        {selected === 'clave' && <PasswordSettings />}
      </div>
    </>
  )
}

/** Espera la configuración antes de mostrar el formulario, para que arranque con los valores guardados. */
function WithSettings({ children }: { children: (settings: Settings) => ReactNode }) {
  const query = useSettings()
  if (query.isPending) return <p className="text-neutral-400">Cargando configuración…</p>
  if (query.isError) return <ErrorMessage error={query.error} onRetry={() => void query.refetch()} />
  return children(query.data)
}
