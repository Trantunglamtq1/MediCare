import { useState } from 'react'
import { toDateTimeLocalInput } from '../../shared/format'
import type { HealthMetricInput, MetricType } from './model'
import { metricLabels, metricUnits } from './model'

type Props = {
  initial?: HealthMetricInput
  onCancel: () => void
  onSubmit: (input: HealthMetricInput) => Promise<void>
}

const nowLocal = () => toDateTimeLocalInput(Math.floor(Date.now() / 1000))

export function MetricForm({ initial, onCancel, onSubmit }: Props) {
  const [type, setType] = useState<MetricType>(initial?.metricType ?? 'weight')
  const [primary, setPrimary] = useState(initial?.valuePrimary?.toString() ?? '')
  const [secondary, setSecondary] = useState(initial?.valueSecondary?.toString() ?? '')
  const [date, setDate] = useState(initial ? toDateTimeLocalInput(initial.measuredAt) : nowLocal())
  const [note, setNote] = useState(initial?.note ?? '')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const validate = () => {
    const a = Number(primary)
    const b = Number(secondary)
    const bounds: Record<MetricType, [number, number]> = {
      weight: [0.1, 500], height: [30, 250], heart_rate: [20, 300], blood_pressure: [40, 300], blood_glucose: [0.1, 100],
    }
    if (!primary || !Number.isFinite(a) || a < bounds[type][0] || a > bounds[type][1]) return 'Nhập giá trị hợp lệ trong khoảng cho phép.'
    if (type === 'blood_pressure' && (!secondary || !Number.isFinite(b) || b < 20 || b > 200 || a <= b)) return 'Huyết áp tâm thu phải lớn hơn tâm trương.'
    if (!date) return 'Chọn thời điểm đo.'
    if (note.length > 1000) return 'Ghi chú tối đa 1000 ký tự.'
    return ''
  }

  async function submit(event: React.FormEvent) {
    event.preventDefault()
    const validation = validate()
    if (validation) return setError(validation)
    setSaving(true)
    setError('')
    try {
      await onSubmit({
        metricType: type, valuePrimary: Number(primary), valueSecondary: type === 'blood_pressure' ? Number(secondary) : undefined,
        unit: metricUnits[type], measuredAt: Math.floor(new Date(date).getTime() / 1000), note: note || undefined, version: initial?.version,
      })
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu lần đo.')
    } finally {
      setSaving(false)
    }
  }

  return <form className="metric-form" onSubmit={submit}>
    <div className="drawer-heading"><div><span className="eyebrow">DỮ LIỆU CỦA BẠN</span><h2>{initial ? 'Chỉnh sửa lần đo' : 'Ghi nhận chỉ số'}</h2></div><button type="button" className="icon-button" onClick={onCancel} aria-label="Đóng">×</button></div>
    <label>Loại chỉ số<select value={type} onChange={(event) => setType(event.target.value as MetricType)}>{Object.entries(metricLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label>
    <div className="form-grid"><label>{type === 'blood_pressure' ? 'Tâm thu' : 'Giá trị'}<div className="input-with-unit"><input inputMode="decimal" value={primary} onChange={(event) => setPrimary(event.target.value)} placeholder="0.0" /><span>{metricUnits[type]}</span></div></label>{type === 'blood_pressure' && <label>Tâm trương<div className="input-with-unit"><input inputMode="decimal" value={secondary} onChange={(event) => setSecondary(event.target.value)} placeholder="0.0" /><span>mmHg</span></div></label>}</div>
    <label>Thời điểm đo<input type="datetime-local" value={date} onChange={(event) => setDate(event.target.value)} /></label>
    <label>Ghi chú <span className="optional">Không bắt buộc</span><textarea rows={3} value={note} onChange={(event) => setNote(event.target.value)} placeholder="Ví dụ: đo sau khi nghỉ 5 phút" /></label>
    {error && <div className="form-error" role="alert">{error}</div>}
    <div className="drawer-actions"><button type="button" className="button secondary" onClick={onCancel}>Hủy</button><button className="button primary" disabled={saving}>{saving ? 'Đang lưu…' : 'Lưu chỉ số'}</button></div>
  </form>
}
