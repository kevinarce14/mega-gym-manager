import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { payBalance, type BalancePayment, type Fee, type PaymentMethod } from '../api/fees'
import { formatAmount, formatDate, formatMoney, parseMoney, todayIso } from '../lib/format'
import { useInvalidateBilling } from '../lib/useFees'
import { Button } from './Button'
import { PaymentError } from './PaymentError'
import { PaymentMethodField } from './PaymentMethodField'
import { TextField } from './TextField'

type BalanceFormProps = {
  /** Una cuota con saldo pendiente. */
  fee: Fee
  onPaid: (amount: number) => void
}

export function BalanceForm({ fee, onPaid }: BalanceFormProps) {
  const invalidateBilling = useInvalidateBilling()
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH')
  const [paidAt, setPaidAt] = useState(todayIso)
  const [amountText, setAmountText] = useState(() => formatAmount(fee.balance))

  const amount = parseMoney(amountText)
  const amountError = getAmountError()
  const isDateValid = paidAt !== '' && paidAt <= todayIso()

  const mutation = useMutation({
    mutationFn: (input: BalancePayment) => payBalance(fee.id, input),
    onSuccess: (_fee, input) => {
      invalidateBilling()
      onPaid(input.amount)
    },
  })

  function getAmountError() {
    if (amount === null || amount <= 0) return 'Ingresá un monto válido, por ejemplo 20.000'
    if (amount > fee.balance) return `Supera el saldo (${formatMoney(fee.balance)})`
    return undefined
  }

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault()
        if (isDateValid && amount !== null && !amountError) mutation.mutate({ paymentMethod, amount, paidAt })
      }}
      className="space-y-5 rounded-2xl bg-white p-5 text-neutral-900"
    >
      <div className="rounded-xl bg-neutral-100 p-4">
        <p>
          Cuota del {formatDate(fee.periodStart)} al {formatDate(fee.periodEnd)}
        </p>
        <p>
          Saldo: <strong>{formatMoney(fee.balance)}</strong> de {formatMoney(fee.amountDue)}
        </p>
      </div>

      <PaymentMethodField value={paymentMethod} onChange={setPaymentMethod} />
      <TextField
        label="Fecha del pago"
        type="date"
        max={todayIso()}
        value={paidAt}
        error={isDateValid ? undefined : 'Elegí una fecha que no sea futura'}
        onChange={(event) => setPaidAt(event.target.value)}
      />
      <TextField
        label="Monto entregado ($)"
        inputMode="decimal"
        autoComplete="off"
        value={amountText}
        error={amountError}
        onChange={(event) => setAmountText(event.target.value)}
      />
      {amount !== null && !amountError && amount < fee.balance && (
        <p className="font-bold text-status-expired">Queda debiendo {formatMoney(fee.balance - amount)}</p>
      )}

      {mutation.isError && <PaymentError error={mutation.error} />}
      <Button type="submit" disabled={mutation.isPending}>
        {mutation.isPending ? 'Registrando…' : 'Cobrar saldo'}
      </Button>
    </form>
  )
}
