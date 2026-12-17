import { useEffect, useState, type FormEvent } from 'react'
import {
  createSpecialty,
  deleteSpecialty,
  listAdminSpecialties,
  updateSpecialty,
  type AdminSpecialty,
} from '../../shared/api/admin'
import { Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, Toast } from '../../shared/components/UiPrimitives'

export default function AdminSpecialtiesPage() {
  const [items, setItems] = useState<AdminSpecialty[]>([])
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [drawer, setDrawer] = useState<AdminSpecialty | 'new' | null>(null)

  async function load() {
    setLoading(true)
    setError('')
    try {
      const page = await listAdminSpecialties()
      setItems(page.items)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải danh mục chuyên khoa.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const filtered = items.filter(
    (s) =>
      s.name.toLowerCase().includes(search.toLowerCase()) ||
      s.code.toLowerCase().includes(search.toLowerCase()),
  )

  async function handleDelete(item: AdminSpecialty) {
    if (!window.confirm(`Xoá chuyên khoa "${item.name}" (${item.code})? Chỉ có thể xoá chuyên khoa chưa gắn với bác sĩ.`)) return
    try {
      await deleteSpecialty(item.id)
      setToast(`Đã xoá chuyên khoa ${item.name}.`)
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể xoá chuyên khoa.')
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="QUẢN TRỊ HỆ THỐNG"
        title="Quản lý chuyên khoa"
        description="Thêm mới, cập nhật và quản lý danh mục chuyên khoa của phòng khám."
        actions={
          <button className="button primary" onClick={() => setDrawer('new')}>
            <span className="button-plus">+</span> Thêm chuyên khoa
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      <section className="records-section">
        <div className="section-heading">
          <div>
            <span className="eyebrow">DANH MỤC</span>
            <h2>Chuyên khoa ({filtered.length})</h2>
          </div>
          <div className="list-tools">
            <div className="table-search">
              <span>⌕</span>
              <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Tìm tên hoặc mã..." />
            </div>
            <button className="button secondary" onClick={() => void load()}>
              Làm mới
            </button>
          </div>
        </div>

        {loading && <LoadingCard text="Đang tải danh mục chuyên khoa..." />}
        {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}
        {!loading && !error && filtered.length === 0 && (
          <EmptyCard
            title="Chưa có chuyên khoa nào"
            description="Tạo chuyên khoa đầu tiên để phân công bác sĩ."
            action={
              <button className="button primary" onClick={() => setDrawer('new')}>
                Thêm chuyên khoa
              </button>
            }
          />
        )}

        {!loading && !error && filtered.length > 0 && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Mã chuyên khoa</th>
                  <th>Tên chuyên khoa</th>
                  <th><span className="sr-only">Thao tác</span></th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((item) => (
                  <tr key={item.id}>
                    <td><strong>{item.code}</strong></td>
                    <td>{item.name}</td>
                    <td>
                      <div className="row-actions">
                        <button className="link-button" onClick={() => setDrawer(item)}>Sửa</button>
                        <button className="link-button danger-link" onClick={() => void handleDelete(item)}>Xoá</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {drawer && (
        <SpecialtyDrawer
          initial={drawer === 'new' ? null : drawer}
          onClose={() => setDrawer(null)}
          onSaved={async () => {
            setDrawer(null)
            setToast(drawer === 'new' ? 'Đã thêm chuyên khoa mới.' : 'Đã cập nhật chuyên khoa.')
            await load()
          }}
        />
      )}
    </div>
  )
}

function SpecialtyDrawer({
  initial,
  onClose,
  onSaved,
}: {
  initial: AdminSpecialty | null
  onClose: () => void
  onSaved: () => Promise<void>
}) {
  const [code, setCode] = useState(initial?.code ?? '')
  const [name, setName] = useState(initial?.name ?? '')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      if (initial) await updateSpecialty(initial.id, { code: code.trim(), name: name.trim() })
      else await createSpecialty({ code: code.trim(), name: name.trim() })
      await onSaved()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu chuyên khoa.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Drawer
      eyebrow="CHUYÊN KHOA"
      title={initial ? `Chỉnh sửa ${initial.name}` : 'Thêm chuyên khoa mới'}
      onClose={onClose}
    >
      <form className="metric-form drawer-form" onSubmit={submit}>
        {error && <div className="form-error">{error}</div>}
        <label>
          Mã chuyên khoa
          <input required value={code} onChange={(e) => setCode(e.target.value)} placeholder="VD: CARDIO" />
        </label>
        <label>
          Tên chuyên khoa
          <input required value={name} onChange={(e) => setName(e.target.value)} placeholder="VD: Tim mạch" />
        </label>
        <div className="drawer-actions">
          <button type="button" className="button secondary" onClick={onClose}>Huỷ</button>
          <button type="submit" className="button primary" disabled={saving}>{saving ? 'Đang lưu...' : 'Lưu chuyên khoa'}</button>
        </div>
      </form>
    </Drawer>
  )
}
