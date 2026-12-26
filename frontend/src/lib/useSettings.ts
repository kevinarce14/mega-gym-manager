import { useQuery, useQueryClient } from '@tanstack/react-query'
import { fetchSettings, updateSettings, type Settings } from '../api/settings'

export function useSettings() {
  return useQuery({ queryKey: ['settings'], queryFn: ({ signal }) => fetchSettings(signal) })
}

/** Guarda la configuración. Los estados y los mensajes de los socios dependen de ella, así que se piden de nuevo. */
export function useSaveSettings() {
  const queryClient = useQueryClient()
  return async (settings: Settings) => {
    const saved = await updateSettings(settings)
    queryClient.setQueryData(['settings'], saved)
    void queryClient.invalidateQueries({ queryKey: ['members'] })
    return saved
  }
}
