import { Navigate, NavLink, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import { useEffect, useState } from 'react'
import HealthMetricsPage from '../features/healthmetrics/HealthMetricsPage'
import FeatureWorkspacePage from '../features/catalog/FeatureWorkspacePage'
import { featureDefinitions, roleLabels, roleNavigation, type ClientRole } from '../features/catalog/catalog'
import AuthPage from '../features/auth/AuthPage'
import { clearSession, getSession, onUnauthorized, type ClientSession } from '../shared/api/http'
import { logout } from '../shared/api/auth'

const roleOf = (session: ClientSession): ClientRole => {
  if (session.roles.includes('admin')) return 'admin'
  if (session.roles.includes('doctor')) return 'doctor'
  return 'patient'
}

function Dashboard({ session, role }: { session: ClientSession; role: ClientRole }) {
  const navigate = useNavigate()
  const today = new Intl.DateTimeFormat('vi-VN', { weekday: 'long', day: '2-digit', month: '2-digit' }).format(new Date())
  const nextPath = role === 'patient' ? '/health-metrics' : role === 'doctor' ? '/doctor-appointments' : '/patients'
  return <div className="page-content"><div className="welcome"><div><span className="eyebrow">{today.toUpperCase()}</span><h1>{role === 'patient' ? <>Chào buổi sáng, <span>{session.fullName}.</span></> : role === 'doctor' ? <>Chào bác sĩ, <span>{session.fullName}.</span></> : <>Xin chào, <span>{session.fullName}.</span></>}</h1><p className="lead">{role === 'patient' ? 'Dữ liệu sức khỏe của bạn được lấy trực tiếp từ MediCare.' : 'Các thao tác được giới hạn theo quyền của phiên đăng nhập.'}</p></div><div className="sun-mark">☼</div></div><div className="dashboard-grid"><div className="next-card"><div><span className="eyebrow">TIẾP THEO</span><h2>{role === 'patient' ? 'Ghi nhận chỉ số hôm nay' : role === 'doctor' ? 'Xem lịch hẹn hôm nay' : 'Kiểm tra tài khoản'}</h2><p>Chọn một workspace để tải dữ liệu mới nhất từ backend.</p><button className="button primary" onClick={() => navigate(nextPath)}>Mở workspace <span>→</span></button></div><div className="mini-illustration"><span>{role === 'patient' ? '♥' : role === 'doctor' ? '✚' : '✦'}</span></div></div><div className="quote-card"><span className="quote-mark">“</span><p>Phiên hiện tại: {session.email}</p><span className="quote-author">— {roleLabels[role]}</span></div></div><div className="dashboard-coverage"><span className="eyebrow">API SESSION</span><strong>{session.roles.join(', ')}</strong><span>Danh tính và quyền do backend cung cấp</span></div></div>
}

function Sidebar({ session, role }: { session: ClientSession; role: ClientRole }) {
  const [busy, setBusy] = useState(false)
  async function signOut() {
    setBusy(true)
    try { await logout() } finally { setBusy(false); clearSession() }
  }
  return <aside className="sidebar"><div className="brand"><span className="brand-mark">✦</span><span>Medi<span>Care</span></span></div><div className="profile-mini"><div className="avatar">{session.fullName.slice(0, 2).toUpperCase()}</div><div><strong>{session.fullName}</strong><small>{roleLabels[role]}</small></div><span className="chevron">⌄</span></div><nav aria-label="Điều hướng chính"><span className="nav-label">WORKSPACE · {roleLabels[role].toUpperCase()}</span>{roleNavigation[role].map((item) => <NavLink key={item.to} to={item.to} end={item.to === '/'} className={({ isActive }) => isActive ? 'nav-item active' : 'nav-item'}><span className="nav-icon">{item.icon}</span>{item.label}</NavLink>)}<span className="nav-label nav-label-later">CÁ NHÂN</span><NavLink to="/profile" className="nav-item"><span className="nav-icon">◎</span>Hồ sơ của tôi</NavLink></nav><div className="sidebar-footer"><div className="help-card"><span>✧</span><div><strong>Phiên bảo mật</strong><small>{session.email}</small></div></div><button className="logout-button" disabled={busy} onClick={() => void signOut()}>↪ <span>{busy ? 'Đang đăng xuất…' : 'Đăng xuất'}</span></button></div></aside>
}

function ForbiddenPage() {
  return <div className="page-content"><div className="state-card error-state"><strong>Không có quyền truy cập</strong><span>Role của phiên hiện tại không được phép mở workspace này.</span></div></div>
}

function AppShell({ session }: { session: ClientSession }) {
  const location = useLocation()
  const role = roleOf(session)
  const navigate = useNavigate()
  const allLabels = Object.values(roleNavigation).flat().concat({ to: '/profile', label: 'Hồ sơ của tôi', icon: '◎' })
  const active = allLabels.find((item) => item.to === location.pathname)?.label ?? featureDefinitions[location.pathname.slice(1)]?.title ?? 'MediCare'
  const workspace = (id: string) => {
    const feature = featureDefinitions[id]
    return feature.role === role ? <FeatureWorkspacePage feature={feature} /> : <ForbiddenPage />
  }
  return <div className="app-shell"><Sidebar session={session} role={role} /><main className="main"><header className="mobile-header"><button className="mobile-menu" aria-label="Mở menu">☰</button><div className="mobile-brand"><span className="brand-mark">✦</span>MediCare</div><button className="mobile-avatar">{session.fullName.slice(0, 2).toUpperCase()}</button></header><div className="topbar"><span className="breadcrumb">Trang chủ <span>/</span> {active}</span><div className="topbar-actions"><button className="notification-button" aria-label="Thông báo" onClick={() => navigate('/notifications')}>♢<span /></button><div className="topbar-date">{new Intl.DateTimeFormat('vi-VN').format(new Date())}</div></div></div><Routes><Route path="/" element={<Dashboard session={session} role={role} />} /><Route path="/health-metrics" element={role === 'patient' ? <HealthMetricsPage /> : <ForbiddenPage />} /><Route path="/profile" element={workspace('profile')} /><Route path="/specialties" element={workspace('specialties')} /><Route path="/doctors" element={workspace('doctors')} /><Route path="/patients" element={workspace('patients')} /><Route path="/doctor-search" element={workspace('doctor-search')} /><Route path="/booking" element={workspace('booking')} /><Route path="/appointments" element={workspace('appointments')} /><Route path="/visits" element={workspace('visits')} /><Route path="/results" element={workspace('results')} /><Route path="/reminders" element={workspace('reminders')} /><Route path="/medication-reminders" element={workspace('medication-reminders')} /><Route path="/doctor-schedule" element={workspace('doctor-schedule')} /><Route path="/doctor-appointments" element={workspace('doctor-appointments')} /><Route path="/medical-records" element={workspace('medical-records')} /><Route path="/prescriptions" element={workspace('prescriptions')} /><Route path="/followups" element={workspace('followups')} /><Route path="/notifications" element={workspace('notifications')} /></Routes></main></div>
}

function AuthGate() {
  const [session, setSession] = useState<ClientSession | null>(() => getSession())
  useEffect(() => {
    const refresh = () => setSession(getSession())
    window.addEventListener('medicare-auth-changed', refresh)
    onUnauthorized(clearSession)
    return () => { window.removeEventListener('medicare-auth-changed', refresh); onUnauthorized(null) }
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
  return <Routes><Route path="/login" element={session ? <Navigate to="/" replace /> : <AuthPage />} /><Route path="*" element={<AuthGate />} /></Routes>
}
