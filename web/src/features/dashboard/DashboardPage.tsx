import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import type { ClientSession } from '../../shared/api/http'
import { listPatientAppointments, listMedicationReminders, listNotifications } from '../../shared/api/patient'
import { listDoctorAppointments, listDoctorWorkShifts, listDoctorFollowUps } from '../../shared/api/doctor'
import { listAdminDoctors, listAdminPatients, listAdminSpecialties } from '../../shared/api/admin'
import { ApiHealthMetricsRepository } from '../../shared/api/healthMetrics'
import { formatTimeRange } from '../../shared/format'
import { StatusPill } from '../../shared/components/UiPrimitives'

export type ClientRole = 'patient' | 'doctor' | 'admin'

export const roleLabels: Record<ClientRole, string> = {
  patient: 'Bệnh nhân',
  doctor: 'Bác sĩ',
  admin: 'Quản trị viên',
}

type Stats = {
  card1Label: string
  card1Value: string
  card1Sub: string
  card2Label: string
  card2Value: string
  card2Sub: string
  card3Label: string
  card3Value: string
  card3Sub: string
  nextTitle: string
  nextDesc: string
  nextPath: string
  nextCta: string
  highlight?: { title: string; subtitle: string; status: string }
}

export default function DashboardPage({ session, role }: { session: ClientSession; role: ClientRole }) {
  const navigate = useNavigate()
  const [stats, setStats] = useState<Stats | null>(null)
  const today = new Intl.DateTimeFormat('vi-VN', { weekday: 'long', day: '2-digit', month: '2-digit', year: 'numeric' }).format(new Date())

  useEffect(() => {
    let active = true
    async function load() {
      if (role === 'patient') {
        const [appts, meds, notifs, metrics] = await Promise.all([
          listPatientAppointments().catch(() => []),
          listMedicationReminders().catch(() => ({ items: [], total: 0 })),
          listNotifications().catch(() => ({ items: [], total: 0 })),
          new ApiHealthMetricsRepository().list().catch(() => ({ items: [], total: 0 })),
        ])
        if (!active) return
        const now = Math.floor(Date.now() / 1000)
        const upcomingList = appts
          .filter((a) => !['cancelled', 'canceled', 'rejected', 'completed', 'no_show'].includes(a.status.toLowerCase()) && a.endsAt >= now)
          .sort((a, b) => a.startsAt - b.startsAt)
        const upcoming = upcomingList[0]
        const unread = notifs.items.filter((n) => !n.readAt).length
        const activePlans = meds.items.filter((p) => p.status.toLowerCase() === 'active').length
        const latestMetric = metrics.items[0]
        const latestMetricDisplay = latestMetric
          ? latestMetric.valueSecondary !== null && latestMetric.valueSecondary !== undefined
            ? `${latestMetric.valuePrimary}/${latestMetric.valueSecondary} ${latestMetric.unit}`
            : `${latestMetric.valuePrimary} ${latestMetric.unit}`
          : null
        setStats({
          card1Label: 'Lịch hẹn sắp tới',
          card1Value: `${upcomingList.length}`,
          card1Sub: upcoming ? formatTimeRange(upcoming.startsAt, upcoming.endsAt) : 'Chưa có lịch hẹn sắp tới',
          card2Label: 'Kế hoạch uống thuốc',
          card2Value: `${activePlans} đang chạy`,
          card2Sub: `${meds.items.length} kế hoạch tổng cộng`,
          card3Label: 'Thông báo chưa đọc',
          card3Value: `${unread}`,
          card3Sub: latestMetricDisplay ? `Chỉ số gần nhất: ${latestMetricDisplay}` : 'Chưa ghi nhận chỉ số',
          nextTitle: upcoming ? 'Theo dõi lịch khám sắp tới' : 'Đặt lịch khám mới',
          nextDesc: upcoming
            ? `Mã lịch ${upcoming.code} · ${formatTimeRange(upcoming.startsAt, upcoming.endsAt)}`
            : 'Tìm bác sĩ theo chuyên khoa, chọn khung giờ trống và đặt lịch nhanh chóng.',
          nextPath: upcoming ? '/appointments' : '/doctor-search',
          nextCta: upcoming ? 'Xem lịch hẹn' : 'Tìm bác sĩ',
          highlight: upcoming
            ? { title: upcoming.code, subtitle: upcoming.reason || 'Khám theo lịch hẹn', status: upcoming.status }
            : undefined,
        })
      } else if (role === 'doctor') {
        const [appts, shifts, followUps] = await Promise.all([
          listDoctorAppointments().catch(() => []),
          listDoctorWorkShifts().catch(() => []),
          listDoctorFollowUps().catch(() => []),
        ])
        if (!active) return
        const pending = appts.filter((a) => ['booked', 'pending', 'pending_confirmation', 'requested'].includes(a.status.toLowerCase()))
        setStats({
          card1Label: 'Lịch hẹn chờ duyệt',
          card1Value: `${pending.length}`,
          card1Sub: `${appts.length} lịch hẹn trong khoảng theo dõi`,
          card2Label: 'Ca làm việc đang mở',
          card2Value: `${shifts.filter((s) => s.status.toLowerCase() !== 'cancelled').length}`,
          card2Sub: `${shifts.length} tổng số ca làm việc`,
          card3Label: 'Chỉ định tái khám',
          card3Value: `${followUps.length}`,
          card3Sub: 'Lịch tái khám đã lập cho bệnh nhân',
          nextTitle: pending.length > 0 ? 'Xác nhận lịch hẹn đang chờ' : 'Quản lý lịch làm việc',
          nextDesc:
            pending.length > 0
              ? `Có ${pending.length} lịch hẹn của bệnh nhân cần bác sĩ xác nhận hoặc phản hồi.`
              : 'Thiết lập khung giờ làm việc mới hoặc mở hồ sơ bệnh án của bệnh nhân.',
          nextPath: pending.length > 0 ? '/doctor-appointments' : '/doctor-schedule',
          nextCta: pending.length > 0 ? 'Duyệt lịch hẹn' : 'Mở lịch làm việc',
        })
      } else {
        const [specs, docs, pats] = await Promise.all([
          listAdminSpecialties().catch(() => ({ items: [], total: 0 })),
          listAdminDoctors().catch(() => ({ items: [], total: 0 })),
          listAdminPatients().catch(() => ({ items: [], total: 0 })),
        ])
        if (!active) return
        setStats({
          card1Label: 'Chuyên khoa',
          card1Value: `${specs.total}`,
          card1Sub: 'Danh mục chuyên khoa hoạt động',
          card2Label: 'Đội ngũ bác sĩ',
          card2Value: `${docs.total}`,
          card2Sub: `${docs.items.filter((d) => d.status === 'active').length} đang hoạt động`,
          card3Label: 'Tài khoản bệnh nhân',
          card3Value: `${pats.total}`,
          card3Sub: `${pats.items.filter((p) => p.status === 'active').length} đang hoạt động`,
          nextTitle: 'Quản trị hệ thống MediCare',
          nextDesc: 'Quản lý chuyên khoa, tài khoản bác sĩ, tài khoản bệnh nhân và danh mục cơ sở/thuốc.',
          nextPath: '/doctors',
          nextCta: 'Quản lý bác sĩ',
        })
      }
    }
    void load()
    return () => {
      active = false
    }
  }, [role])

  return (
    <div className="page-content">
      <div className="welcome">
        <div>
          <span className="eyebrow">{today.toUpperCase()}</span>
          <h1>
            {role === 'patient' ? (
              <>
                Xin chào, <span>{session.fullName}.</span>
              </>
            ) : role === 'doctor' ? (
              <>
                Chào bác sĩ, <span>{session.fullName}.</span>
              </>
            ) : (
              <>
                Quản trị viên, <span>{session.fullName}.</span>
              </>
            )}
          </h1>
          <p className="lead">
            {role === 'patient'
              ? 'Theo dõi lịch khám, kết quả bệnh án, nhắc uống thuốc và chỉ số sức khỏe của bạn.'
              : role === 'doctor'
                ? 'Quản lý ca làm việc, duyệt lịch hẹn, lập bệnh án, kê đơn và hẹn tái khám.'
                : 'Quản lý danh mục chuyên khoa, bác sĩ, tài khoản bệnh nhân và cơ sở y tế.'}
          </p>
        </div>
        <div className="sun-mark">✦</div>
      </div>

      {stats && (
        <>
          <section className="metric-summary" aria-label="Tổng quan nhanh">
            <article className="summary-card accent-teal">
              <div className="summary-icon">◷</div>
              <div>
                <span>{stats.card1Label}</span>
                <strong>{stats.card1Value}</strong>
                <small>{stats.card1Sub}</small>
              </div>
            </article>
            <article className="summary-card accent-lilac">
              <div className="summary-icon">♥</div>
              <div>
                <span>{stats.card2Label}</span>
                <strong>{stats.card2Value}</strong>
                <small>{stats.card2Sub}</small>
              </div>
            </article>
            <article className="summary-card accent-peach">
              <div className="summary-icon">♢</div>
              <div>
                <span>{stats.card3Label}</span>
                <strong>{stats.card3Value}</strong>
                <small>{stats.card3Sub}</small>
              </div>
            </article>
          </section>

          <div className="dashboard-grid">
            <div className="next-card">
              <div>
                <span className="eyebrow">GỢI Ý TIẾP THEO</span>
                <h2>{stats.nextTitle}</h2>
                <p>{stats.nextDesc}</p>
                <button className="button primary" onClick={() => navigate(stats.nextPath)}>
                  {stats.nextCta} <span>→</span>
                </button>
              </div>
              <div className="mini-illustration">
                <span>{role === 'patient' ? '♥' : role === 'doctor' ? '✚' : '✦'}</span>
              </div>
            </div>

            <div className="quote-card">
              <span className="eyebrow">THÔNG TIN PHIÊN</span>
              <p>{session.fullName}</p>
              <div className="session-meta">
                <span>{session.email}</span>
                <span className="role-badge">{roleLabels[role]}</span>
              </div>
              {stats.highlight && (
                <div className="highlight-box">
                  <strong>{stats.highlight.title}</strong>
                  <span>{stats.highlight.subtitle}</span>
                  <StatusPill status={stats.highlight.status} />
                </div>
              )}
            </div>
          </div>
        </>
      )}
    </div>
  )
}
