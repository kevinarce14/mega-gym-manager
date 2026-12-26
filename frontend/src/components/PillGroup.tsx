type PillGroupProps = {
  /** Para qué sirve el grupo. Lo leen los lectores de pantalla. */
  label: string
  items: { key: string; label: string }[]
  selected: string
  onSelect: (key: string) => void
}

/** Botones redondeados para elegir uno: filtros de la lista, reportes, secciones de Configuración. */
export function PillGroup({ label, items, selected, onSelect }: PillGroupProps) {
  return (
    <div role="group" aria-label={label} className="-mx-4 mt-3 flex gap-2 overflow-x-auto px-4 pb-2 [color-scheme:dark] [scrollbar-width:thin]">
      {items.map((item) => (
        <button
          key={item.key}
          type="button"
          aria-pressed={item.key === selected}
          onClick={() => onSelect(item.key)}
          className={`min-h-11 shrink-0 rounded-full px-4 font-medium ${item.key === selected ? 'bg-brand-orange text-brand-black' : 'bg-brand-surface text-neutral-300'}`}
        >
          {item.label}
        </button>
      ))}
    </div>
  )
}
