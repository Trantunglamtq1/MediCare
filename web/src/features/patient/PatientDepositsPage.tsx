import { useEffect, useState, type FormEvent } from 'react'
import {
  createAppointmentDeposit,
  getPatientDepositSettings,
  listPatientDeposits,
  type DepositOrder,
  type DepositSettings,
} from '../../shared/api/deposits'
import { listPatientAppointments, type PatientAppointment } from '../../shared/api/patient'
import { depositStatusLabel, formatDateTime, formatTimeRange, formatVnd } from '../../shared/format'
import { Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'
import { DepositQrCard } from '../../shared/components/QrCodeCard'

export default function PatientDepositsPage() {
  const [deposits, setDeposits] = useState<DepositOrder[]>([])
  const [appointments, setAppointments] = useState<PatientAppointment[]>([])
  const [settings, setSettings] = useState<DepositSettings | null>(null)
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [selected, setSelected] = useState<DepositOrder | null>(null)
  const [showCreate, setShowCreate] = useState(false)
  const [recreateApptId, setRecreateApptId] = useState<number | undefined>(undefined)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [depPage, appts, cfg] = await Promise.all([
        listPatientDeposits(statusFilter || undefined),
        listPatientAppointments().catch(() => []),
        getPatientDepositSettings().catch(() => null),
      ])
      const nowSec = Math.floor(Date.now() / 1000)
      setDeposits(depPage.items)
      setAppointments(appts.filter((a) => ['booked', 'confirmed'].includes(a.status.toLowerCase()) && a.startsAt > nowSec))
      setSettings(cfg)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh sách giao dịch đặt cọc.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [statusFilter])

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="THANH TOÁN VIETQR"
        title="Đặt cọc lịch khám"
        description="Tạo mã VietQR đặt cọc, quét thanh toán nhanh và theo dõi lịch sử giao dịch của bạn."
        actions={
          <button className="button primary" onClick={() => setShowCreate(true)}>
            <span className="button-plus">+</span> Tạo mã QR đặt cọc
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      <section className="records-section">
        <div className="section-heading">
          <div>
            <span className="eyebrow">GIAO DỊCH</span>
            <h2>Lịch sử đặt cọc ({deposits.length})</h2>
          </div>
          <div className="list-tools">
            <select
              className="filter-select"
              aria-label="Lọc trạng thái đặt cọc"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
            >
              <option value="">Tất cả trạng thái</option>
              <option value="pending">Chờ thanh toán</option>
              <option value="paid">Đã thanh toán</option>
              <option value="expired">Hết hạn</option>
              <option value="refunded">Đã hoàn cọc</option>
              <option value="cancelled">Đã huỷ</option>
            </select>
            <button className="button secondary" onClick={() => void load()}>
              Làm mới
            </button>
          </div>
        </div>

        {loading && <LoadingCard text="Đang tải giao dịch đặt cọc..." />}
        {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
        {!loading && !error && deposits.length === 0 && (
          <EmptyCard
            title="Chưa có giao dịch đặt cọc nào"
            description="Tạo mã VietQR cho lịch hẹn của bạn để giữ chỗ và xác nhận thanh toán nhanh."
            action={
              appointments.length > 0 ? (
                <button className="button primary" onClick={() => setShowCreate(true)}>
                  Tạo mã QR ngay
                </button>
              ) : undefined
            }
          />
        )}

        {!loading && !error && deposits.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Mã cọc</th>
                  <th>Lịch hẹn</th>
                  <th>Số tiền</th>
                  <th>Nội dung chuyển khoản</th>
                  <th>Trạng thái</th>
                  <th>Thời gian tạo</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {deposits.map((dep) => (
                  <tr key={dep.id}>
                    <td><strong>{dep.code}</strong></td>
                    <td>{dep.appointmentCode}</td>
                    <td><strong>{formatVnd(dep.amountMinor)}</strong></td>
                    <td>{dep.transferContent}</td>
                    <td><StatusPill status={dep.status} label={depositStatusLabel(dep.status)} /></td>
                    <td>{formatDateTime(dep.createdAt)}</td>
                    <td>
                      <button className="link-button" onClick={() => setSelected(dep)}>
                        {dep.status === 'pending' ? 'Quét mã QR' : 'Xem chi tiết'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {showCreate && (
        <CreateDepositDrawer
          appointments={appointments}
          initialAppointmentId={recreateApptId}
          defaultAmount={settings?.defaultAmountMinor ?? 100000}
          expiryMinutes={settings?.expiryMinutes ?? 15}
          onClose={() => {
            setShowCreate(false)
            setRecreateApptId(undefined)
          }}
          onCreated={async (created) => {
            setShowCreate(false)
            setRecreateApptId(undefined)
            setSelected(created)
            setToast('Đã tạo mã VietQR đặt cọc thành công.')
            await load()
          }}
        />
      )}

      {selected && (
        <Drawer eyebrow="MÃ VIETQR ĐẶT CỌC" title={selected.code} onClose={() => setSelected(null)}>
          <DepositQrCard
            deposit={selected}
            onUpdated={(updated) => {
              setSelected(updated)
              setToast(updated.status === 'paid' ? 'Đã xác nhận thanh toán đặt cọc thành công!' : 'Đã cập nhật trạng thái đặt cọc.')
              void load()
            }}
            onCreateNew={() => {
              setRecreateApptId(selected.appointmentId)
              setSelected(null)
              setShowCreate(true)
            }}
          />
        </Drawer>
      )}
    </div>
  )
}

export function CreateDepositDrawer({
  appointments,
  initialAppointmentId,
  defaultAmount,
  expiryMinutes,
  onClose,
  onCreated,
}: {
  appointments: PatientAppointment[]
  initialAppointmentId?: number
  defaultAmount: number
  expiryMinutes: number
  onClose: () => void
  onCreated: (deposit: DepositOrder) => Promise<void>
}) {
  const [appointmentId, setAppointmentId] = useState(
    initialAppointmentId ? String(initialAppointmentId) : appointments[0] ? String(appointments[0].id) : '',
  )
  const [amount, setAmount] = useState(String(defaultAmount))
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const presets = [100000, 150000, 200000, 300000]

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!Number(appointmentId)) {
      setError('Vui lòng chọn lịch hẹn cần đặt cọc.')
      return
    }
    const amt = Number(amount)
    if (!Number.isFinite(amt) || amt < 10000) {
      setError('Số tiền đặt cọc tối thiểu là 10.000 ₫.')
      return
    }
    if (amt > 100000000) {
      setError('Số tiền đặt cọc tối đa là 100.000.000 ₫.')
      return
    }
    setSaving(true)
    setError('')
    try {
      const created = await createAppointmentDeposit(Number(appointmentId), Math.round(amt))
      await onCreated(created)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tạo mã QR đặt cọc.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Drawer eyebrow="TẠO MÃ VIETQR" title="Đặt cọc lịch khám" onClose={onClose}>
      <form className="metric-form drawer-form" onSubmit={submit}>
        {error && <div className="form-error">{error}</div>}
        <p className="lead">
          Mức cọc mặc định của phòng khám là <strong>{formatVnd(defaultAmount)}</strong> (hạn QR {expiryMinutes} phút). Bạn có thể tuỳ chỉnh số tiền cọc theo nhu cầu.
        </p>
        <label>
          Lịch hẹn cần đặt cọc
          <select required value={appointmentId} onChange={(e) => setAppointmentId(e.target.value)}>
            <option value="">-- Chọn lịch hẹn --</option>
            {appointments.map((a) => (
              <option key={a.id} value={a.id}>
                {a.code} · {formatTimeRange(a.startsAt, a.endsAt)}
              </option>
            ))}
          </select>
        </label>
        <div>
          <span className="eyebrow">CHỌN NHANH MỨC CỌC</span>
          <div className="date-pills">
            {presets.map((val) => (
              <button
                type="button"
                key={val}
                className={`date-pill ${amount === String(val) ? 'selected' : ''}`}
                onClick={() => setAmount(String(val))}
              >
                {formatVnd(val)}
              </button>
            ))}
          </div>
        </div>
        <label>
          Số tiền đặt cọc (VND)
          <input
            type="number"
            min={10000}
            max={100000000}
            step={1000}
            required
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />
        </label>
        <div className="drawer-actions">
          <button type="button" className="button secondary" onClick={onClose}>Huỷ</button>
          <button type="submit" className="button primary" disabled={saving || !appointmentId}>
            {saving ? 'Đang tạo mã QR...' : 'Tạo mã VietQR'}
          </button>
        </div>
      </form>
    </Drawer>
  )
}
