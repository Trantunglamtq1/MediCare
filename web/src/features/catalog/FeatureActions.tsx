import { useEffect, useState, type FormEvent } from 'react'
import { ApiError } from '../../shared/api/http'
import {
  bookAppointment, cancelAppointment, confirmDoctorAppointment, createFollowUp, createMedicalRecord,
  createPrescription, createWorkShift, deleteWorkShift, listAvailability, listPublicDoctors, rejectDoctorAppointment, rescheduleAppointment, updateWorkShift,
  updateMedicalRecord, completeMedicalRecord, updatePrescription, cancelPrescription,
  type Availability,
} from '../../shared/api/clinical'
import {
  createDoctor, createSpecialty, deleteSpecialty, updateDoctor, updateSpecialty, updateDoctorStatus, updatePatientStatus,
} from '../../shared/api/admin'
import {
  createMedicationReminder, getAppointmentReminderSettings, getNotificationPreferences,
  recordMedicationIntake, stopMedicationReminder, updateAppointmentReminderSettings,
  updateNotificationPreferences,
  type ResourceValue,
} from '../../shared/api/resources'

type Props = {
  featureId: string
  rows: ResourceValue[]
  onChanged: () => Promise<void>
  onMessage: (message: string) => void
  onError: (message: string) => void
}

const unix = (value: FormDataEntryValue | null) => Math.floor(new Date(String(value ?? '')).getTime() / 1000)
const number = (value: FormDataEntryValue | null) => Number(String(value ?? '0'))
const csvNumbers = (value: FormDataEntryValue | null) => String(value ?? '').split(',').map((part) => Number(part.trim())).filter(Boolean)
const apiError = (cause: unknown) => cause instanceof ApiError ? cause.message : cause instanceof Error ? cause.message : 'Không thể hoàn tất thao tác.'

function Form({ children, onSubmit }: { children: React.ReactNode; onSubmit: (event: FormEvent<HTMLFormElement>) => void }) {
  return <form className="metric-form action-form" onSubmit={onSubmit}>{children}</form>
}

function Field({ name, label, type = 'text', required = true, placeholder }: { name: string; label: string; type?: string; required?: boolean; placeholder?: string }) {
  return <label>{label}<input name={name} type={type} required={required} placeholder={placeholder} /></label>
}

