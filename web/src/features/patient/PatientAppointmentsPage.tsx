import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  bookAppointment,
  cancelPatientAppointment,
  listDoctorAvailability,
  listPatientAppointments,
  listPublicClinics,
  listPublicDoctors,
  reschedulePatientAppointment,
  type AvailabilitySlot,
  type PatientAppointment,
  type PublicClinic,
  type PublicDoctor,
} from '../../shared/api/patient'
import { depositStatusLabel, formatTimeRange, formatVnd, statusLabel } from '../../shared/format'
import { DetailGrid, Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'
import {
  getPatientDepositSettings,
  listPatientDeposits,
  type DepositOrder,
  type DepositSettings,
} from '../../shared/api/deposits'
import { DepositQrCard } from '../../shared/components/QrCodeCard'
import { CreateDepositDrawer } from './PatientDepositsPage'

export default function PatientAppointmentsPage({ openBookingByDefault = false }: { openBookingByDefault?: boolean }) {
  const [searchParams, setSearchParams] = useSearchParams()
  const preselectedDoctorId = searchParams.get('doctorId') ? Number(searchParams.get('doctorId')) : undefined

  const [appointments, setAppointments] = useState<PatientAppointment[]>([])
  const [deposits, setDeposits] = useState<DepositOrder[]>([])
  const [depositSettings, setDepositSettings] = useState<DepositSettings | null>(null)
  const [doctors, setDoctors] = useState<PublicDoctor[]>([])
  const [clinics, setClinics] = useState<PublicClinic[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [toast, setToast] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [showBooking, setShowBooking] = useState(openBookingByDefault || Boolean(preselectedDoctorId))
  const [detail, setDetail] = useState<PatientAppointment | null>(null)
  const [rescheduleTarget, setRescheduleTarget] = useState<PatientAppointment | null>(null)
  const [createDepositFor, setCreateDepositFor] = useState<PatientAppointment | null>(null)
  const [activeDeposit, setActiveDeposit] = useState<DepositOrder | null>(null)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [appts, depPage, depCfg, docs, cls] = await Promise.all([
        listPatientAppointments(),
        listPatientDeposits().catch(() => ({ items: [] })),
        getPatientDepositSettings().catch(() => null),
        listPublicDoctors().catch(() => ({ items: [] })),
        listPublicClinics().catch(() => ({ items: [] })),
      ])
      setAppointments(appts)
      setDeposits(depPage.items)
      setDepositSettings(depCfg)
      setDoctors(docs.items)
      setClinics(cls.items)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh sách lịch hẹn.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  useEffect(() => {
    if (openBookingByDefault || preselectedDoctorId) setShowBooking(true)
  }, [openBookingByDefault, preselectedDoctorId])

  const doctorMap = useMemo(() => new Map(doctors.map((d) => [d.id, d])), [doctors])
  const clinicMap = useMemo(() => new Map(clinics.map((c) => [c.id, c])), [clinics])
  const depositByAppointment = useMemo(() => {
    const map = new Map<number, DepositOrder>()
    deposits.forEach((d) => {
      const existing = map.get(d.appointmentId)
      if (!existing || d.status === 'paid' || (d.status === 'pending' && existing.status !== 'paid')) {
        map.set(d.appointmentId, d)
      }
    })
    return map
  }, [deposits])

  const filtered = appointments.filter((item) => !statusFilter || item.status.toLowerCase() === statusFilter)

  async function handleCancel(appt: PatientAppointment) {
    if (!window.confirm(`Xác nhận huỷ lịch hẹn ${appt.code}?`)) return
    setActionError('')
    try {
      await cancelPatientAppointment(appt.id, appt.version)
      setToast('Đã huỷ lịch hẹn thành công.')
      await load()
    } catch (cause) {
      setActionError(cause instanceof Error ? cause.message : 'Không thể huỷ lịch hẹn.')
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow={openBookingByDefault ? 'ĐẶT LỊCH KHÁM' : 'LỊCH HẸN CỦA TÔI'}
        title={openBookingByDefault ? 'Đặt lịch khám' : 'Quản lý lịch hẹn'}
        description="Chọn bác sĩ, xem các khung giờ còn trống và quản lý lịch hẹn khám bệnh của bạn."
        actions={
          <button className="button primary" onClick={() => setShowBooking(true)}>
            <span className="button-plus">+</span> Đặt lịch khám
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />
      {actionError && <div className="form-error" role="alert">{actionError}</div>}

      {showBooking && (
        <BookingPanel
          doctors={doctors}
          clinics={clinicMap}
          initialDoctorId={preselectedDoctorId}
          onClose={() => {
            setShowBooking(false)
            if (preselectedDoctorId) setSearchParams({})
          }}
          onBooked={async (createdAppt) => {
            setShowBooking(false)
            if (preselectedDoctorId) setSearchParams({})
            setToast('Đặt lịch khám thành công! Bạn có thể quét mã VietQR đặt cọc ngay.')
            await load()
            setCreateDepositFor(createdAppt)
          }}
        />
      )}

      <section className="records-section">
        <div className="section-heading">
          <div>
            <span className="eyebrow">DANH SÁCH LỊCH HẸN</span>
            <h2>Các cuộc hẹn của bạn</h2>
          </div>
          <div className="list-tools">
            <select
              className="filter-select"
              aria-label="Lọc trạng thái"
              value={statusFilter}
              onChange={(event) => setStatusFilter(event.target.value)}
            >
              <option value="">Tất cả trạng thái</option>
              <option value="booked">Chờ xác nhận</option>
              <option value="confirmed">Đã xác nhận</option>
              <option value="completed">Hoàn tất</option>
              <option value="cancelled">Đã huỷ</option>
            </select>
            <button className="button secondary" onClick={() => void load()}>
              Làm mới
            </button>
          </div>
        </div>

        {loading && <LoadingCard text="Đang tải lịch hẹn..." />}
        {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
        {!loading && !error && filtered.length === 0 && (
          <EmptyCard
            title="Chưa có lịch hẹn nào"
            description="Đặt lịch khám với bác sĩ chuyên khoa để bắt đầu theo dõi lịch trình khám bệnh."
            action={
              <button className="button primary" onClick={() => setShowBooking(true)}>
                Đặt lịch ngay
              </button>
            }
          />
        )}
        {!loading && !error && filtered.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Mã lịch</th>
                  <th>Thời gian khám</th>
                  <th>Bác sĩ</th>
                  <th>Cơ sở</th>
                  <th>Lý do</th>
                  <th>Đặt cọc</th>
                  <th>Trạng thái</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((appt) => {
                  const nowSec = Math.floor(Date.now() / 1000)
                  const canModify =
                    ['booked', 'pending', 'pending_confirmation', 'requested', 'confirmed'].includes(appt.status.toLowerCase()) &&
                    appt.startsAt > nowSec
                  const dep = depositByAppointment.get(appt.id)
                  return (
                    <tr key={appt.id}>
                      <td><strong>{appt.code}</strong></td>
                      <td>{formatTimeRange(appt.startsAt, appt.endsAt)}</td>
                      <td>{doctorMap.get(appt.doctorId)?.fullName ?? `Bác sĩ #${appt.doctorId}`}</td>
                      <td>{clinicMap.get(appt.clinicId)?.name ?? `Cơ sở #${appt.clinicId}`}</td>
                      <td className="note-cell">{appt.reason || '—'}</td>
                      <td>
                        {dep ? (
                          <div>
                            <strong>{formatVnd(dep.amountMinor)}</strong>
                            <div className="sub-cell">
                              <StatusPill status={dep.status} label={depositStatusLabel(dep.status)} />
                            </div>
                          </div>
                        ) : (
                          <span className="sub-cell">Chưa đặt cọc</span>
                        )}
                      </td>
                      <td><StatusPill status={appt.status} /></td>
                      <td>
                        <div className="row-actions">
                          <button className="link-button" onClick={() => setDetail(appt)}>Chi tiết</button>
                          {canModify && (!dep || ['expired', 'cancelled', 'refunded'].includes(dep.status)) && (
                            <button className="link-button" onClick={() => setCreateDepositFor(appt)}>Đặt cọc QR</button>
                          )}
                          {dep && (
                            <button className="link-button" onClick={() => setActiveDeposit(dep)}>
                              {dep.status === 'pending' ? 'Mở mã QR' : 'Biên lai'}
                            </button>
                          )}
                          {canModify && (
                            <>
                              <button className="link-button" onClick={() => setRescheduleTarget(appt)}>Đổi lịch</button>
                              <button className="link-button danger-link" onClick={() => void handleCancel(appt)}>Huỷ</button>
                            </>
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
              { label: 'Trạng thái', value: statusLabel(detail.status) },
              { label: 'Bác sĩ', value: doctorMap.get(detail.doctorId)?.fullName ?? `Bác sĩ #${detail.doctorId}` },
              { label: 'Cơ sở khám', value: clinicMap.get(detail.clinicId)?.name ?? `Cơ sở #${detail.clinicId}` },
              { label: 'Thời gian khám', value: formatTimeRange(detail.startsAt, detail.endsAt) },
              { label: 'Lý do khám', value: detail.reason },
            ]}
          />
        </Drawer>
      )}

      {rescheduleTarget && (
        <RescheduleDrawer
          appointment={rescheduleTarget}
          clinicMap={clinicMap}
          onClose={() => setRescheduleTarget(null)}
          onDone={async () => {
            setRescheduleTarget(null)
            setToast('Đã đổi khung giờ lịch hẹn thành công.')
            await load()
          }}
        />
      )}

      {createDepositFor && (
        <CreateDepositDrawer
          appointments={appointments.filter((a) => ['booked', 'confirmed'].includes(a.status.toLowerCase()))}
          initialAppointmentId={createDepositFor.id}
          defaultAmount={depositSettings?.defaultAmountMinor ?? 100000}
          expiryMinutes={depositSettings?.expiryMinutes ?? 15}
          onClose={() => setCreateDepositFor(null)}
          onCreated={async (created) => {
            setCreateDepositFor(null)
            setActiveDeposit(created)
            setToast('Đã tạo mã VietQR đặt cọc.')
            await load()
          }}
        />
      )}

      {activeDeposit && (
        <Drawer eyebrow="MÃ VIETQR ĐẶT CỌC" title={activeDeposit.code} onClose={() => setActiveDeposit(null)}>
          <DepositQrCard
            deposit={activeDeposit}
            onUpdated={(updated) => {
              setActiveDeposit(updated)
              setToast(updated.status === 'paid' ? 'Thanh toán đặt cọc thành công!' : 'Đã cập nhật đặt cọc.')
              void load()
            }}
            onCreateNew={() => {
              const target = appointments.find((a) => a.id === activeDeposit.appointmentId)
              setActiveDeposit(null)
              if (target) setCreateDepositFor(target)
            }}
          />
        </Drawer>
      )}
    </div>
  )
}

function BookingPanel({
  doctors,
  clinics,
  initialDoctorId,
  onClose,
  onBooked,
}: {
  doctors: PublicDoctor[]
  clinics: Map<number, PublicClinic>
  initialDoctorId?: number
  onClose: () => void
  onBooked: (created: PatientAppointment) => Promise<void>
}) {
  const [doctorId, setDoctorId] = useState<string>(initialDoctorId ? String(initialDoctorId) : '')
  const [slots, setSlots] = useState<AvailabilitySlot[]>([])
  const [selectedDate, setSelectedDate] = useState<string>('')
  const [selectedSlotId, setSelectedSlotId] = useState<number | null>(null)
  const [reason, setReason] = useState('')
  const [loadingSlots, setLoadingSlots] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  const dateKeyOf = (epochSec: number) =>
    new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' }).format(new Date(epochSec * 1000))

  useEffect(() => {
    if (!doctorId) {
      setSlots([])
      setSelectedDate('')
      setSelectedSlotId(null)
      return
    }
    setLoadingSlots(true)
    setError('')
    void listDoctorAvailability(Number(doctorId))
      .then((list) => {
        setSlots(list)
        const firstDate = list[0] ? dateKeyOf(list[0].startsAt) : ''
        setSelectedDate(firstDate)
        setSelectedSlotId(list[0]?.id ?? null)
      })
      .catch((cause) => {
        setSlots([])
        setError(cause instanceof Error ? cause.message : 'Không thể tải khung giờ trống.')
      })
      .finally(() => setLoadingSlots(false))
  }, [doctorId])

  const groupedDates = useMemo(() => {
    const map = new Map<string, AvailabilitySlot[]>()
    slots.forEach((slot) => {
      const key = dateKeyOf(slot.startsAt)
      const list = map.get(key) ?? []
      list.push(slot)
      map.set(key, list)
    })
    return map
  }, [slots])

  const dateKeys = [...groupedDates.keys()]
  const daySlots = groupedDates.get(selectedDate) ?? []
  const selectedSlot = slots.find((s) => s.id === selectedSlotId)

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!selectedSlot) return
    setSubmitting(true)
    setError('')
    try {
      const created = await bookAppointment({
        shiftId: selectedSlot.id,
        startsAt: selectedSlot.startsAt,
        endsAt: selectedSlot.endsAt,
        reason,
      })
      await onBooked(created)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể đặt lịch khám.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form className="booking-panel" onSubmit={submit}>
      <div className="section-heading">
        <div>
          <span className="eyebrow">ĐẶT LỊCH MỚI</span>
          <h2>Chọn bác sĩ và khung giờ trống</h2>
        </div>
        <button type="button" className="icon-button" onClick={onClose} aria-label="Đóng">
          ×
        </button>
      </div>
      {error && <div className="form-error">{error}</div>}
      <div className="booking-step active">
        <span>1</span>
        <div className="booking-step-body">
          <strong>Chọn bác sĩ</strong>
          <select
            className="filter-select full-width"
            required
            value={doctorId}
            onChange={(event) => setDoctorId(event.target.value)}
          >
            <option value="">Chọn bác sĩ phụ trách</option>
            {doctors.map((d) => (
              <option key={d.id} value={d.id}>
                {d.fullName}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className={`booking-step ${doctorId ? 'active' : ''}`}>
        <span>2</span>
        <div className="booking-step-body">
          <strong>Chọn ngày và ca khám 30 phút còn trống</strong>
          {loadingSlots && <p>Đang tải khung giờ trống...</p>}
          {!loadingSlots && doctorId && slots.length === 0 && (
            <p>Bác sĩ này hiện chưa có khung giờ trống trong thời gian tới.</p>
          )}
          {!loadingSlots && dateKeys.length > 0 && (
            <>
              <div className="date-pills">
                {dateKeys.map((day) => (
                  <button
                    type="button"
                    key={day}
                    className={`date-pill ${selectedDate === day ? 'selected' : ''}`}
                    onClick={() => {
                      setSelectedDate(day)
                      setSelectedSlotId(groupedDates.get(day)?.[0]?.id ?? null)
                    }}
                  >
                    {day} <small>({groupedDates.get(day)?.length ?? 0} ca)</small>
                  </button>
                ))}
              </div>
              <div className="slot-grid">
                {daySlots.map((slot) => {
                  const timePart = formatTimeRange(slot.startsAt, slot.endsAt).split('· ')[1] ?? formatTimeRange(slot.startsAt, slot.endsAt)
                  return (
                    <button
                      type="button"
                      key={slot.id}
                      className={`slot ${selectedSlotId === slot.id ? 'selected' : ''}`}
                      onClick={() => setSelectedSlotId(slot.id)}
                    >
                      <div>{timePart}</div>
                      <small>{clinics.get(slot.clinicId)?.name ?? `Cơ sở #${slot.clinicId}`}</small>
                    </button>
                  )
                })}
              </div>
            </>
          )}
        </div>
      </div>

      <div className={`booking-step ${selectedSlot ? 'active' : ''}`}>
        <span>3</span>
        <div className="booking-step-body">
          <strong>Lý do khám (tuỳ chọn)</strong>
          <textarea
            className="text-input full-width"
            rows={2}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            placeholder="Mô tả triệu chứng hoặc nhu cầu khám..."
          />
        </div>
      </div>

      <div className="drawer-actions">
        <button type="button" className="button secondary" onClick={onClose}>
          Huỷ
        </button>
        <button type="submit" className="button primary" disabled={submitting || !selectedSlot}>
          {submitting ? 'Đang đặt lịch...' : 'Xác nhận đặt lịch'}
        </button>
      </div>
    </form>
  )
}

function RescheduleDrawer({
  appointment,
  clinicMap,
  onClose,
  onDone,
}: {
  appointment: PatientAppointment
  clinicMap: Map<number, PublicClinic>
  onClose: () => void
  onDone: () => Promise<void>
}) {
  const [slots, setSlots] = useState<AvailabilitySlot[]>([])
  const [selectedDate, setSelectedDate] = useState('')
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  const dateKeyOf = (epochSec: number) =>
    new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' }).format(new Date(epochSec * 1000))

  useEffect(() => {
    setLoading(true)
    void listDoctorAvailability(appointment.doctorId)
      .then((list) => {
        const filtered = list.filter((s) => s.id !== appointment.shiftId)
        setSlots(filtered)
        const firstDate = filtered[0] ? dateKeyOf(filtered[0].startsAt) : ''
        setSelectedDate(firstDate)
        setSelectedId(filtered[0]?.id ?? null)
      })
      .catch((cause) => setError(cause instanceof Error ? cause.message : 'Không thể tải lịch trống.'))
      .finally(() => setLoading(false))
  }, [appointment.doctorId, appointment.shiftId])

  const groupedDates = useMemo(() => {
    const map = new Map<string, AvailabilitySlot[]>()
    slots.forEach((slot) => {
      const key = dateKeyOf(slot.startsAt)
      const list = map.get(key) ?? []
      list.push(slot)
      map.set(key, list)
    })
    return map
  }, [slots])

  const dateKeys = [...groupedDates.keys()]
  const daySlots = groupedDates.get(selectedDate) ?? []
  const selected = slots.find((s) => s.id === selectedId)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (!selected) return
    setSaving(true)
    setError('')
    try {
      await reschedulePatientAppointment(appointment.id, {
        version: appointment.version,
        shiftId: selected.id,
        newStartsAt: selected.startsAt,
        newEndsAt: selected.endsAt,
      })
      await onDone()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể đổi khung giờ lịch hẹn.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Drawer eyebrow="ĐỔI LỊCH HẸN" title={`Đổi lịch ${appointment.code}`} onClose={onClose}>
      <form className="metric-form drawer-form" onSubmit={handleSubmit}>
        <p className="lead">Lịch hiện tại: {formatTimeRange(appointment.startsAt, appointment.endsAt)}</p>
        {error && <div className="form-error">{error}</div>}
        {loading && <LoadingCard text="Đang tìm khung giờ trống khác..." />}
        {!loading && slots.length === 0 && <p>Hiện không có khung giờ trống khác cho bác sĩ này.</p>}
        {!loading && dateKeys.length > 0 && (
          <>
            <div className="date-pills">
              {dateKeys.map((day) => (
                <button
                  type="button"
                  key={day}
                  className={`date-pill ${selectedDate === day ? 'selected' : ''}`}
                  onClick={() => {
                    setSelectedDate(day)
                    setSelectedId(groupedDates.get(day)?.[0]?.id ?? null)
                  }}
                >
                  {day} <small>({groupedDates.get(day)?.length ?? 0} ca)</small>
                </button>
              ))}
            </div>
            <div className="slot-grid">
              {daySlots.map((slot) => {
                const timePart = formatTimeRange(slot.startsAt, slot.endsAt).split('· ')[1] ?? formatTimeRange(slot.startsAt, slot.endsAt)
                return (
                  <button
                    type="button"
                    key={slot.id}
                    className={`slot ${selectedId === slot.id ? 'selected' : ''}`}
                    onClick={() => setSelectedId(slot.id)}
                  >
                    <div>{timePart}</div>
                    <small>{clinicMap.get(slot.clinicId)?.name ?? `Cơ sở #${slot.clinicId}`}</small>
                  </button>
                )
              })}
            </div>
          </>
        )}
        <div className="drawer-actions">
          <button type="button" className="button secondary" onClick={onClose}>
            Huỷ
          </button>
          <button type="submit" className="button primary" disabled={saving || !selected}>
            {saving ? 'Đang lưu...' : 'Xác nhận đổi lịch'}
          </button>
        </div>
      </form>
    </Drawer>
  )
}
