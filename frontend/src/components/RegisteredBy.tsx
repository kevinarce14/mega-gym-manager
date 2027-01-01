/**
 * "Cobró: Juan". No muestra nada si no se sabe: los cobros viejos no guardaban este dato.
 * names puede faltar unos minutos al publicar, si las pantallas se actualizan antes que el backend.
 */
export function RegisteredBy({ names = [] }: { names?: (string | null)[] }) {
  const known = names.filter(Boolean)
  if (known.length === 0) return null
  return <span className="block text-sm break-words text-neutral-600">Cobró: {known.join(' y ')}</span>
}
