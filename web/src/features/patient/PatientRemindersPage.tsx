import { useEffect, useState, type FormEvent } from 'react'
import {
  getAppointmentReminderSettings,
  listAppointmentReminders,
  updateAppointmentReminderSettings,
  type AppointmentReminder,
  type AppointmentReminderSettings,
} from '../../shared/api/patient'
import { formatDateTime, reminderSourceLabel } from '../../shared/format'
import { EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'

export default function PatientRemindersPage() {
  const [settings, setSettings] = useState<AppointmentReminderSettings | null>(null)
  const [reminders, setReminders] = useState<AppointmentReminder[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [saving, setSaving] = useState(false)

  const [enabled, setEnabled] = useState(true)
  const [leadMinutes, setLeadMinutes] = useState(60)
  const [timezone, setTimezone] = useState('Asia/Ho_Chi_Minh')

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [s, r] = await Promise.all([getAppointmentReminderSettings(), listAppointmentReminders()])
      setSettings(s)
      setEnabled(s.enabled)
      setLeadMinutes(s.leadMinutes)
      setTimezone(s.timezone || 'Asia/Ho_Chi_Minh')
      setReminders(r.items)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải dữ liệu nhắc lịch.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  async function saveSettings(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      const updated = await updateAppointmentReminderSettings({ enabled, leadMinutes, timezone })
      setSettings(updated)
      setToast('Đã lưu cài đặt nhắc lịch khám và tái khám.')
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu cài đặt nhắc lịch.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="NHẮC LỊCH KHÁM"
        title="Nhắc lịch khám & tái khám"
        description="Tự động nhắc trước giờ khám và các mốc tái khám theo thiết lập của bạn."
        actions={
          <button className="button secondary" onClick={() => void load()}>
            Làm mới
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      {loading && <LoadingCard text="Đang tải cài đặt và lịch nhắc..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
      {!loading && !error && (
        <>
          <form className="panel-card settings-card" onSubmit={saveSettings}>
            <div className="section-heading">
              <div>
                <span className="eyebrow">THIẾT LẬP TỰ ĐỘNG</span>
                <h2>Cài đặt nhắc lịch</h2>
              </div>
              {settings && <StatusPill status={settings.enabled ? 'active' : 'paused'} label={settings.enabled ? 'Đang bật' : 'Đang tắt'} />}
            </div>

            <div className="settings-grid">
              <label className="checkbox-row">
                <input type="checkbox" checked={enabled} onChange={(event) => setEnabled(event.target.checked)} />
                <span>Bật nhắc tự động cho lịch hẹn và chỉ định tái khám</span>
              </label>
              <label>
                Nhắc trước
                <select className="filter-select" value={leadMinutes} onChange={(event) => setLeadMinutes(Number(event.target.value))}>
                  <option value={15}>15 phút</option>
                  <option value={30}>30 phút</option>
                  <option value={60}>1 giờ (60 phút)</option>
                  <option value={120}>2 giờ (120 phút)</option>
                  <option value={1440}>1 ngày (24 giờ)</option>
                </select>
              </label>
              <label>
                Múi giờ
                <input className="text-input" value={timezone} onChange={(event) => setTimezone(event.target.value)} />
              </label>
            </div>

            <div className="drawer-actions">
              <button type="submit" className="button primary" disabled={saving}>
                {saving ? 'Đang lưu...' : 'Lưu cài đặt'}
              </button>
            </div>
          </form>

          <section className="records-section">
            <div className="section-heading">
              <div>
                <span className="eyebrow">LỊCH NHẮC SẮP TỚI</span>
                <h2>Danh sách nhắc lịch ({reminders.length})</h2>
              </div>
            </div>
            {reminders.length === 0 ? (
              <EmptyCard
                title="Chưa có lịch nhắc nào"
                description="Hệ thống sẽ tự động tạo lịch nhắc khi bạn có lịch khám được xác nhận hoặc chỉ định tái khám."
              />
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Loại nhắc</th>
                      <th>Thời gian lịch hẹn</th>
                      <th>Thời điểm nhắc</th>
                      <th>Nhắc trước</th>
                      <th>Trạng thái</th>
                    </tr>
                  </thead>
                  <tbody>
                    {reminders.map((rem) => (
                      <tr key={rem.id}>
                        <td><strong>{reminderSourceLabel(rem.sourceType)}</strong></td>
                        <td>{formatDateTime(rem.sourceStartsAt)}</td>
                        <td>{formatDateTime(rem.reminderAt)}</td>
                        <td>{rem.leadMinutes} phút</td>
                        <td><StatusPill status={rem.status} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  )
}
