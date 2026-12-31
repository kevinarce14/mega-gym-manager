import { voidPayment, type Payment } from '../api/fees'
import { formatDate, formatMoney } from '../lib/format'
import { useInvalidateBilling } from '../lib/useFees'
import { VoidForm } from './VoidForm'

/** Anular un pago de una cuota. */
export function VoidPayment({ payment }: { payment: Payment }) {
  const invalidateBilling = useInvalidateBilling()

  return (
    <VoidForm
      label={`Anular el pago de ${formatMoney(payment.amount)} del ${formatDate(payment.paidAt)}`}
      explanation="Deja de contar como cobrado, y el vencimiento o el saldo del socio se recalculan."
      placeholder="Por ejemplo: me equivoqué de socio"
      onVoid={(reason) => voidPayment(payment.id, reason)}
      onVoided={invalidateBilling}
    />
  )
}
