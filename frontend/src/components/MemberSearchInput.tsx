type MemberSearchInputProps = {
  value: string
  onChange: (value: string) => void
}

export function MemberSearchInput({ value, onChange }: MemberSearchInputProps) {
  return (
    <input
      type="search"
      aria-label="Buscar socio"
      placeholder="Nombre, apellido o DNI"
      value={value}
      onChange={(event) => onChange(event.target.value)}
      className="mt-4 min-h-12 w-full rounded-xl bg-white px-4 text-base text-neutral-900 outline-none focus:ring-2 focus:ring-brand-orange"
    />
  )
}
