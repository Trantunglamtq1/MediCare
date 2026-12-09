import { useState, type FormEvent } from 'react'
import {
  upsertAdminClinic,
  upsertAdminMedication,
  type AdminClinic,
  type AdminMedication,
} from '../../shared/api/admin'
import { ErrorCard, PageHeader, StatusPill, Toast } from '../../shared/components/UiPrimitives'

export default function AdminCatalogPage() {
  const [recentClinics, setRecentClinics] = useState<AdminClinic[]>([])
  const [recentMeds, setRecentMeds] = useState<AdminMedication[]>([])
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [busy, setBusy] = useState(false)

  // Clinic form
  const [clinicCode, setClinicCode] = useState('')
  const [clinicName, setClinicName] = useState('')
  const [clinicAddress, setClinicAddress] = useState('')
  const [clinicPhone, setClinicPhone] = useState('')
  const [clinicTz, setClinicTz] = useState('Asia/Ho_Chi_Minh')

  // Medication form
  const [medCode, setMedCode] = useState('')
  const [medName, setMedName] = useState('')
  const [activeIngredient, setActiveIngredient] = useState('')
  const [strength, setStrength] = useState('')
  const [dosageForm, setDosageForm] = useState('tablet')
  const [stockUnit, setStockUnit] = useState('viên')

  async function saveClinic(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const saved = await upsertAdminClinic({
        code: clinicCode,
        name: clinicName,
        address: clinicAddress,
        phone: clinicPhone,
        timezone: clinicTz,
      })
      setRecentClinics((prev) => [saved, ...prev.filter((c) => c.id !== saved.id)])
      setClinicCode('')
      setClinicName('')
      setClinicAddress('')
      setClinicPhone('')
      setToast(`Đã lưu cơ sở khám "${saved.name}" (#${saved.id}).`)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu cơ sở khám.')
    } finally {
      setBusy(false)
    }
  }

  async function saveMedication(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const saved = await upsertAdminMedication({
        code: medCode,
        name: medName,
        activeIngredient,
        strength,
        dosageForm,
        stockUnit,
      })
      setRecentMeds((prev) => [saved, ...prev.filter((m) => m.id !== saved.id)])
      setMedCode('')
      setMedName('')
      setActiveIngredient('')
      setStrength('')
      setToast(`Đã lưu thuốc "${saved.name}" (#${saved.id}) vào danh mục.`)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu danh mục thuốc.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="DANH MỤC HỆ THỐNG"
        title="Cơ sở khám & Danh mục thuốc"
        description="Thêm mới hoặc cập nhật thông tin cơ sở y tế và danh mục thuốc chuẩn dùng cho kê đơn."
      />

      <Toast message={toast} onClose={() => setToast('')} />
      {error && <ErrorCard message={error} />}

      <div className="two-col-grid">
        <form className="panel-card" onSubmit={saveClinic}>
          <span className="eyebrow">CƠ SỞ Y TẾ</span>
          <h2>Thêm / Cập nhật cơ sở khám</h2>
          <div className="metric-form inline-form">
            <div className="form-grid">
              <label>
                Mã cơ sở
                <input required value={clinicCode} onChange={(e) => setClinicCode(e.target.value)} placeholder="VD: CLINIC-HN" />
              </label>
              <label>
                Múi giờ
                <input value={clinicTz} onChange={(e) => setClinicTz(e.target.value)} />
              </label>
            </div>
            <label>
              Tên cơ sở khám
              <input required value={clinicName} onChange={(e) => setClinicName(e.target.value)} placeholder="VD: Phòng khám MediCare Trung tâm" />
            </label>
            <label>
              Địa chỉ
              <input value={clinicAddress} onChange={(e) => setClinicAddress(e.target.value)} />
            </label>
            <label>
              Số điện thoại
              <input value={clinicPhone} onChange={(e) => setClinicPhone(e.target.value)} />
            </label>
            <button type="submit" className="button primary" disabled={busy}>
              Lưu cơ sở khám
            </button>
          </div>

          {recentClinics.length > 0 && (
            <div className="item-card-list" style={{ marginTop: 16 }}>
              {recentClinics.map((c) => (
                <article key={c.id} className="item-card">
                  <div className="item-card-head">
                    <strong>{c.name} (#{c.id})</strong>
                    <StatusPill status={c.active ? 'active' : 'disabled'} />
                  </div>
                  <p className="muted-line">{c.code} · {c.address || 'Chưa có địa chỉ'}</p>
                </article>
              ))}
            </div>
          )}
        </form>

        <form className="panel-card" onSubmit={saveMedication}>
          <span className="eyebrow">DANH MỤC DƯỢC</span>
          <h2>Thêm / Cập nhật thuốc chuẩn</h2>
          <div className="metric-form inline-form">
            <div className="form-grid">
              <label>
                Mã thuốc
                <input required value={medCode} onChange={(e) => setMedCode(e.target.value)} placeholder="VD: PARA-500" />
              </label>
              <label>
                Đơn vị tính
                <input required value={stockUnit} onChange={(e) => setStockUnit(e.target.value)} placeholder="viên / ống / chai" />
              </label>
            </div>
            <label>
              Tên thuốc
              <input required value={medName} onChange={(e) => setMedName(e.target.value)} placeholder="VD: Paracetamol 500mg" />
            </label>
            <div className="form-grid">
              <label>
                Hoạt chất
                <input value={activeIngredient} onChange={(e) => setActiveIngredient(e.target.value)} />
              </label>
              <label>
                Hàm lượng
                <input value={strength} onChange={(e) => setStrength(e.target.value)} placeholder="500 mg" />
              </label>
            </div>
            <label>
              Dạng bào chế
              <input value={dosageForm} onChange={(e) => setDosageForm(e.target.value)} placeholder="tablet / capsule / syrup" />
            </label>
            <button type="submit" className="button primary" disabled={busy}>
              Lưu danh mục thuốc
            </button>
          </div>

          {recentMeds.length > 0 && (
            <div className="item-card-list" style={{ marginTop: 16 }}>
              {recentMeds.map((m) => (
                <article key={m.id} className="item-card">
                  <div className="item-card-head">
                    <strong>{m.name} (#{m.id})</strong>
                    <StatusPill status={m.active ? 'active' : 'disabled'} />
                  </div>
                  <p className="muted-line">{m.code} · {m.strength || '—'} · {m.stockUnit}</p>
                </article>
              ))}
            </div>
          )}
        </form>
      </div>
    </div>
  )
}
