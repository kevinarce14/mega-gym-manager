import { addMonths, currentMonth, formatMonth } from '../lib/month'

type MonthPickerProps = {
  month: string
  onChange: (month: string) => void
}

const BUTTON = 'flex size-12 items-center justify-center rounded-xl bg-brand-surface text-2xl disabled:opacity-30'

/** Flechas para pasar de mes. No deja avanzar más allá del actual. */
export function MonthPicker({ month, onChange }: MonthPickerProps) {
  return (
    <div className="flex items-center justify-between gap-3">
      <button
        type="button"
        aria-label="Mes anterior"
        onClick={() => onChange(addMonths(month, -1))}
        className={BUTTON}
      >
        ‹
      </button>
      <p aria-live="polite" className="text-lg font-bold first-letter:uppercase">
        {formatMonth(month)}
      </p>
      <button
        type="button"
        aria-label="Mes siguiente"
        disabled={month >= currentMonth()}
        onClick={() => onChange(addMonths(month, 1))}
        className={BUTTON}
      >
        ›
      </button>
    </div>
  )
}
