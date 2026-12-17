import { Navigate, NavLink, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import { useEffect, useState } from 'react'
import AuthPage from '../features/auth/AuthPage'
import DashboardPage, { roleLabels, type ClientRole } from '../features/dashboard/DashboardPage'
import HealthMetricsPage from '../features/healthmetrics/HealthMetricsPage'
import PatientProfilePage from '../features/patient/PatientProfilePage'
import DoctorDiscoveryPage from '../features/patient/DoctorDiscoveryPage'
import PatientAppointmentsPage from '../features/patient/PatientAppointmentsPage'
import PatientVisitsPage from '../features/patient/PatientVisitsPage'
import PatientResultsPage from '../features/patient/PatientResultsPage'
import PatientRemindersPage from '../features/patient/PatientRemindersPage'
import PatientMedicationRemindersPage from '../features/patient/PatientMedicationRemindersPage'
import PatientNotificationsPage from '../features/patient/PatientNotificationsPage'
import PatientDepositsPage from '../features/patient/PatientDepositsPage'
import DoctorSchedulePage from '../features/doctor/DoctorSchedulePage'
import DoctorAppointmentsPage from '../features/doctor/DoctorAppointmentsPage'
import DoctorMedicalRecordsPage from '../features/doctor/DoctorMedicalRecordsPage'
import DoctorPrescriptionsPage from '../features/doctor/DoctorPrescriptionsPage'
import DoctorFollowUpsPage from '../features/doctor/DoctorFollowUpsPage'
import AdminSpecialtiesPage from '../features/admin/AdminSpecialtiesPage'
import AdminDoctorsPage from '../features/admin/AdminDoctorsPage'
import AdminPatientsPage from '../features/admin/AdminPatientsPage'
import AdminCatalogPage from '../features/admin/AdminCatalogPage'
import AdminDepositsPage from '../features/admin/AdminDepositsPage'
import { clearSession, getSession, onUnauthorized, type ClientSession } from '../shared/api/http'
import { logout } from '../shared/api/auth'
import { initials } from '../shared/format'

const roleOf = (session: ClientSession): ClientRole => {
  if (session.roles.includes('admin')) return 'admin'
  if (session.roles.includes('doctor')) return 'doctor'
  return 'patient'
}

const roleNavigation: Record<ClientRole, { to: string; label: string; icon: string }[]> = {
  patient: [
    { to: '/', label: 'Tổng quan', icon: '⌂' },
    { to: '/doctor-search', label: 'Tìm bác sĩ', icon: '⌕' },
    { to: '/booking', label: 'Đặt lịch khám', icon: '+' },
    { to: '/appointments', label: 'Lịch hẹn', icon: '◷' },
    { to: '/deposits', label: 'Đặt cọc & QR', icon: '▤' },
    { to: '/visits', label: 'Lịch sử khám', icon: '▣' },
    { to: '/results', label: 'Kết quả & đơn thuốc', icon: '◫' },
    { to: '/reminders', label: 'Nhắc lịch khám', icon: '◌' },
    { to: '/medication-reminders', label: 'Nhắc uống thuốc', icon: '♥' },
    { to: '/health-metrics', label: 'Chỉ số sức khỏe', icon: '⌁' },
    { to: '/notifications', label: 'Thông báo', icon: '♢' },
  ],
  doctor: [
    { to: '/', label: 'Tổng quan', icon: '⌂' },
    { to: '/doctor-schedule', label: 'Lịch làm việc', icon: '▦' },
    { to: '/doctor-appointments', label: 'Duyệt lịch hẹn', icon: '◷' },
    { to: '/medical-records', label: 'Tiền sử & Bệnh án', icon: '▣' },
    { to: '/prescriptions', label: 'Kê đơn thuốc', icon: '◫' },
    { to: '/followups', label: 'Chỉ định tái khám', icon: '↻' },
  ],
  admin: [
    { to: '/', label: 'Tổng quan', icon: '⌂' },
    { to: '/specialties', label: 'Chuyên khoa', icon: '✦' },
    { to: '/doctors', label: 'Đội ngũ bác sĩ', icon: '♧' },
    { to: '/patients', label: 'Tài khoản bệnh nhân', icon: '◎' },
    { to: '/admin-deposits', label: 'Đặt cọc & QR', icon: '▤' },
    { to: '/catalog', label: 'Cơ sở & Danh mục thuốc', icon: '▣' },
  ],
}

function SidebarContent({
  session,
  role,
  onNavigate,
}: {
  session: ClientSession
  role: ClientRole
  onNavigate?: () => void
}) {
  const [busy, setBusy] = useState(false)

  async function signOut() {
    setBusy(true)
    try {
      await logout()
    } finally {
      setBusy(false)
      clearSession()
    }
  }

  return (
    <>
      <div className="brand">
        <span className="brand-mark">✦</span>
        <span>
          Medi<span>Care</span>
        </span>
      </div>
      <div className="profile-mini">
        <div className="avatar">{initials(session.fullName)}</div>
        <div>
          <strong>{session.fullName}</strong>
          <small>{roleLabels[role]}</small>
        </div>
      </div>
      <nav aria-label="Điều hướng chính">
        <span className="nav-label">CHỨC NĂNG · {roleLabels[role].toUpperCase()}</span>
        {roleNavigation[role].map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.to === '/'}
            onClick={onNavigate}
            className={({ isActive }) => (isActive ? 'nav-item active' : 'nav-item')}
          >
            <span className="nav-icon">{item.icon}</span>
            {item.label}
          </NavLink>
        ))}
        {role === 'patient' && (
          <>
            <span className="nav-label nav-label-later">TÀI KHOẢN</span>
            <NavLink
              to="/profile"
              onClick={onNavigate}
              className={({ isActive }) => (isActive ? 'nav-item active' : 'nav-item')}
            >
              <span className="nav-icon">◎</span>Hồ sơ của tôi
            </NavLink>
          </>
        )}
      </nav>
      <div className="sidebar-footer">
        <div className="help-card">
          <span>✧</span>
          <div>
            <strong>Phiên bảo mật</strong>
            <small>{session.email}</small>
          </div>
        </div>
        <button className="logout-button" disabled={busy} onClick={() => void signOut()}>
          ↪ <span>{busy ? 'Đang đăng xuất…' : 'Đăng xuất'}</span>
        </button>
      </div>
    </>
  )
}