export default function FeatureActions({ featureId, rows, onChanged, onMessage, onError }: Props) {
  const [busy, setBusy] = useState(false)
  const [show, setShow] = useState(false)
  const run = async (work: () => Promise<unknown>, success: string) => {
    setBusy(true); onError('')
    try { await work(); onMessage(success); setShow(false); await onChanged() } catch (cause) { onError(apiError(cause)) } finally { setBusy(false) }
  }
  const form = (work: (data: FormData) => Promise<unknown>, success: string) => async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault(); await run(() => work(new FormData(event.currentTarget)), success)
  }

  if (featureId === 'specialties') return <>
    <button className="button primary" onClick={() => setShow(!show)}>+ Thêm chuyên khoa</button>
    {show && <Form onSubmit={form((data) => Number(data.get('id')) > 0 ? updateSpecialty(number(data.get('id')), { code: String(data.get('code')), name: String(data.get('name')) }) : createSpecialty({ code: String(data.get('code')), name: String(data.get('name')) }), 'Đã lưu chuyên khoa vào database.') }>
      <Field name="id" label="ID (để trống nếu tạo mới)" type="number" required={false} /><Field name="code" label="Mã chuyên khoa" placeholder="CARDIO" /><Field name="name" label="Tên chuyên khoa" placeholder="Tim mạch" />
      <button className="button primary" disabled={busy}>Lưu chuyên khoa</button>
    </Form>}
  </>

  if (featureId === 'doctors') return <>
    <button className="button primary" onClick={() => setShow(!show)}>+ Thêm bác sĩ</button>
    {show && <Form onSubmit={form((data) => Number(data.get('id')) > 0 ? updateDoctor(number(data.get('id')), { fullName: String(data.get('fullName')), phone: String(data.get('phone') ?? ''), licenseNumber: String(data.get('licenseNumber')), biography: String(data.get('biography') ?? '') }) : createDoctor({
      email: String(data.get('email')), fullName: String(data.get('fullName')), password: String(data.get('password')),
      phone: String(data.get('phone') ?? ''), licenseNumber: String(data.get('licenseNumber')), biography: String(data.get('biography') ?? ''),
      specialtyIds: csvNumbers(data.get('specialtyIds')), clinicIds: csvNumbers(data.get('clinicIds')),
    }), 'Đã tạo tài khoản bác sĩ trong database.') }>
      <Field name="id" label="ID (để trống nếu tạo mới)" type="number" required={false} /><Field name="fullName" label="Họ và tên" /><Field name="email" label="Email" type="email" required={false} /><Field name="password" label="Mật khẩu" type="password" required={false} />
      <Field name="licenseNumber" label="Số giấy phép" /><Field name="phone" label="Số điện thoại" required={false} /><Field name="specialtyIds" label="ID chuyên khoa (phân cách bằng dấu phẩy)" />
      <Field name="clinicIds" label="ID cơ sở (phân cách bằng dấu phẩy)" /><button className="button primary" disabled={busy}>Tạo bác sĩ</button>
    </Form>}
  </>

  if (featureId === 'booking') return <>
    <button className="button primary" onClick={() => setShow(!show)}>+ Đặt lịch khám</button>
    {show && <BookingForm busy={busy} onBook={(payload) => run(() => bookAppointment(payload), 'Đã đặt lịch và ghi vào database.')} />}
  </>

  if (featureId === 'appointments') return <>
    <button className="button primary" onClick={() => setShow(!show)}>Thay đổi lịch hẹn</button>
    {show && <Form onSubmit={form((data) => rescheduleAppointment(number(data.get('id')), { version: number(data.get('version')), shiftId: number(data.get('shiftId')), newStartsAt: unix(data.get('startsAt')), newEndsAt: unix(data.get('endsAt')) }), 'Đã đổi lịch hẹn và lưu vào database.') }>
      <Field name="id" label="ID lịch hẹn" type="number" /><Field name="version" label="Phiên bản" type="number" /><Field name="shiftId" label="ID ca khám mới" type="number" /><Field name="startsAt" label="Bắt đầu mới" type="datetime-local" /><Field name="endsAt" label="Kết thúc mới" type="datetime-local" />
      <button className="button primary" disabled={busy}>Lưu lịch mới</button>
    </Form>}
  </>

  if (featureId === 'doctor-schedule') return <>
    <button className="button primary" onClick={() => setShow(!show)}>+ Tạo ca làm việc</button>
    {show && <Form onSubmit={form((data) => Number(data.get('shiftId')) > 0 ? updateWorkShift(number(data.get('shiftId')), { startsAt: unix(data.get('startsAt')), endsAt: unix(data.get('endsAt')) }) : createWorkShift({ clinicId: number(data.get('clinicId')), startsAt: unix(data.get('startsAt')), endsAt: unix(data.get('endsAt')) }), 'Đã lưu ca làm việc vào database.') }>
      <Field name="shiftId" label="ID ca (để trống nếu tạo mới)" type="number" required={false} /><Field name="clinicId" label="ID cơ sở" type="number" required={false} /><Field name="startsAt" label="Bắt đầu" type="datetime-local" /><Field name="endsAt" label="Kết thúc" type="datetime-local" />
      <button className="button primary" disabled={busy}>Lưu ca làm việc</button>
    </Form>}
  </>

  if (featureId === 'medical-records') return <>
    <button className="button primary" onClick={() => setShow(!show)}>+ Tạo bệnh án</button>
    {show && <Form onSubmit={form((data) => createMedicalRecord(number(data.get('appointmentId')), {
      chiefComplaint: String(data.get('chiefComplaint')), examinationNotes: String(data.get('examinationNotes') ?? ''), treatmentNotes: String(data.get('treatmentNotes') ?? ''), diagnosisNotes: String(data.get('diagnosisNotes') ?? ''), observationsNotes: String(data.get('observationsNotes') ?? ''), version: 0,
    }), 'Đã tạo bệnh án và lưu vào database.') }>
      <Field name="appointmentId" label="ID lịch hẹn" type="number" /><Field name="chiefComplaint" label="Lý do khám" /><Field name="examinationNotes" label="Ghi chú khám" required={false} /><Field name="treatmentNotes" label="Điều trị" required={false} /><Field name="diagnosisNotes" label="Chẩn đoán" required={false} /><Field name="observationsNotes" label="Theo dõi" required={false} />
      <button className="button primary" disabled={busy}>Lưu bệnh án</button>
      <Field name="recordId" label="ID bệnh án để cập nhật/hoàn tất" type="number" required={false} /><Field name="version" label="Phiên bản bệnh án" type="number" required={false} />
      <button type="button" className="button secondary" disabled={busy} onClick={(event) => { const form = new FormData((event.currentTarget as HTMLButtonElement).form!); void run(() => updateMedicalRecord(number(form.get('recordId')), { chiefComplaint: String(form.get('chiefComplaint') ?? ''), examinationNotes: String(form.get('examinationNotes') ?? ''), treatmentNotes: String(form.get('treatmentNotes') ?? ''), diagnosisNotes: String(form.get('diagnosisNotes') ?? ''), observationsNotes: String(form.get('observationsNotes') ?? ''), version: number(form.get('version')) }), 'Đã cập nhật bệnh án trong database.') }}>Cập nhật bệnh án</button>
      <button type="button" className="button secondary" disabled={busy} onClick={(event) => { const form = new FormData((event.currentTarget as HTMLButtonElement).form!); void run(() => completeMedicalRecord(number(form.get('recordId')), number(form.get('version'))), 'Đã hoàn tất bệnh án trong database.') }}>Hoàn tất bệnh án</button>
    </Form>}
  </>

  if (featureId === 'prescriptions') return <>
    <button className="button primary" onClick={() => setShow(!show)}>+ Tạo đơn thuốc</button>
    {show && <Form onSubmit={form((data) => createPrescription(number(data.get('recordId')), { notes: String(data.get('notes') ?? ''), version: 0, items: [{ medicationId: number(data.get('medicationId')), doseText: String(data.get('doseText')), route: String(data.get('route')), frequencyText: String(data.get('frequencyText')), durationDays: number(data.get('durationDays')), quantity: number(data.get('quantity')), instructions: String(data.get('instructions') ?? '') }] }), 'Đã tạo đơn thuốc và lưu vào database.') }>
      <Field name="recordId" label="ID bệnh án" type="number" /><Field name="medicationId" label="ID thuốc" type="number" /><Field name="doseText" label="Liều dùng" /><Field name="route" label="Đường dùng" /><Field name="frequencyText" label="Tần suất" /><Field name="durationDays" label="Số ngày" type="number" /><Field name="quantity" label="Số lượng" type="number" /><Field name="instructions" label="Hướng dẫn" required={false} />
      <button className="button primary" disabled={busy}>Lưu đơn thuốc</button>
      <Field name="prescriptionId" label="ID đơn thuốc để cập nhật/huỷ" type="number" required={false} /><Field name="version" label="Phiên bản đơn thuốc" type="number" required={false} /><Field name="cancelReason" label="Lý do huỷ" required={false} />
      <button type="button" className="button secondary" disabled={busy} onClick={(event) => { const form = new FormData((event.currentTarget as HTMLButtonElement).form!); void run(() => updatePrescription(number(form.get('prescriptionId')), { notes: String(form.get('instructions') ?? ''), version: number(form.get('version')), items: [{ medicationId: number(form.get('medicationId')), doseText: String(form.get('doseText')), route: String(form.get('route')), frequencyText: String(form.get('frequencyText')), durationDays: number(form.get('durationDays')), quantity: number(form.get('quantity')), instructions: String(form.get('instructions') ?? '') }] }), 'Đã cập nhật đơn thuốc trong database.') }}>Cập nhật đơn thuốc</button>
      <button type="button" className="button secondary" disabled={busy} onClick={(event) => { const form = new FormData((event.currentTarget as HTMLButtonElement).form!); void run(() => cancelPrescription(number(form.get('prescriptionId')), number(form.get('version')), String(form.get('cancelReason') ?? 'Người dùng yêu cầu huỷ')), 'Đã huỷ đơn thuốc trong database.') }}>Huỷ đơn thuốc</button>
    </Form>}
  </>

  if (featureId === 'followups') return <>
    <button className="button primary" onClick={() => setShow(!show)}>+ Tạo lịch tái khám</button>
    {show && <Form onSubmit={form((data) => createFollowUp(number(data.get('recordId')), { startsAt: unix(data.get('startsAt')), endsAt: unix(data.get('endsAt')), notes: String(data.get('notes') ?? '') }), 'Đã lưu lịch tái khám vào database.') }>
      <Field name="recordId" label="ID bệnh án" type="number" /><Field name="startsAt" label="Bắt đầu" type="datetime-local" /><Field name="endsAt" label="Kết thúc" type="datetime-local" /><Field name="notes" label="Ghi chú" required={false} /><button className="button primary" disabled={busy}>Lưu lịch tái khám</button>
    </Form>}
  </>

  if (featureId === 'reminders') return <ReminderSettings busy={busy} onError={onError} onMessage={onMessage} onChanged={onChanged} />
  if (featureId === 'notifications') return <NotificationSettings busy={busy} onError={onError} onMessage={onMessage} onChanged={onChanged} />
  if (featureId === 'medication-reminders') return <>
    <button className="button primary" onClick={() => setShow(!show)}>+ Thêm nhắc uống thuốc</button>
    {show && <Form onSubmit={form((data) => createMedicationReminder({ medicationId: number(data.get('medicationId')), prescriptionItemId: number(data.get('prescriptionItemId')) || null, doseText: String(data.get('doseText')), startsOn: String(data.get('startsOn')), endsOn: String(data.get('endsOn') ?? ''), timezone: String(data.get('timezone') || 'Asia/Ho_Chi_Minh'), times: [{ localTime: String(data.get('localTime')), weekdaysMask: 127 }] }), 'Đã lưu nhắc uống thuốc vào database.') }>
      <Field name="medicationId" label="ID thuốc" type="number" /><Field name="prescriptionItemId" label="ID dòng đơn thuốc" type="number" required={false} /><Field name="doseText" label="Liều dùng" /><Field name="startsOn" label="Ngày bắt đầu" type="date" /><Field name="endsOn" label="Ngày kết thúc" type="date" required={false} /><Field name="timezone" label="Múi giờ" required={false} /><Field name="localTime" label="Giờ uống" type="time" /><button className="button primary" disabled={busy}>Lưu nhắc thuốc</button>
    </Form>}
  </>

  return null
}

