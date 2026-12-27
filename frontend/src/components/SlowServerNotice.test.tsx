import { QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { queryClient } from '../api/queryClient'
import { SlowServerNotice } from './SlowServerNotice'

beforeEach(() => {
  vi.useFakeTimers()
})
afterEach(() => {
  cleanup()
  queryClient.clear()
  vi.useRealTimers()
})

test('avisa solo si el servidor tarda, y se va cuando responde', async () => {
  let respond = (_value: string) => {}
  render(
    <QueryClientProvider client={queryClient}>
      <SlowServerNotice />
    </QueryClientProvider>,
  )
  void queryClient.fetchQuery({ queryKey: ['lento'], queryFn: () => new Promise<string>((resolve) => (respond = resolve)) })

  await act(() => vi.advanceTimersByTimeAsync(4000))
  expect(screen.queryByRole('status')).toBeNull()
  await act(() => vi.advanceTimersByTimeAsync(2000))
  expect(screen.getByRole('status').textContent).toContain('despertando')

  respond('listo')
  await act(() => vi.advanceTimersByTimeAsync(10))
  expect(screen.queryByRole('status')).toBeNull()
})
