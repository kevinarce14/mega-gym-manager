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

// El socio abre /permiso con el QR: no hay que instalarle la app ni avisarle de versiones nuevas.
const isConsentPage = window.location.pathname === '/permiso'

wakeServer() // mientras el dueño escribe su contraseña, el servidor ya va arrancando

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <App />
        <SlowServerNotice />
        {!isConsentPage && <UpdateNotice />}
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
)
