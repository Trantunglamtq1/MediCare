export type MetricType = 'weight' | 'height' | 'heart_rate' | 'blood_pressure' | 'blood_glucose'

export type HealthMetric = {
  id: number
  metricType: MetricType
  valuePrimary: number
  valueSecondary?: number | null
  unit: string
  measuredAt: number
  note?: string | null
  version: number
  visible: boolean
}

export type HealthMetricPage = {
  items: HealthMetric[]
  page: number
  size: number
  total: number
}

export type HealthMetricInput = {
  metricType: MetricType
  valuePrimary: number
  valueSecondary?: number
  unit: string
  measuredAt: number
  note?: string
  version?: number
}

export const metricLabels: Record<MetricType, string> = {
  weight: 'Cân nặng',
  height: 'Chiều cao',
  heart_rate: 'Nhịp tim',
  blood_pressure: 'Huyết áp',
  blood_glucose: 'Đường huyết',
}

export const metricUnits: Record<MetricType, string> = {
  weight: 'kg',
  height: 'cm',
  heart_rate: 'bpm',
  blood_pressure: 'mmHg',
  blood_glucose: 'mmol/L',
}
