import { ApiError, request } from './http'
import type { HealthMetric, HealthMetricInput, HealthMetricPage, MetricType } from '../../features/healthmetrics/model'

export interface HealthMetricsRepository {
  list(type?: MetricType): Promise<HealthMetricPage>
  create(input: HealthMetricInput): Promise<HealthMetric>
  update(id: number, input: HealthMetricInput): Promise<HealthMetric>
  hide(id: number): Promise<HealthMetric>
}

export class ApiHealthMetricsRepository implements HealthMetricsRepository {
  list(type?: MetricType) {
    const params = new URLSearchParams({ page: '0', size: '50' })
    if (type) params.set('metricType', type)
    return request<HealthMetricPage>(`/api/v1/me/health-metrics?${params}`)
  }

  create(input: HealthMetricInput) {
    return request<HealthMetric>('/api/v1/me/health-metrics', {
      method: 'POST', body: JSON.stringify(input),
    })
  }

  update(id: number, input: HealthMetricInput) {
    return request<HealthMetric>(`/api/v1/me/health-metrics/${id}`, {
      method: 'PATCH', body: JSON.stringify(input),
    })
  }

  hide(id: number) {
    return request<HealthMetric>(`/api/v1/me/health-metrics/${id}`, { method: 'DELETE' })
  }
}

export class DemoHealthMetricsRepository implements HealthMetricsRepository {
  private rows: HealthMetric[] = [
    { id: 1, metricType: 'weight', valuePrimary: 68.4, unit: 'kg', measuredAt: Date.now() / 1000 - 86400 * 2, version: 0, visible: true },
    { id: 2, metricType: 'weight', valuePrimary: 68.8, unit: 'kg', measuredAt: Date.now() / 1000 - 86400 * 9, version: 0, visible: true },
    { id: 3, metricType: 'blood_pressure', valuePrimary: 118, valueSecondary: 76, unit: 'mmHg', measuredAt: Date.now() / 1000 - 86400 * 4, version: 0, visible: true },
    { id: 4, metricType: 'heart_rate', valuePrimary: 72, unit: 'bpm', measuredAt: Date.now() / 1000 - 86400 * 5, version: 0, visible: true },
  ]

  async list(type?: MetricType) {
    const items = this.rows.filter((row) => row.visible && (!type || row.metricType === type))
    return { items, page: 0, size: 50, total: items.length }
  }

  async create(input: HealthMetricInput) {
    const row: HealthMetric = { ...input, id: Date.now(), version: 0, visible: true }
    this.rows = [row, ...this.rows]
    return row
  }

  async update(id: number, input: HealthMetricInput) {
    const index = this.rows.findIndex((row) => row.id === id)
    if (index < 0) throw new ApiError(404, 'Không tìm thấy lần đo')
    const current = this.rows[index]
    if (input.version !== current.version) throw new ApiError(409, 'Dữ liệu đã thay đổi')
    const row = { ...current, ...input, version: current.version + 1 }
    this.rows[index] = row
    return row
  }

  async hide(id: number) {
    const index = this.rows.findIndex((row) => row.id === id)
    if (index < 0) throw new ApiError(404, 'Không tìm thấy lần đo')
    this.rows[index] = { ...this.rows[index], visible: false }
    return this.rows[index]
  }
}
