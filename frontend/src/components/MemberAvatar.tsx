type MemberAvatarProps = {
  firstName: string
  lastName: string
  className?: string
}

/** Iniciales del socio. En la Etapa 9 se reemplaza por la foto, si tiene. */
export function MemberAvatar({ firstName, lastName, className = 'size-16 text-xl' }: MemberAvatarProps) {
  return (
    <span
      aria-hidden
      className={`flex shrink-0 items-center justify-center rounded-full bg-brand-black font-bold text-brand-orange ${className}`}
    >
      {firstName.charAt(0)}
      {lastName.charAt(0)}
    </span>
  )
}
