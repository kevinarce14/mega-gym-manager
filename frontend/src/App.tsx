import { Navigate, Route, Routes } from 'react-router'
import { AdminRoute } from './auth/AdminRoute'
import { ProtectedRoute } from './auth/ProtectedRoute'
import { AppLayout } from './components/AppLayout'
import { ConsentPage } from './pages/ConsentPage'
import { DayPassPage } from './pages/DayPassPage'
import { DrinkPage } from './pages/DrinkPage'
import { EditMemberPage } from './pages/EditMemberPage'
import { HomePage } from './pages/HomePage'
import { InvitationPage } from './pages/InvitationPage'
import { LoginPage } from './pages/LoginPage'
import { MemberPage } from './pages/MemberPage'
import { MembersPage } from './pages/MembersPage'
import { NewMemberPage } from './pages/NewMemberPage'
import { PayBalancePage } from './pages/PayBalancePage'
import { PhotoPage } from './pages/PhotoPage'
import { PickMemberPage } from './pages/PickMemberPage'
import { RegisterPaymentPage } from './pages/RegisterPaymentPage'
import { ReportsPage } from './pages/ReportsPage'
import { SettingsPage } from './pages/SettingsPage'

/** Mapa de pantallas. Todo lo que está dentro de ProtectedRoute pide sesión. /permiso y /empleado se abren con un QR. */
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/permiso" element={<ConsentPage />} />
      <Route path="/empleado" element={<InvitationPage />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route index element={<HomePage />} />
          <Route path="socios" element={<MembersPage />} />
          <Route path="socios/nuevo" element={<NewMemberPage />} />
          <Route path="socios/:id/editar" element={<EditMemberPage />} />
          <Route path="socios/:id/foto" element={<PhotoPage />} />
          <Route path="socios/:id/pago" element={<RegisterPaymentPage />} />
          <Route path="socios/:id/saldo" element={<PayBalancePage />} />
          <Route path="pagos/nuevo" element={<PickMemberPage />} />
          <Route path="pagos/dia" element={<DayPassPage />} />
          <Route path="pagos/bebida" element={<DrinkPage />} />
          <Route element={<AdminRoute />}>
            <Route path="reportes" element={<ReportsPage />} />
            <Route path="configuracion" element={<SettingsPage />} />
          </Route>
          <Route path="socios/:id" element={<MemberPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