function BookingForm({ busy, onBook }: { busy: boolean; onBook: (payload: { shiftId: number; startsAt: number; endsAt: number; reason?: string }) => Promise<void> }) {
  const [doctors, setDoctors] = useState<ResourceValue[]>([])
  const [doctorId, setDoctorId] = useState('')
  const [availability, setAvailability] = useState<Availability[]>([])
  const [shiftId, setShiftId] = useState('')
  const [reason, setReason] = useState('')
  useEffect(() => { void listPublicDoctors().then((page) => setDoctors(page.items)).catch(() => setDoctors([])) }, [])
  useEffect(() => { if (doctorId) void listAvailability(Number(doctorId)).then(setAvailability).catch(() => setAvailability([])); else setAvailability([]) }, [doctorId])
  const selected = availability.find((item) => String(item.id) === shiftId)
  return <form className="metric-form action-form" onSubmit={(event) => { event.preventDefault(); if (selected) void onBook({ shiftId: selected.id, startsAt: selected.startsAt, endsAt: selected.endsAt, reason }) }}>
    <label>Bác sĩ<select required value={doctorId} onChange={(event) => { setDoctorId(event.target.value); setShiftId('') }}><option value="">Chọn bác sĩ</option>{doctors.map((doctor) => <option key={String(doctor.id)} value={String(doctor.id)}>{String(doctor.fullName ?? doctor.name ?? doctor.id)}</option>)}</select></label>
    <label>Ca khám<select required value={shiftId} onChange={(event) => setShiftId(event.target.value)}><option value="">{doctorId ? (availability.length ? 'Chọn ca trống' : 'Không có ca trống') : 'Chọn bác sĩ trước'}</option>{availability.map((item) => <option key={item.id} value={String(item.id)}>{new Date(item.startsAt * 1000).toLocaleString('vi-VN')} - {new Date(item.endsAt * 1000).toLocaleTimeString('vi-VN')}</option>)}</select></label>
    <label>Lý do khám<input value={reason} onChange={(event) => setReason(event.target.value)} /></label>
    <button className="button primary" disabled={busy || !selected}>Xác nhận đặt lịch</button>
  </form>
}

