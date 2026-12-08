import { request } from './http'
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
    return request<HealthMetric>('/api/v1/me/health-metrics', { method: 'POST', body: JSON.stringify(input) })
  }

  update(id: number, input: HealthMetricInput) {
    return request<HealthMetric>(`/api/v1/me/health-metrics/${id}`, { method: 'PATCH', body: JSON.stringify(input) })
  }

  hide(id: number) {
    return request<HealthMetric>(`/api/v1/me/health-metrics/${id}`, { method: 'DELETE' })
  }
}
