import { useEffect, useMemo, useState, type FormEvent } from 'react'
import type { FeatureDefinition } from './catalog'
import { ApiError } from '../../shared/api/http'
import { cellValue, loadResource, markNotificationRead, updateProfile, type ResourceValue } from '../../shared/api/resources'
import FeatureActions, { runRowAction } from './FeatureActions'

function formatRows(feature: FeatureDefinition, rows: ResourceValue[]) {
  return rows.map((row) => ({ row, values: (feature.columns ?? []).map((column) => cellValue(row, column.key)) }))
}

function statusClass(value: string) {
  return /active|complete|confirmed|read|enabled|done|visible|hoạt động|hoàn tất|đã|bật/i.test(value) ? 'good' : 'pending'
}

export default function FeatureWorkspacePage({ feature }: { feature: FeatureDefinition }) {
  const [rows, setRows] = useState<ResourceValue[]>([])
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [editingProfile, setEditingProfile] = useState(false)
  const paths = useMemo(() => feature.api.split('·').map((path) => path.trim()).filter((path) => path.startsWith('/')), [feature.api])

  async function load() {
    setLoading(true); setError('')
    if (feature.status === 'planned' && feature.id !== 'medical-records' && feature.id !== 'prescriptions') {
      setRows([]); setError(feature.helper ?? 'Backend chưa cung cấp endpoint cho workspace này.'); setLoading(false); return
    }
    if (feature.status === 'planned') { setRows([]); setLoading(false); return }
    try { setRows((await Promise.all(paths.map(loadResource))).flat()) }
    catch (cause) {
      setError(cause instanceof ApiError && cause.status === 403 ? 'Tài khoản hiện tại không có quyền truy cập tài nguyên này.' : cause instanceof Error ? cause.message : 'Không thể tải dữ liệu từ backend.')
    } finally { setLoading(false) }
  }

  useEffect(() => { void load() }, [paths.join('|')])

  const filtered = rows.filter((row) => JSON.stringify(row).toLowerCase().includes(search.toLowerCase()))
  const rendered = formatRows(feature, filtered)
  const profile = rows[0] ?? {}
  const actionError = (value: string) => setError(value)
  const actionMessage = (value: string) => { if (value) setMessage(value) }

  async function saveProfile(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget)
    try { await updateProfile(Object.fromEntries([...form.entries()].filter(([, value]) => String(value).trim()))); setEditingProfile(false); setMessage('Đã cập nhật hồ sơ trên backend.'); await load() }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Không thể cập nhật hồ sơ.') }
  }

  async function readNotification(id: number) {
    try { await markNotificationRead(id); setMessage('Đã đánh dấu thông báo đã đọc.'); await load() }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Không thể cập nhật thông báo.') }
  }

  return <div className="page-content workspace-page">
    <div className="page-heading">
      <div><span className="eyebrow">{feature.eyebrow}</span><h1>{feature.title}</h1><p className="lead">{feature.description}</p></div>
      <div className="workspace-actions">
        {feature.id === 'doctor-search' && <button className="button primary" onClick={() => void load()}>Làm mới danh sách</button>}
        {feature.id !== 'doctor-search' && feature.id !== 'profile' && <FeatureActions featureId={feature.id} rows={rows} onChanged={load} onMessage={actionMessage} onError={actionError} />}
      </div>
    </div>
    <div className="feature-status is-available"><span>●</span><div><strong>Đang đọc dữ liệu từ backend</strong><small>{feature.api}</small></div></div>
    {message && <div className="action-toast" role="status">{message}<button onClick={() => setMessage('')} aria-label="Đóng thông báo">×</button></div>}
    {loading && <div className="state-card"><div className="spinner" />Đang tải dữ liệu…</div>}
    {!loading && error && <div className="state-card error-state"><strong>Không thể tải dữ liệu</strong><span>{error}</span><button className="button secondary" onClick={() => void load()}>Thử lại</button></div>}
    {!loading && !error && feature.id === 'profile' && <section className="records-section"><div className="section-heading"><div><span className="eyebrow">DỮ LIỆU CÁ NHÂN</span><h2>Hồ sơ backend</h2></div><button className="button primary" onClick={() => setEditingProfile(!editingProfile)}>{editingProfile ? 'Đóng' : 'Chỉnh sửa hồ sơ'}</button></div>{editingProfile ? <form className="metric-form" onSubmit={saveProfile}><label>Họ và tên<input name="fullName" defaultValue={String(profile.fullName ?? '')} required /></label><label>Ngày sinh<input name="birthDate" type="date" defaultValue={String(profile.birthDate ?? '')} /></label><label>Giới tính<input name="sex" defaultValue={String(profile.sex ?? '')} /></label><label>Số điện thoại<input name="phone" defaultValue={String(profile.phone ?? '')} /></label><label>Địa chỉ<textarea name="address" defaultValue={String(profile.address ?? '')} /></label><button className="button primary">Lưu thay đổi</button></form> : <div className="backend-card-list"><article className="state-card">{Object.entries(profile).map(([key, value]) => <span key={key}><strong>{key}:</strong> {String(value ?? '—')}</span>)}</article></div>}</section>}
    {!loading && !error && feature.id === 'doctor-search' && <div className="doctor-results"><div className="search-bar"><span>⌕</span><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Tìm theo tên, chuyên khoa hoặc cơ sở" /></div>{filtered.map((row, index) => <article className="doctor-card" key={`${String(row.id ?? row.email ?? index)}`}><div className="doctor-avatar">{String(row.fullName ?? row.name ?? 'BS').slice(0, 2).toUpperCase()}</div><div><h3>{String(row.fullName ?? row.name ?? row.email ?? 'Bác sĩ')}</h3><p>Chuyên khoa: {cellValue(row, 'specialty')} · Cơ sở: {cellValue(row, 'clinic')}</p></div><button className="button secondary" onClick={() => setMessage('Hãy chọn ca khám trong màn Đặt lịch khám để tạo booking thật.')}>Xem lịch</button></article>)}</div>}
    {!loading && !error && feature.id !== 'doctor-search' && feature.id !== 'profile' && feature.columns && <section className="records-section workspace-records"><div className="section-heading"><div><span className="eyebrow">DANH SÁCH</span><h2>{feature.title}</h2></div><div className="list-tools"><div className="table-search"><span>⌕</span><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Tìm kiếm trong dữ liệu backend" /></div><button className="button secondary" onClick={() => void load()}>Làm mới</button></div></div>{rendered.length === 0 ? <div className="state-card"><strong>Chưa có dữ liệu</strong><span>Backend chưa trả bản ghi cho tài khoản hoặc bộ lọc hiện tại.</span></div> : <div className="table-wrap"><table><thead><tr>{feature.columns.map((column) => <th key={column.key}>{column.label}</th>)}<th><span className="sr-only">Thao tác</span></th></tr></thead><tbody>{rendered.map(({ row, values }, index) => <tr key={`${feature.id}-${String(row.id ?? index)}`}>{values.map((value, valueIndex) => <td key={`${feature.columns?.[valueIndex].key}-${valueIndex}`}>{feature.columns?.[valueIndex].key === 'status' ? <span className={`status-pill status-${statusClass(value)}`}>{value}</span> : value}</td>)}<td><RowActions featureId={feature.id} row={row} onChanged={load} onMessage={actionMessage} onError={actionError} onRead={readNotification} /></td></tr>)}</tbody></table></div>}</section>}
    {!loading && !error && !feature.columns && feature.id !== 'doctor-search' && <section className="records-section"><div className="section-heading"><div><span className="eyebrow">DỮ LIỆU BACKEND</span><h2>{feature.title}</h2></div><button className="button secondary" onClick={() => void load()}>Làm mới</button></div>{filtered.length === 0 ? <div className="state-card"><strong>Chưa có dữ liệu</strong><span>Backend chưa trả bản ghi cho tài khoản hiện tại.</span></div> : <div className="backend-card-list">{filtered.map((row, index) => <article className="state-card" key={`${feature.id}-${String(row.id ?? index)}`}><strong>{String(row.title ?? row.name ?? row.code ?? row.id ?? feature.title)}</strong><span>{Object.entries(row).slice(0, 5).map(([key, value]) => `${key}: ${typeof value === 'object' ? JSON.stringify(value) : String(value)}`).join(' · ')}</span></article>)}</div>}</section>}
  </div>
}

function RowActions({ featureId, row, onChanged, onMessage, onError, onRead }: { featureId: string; row: ResourceValue; onChanged: () => Promise<void>; onMessage: (message: string) => void; onError: (message: string) => void; onRead: (id: number) => Promise<void> }) {
  const id = Number(row.id)
  if (featureId === 'notifications' && id && !row.readAt) return <button className="link-button" onClick={() => void onRead(id)}>Đánh dấu đã đọc</button>
  const buttons: { label: string; action: string }[] = featureId === 'patients' ? [{ label: 'Khoá', action: 'disabled' }, { label: 'Mở khoá', action: 'active' }] : featureId === 'doctors' ? [{ label: 'Khoá', action: 'disabled' }, { label: 'Mở khoá', action: 'active' }] : featureId === 'doctor-appointments' ? [{ label: 'Duyệt', action: 'confirm' }, { label: 'Từ chối', action: 'reject' }] : featureId === 'doctor-schedule' ? [{ label: 'Huỷ ca', action: 'delete' }] : featureId === 'medication-reminders' ? [{ label: 'Đã uống', action: 'intake' }, { label: 'Dừng', action: 'stop' }] : featureId === 'appointments' ? [{ label: 'Huỷ lịch', action: 'cancel' }] : featureId === 'specialties' ? [{ label: 'Xoá', action: 'delete' }] : []
  return <span className="row-actions">{buttons.map((button) => <button className="link-button" key={button.action} onClick={() => void runRowAction(featureId, row, button.action, onChanged, onMessage, onError)}>{button.label}</button>)}</span>
}
