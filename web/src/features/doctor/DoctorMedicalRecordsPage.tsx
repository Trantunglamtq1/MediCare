import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import {
  completeMedicalRecord,
  createMedicalRecord,
  getAppointmentMedicalRecord,
  listDoctorAppointments,
  listPatientMedicalHistory,
  updateMedicalRecord,
  type DoctorAppointment,
  type DoctorMedicalRecord,
} from '../../shared/api/doctor'
import { formatTimeRange } from '../../shared/format'
import { EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'

export default function DoctorMedicalRecordsPage() {
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const [appointments, setAppointments] = useState<DoctorAppointment[]>([])
  const [selectedAppointmentId, setSelectedAppointmentId] = useState<string>(searchParams.get('appointmentId') ?? '')
  const [record, setRecord] = useState<DoctorMedicalRecord | null>(null)
  const [history, setHistory] = useState<DoctorMedicalRecord[]>([])
  const [loading, setLoading] = useState(true)
  const [loadingRecord, setLoadingRecord] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')

  const [chiefComplaint, setChiefComplaint] = useState('')
  const [examinationNotes, setExaminationNotes] = useState('')
  const [diagnosisNotes, setDiagnosisNotes] = useState('')
  const [treatmentNotes, setTreatmentNotes] = useState('')
  const [observationsNotes, setObservationsNotes] = useState('')

  useEffect(() => {
    async function loadAppointments() {
      setLoading(true)
      try {
        const now = Math.floor(Date.now() / 1000)
        const list = await listDoctorAppointments(now - 90 * 86400, now + 365 * 86400)
        setAppointments(list)
        if (!selectedAppointmentId && list.length > 0) {
          setSelectedAppointmentId(String(list[0].id))
        }
      } catch (cause) {
        setError(cause instanceof Error ? cause.message : 'Không thể tải danh sách lịch khám.')
      } finally {
        setLoading(false)
      }
    }
    void loadAppointments()
  }, [])

  const selectedAppt = appointments.find((a) => String(a.id) === selectedAppointmentId)
  const activePatientId = selectedAppt?.patientId ?? (searchParams.get('patientId') ? Number(searchParams.get('patientId')) : undefined)

  async function loadRecordAndHistory(apptId: number, patientId?: number) {
    setLoadingRecord(true)
    setError('')
    try {
      const existing = await getAppointmentMedicalRecord(apptId).catch(() => null)
      setRecord(existing)
      setChiefComplaint(existing?.chiefComplaint ?? '')
      setExaminationNotes(existing?.examinationNotes ?? '')
      setDiagnosisNotes(existing?.diagnosisNotes ?? '')
      setTreatmentNotes(existing?.treatmentNotes ?? '')
      setObservationsNotes(existing?.observationsNotes ?? '')

      const targetPatient = existing?.patientId ?? patientId
      if (targetPatient) {
        const hist = await listPatientMedicalHistory(targetPatient).catch(() => [])
        setHistory(hist)
      } else {
        setHistory([])
      }
    } finally {
      setLoadingRecord(false)
    }
  }

  useEffect(() => {
    const id = Number(selectedAppointmentId)
    if (id > 0) {
      void loadRecordAndHistory(id, activePatientId)
    } else {
      setRecord(null)
      setHistory([])
    }
  }, [selectedAppointmentId])

  async function handleSave(event: FormEvent) {
    event.preventDefault()
    const apptId = Number(selectedAppointmentId)
    if (!apptId) return
    setSaving(true)
    setError('')
    try {
      const payload = {
        chiefComplaint,
        examinationNotes,
        diagnosisNotes,
        treatmentNotes,
        observationsNotes,
        version: record?.version ?? 0,
      }
      const saved = record
        ? await updateMedicalRecord(record.id, payload)
        : await createMedicalRecord(apptId, payload)
      setRecord(saved)
      setToast(record ? 'Đã cập nhật hồ sơ bệnh án.' : 'Đã lập bệnh án mới cho lượt khám.')
      await loadRecordAndHistory(apptId, saved.patientId)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu bệnh án.')
    } finally {
      setSaving(false)
    }
  }

  async function handleComplete() {
    if (!record) return
    if (!window.confirm('Hoàn tất bệnh án này? Sau khi hoàn tất, bệnh án sẽ được công bố cho bệnh nhân.')) return
    setSaving(true)
    setError('')
    try {
      const done = await completeMedicalRecord(record.id, record.version)
      setRecord(done)
      setToast('Đã hoàn tất và công bố bệnh án.')
      await loadRecordAndHistory(done.appointmentId, done.patientId)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể hoàn tất bệnh án.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="HỒ SƠ LÂM SÀNG"
        title="Tiền sử & Lập bệnh án"
        description="Chọn lượt khám được phân công để xem tiền sử bệnh nhân, lập hoặc hoàn tất bệnh án."
      />

      <Toast message={toast} onClose={() => setToast('')} />

      {loading && <LoadingCard text="Đang tải danh sách lượt khám..." />}
      {!loading && error && <ErrorCard message={error} />}

      {!loading && (
        <>
          <div className="panel-card">
            <label className="stacked-label">
              Chọn lượt khám được phân công
              <select
                className="filter-select full-width"
                value={selectedAppointmentId}
                onChange={(e) => {
                  setSelectedAppointmentId(e.target.value)
                  const appt = appointments.find((a) => String(a.id) === e.target.value)
                  if (appt) setSearchParams({ appointmentId: String(appt.id), patientId: String(appt.patientId) })
                }}
              >
                <option value="">-- Chọn lượt khám --</option>
                {appointments.map((appt) => (
                  <option key={appt.id} value={appt.id}>
                    {appt.code} · Bệnh nhân #{appt.patientId} · {formatTimeRange(appt.startsAt, appt.endsAt)}
                  </option>
                ))}
              </select>
            </label>
          </div>

          {!selectedAppointmentId ? (
            <EmptyCard
              title="Chưa chọn lượt khám"
              description="Hãy chọn một lịch hẹn được phân công phía trên để xem tiền sử và lập bệnh án."
            />
          ) : loadingRecord ? (
            <LoadingCard text="Đang tải bệnh án và tiền sử bệnh nhân..." />
          ) : (
            <div className="two-col-grid">
              <form className="panel-card" onSubmit={handleSave}>
                <div className="section-heading">
                  <div>
                    <span className="eyebrow">BỆNH ÁN LƯỢT KHÁM</span>
                    <h2>{record ? `Bệnh án #${record.id}` : 'Lập bệnh án mới'}</h2>
                  </div>
                  {record && <StatusPill status={record.status} />}
                </div>

                <div className="metric-form inline-form">
                  <label>
                    Lý do khám / Triệu chứng chính
                    <input
                      required
                      value={chiefComplaint}
                      onChange={(e) => setChiefComplaint(e.target.value)}
                      placeholder="Mô tả triệu chứng bệnh nhân đến khám..."
                    />
                  </label>
                  <label>
                    Khám lâm sàng
                    <textarea rows={3} value={examinationNotes} onChange={(e) => setExaminationNotes(e.target.value)} />
                  </label>
                  <label>
                    Chẩn đoán
                    <textarea rows={2} value={diagnosisNotes} onChange={(e) => setDiagnosisNotes(e.target.value)} />
                  </label>
                  <label>
                    Kế hoạch điều trị
                    <textarea rows={2} value={treatmentNotes} onChange={(e) => setTreatmentNotes(e.target.value)} />
                  </label>
                  <label>
                    Ghi chú theo dõi
                    <textarea rows={2} value={observationsNotes} onChange={(e) => setObservationsNotes(e.target.value)} />
                  </label>

                  <div className="drawer-actions">
                    <button type="submit" className="button primary" disabled={saving}>
                      {saving ? 'Đang lưu...' : record ? 'Cập nhật bệnh án' : 'Lưu bệnh án'}
                    </button>
                    {record && record.status.toLowerCase() === 'draft' && (
                      <button type="button" className="button secondary" disabled={saving} onClick={() => void handleComplete()}>
                        Hoàn tất bệnh án
                      </button>
                    )}
                  </div>

                  {record && (
                    <div className="clinical-shortcuts">
                      <button
                        type="button"
                        className="button secondary"
                        onClick={() => navigate(`/prescriptions?recordId=${record.id}`)}
                      >
                        Kê đơn thuốc cho bệnh án này →
                      </button>
                      <button
                        type="button"
                        className="button secondary"
                        onClick={() => navigate(`/followups?recordId=${record.id}`)}
                      >
                        Chỉ định tái khám →
                      </button>
                    </div>
                  )}
                </div>
              </form>

              <div className="panel-card">
                <span className="eyebrow">TIỀN SỬ BỆNH NHÂN</span>
                <h2>Lịch sử bệnh án ({history.length})</h2>
                {history.length === 0 ? (
                  <p className="lead">Chưa có bệnh án trước đây cho bệnh nhân này.</p>
                ) : (
                  <div className="item-card-list">
                    {history.map((item) => (
                      <article key={item.id} className="item-card">
                        <div className="item-card-head">
                          <strong>Bệnh án #{item.id}</strong>
                          <StatusPill status={item.status} />
                        </div>
                        <p><strong>Lý do:</strong> {item.chiefComplaint}</p>
                        {item.diagnosisNotes && <p><strong>Chẩn đoán:</strong> {item.diagnosisNotes}</p>}
                        {item.treatmentNotes && <p className="muted-line">Điều trị: {item.treatmentNotes}</p>}
                      </article>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}
        </>
      )}
    </div>
  )
}
