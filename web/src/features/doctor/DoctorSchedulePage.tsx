import { useEffect, useMemo, useState, type FormEvent } from 'react'
import {
  createDoctorWorkShift,
  deleteDoctorWorkShift,
  listDoctorWorkShifts,
  updateDoctorWorkShift,
  type WorkShift,
} from '../../shared/api/doctor'
import { formatTimeRange, fromDateTimeLocalInput, toDateTimeLocalInput } from '../../shared/format'
import { Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'

export default function DoctorSchedulePage() {
  const [shifts, setShifts] = useState<WorkShift[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [drawerShift, setDrawerShift] = useState<WorkShift | 'new' | null>(null)
  const [daysRange, setDaysRange] = useState(180)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const now = Math.floor(Date.now() / 1000)
      setShifts(await listDoctorWorkShifts(now - 30 * 86400, now + daysRange * 86400))
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải lịch làm việc.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [daysRange])

  const knownClinics = useMemo(() => {
    const map = new Map<number, string>()
    shifts.forEach((s) => map.set(s.clinicId, s.clinicName))
    return [...map.entries()].map(([id, name]) => ({ id, name }))
  }, [shifts])

  async function handleDelete(shift: WorkShift) {
    if (!window.confirm(`Huỷ ca làm việc ${formatTimeRange(shift.startsAt, shift.endsAt)} tại ${shift.clinicName}?`)) return
    try {
      await deleteDoctorWorkShift(shift.id)
      setToast('Đã huỷ ca làm việc.')
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể huỷ ca làm việc.')
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="LỊCH LÀM VIỆC"
        title="Ca làm việc của bác sĩ"
        description="Thiết lập, điều chỉnh và quản lý các khung giờ tiếp nhận bệnh nhân."
        actions={
          <button className="button primary" onClick={() => setDrawerShift('new')}>
            <span className="button-plus">+</span> Tạo ca làm việc
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      <section className="records-section">
        <div className="section-heading">
          <div>
            <span className="eyebrow">KHUNG GIỜ</span>
            <h2>Danh sách ca làm việc ({shifts.length})</h2>
          </div>
          <div className="list-tools">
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
            <button className="button secondary" onClick={() => void load()}>
              Làm mới
            </button>
          </div>
        </div>

        {loading && <LoadingCard text="Đang tải ca làm việc..." />}
        {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
        {!loading && !error && shifts.length === 0 && (
          <EmptyCard
            title="Chưa có ca làm việc nào"
            description="Tạo khung giờ làm việc để bệnh nhân có thể tìm thấy và đặt lịch khám."
            action={
              <button className="button primary" onClick={() => setDrawerShift('new')}>
                Tạo ca đầu tiên
              </button>
            }
          />
        )}

        {!loading && !error && shifts.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Cơ sở khám</th>
                  <th>Thời gian ca</th>
                  <th>Trạng thái</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {shifts.map((shift) => (
                  <tr key={shift.id}>
                    <td><strong>{shift.clinicName}</strong></td>
                    <td>{formatTimeRange(shift.startsAt, shift.endsAt)}</td>
                    <td><StatusPill status={shift.status} /></td>
                    <td>
                      <div className="row-actions">
                        <button className="link-button" onClick={() => setDrawerShift(shift)}>
                          Điều chỉnh
                        </button>
                        {shift.status.toLowerCase() !== 'cancelled' && (
                          <button className="link-button danger-link" onClick={() => void handleDelete(shift)}>
                            Huỷ ca
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {drawerShift && (
        <ShiftDrawer
          initial={drawerShift === 'new' ? null : drawerShift}
          knownClinics={knownClinics}
          onClose={() => setDrawerShift(null)}
          onSaved={async () => {
            setDrawerShift(null)
            setToast(drawerShift === 'new' ? 'Đã tạo ca làm việc mới.' : 'Đã cập nhật khung giờ ca làm việc.')
            await load()
          }}
        />
      )}
    </div>
  )
}

function ShiftDrawer({
  initial,
  knownClinics,
  onClose,
  onSaved,
}: {
  initial: WorkShift | null
  knownClinics: { id: number; name: string }[]
  onClose: () => void
  onSaved: () => Promise<void>
}) {
  const defaultStart = Math.floor(Date.now() / 1000) + 86400
  const [clinicId, setClinicId] = useState(initial ? String(initial.clinicId) : knownClinics[0] ? String(knownClinics[0].id) : '1')
  const [startsAt, setStartsAt] = useState(toDateTimeLocalInput(initial?.startsAt ?? defaultStart))
  const [endsAt, setEndsAt] = useState(toDateTimeLocalInput(initial?.endsAt ?? defaultStart + 3600))
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      const payload = {
        clinicId: Number(clinicId),
        startsAt: fromDateTimeLocalInput(startsAt),
        endsAt: fromDateTimeLocalInput(endsAt),
      }
      if (initial) await updateDoctorWorkShift(initial.id, payload)
      else await createDoctorWorkShift(payload)
      await onSaved()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu ca làm việc.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Drawer
      eyebrow="LỊCH LÀM VIỆC"
      title={initial ? `Điều chỉnh ca #${initial.id}` : 'Tạo ca làm việc mới'}
      onClose={onClose}
    >
      <form className="metric-form drawer-form" onSubmit={submit}>
        {error && <div className="form-error">{error}</div>}
        {!initial && (
          <label>
            Cơ sở làm việc
            {knownClinics.length > 0 ? (
              <select value={clinicId} onChange={(e) => setClinicId(e.target.value)} required>
                {knownClinics.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} (#{c.id})
                  </option>
                ))}
              </select>
            ) : (
              <input
                type="number"
                min={1}
                required
                value={clinicId}
                onChange={(e) => setClinicId(e.target.value)}
                placeholder="Nhập mã số cơ sở được phân công"
              />
            )}
          </label>
        )}
        <label>
          Thời điểm bắt đầu
          <input type="datetime-local" required value={startsAt} onChange={(e) => setStartsAt(e.target.value)} />
        </label>
        <label>
          Thời điểm kết thúc
          <input type="datetime-local" required value={endsAt} onChange={(e) => setEndsAt(e.target.value)} />
        </label>
        <div className="drawer-actions">
          <button type="button" className="button secondary" onClick={onClose}>
            Huỷ
          </button>
          <button type="submit" className="button primary" disabled={saving}>
            {saving ? 'Đang lưu...' : 'Lưu ca làm việc'}
          </button>
        </div>
      </form>
    </Drawer>
  )
}
