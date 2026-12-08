import { useEffect, useMemo, useState } from 'react'
import type { HealthMetric, HealthMetricInput, MetricType } from './model'
import { metricLabels, metricUnits } from './model'
import { ApiHealthMetricsRepository, DemoHealthMetricsRepository, type HealthMetricsRepository } from '../../shared/api/healthMetrics'
import { ApiError } from '../../shared/api/http'
import { MetricForm } from './MetricForm'

const formatDate = (seconds: number) => new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: 'short', year: 'numeric' }).format(new Date(seconds * 1000))
const formatValue = (row: HealthMetric) => row.metricType === 'blood_pressure' ? `${row.valuePrimary}/${row.valueSecondary}` : `${row.valuePrimary}`
const demoMode = import.meta.env.VITE_DEMO_MODE !== 'false'

function Sparkline() {
  return <svg className="sparkline" viewBox="0 0 240 72" role="img" aria-label="Xu hướng cân nặng ổn định"><path d="M3 54 C25 48, 27 29, 49 39 S73 55, 93 30 S115 26, 134 36 S160 45, 177 22 S207 28, 237 12" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" /><circle cx="237" cy="12" r="5" fill="currentColor" /></svg>
}

export default function HealthMetricsPage() {
  const repository = useMemo<HealthMetricsRepository>(() => demoMode ? new DemoHealthMetricsRepository() : new ApiHealthMetricsRepository(), [])
  const [rows, setRows] = useState<HealthMetric[]>([])
  const [filter, setFilter] = useState<MetricType | 'all'>('all')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [drawer, setDrawer] = useState<HealthMetric | 'new' | null>(null)

  const load = async () => {
    setLoading(true); setError('')
    try { setRows((await repository.list(filter === 'all' ? undefined : filter)).items) } catch (cause) { setError(cause instanceof Error ? cause.message : 'Không thể tải chỉ số.') } finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [filter])

  const latestWeight = rows.find((row) => row.metricType === 'weight')
  const latestPressure = rows.find((row) => row.metricType === 'blood_pressure')
  const latestHeartRate = rows.find((row) => row.metricType === 'heart_rate')

  async function save(input: HealthMetricInput) {
    if (drawer && drawer !== 'new') await repository.update(drawer.id, input)
    else await repository.create(input)
    setDrawer(null); await load()
  }
  async function hide(row: HealthMetric) {
    if (!window.confirm('Ẩn lần đo này khỏi danh sách của bạn?')) return
    await repository.hide(row.id); await load()
  }

  return <div className="page-content">
    <div className="page-heading"><div><span className="eyebrow">THEO DÕI SỨC KHỎE</span><h1>Chỉ số của tôi</h1><p className="lead">Theo dõi những thay đổi nhỏ mỗi ngày, theo cách dễ hiểu và riêng tư.</p></div><button className="button primary" onClick={() => setDrawer('new')}><span className="button-plus">+</span> Ghi nhận chỉ số</button></div>
    {demoMode && <div className="demo-banner"><span>✦</span><div><strong>Chế độ xem thử</strong><p>Bạn đang xem dữ liệu tổng hợp. Khi kết nối backend, các thao tác sẽ được lưu vào hồ sơ của bạn.</p></div></div>}
    <section className="metric-summary" aria-label="Tóm tắt chỉ số">
      <article className="summary-card accent-teal"><div className="summary-icon">↗</div><div><span>Cân nặng gần nhất</span><strong>{latestWeight ? `${latestWeight.valuePrimary} kg` : '—'}</strong><small>{latestWeight ? formatDate(latestWeight.measuredAt) : 'Chưa có dữ liệu'}</small></div></article>
      <article className="summary-card accent-lilac"><div className="summary-icon">♥</div><div><span>Huyết áp gần nhất</span><strong>{latestPressure ? `${formatValue(latestPressure)} mmHg` : '—'}</strong><small>{latestPressure ? formatDate(latestPressure.measuredAt) : 'Chưa có dữ liệu'}</small></div></article>
      <article className="summary-card accent-peach"><div className="summary-icon">⌁</div><div><span>Nhịp tim gần nhất</span><strong>{latestHeartRate ? `${latestHeartRate.valuePrimary} bpm` : '—'}</strong><small>{latestHeartRate ? formatDate(latestHeartRate.measuredAt) : 'Chưa có dữ liệu'}</small></div></article>
    </section>
    <section className="trend-card"><div><span className="eyebrow">XU HƯỚNG</span><h2>Cân nặng theo thời gian</h2><p className="muted">Dữ liệu 30 ngày gần nhất</p></div><div className="trend-value"><strong>68.4</strong><span>kg <em>↓ 0.6%</em></span></div><Sparkline /></section>
    <section className="records-section"><div className="section-heading"><div><span className="eyebrow">NHẬT KÝ</span><h2>Lần đo gần đây</h2></div><select className="filter-select" value={filter} onChange={(event) => setFilter(event.target.value as MetricType | 'all')} aria-label="Lọc loại chỉ số"><option value="all">Tất cả chỉ số</option>{Object.entries(metricLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></div>
      {loading && <div className="state-card"><div className="spinner" />Đang tải dữ liệu…</div>}
      {!loading && error && <div className="state-card error-state"><strong>Không thể tải dữ liệu</strong><span>{error}</span><button className="button secondary" onClick={() => void load()}>Thử lại</button></div>}
      {!loading && !error && rows.length === 0 && <div className="state-card"><strong>Chưa có lần đo nào</strong><span>Ghi nhận chỉ số đầu tiên để bắt đầu theo dõi.</span><button className="button primary" onClick={() => setDrawer('new')}>Ghi nhận ngay</button></div>}
      {!loading && !error && rows.length > 0 && <div className="table-wrap"><table><thead><tr><th>Chỉ số</th><th>Giá trị</th><th>Thời điểm</th><th>Ghi chú</th><th><span className="sr-only">Thao tác</span></th></tr></thead><tbody>{rows.map((row) => <tr key={row.id}><td><div className="metric-name"><span className={`metric-dot dot-${row.metricType}`} />{metricLabels[row.metricType]}</div></td><td><strong>{formatValue(row)}</strong> <span className="unit">{metricUnits[row.metricType]}</span></td><td>{formatDate(row.measuredAt)}</td><td className="note-cell">{row.note || '—'}</td><td><div className="row-actions"><button className="link-button" onClick={() => setDrawer(row)}>Sửa</button><button className="link-button danger-link" onClick={() => void hide(row)}>Ẩn</button></div></td></tr>)}</tbody></table></div>}
    </section>
    {drawer && <div className="drawer-backdrop" role="presentation" onMouseDown={(event) => event.target === event.currentTarget && setDrawer(null)}><aside className="drawer" aria-label="Biểu mẫu chỉ số"><MetricForm initial={drawer === 'new' ? undefined : { metricType: drawer.metricType, valuePrimary: drawer.valuePrimary, valueSecondary: drawer.valueSecondary ?? undefined, unit: drawer.unit, measuredAt: drawer.measuredAt, note: drawer.note ?? undefined, version: drawer.version }} onCancel={() => setDrawer(null)} onSubmit={save} /></aside></div>}
  </div>
}
