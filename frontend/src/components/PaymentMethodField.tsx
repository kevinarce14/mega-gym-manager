import { PAYMENT_METHODS, type PaymentMethod } from '../api/fees'

type PaymentMethodFieldProps = {
  value: PaymentMethod
  onChange: (value: PaymentMethod) => void
}

export function PaymentMethodField({ value: selected, onChange }: PaymentMethodFieldProps) {
  return (
    <fieldset>
      <legend className="mb-2 font-medium">Medio de pago</legend>
      <div className="grid grid-cols-3 gap-2">
        {PAYMENT_METHODS.map(({ value, label }) => (
          <label
            key={value}
            className="flex min-h-14 cursor-pointer items-center justify-center rounded-xl border-2 border-neutral-300 px-1 text-center text-sm font-bold has-checked:border-brand-orange has-checked:bg-brand-orange has-focus-visible:ring-2 has-focus-visible:ring-brand-black"
          >
            <input
              type="radio"
              name="paymentMethod"
              className="sr-only"
              checked={selected === value}
              onChange={() => onChange(value)}
            />
            {label}
          </label>
        ))}
      </div>
    </fieldset>
  )
}
