import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  listPublicClinics,
  listPublicDoctors,
  listPublicSpecialties,
  type PublicClinic,
  type PublicDoctor,
  type PublicSpecialty,
} from '../../shared/api/patient'
import { initials } from '../../shared/format'
import { DetailGrid, Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader } from '../../shared/components/UiPrimitives'

export default function DoctorDiscoveryPage() {
  const navigate = useNavigate()
  const [query, setQuery] = useState('')
  const [specialtyId, setSpecialtyId] = useState<number | undefined>()
  const [clinicId, setClinicId] = useState<number | undefined>()
  const [specialties, setSpecialties] = useState<PublicSpecialty[]>([])
  const [clinics, setClinics] = useState<PublicClinic[]>([])
  const [doctors, setDoctors] = useState<PublicDoctor[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [detail, setDetail] = useState<PublicDoctor | null>(null)

  useEffect(() => {
    void Promise.all([listPublicSpecialties().catch(() => ({ items: [] })), listPublicClinics().catch(() => ({ items: [] }))]).then(
      ([s, c]) => {
        setSpecialties(s.items)
        setClinics(c.items)
      },
    )
  }, [])

  async function loadDoctors() {
    setLoading(true)
    setError('')
    try {
      const page = await listPublicDoctors(query, specialtyId, clinicId)
      setDoctors(page.items)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh sách bác sĩ.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void loadDoctors()
  }, [query, specialtyId, clinicId])

  const specialtyMap = useMemo(() => new Map(specialties.map((s) => [s.id, s])), [specialties])
  const clinicMap = useMemo(() => new Map(clinics.map((c) => [c.id, c])), [clinics])

  const specNames = (ids: number[]) => ids.map((id) => specialtyMap.get(id)?.name).filter(Boolean).join(', ') || 'Đa khoa'
  const clinicNames = (ids: number[]) => ids.map((id) => clinicMap.get(id)?.name).filter(Boolean).join(', ') || 'Cơ sở MediCare'

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="TÌM KIẾM CHĂM SÓC"
        title="Tìm bác sĩ & chuyên khoa"
        description="Tra cứu bác sĩ đang tiếp nhận đặt lịch theo chuyên khoa và cơ sở khám."
        actions={
          <button className="button secondary" onClick={() => void loadDoctors()}>
            Làm mới
          </button>
        }
      />

      <div className="filter-bar">
        <div className="search-bar">
          <span>⌕</span>
          <input
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Tìm theo tên bác sĩ..."
          />
        </div>
        <select
          className="filter-select"
          aria-label="Lọc chuyên khoa"
          value={specialtyId ?? ''}
          onChange={(event) => setSpecialtyId(event.target.value ? Number(event.target.value) : undefined)}
        >
          <option value="">Tất cả chuyên khoa</option>
          {specialties.map((s) => (
            <option key={s.id} value={s.id}>
              {s.name}
            </option>
          ))}
        </select>
        <select
          className="filter-select"
          aria-label="Lọc cơ sở"
          value={clinicId ?? ''}
          onChange={(event) => setClinicId(event.target.value ? Number(event.target.value) : undefined)}
        >
          <option value="">Tất cả cơ sở khám</option>
          {clinics.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
      </div>

      {loading && <LoadingCard text="Đang tìm bác sĩ phù hợp..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void loadDoctors()} />}
      {!loading && !error && doctors.length === 0 && (
        <EmptyCard
          title="Không tìm thấy bác sĩ phù hợp"
          description="Thử thay đổi từ khoá tìm kiếm hoặc bỏ bớt bộ lọc chuyên khoa/cơ sở."
          action={
            <button
              className="button secondary"
              onClick={() => {
                setQuery('')
                setSpecialtyId(undefined)
                setClinicId(undefined)
              }}
            >
              Đặt lại bộ lọc
            </button>
          }
        />
      )}

      {!loading && !error && doctors.length > 0 && (
        <div className="doctor-results">
          {doctors.map((doctor) => (
            <article className="doctor-card" key={doctor.id}>
              <div className="doctor-avatar">{initials(doctor.fullName)}</div>
              <div className="doctor-info">
                <h3>{doctor.fullName}</h3>
                <p>
                  <strong>{specNames(doctor.specialtyIds)}</strong> · {clinicNames(doctor.clinicIds)}
                </p>
                {doctor.biography && <p className="doctor-bio">{doctor.biography}</p>}
              </div>
              <div className="doctor-card-actions">
                <button className="button secondary" onClick={() => setDetail(doctor)}>
                  Chi tiết
                </button>
                <button className="button primary" onClick={() => navigate(`/booking?doctorId=${doctor.id}`)}>
                  Đặt lịch khám
                </button>
              </div>
            </article>
          ))}
        </div>
      )}

      {detail && (
        <Drawer eyebrow="THÔNG TIN BÁC SĨ" title={detail.fullName} onClose={() => setDetail(null)}>
          <DetailGrid
            items={[
              { label: 'Chuyên khoa', value: specNames(detail.specialtyIds) },
              { label: 'Cơ sở làm việc', value: clinicNames(detail.clinicIds) },
              { label: 'Chứng chỉ hành nghề', value: detail.licenseNumber },
              { label: 'Giới thiệu', value: detail.biography },
            ]}
          />
          <div className="drawer-actions">
            <button className="button secondary" onClick={() => setDetail(null)}>
              Đóng
            </button>
            <button
              className="button primary"
              onClick={() => {
                const id = detail.id
                setDetail(null)
                navigate(`/booking?doctorId=${id}`)
              }}
            >
              Chọn khung giờ khám
            </button>
          </div>
        </Drawer>
      )}
    </div>
  )
}
