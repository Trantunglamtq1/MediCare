import { useEffect, useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  cancelDoctorPrescription,
  createDoctorPrescription,
  getDoctorPrescription,
  listCatalogMedications,
  updateDoctorPrescription,
  type CatalogMedication,
  type DoctorPrescription,
  type DoctorPrescriptionItemInput,
} from '../../shared/api/doctor'
import { routeLabel } from '../../shared/format'
import { EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Tabs, Toast } from '../../shared/components/UiPrimitives'

const emptyItem = (medicationId = 0): DoctorPrescriptionItemInput => ({
  medicationId,
  doseText: '1 viên',
  route: 'oral',
  frequencyText: 'Ngày 2 lần sau ăn',
  durationDays: 7,
  quantity: 14,
  instructions: '',
})

export default function DoctorPrescriptionsPage() {
  const [searchParams] = useSearchParams()
  const [tab, setTab] = useState<'create' | 'lookup' | 'catalog'>('create')
  const [medications, setMedications] = useState<CatalogMedication[]>([])
  const [medSearch, setMedSearch] = useState('')
  const [loadingMeds, setLoadingMeds] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')

  // Create form state
  const [recordId, setRecordId] = useState(searchParams.get('recordId') ?? '')
  const [notes, setNotes] = useState('')
  const [items, setItems] = useState<DoctorPrescriptionItemInput[]>([emptyItem()])
  const [saving, setSaving] = useState(false)

  // Lookup / Edit / Cancel state
  const [lookupId, setLookupId] = useState('')
  const [loadedRx, setLoadedRx] = useState<DoctorPrescription | null>(null)
  const [cancelReason, setCancelReason] = useState('')

  async function loadCatalog(q = '') {
    setLoadingMeds(true)
    try {
      const list = await listCatalogMedications(q)
      setMedications(list)
      setItems((prev) =>
        prev.map((item) => (item.medicationId === 0 && list[0] ? { ...item, medicationId: list[0].id } : item)),
      )
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh mục thuốc.')
    } finally {
      setLoadingMeds(false)
    }
  }

  useEffect(() => {
    void loadCatalog(medSearch)
  }, [medSearch])

  async function handleCreate(event: FormEvent) {
    event.preventDefault()
    if (!Number(recordId)) {
      setError('Vui lòng nhập mã bệnh án hợp lệ.')
      return
    }
    setSaving(true)
    setError('')
    try {
      const created = await createDoctorPrescription(Number(recordId), { notes, items, version: 0 })
      setLoadedRx(created)
      setLookupId(String(created.id))
      setToast(`Đã kê đơn thuốc ${created.code} thành công.`)
      setTab('lookup')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tạo đơn thuốc.')
    } finally {
      setSaving(false)
    }
  }

  async function handleLookup(event?: FormEvent) {
    event?.preventDefault()
    if (!Number(lookupId)) return
    setSaving(true)
    setError('')
    try {
      const rx = await getDoctorPrescription(Number(lookupId))
      setLoadedRx(rx)
    } catch (cause) {
      setLoadedRx(null)
      setError(cause instanceof Error ? cause.message : 'Không tìm thấy đơn thuốc.')
    } finally {
      setSaving(false)
    }
  }

  async function handleUpdateNotes(event: FormEvent) {
    event.preventDefault()
    if (!loadedRx) return
    setSaving(true)
    setError('')
    try {
      const updated = await updateDoctorPrescription(loadedRx.id, {
        version: loadedRx.version,
        notes: loadedRx.notes ?? '',
        items: loadedRx.items.map((i) => ({
          medicationId: i.medicationId,
          doseText: i.doseText,
          route: i.route ?? 'oral',
          frequencyText: i.frequencyText ?? '',
          durationDays: i.durationDays,
          quantity: i.quantity,
          instructions: i.instructions ?? '',
        })),
      })
      setLoadedRx(updated)
      setToast('Đã cập nhật đơn thuốc.')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể cập nhật đơn thuốc.')
    } finally {
      setSaving(false)
    }
  }

  async function handleCancelRx() {
    if (!loadedRx) return
    const reason = cancelReason.trim() || 'Bác sĩ điều chỉnh phác đồ điều trị'
    if (!window.confirm(`Huỷ đơn thuốc ${loadedRx.code}?`)) return
    setSaving(true)
    setError('')
    try {
      const cancelled = await cancelDoctorPrescription(loadedRx.id, loadedRx.version, reason)
      setLoadedRx(cancelled)
      setCancelReason('')
      setToast('Đã huỷ đơn thuốc.')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể huỷ đơn thuốc.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="ĐIỀU TRỊ & KÊ ĐƠN"
        title="Kê đơn thuốc"
        description="Tra cứu danh mục thuốc chuẩn, kê đơn nhiều dòng thuốc theo bệnh án và quản lý đơn đã lập."
      />

      <Toast message={toast} onClose={() => setToast('')} />

      <Tabs
        active={tab}
        onChange={setTab}
        items={[
          { id: 'create', label: 'Kê đơn mới' },
          { id: 'lookup', label: 'Tra cứu & quản lý đơn' },
          { id: 'catalog', label: 'Danh mục thuốc', count: medications.length },
        ]}
      />

      {error && <ErrorCard message={error} />}

      {tab === 'create' && (
        <form className="panel-card" onSubmit={handleCreate}>
          <span className="eyebrow">ĐƠN THUỐC MỚI</span>
          <h2>Lập đơn thuốc cho bệnh án</h2>
          <div className="metric-form inline-form">
            <div className="form-grid">
              <label>
                Mã bệnh án
                <input
                  type="number"
                  min={1}
                  required
                  value={recordId}
                  onChange={(e) => setRecordId(e.target.value)}
                  placeholder="Nhập mã bệnh án hoặc mở từ màn Bệnh án"
                />
              </label>
              <label>
                Ghi chú đơn thuốc
                <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Lời dặn chung cho bệnh nhân" />
              </label>
            </div>

            <div className="section-heading" style={{ marginTop: 12 }}>
              <h3>Các dòng thuốc ({items.length})</h3>
              <button
                type="button"
                className="button secondary"
                onClick={() => setItems((prev) => [...prev, emptyItem(medications[0]?.id ?? 0)])}
              >
                + Thêm thuốc
              </button>
            </div>

            {items.map((item, idx) => (
              <div key={idx} className="item-card">
                <div className="item-card-head">
                  <strong>Thuốc #{idx + 1}</strong>
                  {items.length > 1 && (
                    <button
                      type="button"
                      className="link-button danger-link"
                      onClick={() => setItems((prev) => prev.filter((_, i) => i !== idx))}
                    >
                      Xoá dòng
                    </button>
                  )}
                </div>
                <div className="form-grid">
                  <label>
                    Thuốc trong danh mục
                    <select
                      required
                      value={item.medicationId}
                      onChange={(e) => {
                        const val = Number(e.target.value)
                        setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, medicationId: val } : it)))
                      }}
                    >
                      <option value={0}>Chọn thuốc</option>
                      {medications.map((med) => (
                        <option key={med.id} value={med.id}>
                          {med.name} ({med.strength || med.code})
                        </option>
                      ))}
                    </select>
                  </label>
                  <label>
                    Liều dùng
                    <input
                      required
                      value={item.doseText}
                      onChange={(e) => setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, doseText: e.target.value } : it)))}
                    />
                  </label>
                  <label>
                    Đường dùng
                    <select
                      value={item.route}
                      onChange={(e) => setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, route: e.target.value } : it)))}
                    >
                      <option value="oral">Đường uống</option>
                      <option value="topical">Bôi ngoài da</option>
                      <option value="injection">Tiêm</option>
                      <option value="inhalation">Hít / Xịt</option>
                    </select>
                  </label>
                  <label>
                    Tần suất
                    <input
                      value={item.frequencyText}
                      onChange={(e) =>
                        setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, frequencyText: e.target.value } : it)))
                      }
                    />
                  </label>
                  <label>
                    Số ngày
                    <input
                      type="number"
                      min={1}
                      required
                      value={item.durationDays}
                      onChange={(e) =>
                        setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, durationDays: Number(e.target.value) } : it)))
                      }
                    />
                  </label>
                  <label>
                    Tổng số lượng
                    <input
                      type="number"
                      min={1}
                      required
                      value={item.quantity}
                      onChange={(e) =>
                        setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, quantity: Number(e.target.value) } : it)))
                      }
                    />
                  </label>
                </div>
                <label style={{ marginTop: 8 }}>
                  Hướng dẫn chi tiết
                  <input
                    value={item.instructions}
                    onChange={(e) =>
                      setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, instructions: e.target.value } : it)))
                    }
                    placeholder="VD: Uống sau bữa ăn sáng và tối"
                  />
                </label>
              </div>
            ))}

            <div className="drawer-actions">
              <button type="submit" className="button primary" disabled={saving}>
                {saving ? 'Đang lưu...' : 'Kê đơn thuốc'}
              </button>
            </div>
          </div>
        </form>
      )}

      {tab === 'lookup' && (
        <section className="records-section">
          <form className="panel-card" onSubmit={handleLookup}>
            <div className="filter-bar">
              <input
                className="text-input"
                type="number"
                min={1}
                required
                value={lookupId}
                onChange={(e) => setLookupId(e.target.value)}
                placeholder="Nhập mã số đơn thuốc để tra cứu..."
              />
              <button type="submit" className="button primary" disabled={saving}>
                Tra cứu đơn
              </button>
            </div>
          </form>

          {loadedRx && (
            <form className="panel-card" style={{ marginTop: 16 }} onSubmit={handleUpdateNotes}>
              <div className="section-heading">
                <div>
                  <span className="eyebrow">ĐƠN THUỐC #{loadedRx.id}</span>
                  <h2>{loadedRx.code}</h2>
                </div>
                <StatusPill status={loadedRx.status} />
              </div>

              <div className="item-card-list">
                {loadedRx.items.map((item) => (
                  <article key={item.id} className="item-card">
                    <div className="item-card-head">
                      <strong>{item.medicationName}</strong>
                      <span className="status-pill status-good">SL: {item.quantity}</span>
                    </div>
                    <p>
                      {item.doseText} · {routeLabel(item.route)} · {item.frequencyText || 'Theo chỉ dẫn'} · {item.durationDays} ngày
                    </p>
                    {item.instructions && <p className="muted-line">{item.instructions}</p>}
                  </article>
                ))}
              </div>

              {loadedRx.status.toLowerCase() === 'active' && (
                <div className="metric-form inline-form" style={{ marginTop: 16 }}>
                  <label>
                    Cập nhật ghi chú đơn thuốc
                    <input
                      value={loadedRx.notes ?? ''}
                      onChange={(e) => setLoadedRx({ ...loadedRx, notes: e.target.value })}
                    />
                  </label>
                  <label>
                    Lý do huỷ đơn (nếu cần huỷ)
                    <input
                      value={cancelReason}
                      onChange={(e) => setCancelReason(e.target.value)}
                      placeholder="VD: Đổi thuốc do phản ứng phụ"
                    />
                  </label>
                  <div className="drawer-actions">
                    <button type="button" className="button secondary danger-link" disabled={saving} onClick={() => void handleCancelRx()}>
                      Huỷ đơn thuốc
                    </button>
                    <button type="submit" className="button primary" disabled={saving}>
                      Lưu cập nhật
                    </button>
                  </div>
                </div>
              )}
            </form>
          )}
        </section>
      )}

      {tab === 'catalog' && (
        <section className="records-section">
          <div className="search-bar">
            <span>⌕</span>
            <input
              value={medSearch}
              onChange={(e) => setMedSearch(e.target.value)}
              placeholder="Tìm tên thuốc hoặc mã thuốc..."
            />
          </div>
          {loadingMeds ? (
            <LoadingCard text="Đang tải danh mục thuốc..." />
          ) : medications.length === 0 ? (
            <EmptyCard title="Không tìm thấy thuốc" description="Thử từ khoá khác hoặc nhờ quản trị viên bổ sung danh mục thuốc." />
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Mã thuốc</th>
                    <th>Tên thuốc</th>
                    <th>Hoạt chất</th>
                    <th>Hàm lượng</th>
                    <th>Dạng bào chế</th>
                    <th>Đơn vị</th>
                  </tr>
                </thead>
                <tbody>
                  {medications.map((med) => (
                    <tr key={med.id}>
                      <td><strong>{med.code}</strong></td>
                      <td>{med.name}</td>
                      <td>{med.activeIngredient || '—'}</td>
                      <td>{med.strength || '—'}</td>
                      <td>{med.dosageForm || '—'}</td>
                      <td>{med.stockUnit}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </div>
  )
}
