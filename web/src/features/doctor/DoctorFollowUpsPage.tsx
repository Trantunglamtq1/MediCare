import { useEffect, useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router-dom'
import { createDoctorFollowUp, listDoctorFollowUps } from '../../shared/api/doctor'
import type { FollowUpOrder } from '../../shared/api/patient'
import { formatDate, fromDateTimeLocalInput, toDateTimeLocalInput } from '../../shared/format'
import { Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, Toast } from '../../shared/components/UiPrimitives'

export default function DoctorFollowUpsPage() {
  const [searchParams] = useSearchParams()
  const preselectedRecordId = searchParams.get('recordId') ?? ''
  const [followUps, setFollowUps] = useState<FollowUpOrder[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [showCreate, setShowCreate] = useState(Boolean(preselectedRecordId))

  async function load() {
    setLoading(true)
    setError('')
    try {
      setFollowUps(await listDoctorFollowUps())
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh sách chỉ định tái khám.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="THEO DÕI ĐIỀU TRỊ"
        title="Chỉ định tái khám"
        description="Lập lịch khuyến nghị tái khám gắn với bệnh án và theo dõi các chỉ định đã tạo."
        actions={
          <button className="button primary" onClick={() => setShowCreate(true)}>
            <span className="button-plus">+</span> Tạo chỉ định tái khám
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      {loading && <LoadingCard text="Đang tải danh sách tái khám..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
      {!loading && !error && followUps.length === 0 && (
        <EmptyCard
          title="Chưa có chỉ định tái khám"
          description="Tạo chỉ định tái khám từ bệnh án để hệ thống nhắc lịch cho bệnh nhân."
          action={
            <button className="button primary" onClick={() => setShowCreate(true)}>
              Tạo chỉ định mới
            </button>
          }
        />
      )}

      {!loading && !error && followUps.length > 0 && (
        <section className="records-section">
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Mã chỉ định</th>
                  <th>Bệnh nhân</th>
                  <th>Bệnh án</th>
                  <th>Khoảng thời gian tái khám</th>
                  <th>Ghi chú bác sĩ</th>
                  <th>Ngày lập</th>
                </tr>
              </thead>
              <tbody>
                {followUps.map((order) => (
                  <tr key={order.id}>
                    <td><strong>{order.code}</strong></td>
                    <td>Bệnh nhân #{order.patientId}</td>
                    <td>Bệnh án #{order.encounterId}</td>
                    <td>{formatDate(order.startsAt)} – {formatDate(order.endsAt)}</td>
                    <td className="note-cell">{order.notes || '—'}</td>
                    <td>{formatDate(order.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {showCreate && (
        <CreateFollowUpDrawer
          initialRecordId={preselectedRecordId}
          onClose={() => setShowCreate(false)}
          onCreated={async () => {
            setShowCreate(false)
            setToast('Đã tạo chỉ định tái khám mới.')
            await load()
          }}
        />
      )}
    </div>
  )
}

function CreateFollowUpDrawer({
  initialRecordId,
  onClose,
  onCreated,
}: {
  initialRecordId: string
  onClose: () => void
  onCreated: () => Promise<void>
}) {
  const nextWeek = Math.floor(Date.now() / 1000) + 14 * 86400
  const [recordId, setRecordId] = useState(initialRecordId)
  const [startsAt, setStartsAt] = useState(toDateTimeLocalInput(nextWeek))
  const [endsAt, setEndsAt] = useState(toDateTimeLocalInput(nextWeek + 7 * 86400))
  const [notes, setNotes] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      await createDoctorFollowUp(Number(recordId), {
        startsAt: fromDateTimeLocalInput(startsAt),
        endsAt: fromDateTimeLocalInput(endsAt),
        notes,
      })
      await onCreated()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tạo chỉ định tái khám.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Drawer eyebrow="CHỈ ĐỊNH TÁI KHÁM" title="Tạo chỉ định mới" onClose={onClose}>
      <form className="metric-form drawer-form" onSubmit={submit}>
        {error && <div className="form-error">{error}</div>}
        <label>
          Mã bệnh án
          <input type="number" min={1} required value={recordId} onChange={(e) => setRecordId(e.target.value)} />
        </label>
        <label>
          Từ ngày giờ
          <input type="datetime-local" required value={startsAt} onChange={(e) => setStartsAt(e.target.value)} />
        </label>
        <label>
          Đến ngày giờ
          <input type="datetime-local" required value={endsAt} onChange={(e) => setEndsAt(e.target.value)} />
        </label>
        <label>
          Lời dặn & mục tiêu tái khám
          <textarea rows={3} value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="VD: Tái khám kiểm tra lại huyết áp và xét nghiệm máu" />
        </label>
        <div className="drawer-actions">
          <button type="button" className="button secondary" onClick={onClose}>Huỷ</button>
          <button type="submit" className="button primary" disabled={saving}>{saving ? 'Đang lưu...' : 'Lưu chỉ định'}</button>
        </div>
      </form>
    </Drawer>
  )
}