type SettingsProps = Omit<Props, 'featureId' | 'rows'> & { busy: boolean }

function ReminderSettings({ busy, onError, onMessage, onChanged }: SettingsProps) {
  const [show, setShow] = useState(false)
  const [value, setValue] = useState<ResourceValue | null>(null)
  const open = async () => { try { setValue(await getAppointmentReminderSettings()); setShow(true) } catch (cause) { onError(apiError(cause)) } }
  return <><button className="button primary" onClick={() => void (show ? setShow(false) : open())}>⚙ Cài đặt nhắc lịch</button>{show && <Form onSubmit={async (event) => { event.preventDefault(); const data = new FormData(event.currentTarget); try { await updateAppointmentReminderSettings({ enabled: data.get('enabled') === 'on', timezone: String(data.get('timezone')), leadMinutes: Number(data.get('leadMinutes')) }); onMessage('Đã lưu cài đặt nhắc lịch vào database.'); setShow(false); await onChanged() } catch (cause) { onError(apiError(cause)) } }}><label>Bật nhắc lịch<input name="enabled" type="checkbox" defaultChecked={Boolean(value?.enabled)} /></label><Field name="timezone" label="Múi giờ" required={false} placeholder="Asia/Ho_Chi_Minh" /><Field name="leadMinutes" label="Nhắc trước (phút)" type="number" placeholder="60" /><button className="button primary" disabled={busy}>Lưu cài đặt</button></Form>}</>
}

