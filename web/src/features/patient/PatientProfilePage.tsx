import { useEffect, useState, type FormEvent } from 'react'
import { getSession, saveSession } from '../../shared/api/http'
import { getOwnProfile, updateOwnProfile, type PatientProfile } from '../../shared/api/patient'
import { formatIsoDate, initials, sexLabel } from '../../shared/format'
import { DetailGrid, Drawer, ErrorCard, LoadingCard, PageHeader, Toast } from '../../shared/components/UiPrimitives'

export default function PatientProfilePage() {
  const [profile, setProfile] = useState<PatientProfile | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [editing, setEditing] = useState(false)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState('')

  async function load() {
    setLoading(true)
    setError('')
    try {
      setProfile(await getOwnProfile())
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải hồ sơ cá nhân.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  async function handleSave(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSaving(true)
    setFormError('')
    const data = new FormData(event.currentTarget)
    const fullName = String(data.get('fullName') ?? '').trim()
    const birthDate = String(data.get('birthDate') ?? '').trim()
    const sex = String(data.get('sex') ?? '').trim()
    const phone = String(data.get('phone') ?? '').trim()
    const address = String(data.get('address') ?? '').trim()
    const payload: Partial<Pick<PatientProfile, 'fullName' | 'birthDate' | 'sex' | 'phone' | 'address'>> = {
      fullName,
      birthDate: birthDate || null,
      phone: phone || null,
      address: address || null,
    }
    if (sex) payload.sex = sex
    try {
      const updated = await updateOwnProfile(payload)
      setProfile(updated)
      const currentSession = getSession()
      if (currentSession && updated.fullName !== currentSession.fullName) {
        saveSession({ ...currentSession, fullName: updated.fullName })
      }
      setEditing(false)
      setToast('Đã cập nhật thông tin hồ sơ cá nhân.')
    } catch (cause) {
      setFormError(cause instanceof Error ? cause.message : 'Không thể cập nhật hồ sơ.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="HỒ SƠ CÁ NHÂN"
        title="Hồ sơ của tôi"
        description="Quản lý thông tin liên hệ và định danh bệnh nhân của tài khoản đang đăng nhập."
        actions={
          profile && (
            <button className="button primary" onClick={() => setEditing(true)}>
              Chỉnh sửa hồ sơ
            </button>
          )
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      {loading && <LoadingCard text="Đang tải hồ sơ cá nhân..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
      {!loading && !error && profile && (
        <section className="records-section">
          <div className="profile-hero-card">
            <div className="profile-avatar-lg">{initials(profile.fullName)}</div>
            <div>
              <h2>{profile.fullName}</h2>
              <p>{profile.email}</p>
              <span className="status-pill status-good">Mã bệnh nhân: {profile.patientCode}</span>
            </div>
          </div>

          <div className="panel-card">
            <div className="section-heading">
              <div>
                <span className="eyebrow">THÔNG TIN CHI TIẾT</span>
                <h2>Thông tin hành chính</h2>
              </div>
              <button className="button secondary" onClick={() => setEditing(true)}>
                Cập nhật
              </button>
            </div>
            <DetailGrid
              items={[
                { label: 'Họ và tên', value: profile.fullName },
                { label: 'Mã bệnh nhân', value: profile.patientCode },
                { label: 'Email đăng nhập', value: profile.email },
                { label: 'Ngày sinh', value: formatIsoDate(profile.birthDate) },
                { label: 'Giới tính', value: sexLabel(profile.sex) },
                { label: 'Số điện thoại', value: profile.phone },
                { label: 'Địa chỉ liên hệ', value: profile.address },
              ]}
            />
          </div>
        </section>
      )}

      {editing && profile && (
        <Drawer eyebrow="HỒ SƠ CÁ NHÂN" title="Chỉnh sửa thông tin" onClose={() => setEditing(false)}>
          <form className="metric-form drawer-form" onSubmit={handleSave}>
            {formError && <div className="form-error">{formError}</div>}
            <label>
              Họ và tên
              <input name="fullName" defaultValue={profile.fullName} required />
            </label>
            <div className="form-grid">
              <label>
                Ngày sinh
                <input name="birthDate" type="date" defaultValue={profile.birthDate ?? ''} />
              </label>
              <label>
                Giới tính
                <select name="sex" defaultValue={profile.sex ?? ''}>
                  <option value="">Chưa chọn</option>
                  <option value="male">Nam</option>
                  <option value="female">Nữ</option>
                  <option value="other">Khác</option>
                  <option value="unknown">Chưa xác định</option>
                </select>
              </label>
            </div>
            <label>
              Số điện thoại
              <input name="phone" defaultValue={profile.phone ?? ''} placeholder="09xx xxx xxx" />
            </label>
            <label>
              Địa chỉ
              <textarea name="address" rows={3} defaultValue={profile.address ?? ''} />
            </label>
            <div className="drawer-actions">
              <button type="button" className="button secondary" onClick={() => setEditing(false)}>
                Huỷ
              </button>
              <button type="submit" className="button primary" disabled={saving}>
                {saving ? 'Đang lưu...' : 'Lưu thay đổi'}
              </button>
            </div>
          </form>
        </Drawer>
      )}
    </div>
  )
}
