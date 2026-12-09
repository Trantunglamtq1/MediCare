import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  confirmDoctorAppointment,
  listDoctorAppointments,
  rejectDoctorAppointment,
  type DoctorAppointment,
} from '../../shared/api/doctor'
import { formatTimeRange, statusLabel } from '../../shared/format'
import { DetailGrid, Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'

export default function DoctorAppointmentsPage() {
  const navigate = useNavigate()
  const [appointments, setAppointments] = useState<DoctorAppointment[]>([])
  const [statusFilter, setStatusFilter] = useState('')
  const [daysRange, setDaysRange] = useState(180)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [detail, setDetail] = useState<DoctorAppointment | null>(null)
  const [rejectTarget, setRejectTarget] = useState<DoctorAppointment | null>(null)
  const [rejectReason, setRejectReason] = useState('')
  const [busy, setBusy] = useState(false)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const now = Math.floor(Date.now() / 1000)
      setAppointments(await listDoctorAppointments(now - 30 * 86400, now + daysRange * 86400, statusFilter || undefined))
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh sách lịch hẹn.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [statusFilter, daysRange])

  async function handleConfirm(appt: DoctorAppointment) {
    setBusy(true)
    setError('')
    try {
      await confirmDoctorAppointment(appt.id, appt.version)
      setToast(`Đã xác nhận lịch hẹn ${appt.code}.`)
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể xác nhận lịch hẹn.')
    } finally {
      setBusy(false)
    }
  }

  async function handleRejectSubmit(event: FormEvent) {
    event.preventDefault()
    if (!rejectTarget) return
    setBusy(true)
    setError('')
    try {
      await rejectDoctorAppointment(rejectTarget.id, rejectTarget.version, rejectReason.trim() || 'Bác sĩ không thể tiếp nhận khung giờ này')
      setRejectTarget(null)
      setRejectReason('')
      setToast('Đã từ chối lịch hẹn và giải phóng khung giờ.')
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể từ chối lịch hẹn.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="LỊCH KHÁM ĐƯỢC PHÂN CÔNG"
        title="Duyệt lịch hẹn bệnh nhân"
        description="Xem lịch đặt của bệnh nhân, xác nhận hoặc từ chối có lý do, và mở thẳng hồ sơ bệnh án."
        actions={
          <button className="button secondary" onClick={() => void load()}>
            Làm mới
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      <section className="records-section">
        <div className="section-heading">
          <div>
            <span className="eyebrow">DANH SÁCH LỊCH HẸN</span>
            <h2>Lịch khám ({appointments.length})</h2>
          </div>
          <div className="list-tools">
            <select
              className="filter-select"
              aria-label="Lọc trạng thái"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
            >
              <option value="">Tất cả trạng thái</option>
              <option value="booked">Chờ xác nhận</option>
              <option value="confirmed">Đã xác nhận</option>
              <option value="completed">Hoàn tất</option>
              <option value="cancelled">Đã huỷ</option>
            </select>
            <select
              className="filter-select"
              aria-label="Khoảng thời gian"
              value={daysRange}
              onChange={(e) => setDaysRange(Number(e.target.value))}
            >
              <option value={30}>30 ngày tới</option>
              <option value={90}>90 ngày tới</option>
              <option value={180}>6 tháng tới</option>
              <option value={365}>1 năm tới</option>
            </select>
          </div>
        </div>

        {loading && <LoadingCard text="Đang tải lịch hẹn của bác sĩ..." />}
        {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
        {!loading && !error && appointments.length === 0 && (
          <EmptyCard
            title="Chưa có lịch hẹn nào trong khoảng thời gian này"
            description="Thử mở rộng khoảng ngày hoặc bỏ lọc trạng thái."
          />
        )}

        {!loading && !error && appointments.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Mã lịch</th>
                  <th>Thời gian khám</th>
                  <th>Bệnh nhân</th>
                  <th>Lý do khám</th>
                  <th>Trạng thái</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {appointments.map((appt) => {
                  const isPending = ['booked', 'pending', 'pending_confirmation', 'requested'].includes(appt.status.toLowerCase())
                  const canChart = ['booked', 'confirmed', 'completed', 'pending_confirmation'].includes(appt.status.toLowerCase())
                  return (
                    <tr key={appt.id}>
                      <td><strong>{appt.code}</strong></td>
                      <td>{formatTimeRange(appt.startsAt, appt.endsAt)}</td>
                      <td>Bệnh nhân #{appt.patientId}</td>
                      <td className="note-cell">{appt.reason || '—'}</td>
                      <td><StatusPill status={appt.status} /></td>
                      <td>
                        <div className="row-actions">
                          <button className="link-button" onClick={() => setDetail(appt)}>Chi tiết</button>
                          {isPending && (
                            <>
                              <button className="link-button" disabled={busy} onClick={() => void handleConfirm(appt)}>
                                Xác nhận
                              </button>
                              <button
                                className="link-button danger-link"
                                disabled={busy}
                                onClick={() => {
                                  setRejectTarget(appt)
                                  setRejectReason('')
                                }}
                              >
                                Từ chối
                              </button>
                            </>
                          )}
                          {canChart && (
                            <button
                              className="link-button"
                              onClick={() => navigate(`/medical-records?appointmentId=${appt.id}&patientId=${appt.patientId}`)}
                            >
                              Bệnh án
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {detail && (
        <Drawer eyebrow="CHI TIẾT LỊCH HẸN" title={detail.code} onClose={() => setDetail(null)}>
          <DetailGrid
            items={[
              { label: 'Mã lịch hẹn', value: detail.code },
              { label: 'Bệnh nhân', value: `Bệnh nhân #${detail.patientId}` },
              { label: 'Thời gian', value: formatTimeRange(detail.startsAt, detail.endsAt) },
              { label: 'Trạng thái', value: statusLabel(detail.status) },
              { label: 'Lý do khám', value: detail.reason },
            ]}
          />
          <div className="drawer-actions">
            <button className="button secondary" onClick={() => setDetail(null)}>Đóng</button>
            <button
              className="button primary"
              onClick={() => navigate(`/medical-records?appointmentId=${detail.id}&patientId=${detail.patientId}`)}
            >
              Mở hồ sơ bệnh án
            </button>
          </div>
        </Drawer>
      )}

      {rejectTarget && (
        <Drawer eyebrow="TỪ CHỐI LỊCH HẸN" title={rejectTarget.code} onClose={() => setRejectTarget(null)}>
          <form className="metric-form drawer-form" onSubmit={handleRejectSubmit}>
            <p className="lead">Khung giờ {formatTimeRange(rejectTarget.startsAt, rejectTarget.endsAt)} sẽ được giải phóng sau khi từ chối.</p>
            <label>
              Lý do từ chối
              <textarea
                required
                rows={3}
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
                placeholder="Nhập lý do gửi lại cho lịch hẹn..."
              />
            </label>
            <div className="drawer-actions">
              <button type="button" className="button secondary" onClick={() => setRejectTarget(null)}>Huỷ</button>
              <button type="submit" className="button primary" disabled={busy}>
                {busy ? 'Đang xử lý...' : 'Xác nhận từ chối'}
              </button>
            </div>
          </form>
        </Drawer>
      )}
    </div>
  )
}
