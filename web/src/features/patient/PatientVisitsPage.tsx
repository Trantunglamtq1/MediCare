import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { listPatientVisits, type PatientVisit } from '../../shared/api/patient'
import { formatTimeRange, statusLabel } from '../../shared/format'
import { DetailGrid, Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill } from '../../shared/components/UiPrimitives'

export default function PatientVisitsPage() {
  const navigate = useNavigate()
  const [visits, setVisits] = useState<PatientVisit[]>([])
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [detail, setDetail] = useState<PatientVisit | null>(null)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const page = await listPatientVisits(statusFilter || undefined)
      setVisits(page.items)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải lịch sử khám.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [statusFilter])

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="LỊCH SỬ CHĂM SÓC"
        title="Lịch sử khám"
        description="Xem lại toàn bộ các lượt khám đã thực hiện cùng bác sĩ phụ trách và cơ sở y tế."
        actions={
          <button className="button secondary" onClick={() => void load()}>
            Làm mới
          </button>
        }
      />

      <section className="records-section">
        <div className="section-heading">
          <div>
            <span className="eyebrow">CÁC LƯỢT KHÁM</span>
            <h2>Danh sách lượt khám</h2>
          </div>
          <select
            className="filter-select"
            aria-label="Lọc trạng thái"
            value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value)}
          >
            <option value="">Tất cả trạng thái</option>
            <option value="completed">Hoàn tất</option>
            <option value="confirmed">Đã xác nhận</option>
            <option value="cancelled">Đã huỷ</option>
          </select>
        </div>

        {loading && <LoadingCard text="Đang tải lịch sử khám..." />}
        {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
        {!loading && !error && visits.length === 0 && (
          <EmptyCard
            title="Chưa có lượt khám nào"
            description="Lịch sử các buổi khám đã diễn ra của bạn sẽ được tổng hợp tại đây."
          />
        )}
        {!loading && !error && visits.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Mã lượt</th>
                  <th>Thời gian khám</th>
                  <th>Bác sĩ</th>
                  <th>Cơ sở khám</th>
                  <th>Trạng thái lượt</th>
                  <th>Bệnh án</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {visits.map((visit) => (
                  <tr key={visit.id}>
                    <td><strong>{visit.code}</strong></td>
                    <td>{formatTimeRange(visit.startsAt, visit.endsAt)}</td>
                    <td>{visit.doctorName}</td>
                    <td>{visit.clinicName}</td>
                    <td><StatusPill status={visit.status} /></td>
                    <td><StatusPill status={visit.recordStatus} /></td>
                    <td>
                      <button className="link-button" onClick={() => setDetail(visit)}>
                        Chi tiết
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {detail && (
        <Drawer eyebrow="CHI TIẾT LƯỢT KHÁM" title={detail.code} onClose={() => setDetail(null)}>
          <DetailGrid
            items={[
              { label: 'Mã lượt khám', value: detail.code },
              { label: 'Bác sĩ phụ trách', value: detail.doctorName },
              { label: 'Cơ sở khám', value: detail.clinicName },
              { label: 'Thời gian', value: formatTimeRange(detail.startsAt, detail.endsAt) },
              { label: 'Trạng thái lượt', value: statusLabel(detail.status) },
              { label: 'Trạng thái bệnh án', value: statusLabel(detail.recordStatus) },
            ]}
          />
          <div className="drawer-actions">
            <button className="button secondary" onClick={() => setDetail(null)}>
              Đóng
            </button>
            <button className="button primary" onClick={() => navigate('/results')}>
              Xem bệnh án & đơn thuốc
            </button>
          </div>
        </Drawer>
      )}
    </div>
  )
}
