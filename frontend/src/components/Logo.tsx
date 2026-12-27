/** Marca para la barra superior. Es el brazo del logo con el nombre en texto: en chico, el logo entero no se lee. */
export function Logo({ className = '' }: { className?: string }) {
  return (
    <span className={`inline-flex items-center gap-2 font-black tracking-tight ${className}`}>
      <img src="/icons/arm.png" alt="" width={96} height={96} className="size-9" />
      <span>
        MEGA <span className="text-brand-orange">GYM</span>
      </span>
    </span>
  )
}
