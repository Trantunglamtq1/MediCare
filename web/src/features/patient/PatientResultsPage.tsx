import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  listPatientFollowUps,
  listPatientMedicalRecords,
  listPatientPrescriptions,
  type FollowUpOrder,
  type PatientMedicalRecord,
  type PatientPrescription,
} from '../../shared/api/patient'
import { formatDate, formatDateTime, routeLabel, statusLabel } from '../../shared/format'
import { DetailGrid, Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Tabs } from '../../shared/components/UiPrimitives'

export default function PatientResultsPage() {
  const navigate = useNavigate()
  const [tab, setTab] = useState<'records' | 'prescriptions' | 'followups'>('records')
  const [records, setRecords] = useState<PatientMedicalRecord[]>([])
  const [prescriptions, setPrescriptions] = useState<PatientPrescription[]>([])
  const [followUps, setFollowUps] = useState<FollowUpOrder[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [selectedRecord, setSelectedRecord] = useState<PatientMedicalRecord | null>(null)
  const [selectedPrescription, setSelectedPrescription] = useState<PatientPrescription | null>(null)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [r, p, f] = await Promise.all([
        listPatientMedicalRecords(),
        listPatientPrescriptions(),
        listPatientFollowUps(),
      ])
      setRecords(r.items)
      setPrescriptions(p.items)
      setFollowUps(f)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải kết quả khám và đơn thuốc.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="HỒ SƠ SỨC KHỎE"
        title="Kết quả & đơn thuốc"
        description="Theo dõi bệnh án đã công bố, đơn thuốc bác sĩ kê và lịch chỉ định tái khám."
        actions={
          <button className="button secondary" onClick={() => void load()}>
            Làm mới
          </button>
        }
      />

      <Tabs
        active={tab}
        onChange={setTab}
        items={[
          { id: 'records', label: 'Bệnh án', count: records.length },
          { id: 'prescriptions', label: 'Đơn thuốc', count: prescriptions.length },
          { id: 'followups', label: 'Chỉ định tái khám', count: followUps.length },
        ]}
      />

      {loading && <LoadingCard text="Đang tải hồ sơ y tế..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}

      {!loading && !error && tab === 'records' && (
        <section className="records-section">
          {records.length === 0 ? (
            <EmptyCard title="Chưa có bệnh án nào" description="Bệnh án sau khi bác sĩ hoàn tất khám sẽ được công bố tại đây." />
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Ngày lập</th>
                    <th>Lý do khám</th>
                    <th>Chẩn đoán</th>
                    <th>Điều trị</th>
                    <th>Trạng thái</th>
                    <th><span className="sr-only">Thao tác</span></th>
                  </tr>
                </thead>
                <tbody>
                  {records.map((rec) => (
                    <tr key={rec.id}>
                      <td>{formatDate(rec.createdAt)}</td>
                      <td><strong>{rec.chiefComplaint || 'Hồ sơ khám'}</strong></td>
                      <td>{rec.diagnosisNotes || '—'}</td>
                      <td className="note-cell">{rec.treatmentNotes || '—'}</td>
                      <td><StatusPill status={rec.status} /></td>
                      <td>
                        <button className="link-button" onClick={() => setSelectedRecord(rec)}>
                          Xem chi tiết
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}

      {!loading && !error && tab === 'prescriptions' && (
        <section className="records-section">
          {prescriptions.length === 0 ? (
            <EmptyCard title="Chưa có đơn thuốc nào" description="Đơn thuốc bác sĩ kê cùng hướng dẫn dùng thuốc sẽ hiển thị tại đây." />
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Mã đơn</th>
                    <th>Ngày kê</th>
                    <th>Số loại thuốc</th>
                    <th>Ghi chú bác sĩ</th>
                    <th>Trạng thái</th>
                    <th><span className="sr-only">Thao tác</span></th>
                  </tr>
                </thead>
                <tbody>
                  {prescriptions.map((rx) => (
                    <tr key={rx.id}>
                      <td><strong>{rx.code}</strong></td>
                      <td>{formatDate(rx.createdAt)}</td>
                      <td>{rx.items.length} loại thuốc</td>
                      <td className="note-cell">{rx.notes || '—'}</td>
                      <td><StatusPill status={rx.status} /></td>
                      <td>
                        <div className="row-actions">
                          <button className="link-button" onClick={() => setSelectedPrescription(rx)}>
                            Xem đơn
                          </button>
                          <button className="link-button" onClick={() => navigate('/medication-reminders')}>
                            Tạo nhắc uống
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
      )}

      {!loading && !error && tab === 'followups' && (
        <section className="records-section">
          {followUps.length === 0 ? (
            <EmptyCard title="Chưa có chỉ định tái khám" description="Khi bác sĩ chỉ định lịch tái khám, bạn có thể theo dõi và đặt lịch từ đây." />
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Mã chỉ định</th>
                    <th>Khoảng thời gian tái khám</th>
                    <th>Lời dặn của bác sĩ</th>
                    <th>Ngày lập</th>
                    <th><span className="sr-only">Thao tác</span></th>
                  </tr>
                </thead>
                <tbody>
                  {followUps.map((order) => (
                    <tr key={order.id}>
                      <td><strong>{order.code}</strong></td>
                      <td>{formatDate(order.startsAt)} – {formatDate(order.endsAt)}</td>
                      <td className="note-cell">{order.notes || '—'}</td>
                      <td>{formatDate(order.createdAt)}</td>
                      <td>
                        <button className="link-button" onClick={() => navigate(`/booking?doctorId=${order.doctorId}`)}>
                          Đặt lịch khám
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}

      {selectedRecord && (
        <Drawer eyebrow="CHI TIẾT BỆNH ÁN" title={`Bệnh án #${selectedRecord.id}`} onClose={() => setSelectedRecord(null)}>
          <DetailGrid
            items={[
              { label: 'Ngày lập', value: formatDateTime(selectedRecord.createdAt) },
              { label: 'Trạng thái', value: statusLabel(selectedRecord.status) },
              { label: 'Lý do khám', value: selectedRecord.chiefComplaint },
              { label: 'Khám lâm sàng', value: selectedRecord.examinationNotes },
              { label: 'Chẩn đoán', value: selectedRecord.diagnosisNotes },
              { label: 'Kế hoạch điều trị', value: selectedRecord.treatmentNotes },
              { label: 'Theo dõi & ghi chú', value: selectedRecord.observationsNotes },
            ]}
          />
        </Drawer>
      )}

      {selectedPrescription && (
        <Drawer eyebrow="CHI TIẾT ĐƠN THUỐC" title={selectedPrescription.code} onClose={() => setSelectedPrescription(null)}>
          <DetailGrid
            items={[
              { label: 'Mã đơn thuốc', value: selectedPrescription.code },
              { label: 'Ngày kê đơn', value: formatDateTime(selectedPrescription.createdAt) },
              { label: 'Trạng thái', value: statusLabel(selectedPrescription.status) },
              { label: 'Ghi chú chung', value: selectedPrescription.notes },
            ]}
          />
          <h3 className="drawer-subtitle">Danh sách thuốc ({selectedPrescription.items.length})</h3>
          <div className="item-card-list">
            {selectedPrescription.items.map((item) => (
              <article key={item.id} className="item-card">
                <div className="item-card-head">
                  <strong>{item.medicationName}</strong>
                  <span className="status-pill status-good">SL: {item.quantity}</span>
                </div>
                <p>
                  Liều dùng: <strong>{item.doseText}</strong> · {routeLabel(item.route)}
                  {item.frequencyText ? ` · ${item.frequencyText}` : ''}
                  {item.durationDays > 0 ? ` · ${item.durationDays} ngày` : ''}
                </p>
                {item.instructions && <p className="muted-line">Hướng dẫn: {item.instructions}</p>}
              </article>
            ))}
          </div>
          <div className="drawer-actions">
            <button className="button secondary" onClick={() => setSelectedPrescription(null)}>
              Đóng
            </button>
            <button className="button primary" onClick={() => navigate('/medication-reminders')}>
              Tạo nhắc uống thuốc
            </button>
          </div>
        </Drawer>
      )}
    </div>
  )
}
