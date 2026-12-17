export function formatDateTime(epochSeconds?: number | null): string {
  if (!epochSeconds) return '—'
  return new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(epochSeconds * 1000))
}

export function formatDate(epochSeconds?: number | null): string {
  if (!epochSeconds) return '—'
  return new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(epochSeconds * 1000))
}

export function formatTimeRange(startsAt?: number | null, endsAt?: number | null): string {
  if (!startsAt) return '—'
  const start = new Date(startsAt * 1000)
  const datePart = new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' }).format(start)
  const startTime = new Intl.DateTimeFormat('vi-VN', { hour: '2-digit', minute: '2-digit' }).format(start)
  if (!endsAt) return `${datePart} · ${startTime}`
  const endTime = new Intl.DateTimeFormat('vi-VN', { hour: '2-digit', minute: '2-digit' }).format(new Date(endsAt * 1000))
  return `${datePart} · ${startTime} - ${endTime}`
}

export function formatIsoDate(iso?: string | null): string {
  if (!iso) return '—'
  const parts = iso.split('-')
  if (parts.length !== 3) return iso
  return `${parts[2]}/${parts[1]}/${parts[0]}`
}

export function toDateTimeLocalInput(epochSeconds: number): string {
  const d = new Date(epochSeconds * 1000)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function fromDateTimeLocalInput(value: string): number {
  const ms = new Date(value).getTime()
  return Number.isNaN(ms) ? 0 : Math.floor(ms / 1000)
}

export function sexLabel(sex?: string | null): string {
  switch ((sex ?? '').toLowerCase()) {
    case 'male':
    case 'm':
      return 'Nam'
    case 'female':
    case 'f':
      return 'Nữ'
    case 'other':
      return 'Khác'
    case 'unknown':
      return 'Chưa xác định'
    case '':
      return 'Chưa cập nhật'
    default:
      return sex ?? '—'
  }
}

export function statusLabel(status?: string | null): string {
  switch ((status ?? '').toLowerCase()) {
    case 'booked':
    case 'pending_confirmation':
    case 'requested':
      return 'Chờ xác nhận'
    case 'pending':
      return 'Đang chờ'
    case 'paid':
      return 'Đã thanh toán'
    case 'expired':
      return 'Hết hạn'
    case 'refunded':
      return 'Đã hoàn cọc'
    case 'confirmed':
      return 'Đã xác nhận'
    case 'checked_in':
      return 'Đã tiếp đón'
    case 'completed':
    case 'done':
      return 'Hoàn tất'
    case 'cancelled':
    case 'canceled':
      return 'Đã huỷ'
    case 'no_show':
      return 'Vắng mặt'
    case 'rejected':
      return 'Từ chối'
    case 'rescheduled':
      return 'Đã đổi lịch'
    case 'draft':
      return 'Bản nháp'
    case 'active':
      return 'Đang hoạt động'
    case 'paused':
      return 'Tạm dừng'
    case 'stopped':
      return 'Đã dừng'
    case 'disabled':
    case 'locked':
      return 'Đã khoá'
    case 'taken':
      return 'Đã uống'
    case 'skipped':
      return 'Đã bỏ qua'
    case 'scheduled':
      return 'Đã lên lịch'
    case 'enqueued':
    case 'queued':
      return 'Đang chờ gửi'
    case 'sent':
      return 'Đã gửi'
    case 'failed':
      return 'Gửi thất bại'
    case 'read':
      return 'Đã đọc'
    case 'unread':
      return 'Chưa đọc'
    case 'open':
      return 'Đang mở'
    default:
      return status || '—'
  }
}

export function depositStatusLabel(status?: string | null): string {
  if ((status ?? '').toLowerCase() === 'pending') return 'Chờ thanh toán'
  return statusLabel(status)
}

export function statusTone(status?: string | null): 'good' | 'danger' | 'pending' {
  const normalized = (status ?? '').toLowerCase()
  if (['confirmed', 'checked_in', 'completed', 'done', 'active', 'taken', 'sent', 'read', 'open', 'paid'].includes(normalized)) return 'good'
  if (['cancelled', 'canceled', 'rejected', 'no_show', 'stopped', 'disabled', 'locked', 'failed', 'skipped', 'expired'].includes(normalized)) return 'danger'
  return 'pending'
}

export function formatVnd(amountMinor?: number | null): string {
  if (amountMinor === null || amountMinor === undefined) return '—'
  return `${new Intl.NumberFormat('vi-VN').format(amountMinor)} ₫`
}

export function routeLabel(route?: string | null): string {
  switch ((route ?? '').toLowerCase()) {
    case 'oral':
      return 'Đường uống'
    case 'topical':
      return 'Bôi ngoài da'
    case 'injection':
      return 'Tiêm'
    case 'inhalation':
      return 'Hít / Xịt'
    default:
      return route || 'Theo chỉ dẫn'
  }
}

export function reminderSourceLabel(source?: string | null): string {
  switch ((source ?? '').toLowerCase()) {
    case 'appointment':
      return 'Lịch khám'
    case 'follow_up':
    case 'followup':
      return 'Tái khám'
    default:
      return 'Lịch hẹn'
  }
}

export function notificationChannelLabel(channel?: string | null): string {
  switch ((channel ?? '').toLowerCase()) {
    case 'in_app':
      return 'Trong ứng dụng'
    case 'push':
      return 'Thông báo đẩy'
    case 'email':
      return 'Email'
    case 'sms':
      return 'Tin nhắn SMS'
    default:
      return channel || 'Hệ thống'
  }
}

export function notificationKindLabel(kind?: string | null): string {
  switch ((kind ?? '').toLowerCase()) {
    case 'appointment_reminder':
      return 'Nhắc lịch khám'
    case 'followup_reminder':
    case 'follow_up_reminder':
      return 'Nhắc tái khám'
    case 'medication_reminder':
      return 'Nhắc uống thuốc'
    default:
      return 'Thông báo'
  }
}

export function weekdaysLabel(mask: number): string {
  if (mask === 127) return 'Mỗi ngày'
  const names = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN']
  const picked = names.filter((_, index) => (mask & (1 << index)) !== 0)
  return picked.length ? picked.join(', ') : 'Mỗi ngày'
}

export function initials(name?: string | null): string {
  if (!name) return 'MC'
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return `${parts[0][0] ?? ''}${parts[parts.length - 1][0] ?? ''}`.toUpperCase()
}