function NotificationSettings({ busy, onError, onMessage, onChanged }: SettingsProps) {
  const [show, setShow] = useState(false)
  const [value, setValue] = useState<ResourceValue | null>(null)
  const open = async () => { try { setValue(await getNotificationPreferences()); setShow(true) } catch (cause) { onError(apiError(cause)) } }
  return <><button className="button primary" onClick={() => void (show ? setShow(false) : open())}>⚙ Cài đặt thông báo</button>{show && <Form onSubmit={async (event) => { event.preventDefault(); const data = new FormData(event.currentTarget); try { await updateNotificationPreferences({ inAppEnabled: data.get('inAppEnabled') === 'on', pushEnabled: data.get('pushEnabled') === 'on', emailEnabled: data.get('emailEnabled') === 'on', smsEnabled: data.get('smsEnabled') === 'on' }); onMessage('Đã lưu cài đặt thông báo vào database.'); setShow(false); await onChanged() } catch (cause) { onError(apiError(cause)) } }}><label>Trong ứng dụng<input name="inAppEnabled" type="checkbox" defaultChecked={Boolean(value?.inAppEnabled)} /></label><label>Thông báo đẩy<input name="pushEnabled" type="checkbox" defaultChecked={Boolean(value?.pushEnabled)} /></label><label>Email<input name="emailEnabled" type="checkbox" defaultChecked={Boolean(value?.emailEnabled)} /></label><label>SMS<input name="smsEnabled" type="checkbox" defaultChecked={Boolean(value?.smsEnabled)} /></label><button className="button primary" disabled={busy}>Lưu cài đặt</button></Form>}</>
}

export async function runRowAction(featureId: string, row: ResourceValue, action: string, onChanged: () => Promise<void>, onMessage: (message: string) => void, onError: (message: string) => void) {
  try {
    const id = Number(row.id)
    const version = Number(row.version ?? 0)
    if (featureId === 'specialties' && action === 'delete') await deleteSpecialty(id)
    else if (featureId === 'patients') await updatePatientStatus(id, action)
    else if (featureId === 'doctors') await updateDoctorStatus(id, action)
    else if ((featureId === 'appointments' || featureId === 'booking') && action === 'cancel') await cancelAppointment(id, version)
    else if (featureId === 'doctor-appointments' && action === 'confirm') await confirmDoctorAppointment(id, version)
    else if (featureId === 'doctor-appointments' && action === 'reject') await rejectDoctorAppointment(id, version, 'Bác sĩ từ chối lịch hẹn')
    else if (featureId === 'doctor-schedule' && action === 'delete') await deleteWorkShift(id)
    else if (featureId === 'medication-reminders' && action === 'stop') await stopMedicationReminder(id)
    else if (featureId === 'medication-reminders' && action === 'intake') await recordMedicationIntake(id, { scheduledAt: Math.floor(Date.now() / 1000), status: 'taken' })
    else return
    onMessage('Đã cập nhật dữ liệu thật trong database.'); await onChanged()
  } catch (cause) { onError(apiError(cause)) }
}
