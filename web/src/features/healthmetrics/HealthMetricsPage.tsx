import { useEffect, useMemo, useState } from 'react'
import type { HealthMetric, HealthMetricInput, MetricType } from './model'
import { metricLabels, metricUnits } from './model'
import { ApiHealthMetricsRepository, type HealthMetricsRepository } from '../../shared/api/healthMetrics'
import { MetricForm } from './MetricForm'
import { HealthMetricChart } from './HealthMetricChart'

const formatDate = (seconds: number) =>
  new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: 'short', year: 'numeric' }).format(new Date(seconds * 1000))
const formatValue = (row: HealthMetric) =>
  row.metricType === 'blood_pressure' ? `${row.valuePrimary}/${row.valueSecondary}` : `${row.valuePrimary}`

export default function HealthMetricsPage() {
  const repository = useMemo<HealthMetricsRepository>(() => new ApiHealthMetricsRepository(), [])
  const [rows, setRows] = useState<HealthMetric[]>([])
  const [filter, setFilter] = useState<MetricType | 'all'>('all')
  const [chartType, setChartType] = useState<MetricType>('weight')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [drawer, setDrawer] = useState<HealthMetric | 'new' | null>(null)

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const items = (await repository.list(filter === 'all' ? undefined : filter)).items
      setRows(items)
      if (filter === 'all' && items.length > 0 && !items.some((r) => r.metricType === chartType)) {
        setChartType(items[0].metricType)
      }
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải chỉ số.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [filter])

  const latestWeight = rows.find((row) => row.metricType === 'weight')
  const latestPressure = rows.find((row) => row.metricType === 'blood_pressure')
  const latestHeartRate = rows.find((row) => row.metricType === 'heart_rate')
  const effectiveChartType = filter === 'all' ? chartType : filter

  async function save(input: HealthMetricInput) {
    if (drawer && drawer !== 'new') await repository.update(drawer.id, input)
    else await repository.create(input)
    setDrawer(null)
    await load()
  }

  async function hide(row: HealthMetric) {
    if (!window.confirm('Ẩn lần đo này khỏi danh sách của bạn?')) return
    await repository.hide(row.id)
    await load()
  }

  return (
    <div className="page-content">
      <div className="page-heading">
        <div>
          <span className="eyebrow">THEO DÕI SỨC KHỎE</span>
          <h1>Chỉ số của tôi</h1>
          <p className="lead">Ghi nhận và theo dõi 5 chỉ số sức khỏe cá nhân tại nhà.</p>
        </div>
        <button className="button primary" onClick={() => setDrawer('new')}>
          <span className="button-plus">+</span> Ghi nhận chỉ số
        </button>
      </div>

      <section className="metric-summary" aria-label="Tóm tắt chỉ số">
        <article className="summary-card accent-teal">
          <div className="summary-icon">↗</div>
          <div>
            <span>Cân nặng gần nhất</span>
            <strong>{latestWeight ? `${latestWeight.valuePrimary} kg` : '—'}</strong>
            <small>{latestWeight ? formatDate(latestWeight.measuredAt) : 'Chưa có dữ liệu'}</small>
          </div>
        </article>
        <article className="summary-card accent-lilac">
          <div className="summary-icon">♥</div>
          <div>
            <span>Huyết áp gần nhất</span>
            <strong>{latestPressure ? `${formatValue(latestPressure)} mmHg` : '—'}</strong>
            <small>{latestPressure ? formatDate(latestPressure.measuredAt) : 'Chưa có dữ liệu'}</small>
          </div>
        </article>
        <article className="summary-card accent-peach">
          <div className="summary-icon">⌁</div>
          <div>
            <span>Nhịp tim gần nhất</span>
            <strong>{latestHeartRate ? `${latestHeartRate.valuePrimary} bpm` : '—'}</strong>
            <small>{latestHeartRate ? formatDate(latestHeartRate.measuredAt) : 'Chưa có dữ liệu'}</small>
          </div>
        </article>
      </section>

      <HealthMetricChart
        rows={rows}
        selectedType={effectiveChartType}
        onSelectType={setChartType}
        allowSwitch={filter === 'all'}
      />

      <section className="records-section">
        <div className="section-heading">
          <div>
            <span className="eyebrow">NHẬT KÝ</span>
            <h2>Lần đo gần đây</h2>
          </div>
          <select
            className="filter-select"
            value={filter}
            onChange={(event) => setFilter(event.target.value as MetricType | 'all')}
            aria-label="Lọc loại chỉ số"
          >
            <option value="all">Tất cả chỉ số</option>
            {Object.entries(metricLabels).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </div>

        {loading && (
          <div className="state-card">
            <div className="spinner" />
            Đang tải dữ liệu…
          </div>
        )}
        {!loading && error && (
          <div className="state-card error-state">
            <strong>Không thể tải dữ liệu</strong>
            <span>{error}</span>
            <button className="button secondary" onClick={() => void load()}>
              Thử lại
            </button>
          </div>
        )}
        {!loading && !error && rows.length === 0 && (
          <div className="state-card">
            <strong>Chưa có lần đo nào</strong>
            <span>Ghi nhận chỉ số đầu tiên để bắt đầu theo dõi.</span>
            <button className="button primary" onClick={() => setDrawer('new')}>
              Ghi nhận ngay
            </button>
          </div>
        )}
        {!loading && !error && rows.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Chỉ số</th>
                  <th>Giá trị</th>
                  <th>Thời điểm</th>
                  <th>Ghi chú</th>
                  <th>
                    <span className="sr-only">Thao tác</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {rows.map((row) => (
                  <tr key={row.id}>
                    <td>
                      <div className="metric-name">
                        <span className={`metric-dot dot-${row.metricType}`} />
                        {metricLabels[row.metricType]}
                      </div>
                    </td>
                    <td>
                      <strong>{formatValue(row)}</strong> <span className="unit">{metricUnits[row.metricType]}</span>
                    </td>
                    <td>{formatDate(row.measuredAt)}</td>
                    <td className="note-cell">{row.note || '—'}</td>
                    <td>
                      <div className="row-actions">
                        <button className="link-button" onClick={() => setDrawer(row)}>
                          Sửa
                        </button>
                        <button className="link-button danger-link" onClick={() => void hide(row)}>
                          Ẩn
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {drawer && (
        <div
          className="drawer-backdrop"
          role="presentation"
          onMouseDown={(event) => event.target === event.currentTarget && setDrawer(null)}
        >
          <aside className="drawer" aria-label="Biểu mẫu chỉ số">
            <MetricForm
              initial={
                drawer === 'new'
                  ? undefined
                  : {
                      metricType: drawer.metricType,
                      valuePrimary: drawer.valuePrimary,
                      valueSecondary: drawer.valueSecondary ?? undefined,
                      unit: drawer.unit,
                      measuredAt: drawer.measuredAt,
                      note: drawer.note ?? undefined,
                      version: drawer.version,
                    }
              }
              onCancel={() => setDrawer(null)}
              onSubmit={save}
            />
          </aside>
        </div>
      )}
    </div>
  )
}
