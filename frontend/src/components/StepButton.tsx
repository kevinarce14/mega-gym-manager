type StepButtonProps = {
  label: string
  symbol: string
  disabled: boolean
  onClick: () => void
}

/** Botón redondo para sumar o restar uno. */
export function StepButton({ label, symbol, disabled, onClick }: StepButtonProps) {
  return (
    <button
      type="button"
      aria-label={label}
      disabled={disabled}
      onClick={onClick}
      className="size-12 rounded-full bg-brand-black text-2xl font-bold text-white disabled:opacity-30"
    >
      {symbol}
    </button>
  )
}
