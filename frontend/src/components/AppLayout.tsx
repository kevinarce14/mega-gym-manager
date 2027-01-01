import { NavLink, Outlet } from 'react-router'
import { clearSession } from '../auth/session'
import { useIsAdmin } from '../auth/useIsAdmin'
import { isDemo } from '../lib/demo'
import { useScrollToTop } from '../lib/useScrollToTop'
import { Logo } from './Logo'

const NAV_ITEMS = [
  { to: '/', label: 'Inicio', icon: 'M3 11.5 12 4l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z' },
  {
    to: '/socios',
    label: 'Socios',
    icon: 'M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8m-7 10v-2a5 5 0 0 1 5-5h4a5 5 0 0 1 5 5v2M16 3.5a4 4 0 0 1 0 7M22 21v-2a5 5 0 0 0-4-4.9',
  },
  { to: '/reportes', label: 'Reportes', icon: 'M4 20h16M7 16v-5M12 16V5M17 16V9', adminOnly: true },
  {
    to: '/configuracion',
    label: 'Configuración',
    adminOnly: true,
    icon: 'M4 7h9M19 7h1M4 17h1M11 17h9M16 10a3 3 0 1 0 0-6 3 3 0 0 0 0 6M8 20a3 3 0 1 0 0-6 3 3 0 0 0 0 6',
  },
]

/** Estructura común de las pantallas: barra superior, contenido y navegación abajo, al alcance del pulgar. */
export function AppLayout() {
  useScrollToTop()
  const isAdmin = useIsAdmin()

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="sticky top-0 z-10 flex items-center justify-between border-b-4 border-brand-orange bg-brand-black px-4 py-2">
        <Logo className="text-2xl" />
        <button
          type="button"
          onClick={() => clearSession()}
          className="min-h-11 rounded-lg px-3 text-sm font-medium text-neutral-300 hover:text-white"
        >
          Cerrar sesión
        </button>
      </header>

      {isDemo() && (
        <p className="bg-amber-100 px-4 py-2 text-center text-sm text-amber-900">
          <strong>Demo con datos inventados.</strong> Probá lo que quieras, pero no cargues datos reales: los ven
          otros visitantes. Se reinicia sola.
        </p>
      )}

      <main className="mx-auto w-full max-w-2xl flex-1 px-4 py-6">
        <Outlet />
      </main>

      {/* env(safe-area-inset-bottom): espacio para la barra de gestos del iPhone. */}
      <nav
        aria-label="Principal"
        className="sticky bottom-0 z-10 border-t border-neutral-800 bg-brand-surface pb-[env(safe-area-inset-bottom)]"
      >
        <ul className="mx-auto flex max-w-2xl">
          {NAV_ITEMS.filter((item) => isAdmin || !item.adminOnly).map((item) => (
            <li key={item.to} className="flex-1">
              <NavLink
                to={item.to}
                end={item.to === '/'}
                className={({ isActive }) =>
                  `flex min-h-16 flex-col items-center justify-center gap-1 text-xs font-medium ${isActive ? 'text-brand-orange' : 'text-neutral-400'}`
                }
              >
                <svg
                  viewBox="0 0 24 24"
                  className="size-6"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  aria-hidden
                >
                  <path d={item.icon} />
                </svg>
                {item.label}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>
    </div>
  )
}
