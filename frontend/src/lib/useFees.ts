import { useQuery, useQueryClient } from '@tanstack/react-query'
import { fetchFees } from '../api/fees'

/** Historial de cuotas de un socio. Lo comparten la ficha y la pantalla de cobrar el saldo. */
export function useFees(memberId: number) {
  return useQuery({
    queryKey: ['fees', 'history', memberId],
    queryFn: ({ signal }) => fetchFees(memberId, signal),
  })
}

/** Después de registrar o anular un pago cambian el historial, el estado, el vencimiento y el saldo. */
export function useInvalidateBilling() {
  const queryClient = useQueryClient()
  return () => {
    void queryClient.invalidateQueries({ queryKey: ['members'] })
    void queryClient.invalidateQueries({ queryKey: ['fees'] })
  }
}
