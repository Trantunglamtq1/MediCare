import { useEffect, useState } from 'react'
import { listAdminPatients, updatePatientStatus, type AdminPatient } from '../../shared/api/admin'
import { statusLabel } from '../../shared/format'
import { DetailGrid, Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'

export default function AdminPatientsPage() {
  const [patients, setPatients] = useState<AdminPatient[]>([])
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [detail, setDetail] = useState<AdminPatient | null>(null)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const page = await listAdminPatients(0, 50, search, statusFilter || undefined)
      setPatients(page.items)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh sách tài khoản bệnh nhân.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [search, statusFilter])

  async function handleToggleStatus(patient: AdminPatient) {
    const next: 'active' | 'disabled' = patient.status === 'active' ? 'disabled' : 'active'
    const verb = next === 'disabled' ? 'khoá' : 'mở khoá'
    if (
      !window.confirm(
        `Xác nhận ${verb} tài khoản bệnh nhân ${patient.fullName}? Lịch sử khám và bệnh án vẫn được bảo toàn.`,
      )
    )
      return
    try {
      await updatePatientStatus(patient.id, next)
      setToast(`Đã ${verb} tài khoản ${patient.fullName}.`)
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể cập nhật trạng thái tài khoản.')
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="QUẢN TRỊ HỆ THỐNG"
        title="Tài khoản bệnh nhân"
        description="Tìm kiếm, xem thông tin tài khoản và khoá/mở khoá quyền đăng nhập của bệnh nhân."
        actions={
          <button className="button secondary" onClick={() => void load()}>
            Làm mới
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      <div className="filter-bar">
        <div className="search-bar">
          <span>⌕</span>
          <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Tìm theo họ tên, email hoặc mã bệnh nhân..." />
        </div>
        <select className="filter-select" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
          <option value="">Tất cả trạng thái</option>
          <option value="active">Đang hoạt động</option>
          <option value="disabled">Đã khoá</option>
        </select>
      </div>

      {loading && <LoadingCard text="Đang tải danh sách bệnh nhân..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
      {!loading && !error && patients.length === 0 && (
        <EmptyCard title="Không tìm thấy tài khoản bệnh nhân" description="Thử điều chỉnh từ khoá tìm kiếm hoặc bộ lọc trạng thái." />
      )}

      {!loading && !error && patients.length > 0 && (
        <section className="records-section">
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Bệnh nhân</th>
                  <th>Mã bệnh nhân</th>
                  <th>Số điện thoại</th>
                  <th>Trạng thái</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {patients.map((pat) => (
                  <tr key={pat.id}>
                    <td>
                      <strong>{pat.fullName}</strong>
                      <div className="sub-cell">{pat.email}</div>
                    </td>
                    <td>{pat.patientCode || '—'}</td>
                    <td>{pat.phone || '—'}</td>
                    <td><StatusPill status={pat.status} /></td>
                    <td>
                      <div className="row-actions">
                        <button className="link-button" onClick={() => setDetail(pat)}>Chi tiết</button>
                        <button
                          className={`link-button ${pat.status === 'active' ? 'danger-link' : ''}`}
                          onClick={() => void handleToggleStatus(pat)}
                        >
                          {pat.status === 'active' ? 'Khoá tài khoản' : 'Mở khoá'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {detail && (
        <Drawer eyebrow="TÀI KHOẢN BỆNH NHÂN" title={detail.fullName} onClose={() => setDetail(null)}>
          <DetailGrid
            items={[
              { label: 'Họ và tên', value: detail.fullName },
              { label: 'Email đăng nhập', value: detail.email },
              { label: 'Mã bệnh nhân', value: detail.patientCode },
              { label: 'Số điện thoại', value: detail.phone },
              { label: 'Trạng thái', value: statusLabel(detail.status) },
            ]}
          />
          <p className="lead" style={{ marginTop: 14 }}>
            Lưu ý quyền riêng tư: Quản trị viên tài khoản không truy cập nội dung bệnh án lâm sàng của bệnh nhân.
          </p>
        </Drawer>
      )}
    </div>
  )
}
