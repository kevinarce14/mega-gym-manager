import { QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import { wakeServer } from './api/client'
import { queryClient } from './api/queryClient'
import App from './App.tsx'
import { SlowServerNotice } from './components/SlowServerNotice'
import { UpdateNotice } from './components/UpdateNotice'
import './index.css'

// Las páginas que se abren con un QR: no hay que instalar la app ni avisar de versiones nuevas.
const isGuestPage = ['/permiso', '/empleado'].includes(window.location.pathname)

wakeServer() // mientras el dueño escribe su contraseña, el servidor ya va arrancando

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <App />
        <SlowServerNotice />
        {!isGuestPage && <UpdateNotice />}
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
)
