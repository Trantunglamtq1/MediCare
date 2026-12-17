import { useMemo } from 'react'
import { formatDate } from '../../shared/format'
import type { HealthMetric, MetricType } from './model'
import { metricLabels, metricUnits } from './model'

export function HealthMetricChart({
  rows,
  selectedType,
  onSelectType,
  allowSwitch,
}: {
  rows: HealthMetric[]
  selectedType: MetricType
  onSelectType: (next: MetricType) => void
  allowSwitch: boolean
}) {
  const points = useMemo(
    () =>
      rows
        .filter((row) => row.metricType === selectedType)
        .slice()
        .sort((a, b) => a.measuredAt - b.measuredAt)
        .slice(-14),
    [rows, selectedType],
  )

  const latest = points[points.length - 1]
  const isBp = selectedType === 'blood_pressure'

  const { minVal, maxVal } = useMemo(() => {
    if (points.length === 0) return { minVal: 0, maxVal: 1 }
    const values = points.flatMap((p) => (isBp && p.valueSecondary != null ? [p.valuePrimary, p.valueSecondary] : [p.valuePrimary]))
    const rawMin = Math.min(...values)
    const rawMax = Math.max(...values)
    const pad = rawMax === rawMin ? Math.max(1, rawMax * 0.1) : (rawMax - rawMin) * 0.15
    return { minVal: Math.max(0, rawMin - pad), maxVal: rawMax + pad }
  }, [points, isBp])

  const width = 520
  const height = 160
  const padX = 24
  const padY = 16
  const plotW = width - padX * 2
  const plotH = height - padY * 2
  const range = Math.max(0.01, maxVal - minVal)

  const xFor = (i: number) => (points.length === 1 ? padX + plotW / 2 : padX + (i / (points.length - 1)) * plotW)
  const yFor = (val: number) => padY + plotH * (1 - (val - minVal) / range)

  const primaryCoords = points.map((p, i) => ({ x: xFor(i), y: yFor(p.valuePrimary), point: p }))
  const secondaryCoords = isBp
    ? points
        .map((p, i) => (p.valueSecondary != null ? { x: xFor(i), y: yFor(p.valueSecondary), point: p } : null))
        .filter((item): item is { x: number; y: number; point: HealthMetric } => item !== null)
    : []

  const primaryLine = primaryCoords.map((c) => `${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' ')
  const primaryArea =
    primaryCoords.length >= 2
      ? `${padX},${padY + plotH} ${primaryLine} ${primaryCoords[primaryCoords.length - 1].x.toFixed(1)},${padY + plotH}`
      : ''
  const secondaryLine = secondaryCoords.map((c) => `${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' ')

  const formatNum = (v: number) => (Number.isInteger(v) ? String(v) : v.toFixed(1))

  return (
    <section className="trend-card" aria-label={`Biểu đồ xu hướng ${metricLabels[selectedType]}`}>
      <div style={{ flex: 1, minWidth: 0 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 12, flexWrap: 'wrap' }}>
          <div>
            <span className="eyebrow">BIỂU ĐỒ XU HƯỚNG</span>
            <h2>{metricLabels[selectedType]} theo thời gian</h2>
            <p className="muted">
              {points.length > 0 ? `${points.length} lần đo gần nhất từ dữ liệu thực tế` : 'Chưa có dữ liệu cho chỉ số này'}
            </p>
          </div>
          <div className="trend-value">
            <strong>
              {latest
                ? isBp && latest.valueSecondary != null
                  ? `${latest.valuePrimary}/${latest.valueSecondary}`
                  : latest.valuePrimary
                : '—'}
            </strong>
            <span>{metricUnits[selectedType]}</span>
          </div>
        </div>

        {allowSwitch && (
          <div className="date-pills" style={{ marginTop: 10, marginBottom: 10 }}>
            {(Object.keys(metricLabels) as MetricType[]).map((type) => (
              <button
                key={type}
                type="button"
                className={`date-pill ${selectedType === type ? 'selected' : ''}`}
                onClick={() => onSelectType(type)}
              >
                {metricLabels[type]}
              </button>
            ))}
          </div>
        )}

        {isBp && points.length > 0 && (
          <div style={{ display: 'flex', gap: 16, fontSize: 12, color: '#5d6e69', marginBottom: 6 }}>
            <span>
              <strong style={{ color: '#237d6c' }}>●</strong> Tâm thu
            </span>
            <span>
              <strong style={{ color: '#9f6f28' }}>●</strong> Tâm trương
            </span>
          </div>
        )}

        {points.length > 0 && (
          <>
            <svg viewBox={`0 0 ${width} ${height}`} style={{ width: '100%', height: 170, display: 'block' }} role="img" aria-label={`Xu hướng ${metricLabels[selectedType]}`}>
              {[0, 0.5, 1].map((frac) => {
                const y = padY + plotH * frac
                const labelVal = maxVal - range * frac
                return (
                  <g key={frac}>
                    <line x1={padX} y1={y} x2={width - padX} y2={y} stroke="#e4ebe7" strokeWidth="1" strokeDasharray="4 4" />
                    <text x={2} y={y + 4} fontSize="10" fill="#72837e">
                      {formatNum(labelVal)}
                    </text>
                  </g>
                )
              })}
              {primaryArea && <polygon points={primaryArea} fill="rgba(35, 125, 108, 0.12)" />}
              {primaryCoords.length >= 2 && (
                <polyline fill="none" stroke="#237d6c" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" points={primaryLine} />
              )}
              {secondaryCoords.length >= 2 && (
                <polyline fill="none" stroke="#9f6f28" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" points={secondaryLine} />
              )}
              {primaryCoords.map((c) => (
                <circle key={`p-${c.point.id}`} cx={c.x} cy={c.y} r="4.5" fill="#237d6c" stroke="#ffffff" strokeWidth="2">
                  <title>{`${formatDate(c.point.measuredAt)}: ${isBp ? `${c.point.valuePrimary}/${c.point.valueSecondary}` : c.point.valuePrimary} ${c.point.unit}`}</title>
                </circle>
              ))}
              {secondaryCoords.map((c) => (
                <circle key={`s-${c.point.id}`} cx={c.x} cy={c.y} r="4" fill="#9f6f28" stroke="#ffffff" strokeWidth="1.5">
                  <title>{`${formatDate(c.point.measuredAt)}: Tâm trương ${c.point.valueSecondary} ${c.point.unit}`}</title>
                </circle>
              ))}
            </svg>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: '#72837e', marginTop: 4 }}>
              <span>{formatDate(points[0].measuredAt)}</span>
              <span>{formatDate(points[points.length - 1].measuredAt)}</span>
            </div>
          </>
        )}
      </div>
    </section>
  )
}
