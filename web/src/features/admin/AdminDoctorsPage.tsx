import { useEffect, useMemo, useState, type FormEvent } from 'react'
import {
  createDoctor,
  listAdminDoctors,
  listAdminSpecialties,
  updateDoctor,
  updateDoctorStatus,
  type AdminDoctor,
  type AdminSpecialty,
} from '../../shared/api/admin'
import { statusLabel } from '../../shared/format'
import { DetailGrid, Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'

export default function AdminDoctorsPage() {
  const [doctors, setDoctors] = useState<AdminDoctor[]>([])
  const [specialties, setSpecialties] = useState<AdminSpecialty[]>([])
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [specialtyFilter, setSpecialtyFilter] = useState<number | undefined>()
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [drawer, setDrawer] = useState<AdminDoctor | 'new' | null>(null)
  const [detail, setDetail] = useState<AdminDoctor | null>(null)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [docPage, specPage] = await Promise.all([
        listAdminDoctors(0, 50, search, statusFilter || undefined, specialtyFilter),
        listAdminSpecialties().catch(() => ({ items: [] })),
      ])
      setDoctors(docPage.items)
      setSpecialties(specPage.items)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh sách bác sĩ.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [search, statusFilter, specialtyFilter])

  const specialtyMap = useMemo(() => new Map(specialties.map((s) => [s.id, s])), [specialties])
  const specText = (ids: number[]) => ids.map((id) => specialtyMap.get(id)?.name ?? `#${id}`).join(', ') || '—'

  async function handleToggleStatus(doc: AdminDoctor) {
    const next: 'active' | 'disabled' = doc.status === 'active' ? 'disabled' : 'active'
    const verb = next === 'disabled' ? 'khoá' : 'mở khoá'
    if (!window.confirm(`Xác nhận ${verb} tài khoản bác sĩ ${doc.fullName}?`)) return
    try {
      await updateDoctorStatus(doc.id, next)
      setToast(`Đã ${verb} tài khoản bác sĩ ${doc.fullName}.`)
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể cập nhật trạng thái bác sĩ.')
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="QUẢN TRỊ HỆ THỐNG"
        title="Quản lý đội ngũ bác sĩ"
        description="Tạo tài khoản bác sĩ, gán chuyên khoa, phân công cơ sở và quản lý trạng thái hoạt động."
        actions={
          <button className="button primary" onClick={() => setDrawer('new')}>
            <span className="button-plus">+</span> Thêm bác sĩ
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      <div className="filter-bar">
        <div className="search-bar">
          <span>⌕</span>
          <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Tìm tên, email hoặc số giấy phép..." />
        </div>
        <select className="filter-select" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
          <option value="">Tất cả trạng thái</option>
          <option value="active">Đang hoạt động</option>
          <option value="disabled">Đã khoá</option>
        </select>
        <select
          className="filter-select"
          value={specialtyFilter ?? ''}
          onChange={(e) => setSpecialtyFilter(e.target.value ? Number(e.target.value) : undefined)}
        >
          <option value="">Tất cả chuyên khoa</option>
          {specialties.map((s) => (
            <option key={s.id} value={s.id}>{s.name}</option>
          ))}
        </select>
      </div>

      {loading && <LoadingCard text="Đang tải danh sách bác sĩ..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
      {!loading && !error && doctors.length === 0 && (
        <EmptyCard
          title="Chưa có bác sĩ phù hợp"
          description="Thử thay đổi bộ lọc hoặc tạo tài khoản bác sĩ mới."
          action={
            <button className="button primary" onClick={() => setDrawer('new')}>
              Thêm bác sĩ
            </button>
          }
        />
      )}

      {!loading && !error && doctors.length > 0 && (
        <section className="records-section">
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Bác sĩ</th>
                  <th>Chuyên khoa</th>
                  <th>Số giấy phép</th>
                  <th>Cơ sở</th>
                  <th>Trạng thái</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {doctors.map((doc) => (
                  <tr key={doc.id}>
                    <td>
                      <strong>{doc.fullName}</strong>
                      <div className="sub-cell">{doc.email}</div>
                    </td>
                    <td>{specText(doc.specialtyIds)}</td>
                    <td>{doc.licenseNumber}</td>
                    <td>{doc.clinicIds.map((id) => `Cơ sở #${id}`).join(', ') || '—'}</td>
                    <td><StatusPill status={doc.status} /></td>
                    <td>
                      <div className="row-actions">
                        <button className="link-button" onClick={() => setDetail(doc)}>Chi tiết</button>
                        <button className="link-button" onClick={() => setDrawer(doc)}>Sửa</button>
                        <button
                          className={`link-button ${doc.status === 'active' ? 'danger-link' : ''}`}
                          onClick={() => void handleToggleStatus(doc)}
                        >
                          {doc.status === 'active' ? 'Khoá' : 'Mở khoá'}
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
        <Drawer eyebrow="CHI TIẾT BÁC SĨ" title={detail.fullName} onClose={() => setDetail(null)}>
          <DetailGrid
            items={[
              { label: 'Họ và tên', value: detail.fullName },
              { label: 'Email đăng nhập', value: detail.email },
              { label: 'Số điện thoại', value: detail.phone },
              { label: 'Chứng chỉ hành nghề', value: detail.licenseNumber },
              { label: 'Trạng thái', value: statusLabel(detail.status) },
              { label: 'Chuyên khoa', value: specText(detail.specialtyIds) },
              { label: 'Cơ sở phân công', value: detail.clinicIds.map((id) => `Cơ sở #${id}`).join(', ') },
              { label: 'Tiểu sử', value: detail.biography },
            ]}
          />
        </Drawer>
      )}

      {drawer && (
        <DoctorFormDrawer
          initial={drawer === 'new' ? null : drawer}
          specialties={specialties}
          onClose={() => setDrawer(null)}
          onSaved={async () => {
            setDrawer(null)
            setToast(drawer === 'new' ? 'Đã tạo tài khoản bác sĩ mới.' : 'Đã cập nhật thông tin bác sĩ.')
            await load()
          }}
        />
      )}
    </div>
  )
}

function DoctorFormDrawer({
  initial,
  specialties,
  onClose,
  onSaved,
}: {
  initial: AdminDoctor | null
  specialties: AdminSpecialty[]
  onClose: () => void
  onSaved: () => Promise<void>
}) {
  const [fullName, setFullName] = useState(initial?.fullName ?? '')
  const [email, setEmail] = useState(initial?.email ?? '')
  const [password, setPassword] = useState('')
  const [phone, setPhone] = useState(initial?.phone ?? '')
  const [licenseNumber, setLicenseNumber] = useState(initial?.licenseNumber ?? '')
  const [biography, setBiography] = useState(initial?.biography ?? '')
  const [selectedSpecs, setSelectedSpecs] = useState<number[]>(initial?.specialtyIds ?? (specialties[0] ? [specialties[0].id] : []))
  const [clinicIdsText, setClinicIdsText] = useState(initial?.clinicIds.join(', ') ?? '1')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  function toggleSpec(id: number) {
    setSelectedSpecs((prev) => (prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]))
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    const clinicIds = clinicIdsText
      .split(',')
      .map((s) => Number(s.trim()))
      .filter((n) => n > 0)
    if (selectedSpecs.length === 0 || clinicIds.length === 0) {
      setError('Vui lòng chọn ít nhất một chuyên khoa và nhập mã cơ sở hợp lệ.')
      return
    }
    setSaving(true)
    setError('')
    try {
      if (initial) {
        await updateDoctor(initial.id, {
          fullName,
          phone,
          licenseNumber,
          biography,
          specialtyIds: selectedSpecs,
          clinicIds,
        })
      } else {
        await createDoctor({
          email,
          fullName,
          password,
          phone,
          licenseNumber,
          biography,
          specialtyIds: selectedSpecs,
          clinicIds,
        })
      }
      await onSaved()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu thông tin bác sĩ.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Drawer
      eyebrow="HỒ SƠ BÁC SĨ"
      title={initial ? `Cập nhật ${initial.fullName}` : 'Tạo tài khoản bác sĩ mới'}
      onClose={onClose}
    >
      <form className="metric-form drawer-form" onSubmit={submit}>
        {error && <div className="form-error">{error}</div>}
        <label>
          Họ và tên
          <input required value={fullName} onChange={(e) => setFullName(e.target.value)} />
        </label>
        {!initial && (
          <>
            <label>
              Email đăng nhập
              <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
            </label>
            <label>
              Mật khẩu khởi tạo
              <input type="password" required minLength={8} value={password} onChange={(e) => setPassword(e.target.value)} />
            </label>
          </>
        )}
        <div className="form-grid">
          <label>
            Số chứng chỉ hành nghề
            <input required value={licenseNumber} onChange={(e) => setLicenseNumber(e.target.value)} />
          </label>
          <label>
            Số điện thoại
            <input value={phone} onChange={(e) => setPhone(e.target.value)} />
          </label>
        </div>
        <div>
          <span className="eyebrow">CHUYÊN KHOA PHỤ TRÁCH</span>
          <div className="checkbox-grid">
            {specialties.map((spec) => (
              <label key={spec.id} className="checkbox-row">
                <input
                  type="checkbox"
                  checked={selectedSpecs.includes(spec.id)}
                  onChange={() => toggleSpec(spec.id)}
                />
                <span>{spec.name}</span>
              </label>
            ))}
          </div>
        </div>
        <label>
          Mã số cơ sở phân công (phân cách bằng dấu phẩy, VD: 1)
          <input required value={clinicIdsText} onChange={(e) => setClinicIdsText(e.target.value)} />
        </label>
        <label>
          Tiểu sử chuyên môn
          <textarea rows={3} value={biography} onChange={(e) => setBiography(e.target.value)} />
        </label>
        <div className="drawer-actions">
          <button type="button" className="button secondary" onClick={onClose}>Huỷ</button>
          <button type="submit" className="button primary" disabled={saving}>
            {saving ? 'Đang lưu...' : initial ? 'Lưu cập nhật' : 'Tạo bác sĩ'}
          </button>
        </div>
      </form>
    </Drawer>
  )
}
