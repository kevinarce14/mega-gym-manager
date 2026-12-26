import { Navigate, Route, Routes } from 'react-router'
import { ProtectedRoute } from './auth/ProtectedRoute'
import { AppLayout } from './components/AppLayout'
import { EditMemberPage } from './pages/EditMemberPage'
import { HomePage } from './pages/HomePage'
import { LoginPage } from './pages/LoginPage'
import { MemberPage } from './pages/MemberPage'
import { MembersPage } from './pages/MembersPage'
import { NewMemberPage } from './pages/NewMemberPage'
import { PayBalancePage } from './pages/PayBalancePage'
import { PickMemberPage } from './pages/PickMemberPage'
import { RegisterPaymentPage } from './pages/RegisterPaymentPage'
import { ReportsPage } from './pages/ReportsPage'
import { SettingsPage } from './pages/SettingsPage'

/** Mapa de pantallas. Todo lo que está dentro de ProtectedRoute pide sesión. */
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route index element={<HomePage />} />
          <Route path="socios" element={<MembersPage />} />
          <Route path="socios/nuevo" element={<NewMemberPage />} />
          <Route path="socios/:id/editar" element={<EditMemberPage />} />
          <Route path="socios/:id/pago" element={<RegisterPaymentPage />} />
          <Route path="socios/:id/saldo" element={<PayBalancePage />} />
          <Route path="pagos/nuevo" element={<PickMemberPage />} />
          <Route path="reportes" element={<ReportsPage />} />
          <Route path="configuracion" element={<SettingsPage />} />
          <Route path="socios/:id" element={<MemberPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
