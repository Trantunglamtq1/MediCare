import { useEffect, useState, type FormEvent } from 'react'
import {
  createMedicationReminder,
  listMedicationIntakes,
  listMedicationReminders,
  listPatientPrescriptions,
  recordMedicationIntake,
  stopMedicationReminder,
  updateMedicationReminder,
  type MedicationIntake,
  type MedicationReminderPlan,
  type PrescriptionItem,
} from '../../shared/api/patient'
import { formatDateTime, formatIsoDate, weekdaysLabel } from '../../shared/format'
import { latestDueScheduledEpoch } from '../../shared/medicationSchedule'
import { Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'

export default function PatientMedicationRemindersPage() {
  const [plans, setPlans] = useState<MedicationReminderPlan[]>([])
  const [prescribedItems, setPrescribedItems] = useState<PrescriptionItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [toast, setToast] = useState('')
  const [showCreate, setShowCreate] = useState(false)
  const [editPlan, setEditPlan] = useState<MedicationReminderPlan | null>(null)
  const [historyPlan, setHistoryPlan] = useState<MedicationReminderPlan | null>(null)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [planPage, rxPage] = await Promise.all([
        listMedicationReminders(),
        listPatientPrescriptions().catch(() => ({ items: [] })),
      ])
      setPlans(planPage.items)
      setPrescribedItems(rxPage.items.flatMap((rx) => rx.items))
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải kế hoạch nhắc uống thuốc.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  async function handleIntake(plan: MedicationReminderPlan, status: 'taken' | 'skipped') {
    setActionError('')
    const dueEpoch = latestDueScheduledEpoch(plan)
    if (dueEpoch === null) {
      setActionError(`Chưa đến khung giờ uống thuốc nào của kế hoạch ${plan.medicationName} để ghi nhận.`)
      return
    }
    try {
      await recordMedicationIntake(plan.id, { scheduledAt: dueEpoch, status })
      setToast(
        status === 'taken'
          ? `Đã ghi nhận đã uống ${plan.medicationName} (liều ${formatDateTime(dueEpoch)}).`
          : `Đã ghi nhận bỏ qua liều ${plan.medicationName} (${formatDateTime(dueEpoch)}).`,
      )
    } catch (cause) {
      setActionError(cause instanceof Error ? cause.message : 'Không thể ghi nhận lần uống.')
    }
  }

  async function handleStop(plan: MedicationReminderPlan) {
    if (!window.confirm(`Dừng kế hoạch nhắc cho ${plan.medicationName}? Lịch sử đã uống vẫn được giữ nguyên.`)) return
    setActionError('')
    try {
      await stopMedicationReminder(plan.id)
      setToast('Đã dừng kế hoạch nhắc uống thuốc.')
      await load()
    } catch (cause) {
      setActionError(cause instanceof Error ? cause.message : 'Không thể dừng kế hoạch nhắc.')
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="QUẢN LÝ THUỐC"
        title="Nhắc uống thuốc"
        description="Lập lịch nhắc uống thuốc theo đơn bác sĩ kê và ghi nhận từng lần uống hằng ngày."
        actions={
          <button className="button primary" onClick={() => setShowCreate(true)}>
            <span className="button-plus">+</span> Thêm kế hoạch nhắc
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />
      {actionError && <div className="form-error" role="alert">{actionError}</div>}

      {loading && <LoadingCard text="Đang tải kế hoạch uống thuốc..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
      {!loading && !error && plans.length === 0 && (
        <EmptyCard
          title="Chưa có kế hoạch uống thuốc"
          description="Tạo lịch nhắc theo thuốc trong đơn của bạn để theo dõi việc uống thuốc đúng giờ."
          action={
            <button className="button primary" onClick={() => setShowCreate(true)}>
              Tạo kế hoạch đầu tiên
            </button>
          }
        />
      )}

      {!loading && !error && plans.length > 0 && (
        <section className="records-section">
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Tên thuốc</th>
                  <th>Liều dùng</th>
                  <th>Giờ nhắc</th>
                  <th>Hiệu lực</th>
                  <th>Trạng thái</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {plans.map((plan) => {
                  const isStopped = ['stopped', 'completed'].includes(plan.status.toLowerCase())
                  return (
                    <tr key={plan.id}>
                      <td>
                        <strong>{plan.medicationName}</strong>
                        <div className="sub-cell">{plan.medicationCode}</div>
                      </td>
                      <td>{plan.doseText}</td>
                      <td>
                        {plan.times.map((t) => `${t.localTime} (${weekdaysLabel(t.weekdaysMask)})`).join(' · ')}
                      </td>
                      <td>
                        {formatIsoDate(plan.startsOn)}
                        {plan.endsOn ? ` – ${formatIsoDate(plan.endsOn)}` : ''}
                      </td>
                      <td><StatusPill status={plan.status} /></td>
                      <td>
                        <div className="row-actions">
                          {!isStopped && (
                            <>
                              <button className="link-button" onClick={() => void handleIntake(plan, 'taken')}>Đã uống</button>
                              <button className="link-button" onClick={() => void handleIntake(plan, 'skipped')}>Bỏ qua</button>
                              <button className="link-button" onClick={() => setEditPlan(plan)}>Điều chỉnh</button>
                            </>
                          )}
                          <button className="link-button" onClick={() => setHistoryPlan(plan)}>Lịch sử</button>
                          {!isStopped && (
                            <button className="link-button danger-link" onClick={() => void handleStop(plan)}>Dừng</button>
                          )}
                        </div>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {showCreate && (
        <CreatePlanDrawer
          prescribedItems={prescribedItems}
          onClose={() => setShowCreate(false)}
          onCreated={async () => {
            setShowCreate(false)
            setToast('Đã tạo kế hoạch nhắc uống thuốc.')
            await load()
          }}
        />
      )}

      {editPlan && (
        <EditPlanDrawer
          plan={editPlan}
          onClose={() => setEditPlan(null)}
          onSaved={async () => {
            setEditPlan(null)
            setToast('Đã cập nhật kế hoạch nhắc uống thuốc.')
            await load()
          }}
        />
      )}

      {historyPlan && <IntakeHistoryDrawer plan={historyPlan} onClose={() => setHistoryPlan(null)} />}
    </div>
  )
}

function CreatePlanDrawer({
  prescribedItems,
  onClose,
  onCreated,
}: {
  prescribedItems: PrescriptionItem[]
  onClose: () => void
  onCreated: () => Promise<void>
}) {
  const [selectedItemId, setSelectedItemId] = useState<string>(prescribedItems[0] ? String(prescribedItems[0].id) : '')
  const selectedItem = prescribedItems.find((i) => String(i.id) === selectedItemId)
  const [manualMedId, setManualMedId] = useState('')
  const [doseText, setDoseText] = useState(selectedItem?.doseText ?? '1 viên')
  const [startsOn, setStartsOn] = useState(new Date().toISOString().slice(0, 10))
  const [endsOn, setEndsOn] = useState('')
  const [localTime, setLocalTime] = useState('08:00')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    const medicationId = selectedItem ? selectedItem.medicationId : Number(manualMedId)
    if (!medicationId) {
      setError('Vui lòng chọn thuốc trong đơn hoặc nhập mã số thuốc hợp lệ.')
      return
    }
    setSaving(true)
    setError('')
    try {
      await createMedicationReminder({
        medicationId,
        prescriptionItemId: selectedItem?.id ?? null,
        doseText,
        startsOn,
        endsOn: endsOn || null,
        timezone: 'Asia/Ho_Chi_Minh',
        times: [{ localTime, weekdaysMask: 127 }],
      })
      await onCreated()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tạo kế hoạch nhắc.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Drawer eyebrow="NHẮC UỐNG THUỐC" title="Tạo kế hoạch mới" onClose={onClose}>
      <form className="metric-form drawer-form" onSubmit={handleSubmit}>
        {error && <div className="form-error">{error}</div>}
        {prescribedItems.length > 0 ? (
          <label>
            Chọn thuốc từ đơn bác sĩ kê
            <select
              value={selectedItemId}
              onChange={(event) => {
                setSelectedItemId(event.target.value)
                const item = prescribedItems.find((i) => String(i.id) === event.target.value)
                if (item) setDoseText(item.doseText)
              }}
            >
              {prescribedItems.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.medicationName} — {item.doseText}
                </option>
              ))}
              <option value="">Nhập mã số thuốc thủ công</option>
            </select>
          </label>
        ) : (
          <p className="lead">Bạn chưa có đơn thuốc nào. Bạn có thể nhập mã số thuốc hệ thống nếu có.</p>
        )}
        {!selectedItem && (
          <label>
            Mã số thuốc
            <input type="number" min={1} required value={manualMedId} onChange={(event) => setManualMedId(event.target.value)} />
          </label>
        )}
        <label>
          Liều dùng
          <input required value={doseText} onChange={(event) => setDoseText(event.target.value)} placeholder="VD: 1 viên sau ăn" />
        </label>
        <div className="form-grid">
          <label>
            Giờ uống
            <input type="time" required value={localTime} onChange={(event) => setLocalTime(event.target.value)} />
          </label>
          <label>
            Ngày bắt đầu
            <input type="date" required value={startsOn} onChange={(event) => setStartsOn(event.target.value)} />
          </label>
        </div>
        <label>
          Ngày kết thúc <span className="optional">(tuỳ chọn)</span>
          <input type="date" value={endsOn} onChange={(event) => setEndsOn(event.target.value)} />
        </label>
        <div className="drawer-actions">
          <button type="button" className="button secondary" onClick={onClose}>Huỷ</button>
          <button type="submit" className="button primary" disabled={saving}>{saving ? 'Đang lưu...' : 'Lưu kế hoạch'}</button>
        </div>
      </form>
    </Drawer>
  )
}

function EditPlanDrawer({
  plan,
  onClose,
  onSaved,
}: {
  plan: MedicationReminderPlan
  onClose: () => void
  onSaved: () => Promise<void>
}) {
  const [times, setTimes] = useState(
    plan.times.length > 0 ? plan.times.map((t) => ({ ...t })) : [{ localTime: '08:00', weekdaysMask: 127 }],
  )
  const [newTime, setNewTime] = useState('')
  const [endsOn, setEndsOn] = useState(plan.endsOn ?? '')
  const [status, setStatus] = useState(plan.status)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  function addTime() {
    const trimmed = newTime.trim()
    if (!/^([01]\d|2[0-3]):[0-5]\d$/.test(trimmed)) {
      setError('Giờ uống phải theo định dạng HH:mm (ví dụ 20:00).')
      return
    }
    if (times.some((t) => t.localTime === trimmed)) {
      setError(`Khung giờ ${trimmed} đã tồn tại.`)
      return
    }
    setError('')
    setTimes((prev) => [...prev, { localTime: trimmed, weekdaysMask: prev[0]?.weekdaysMask ?? 127 }])
    setNewTime('')
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (times.length === 0 || times.some((t) => !/^([01]\d|2[0-3]):[0-5]\d$/.test(t.localTime.trim()))) {
      setError('Vui lòng nhập ít nhất một khung giờ hợp lệ (HH:mm).')
      return
    }
    const normalizedTimes = times.map((t) => ({ localTime: t.localTime.trim(), weekdaysMask: t.weekdaysMask }))
    const scheduleChanged =
      (endsOn || null) !== (plan.endsOn ?? null) ||
      normalizedTimes.length !== plan.times.length ||
      normalizedTimes.some((t, i) => t.localTime !== plan.times[i]?.localTime || t.weekdaysMask !== plan.times[i]?.weekdaysMask)

    setSaving(true)
    setError('')
    try {
      await updateMedicationReminder(plan.id, {
        ...(scheduleChanged
          ? {
              startsOn: plan.startsOn,
              endsOn: endsOn || null,
              timezone: plan.timezone,
              times: normalizedTimes,
            }
          : {}),
        status,
      })
      await onSaved()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể cập nhật kế hoạch.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Drawer eyebrow="ĐIỀU CHỈNH KẾ HOẠCH" title={plan.medicationName} onClose={onClose}>
      <form className="metric-form drawer-form" onSubmit={handleSubmit}>
        {error && <div className="form-error">{error}</div>}
        <div>
          <span className="eyebrow">CÁC KHUNG GIỜ UỐNG</span>
          <div className="item-card-list" style={{ marginTop: 8 }}>
            {times.map((slot, index) => (
              <div key={index} className="row-actions" style={{ alignItems: 'center' }}>
                <input
                  type="time"
                  required
                  value={slot.localTime}
                  onChange={(event) =>
                    setTimes((prev) => prev.map((item, i) => (i === index ? { ...item, localTime: event.target.value } : item)))
                  }
                />
                {times.length > 1 && (
                  <button
                    type="button"
                    className="link-button danger-link"
                    onClick={() => setTimes((prev) => prev.filter((_, i) => i !== index))}
                  >
                    Xoá
                  </button>
                )}
              </div>
            ))}
            <div className="row-actions" style={{ alignItems: 'center' }}>
              <input type="time" value={newTime} onChange={(event) => setNewTime(event.target.value)} aria-label="Thêm giờ mới" />
              <button type="button" className="button secondary" onClick={addTime}>
                + Thêm giờ
              </button>
            </div>
          </div>
        </div>
        <label>
          Ngày kết thúc <span className="optional">(tuỳ chọn)</span>
          <input type="date" value={endsOn} onChange={(event) => setEndsOn(event.target.value)} />
        </label>
        <label>
          Trạng thái
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="active">Đang hoạt động</option>
            <option value="paused">Tạm dừng</option>
          </select>
        </label>
        <div className="drawer-actions">
          <button type="button" className="button secondary" onClick={onClose}>Huỷ</button>
          <button type="submit" className="button primary" disabled={saving}>{saving ? 'Đang lưu...' : 'Lưu thay đổi'}</button>
        </div>
      </form>
    </Drawer>
  )
}

function IntakeHistoryDrawer({ plan, onClose }: { plan: MedicationReminderPlan; onClose: () => void }) {
  const [intakes, setIntakes] = useState<MedicationIntake[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    setLoading(true)
    void listMedicationIntakes(plan.id)
      .then((page) => setIntakes(page.items))
      .catch((cause) => setError(cause instanceof Error ? cause.message : 'Không thể tải lịch sử uống thuốc.'))
      .finally(() => setLoading(false))
  }, [plan.id])

  return (
    <Drawer eyebrow="LỊCH SỬ UỐNG THUỐC" title={plan.medicationName} onClose={onClose}>
      {loading && <LoadingCard text="Đang tải lịch sử..." />}
      {!loading && error && <ErrorCard message={error} />}
      {!loading && !error && intakes.length === 0 && (
        <EmptyCard title="Chưa có lần uống nào" description="Hãy bấm Đã uống hoặc Bỏ qua khi tới giờ uống thuốc." />
      )}
      {!loading && !error && intakes.length > 0 && (
        <div className="item-card-list">
          {intakes.map((intake) => (
            <article key={intake.id} className="item-card">
              <div className="item-card-head">
                <strong>{formatDateTime(intake.takenAt ?? intake.scheduledAt)}</strong>
                <StatusPill status={intake.status} />
              </div>
              <p>Liều ghi nhận: {intake.doseSnapshot}</p>
            </article>
          ))}
        </div>
      )}
    </Drawer>
  )
}