function ForbiddenPage() {
  return (
    <div className="page-content">
      <div className="state-card error-state">
        <strong>Không có quyền truy cập</strong>
        <span>Vai trò của tài khoản hiện tại không được phép mở trang này.</span>
      </div>
    </div>
  )
}

function AppShell({ session }: { session: ClientSession }) {
  const location = useLocation()
  const navigate = useNavigate()
  const role = roleOf(session)
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)

  const allLabels = Object.values(roleNavigation)
    .flat()
    .concat({ to: '/profile', label: 'Hồ sơ của tôi', icon: '◎' })
  const active = allLabels.find((item) => item.to === location.pathname)?.label ?? 'MediCare'

  const guard = (expected: ClientRole, element: React.ReactElement) => (role === expected ? element : <ForbiddenPage />)

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <SidebarContent session={session} role={role} />
      </aside>

      {mobileMenuOpen && (
        <div className="drawer-backdrop" onMouseDown={(e) => e.target === e.currentTarget && setMobileMenuOpen(false)}>
          <aside className="drawer mobile-nav-drawer">
            <SidebarContent session={session} role={role} onNavigate={() => setMobileMenuOpen(false)} />
          </aside>
        </div>
      )}

      <main className="main">
        <header className="mobile-header">
          <button className="mobile-menu" aria-label="Mở menu" onClick={() => setMobileMenuOpen(true)}>
            ☰
          </button>
          <div className="mobile-brand">
            <span className="brand-mark">✦</span>MediCare
          </div>
          <button
            className="mobile-avatar"
            onClick={() => navigate(role === 'patient' ? '/profile' : '/')}
            aria-label="Hồ sơ"
          >
            {initials(session.fullName)}
          </button>
        </header>

        <div className="topbar">
          <span className="breadcrumb">
            Trang chủ <span>/</span> {active}
          </span>
          <div className="topbar-actions">
            {role === 'patient' && (
              <button className="notification-button" aria-label="Thông báo" onClick={() => navigate('/notifications')}>
                ♢
              </button>
            )}
            <div className="topbar-date">{new Intl.DateTimeFormat('vi-VN').format(new Date())}</div>
          </div>
        </div>

        <Routes>
          <Route path="/" element={<DashboardPage session={session} role={role} />} />

          {/* Patient routes */}
          <Route path="/profile" element={guard('patient', <PatientProfilePage />)} />
          <Route path="/doctor-search" element={guard('patient', <DoctorDiscoveryPage />)} />
          <Route path="/booking" element={guard('patient', <PatientAppointmentsPage openBookingByDefault />)} />
          <Route path="/appointments" element={guard('patient', <PatientAppointmentsPage />)} />
          <Route path="/deposits" element={guard('patient', <PatientDepositsPage />)} />
          <Route path="/visits" element={guard('patient', <PatientVisitsPage />)} />
          <Route path="/results" element={guard('patient', <PatientResultsPage />)} />
          <Route path="/reminders" element={guard('patient', <PatientRemindersPage />)} />
          <Route path="/medication-reminders" element={guard('patient', <PatientMedicationRemindersPage />)} />
          <Route path="/health-metrics" element={guard('patient', <HealthMetricsPage />)} />
          <Route path="/notifications" element={guard('patient', <PatientNotificationsPage />)} />

          {/* Doctor routes */}
          <Route path="/doctor-schedule" element={guard('doctor', <DoctorSchedulePage />)} />
          <Route path="/doctor-appointments" element={guard('doctor', <DoctorAppointmentsPage />)} />
          <Route path="/medical-records" element={guard('doctor', <DoctorMedicalRecordsPage />)} />
          <Route path="/prescriptions" element={guard('doctor', <DoctorPrescriptionsPage />)} />
          <Route path="/followups" element={guard('doctor', <DoctorFollowUpsPage />)} />

          {/* Admin routes */}
          <Route path="/specialties" element={guard('admin', <AdminSpecialtiesPage />)} />
          <Route path="/doctors" element={guard('admin', <AdminDoctorsPage />)} />
          <Route path="/patients" element={guard('admin', <AdminPatientsPage />)} />
          <Route path="/admin-deposits" element={guard('admin', <AdminDepositsPage />)} />
          <Route path="/catalog" element={guard('admin', <AdminCatalogPage />)} />

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  )
}

function AuthGate() {
  const [session, setSession] = useState<ClientSession | null>(() => getSession())
  useEffect(() => {
    const refresh = () => setSession(getSession())
    window.addEventListener('medicare-auth-changed', refresh)
    onUnauthorized(clearSession)
    return () => {
      window.removeEventListener('medicare-auth-changed', refresh)
      onUnauthorized(null)
    }
  }, [])
  return session ? <AppShell session={session} /> : <Navigate to="/login" replace />
}

export default function App() {
  const [session, setSession] = useState<ClientSession | null>(() => getSession())
  useEffect(() => {
    const refresh = () => setSession(getSession())
    window.addEventListener('medicare-auth-changed', refresh)
    return () => window.removeEventListener('medicare-auth-changed', refresh)
  }, [])
  return (
    <Routes>
      <Route path="/login" element={session ? <Navigate to="/" replace /> : <AuthPage />} />
      <Route path="*" element={<AuthGate />} />
    </Routes>
  )
}
