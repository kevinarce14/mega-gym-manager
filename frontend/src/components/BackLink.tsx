import { Link } from 'react-router'
import { useGoBack } from '../lib/useGoBack'

/** "← Volver" a la pantalla anterior, o a "to" si se entró directo por la URL. */
export function BackLink({ to }: { to: string }) {
  const goBack = useGoBack(to)

  return (
    <Link
      to={to}
      onClick={(event) => {
        event.preventDefault()
        goBack()
      }}
      className="mb-2 inline-flex min-h-11 items-center font-medium text-brand-orange"
    >
      ← Volver
    </Link>
  )
}
