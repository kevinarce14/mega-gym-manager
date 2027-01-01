import type { ReactNode } from 'react'
import { useSearchParams } from 'react-router'
import type { Settings } from '../api/settings'
import { DrinkSettings } from '../components/DrinkSettings'
import { EmployeeSettings } from '../components/EmployeeSettings'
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
  { key: 'bebidas', label: 'Bebidas' },
  { key: 'mensajes', label: 'Mensajes' },
  { key: 'empleados', label: 'Empleados' },
]

/**
 * Secciones sin botón: las cambia quien mantiene el sistema, no el dueño. Se abren escribiendo la
 * dirección (/configuracion?ver=dias o ?ver=clave). Es para que nadie las toque sin querer, no una
 * medida de seguridad: el usuario es el mismo.
 */
const HIDDEN_SECTIONS = ['dias', 'clave']

/** En la demo online todos comparten el usuario y no hay Google: no se cambia la contraseña ni se invita a nadie. */
const NOT_IN_DEMO = ['clave', 'empleados']

export function SettingsPage() {
  const isAvailable = (key: string) => !(isDemo() && NOT_IN_DEMO.includes(key))
  const sections = SECTIONS.filter(({ key }) => isAvailable(key))
  const available = [...sections.map(({ key }) => key), ...HIDDEN_SECTIONS.filter(isAvailable)]
  const [searchParams, setSearchParams] = useSearchParams()
  const selected = available.find((key) => key === searchParams.get('ver')) ?? 'precios'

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
        {selected === 'bebidas' && <DrinkSettings />}
        {selected === 'mensajes' && (
          <WithSettings>{(settings) => <MessageSettings settings={settings} />}</WithSettings>
        )}
        {selected === 'empleados' && <EmployeeSettings />}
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
