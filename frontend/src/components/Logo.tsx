/** Nombre de la marca en texto. Se reemplaza por la imagen cuando el logo esté en public/. */
export function Logo({ className = '' }: { className?: string }) {
  return (
    <span className={`font-black tracking-tight ${className}`}>
      MEGA <span className="text-brand-orange">GYM</span>
    </span>
  )
}
