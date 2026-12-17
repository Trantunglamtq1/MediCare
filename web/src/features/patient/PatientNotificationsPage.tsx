import { useEffect, useState, type FormEvent } from 'react'
import {
  getNotificationPreferences,
  listNotifications,
  markNotificationRead,
  registerNotificationDevice,
  revokeNotificationDevice,
  updateNotificationPreferences,
  type NotificationDevice,
  type NotificationItem,
  type NotificationPreferences,
} from '../../shared/api/patient'
import { formatDateTime, notificationChannelLabel, notificationKindLabel } from '../../shared/format'
import { EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Tabs, Toast } from '../../shared/components/UiPrimitives'

const DEVICE_CACHE_KEY = 'medicare.registered.devices'

function loadCachedDevices(): NotificationDevice[] {
  try {
    const raw = sessionStorage.getItem(DEVICE_CACHE_KEY)
    return raw ? (JSON.parse(raw) as NotificationDevice[]) : []
  } catch {
    return []
  }
}

function saveCachedDevices(devices: NotificationDevice[]) {
  try {
    sessionStorage.setItem(DEVICE_CACHE_KEY, JSON.stringify(devices))
  } catch {
    // Ignore storage quota issues.
  }
}

export default function PatientNotificationsPage() {
  const [tab, setTab] = useState<'inbox' | 'settings'>('inbox')
  const [notifications, setNotifications] = useState<NotificationItem[]>([])
  const [prefs, setPrefs] = useState<NotificationPreferences | null>(null)
  const [devices, setDevices] = useState<NotificationDevice[]>(() => loadCachedDevices())
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [toast, setToast] = useState('')
  const [saving, setSaving] = useState(false)
  const [platform, setPlatform] = useState('web')
  const [token, setToken] = useState('')

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [n, p] = await Promise.all([listNotifications(), getNotificationPreferences()])
      setNotifications(n.items)
      setPrefs(p)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải thông báo.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  async function handleRead(id: number) {
    setActionError('')
    try {
      await markNotificationRead(id)
      setToast('Đã đánh dấu thông báo đã đọc.')
      await load()
    } catch (cause) {
      setActionError(cause instanceof Error ? cause.message : 'Không thể cập nhật thông báo.')
    }
  }

  async function handleSavePrefs(event: FormEvent) {
    event.preventDefault()
    if (!prefs) return
    setSaving(true)
    setActionError('')
    try {
      const updated = await updateNotificationPreferences({
        inAppEnabled: prefs.inAppEnabled,
        pushEnabled: prefs.pushEnabled,
        emailEnabled: prefs.emailEnabled,
        smsEnabled: prefs.smsEnabled,
      })
      setPrefs(updated)
      setToast('Đã lưu cài đặt kênh thông báo.')
    } catch (cause) {
      setActionError(cause instanceof Error ? cause.message : 'Không thể lưu cài đặt.')
    } finally {
      setSaving(false)
    }
  }

  async function handleRegisterDevice(event: FormEvent) {
    event.preventDefault()
    if (!token.trim()) return
    setSaving(true)
    setActionError('')
    try {
      const created = await registerNotificationDevice({ platform, token: token.trim() })
      setDevices((prev) => {
        const next = [...prev.filter((d) => d.id !== created.id), created]
        saveCachedDevices(next)
        return next
      })
      setToken('')
      setToast('Đã đăng ký thiết bị nhận thông báo.')
    } catch (cause) {
      setActionError(cause instanceof Error ? cause.message : 'Không thể đăng ký thiết bị.')
    } finally {
      setSaving(false)
    }
  }

  async function handleRevokeDevice(id: number) {
    setActionError('')
    try {
      await revokeNotificationDevice(id)
      setDevices((prev) => {
        const next = prev.filter((d) => d.id !== id)
        saveCachedDevices(next)
        return next
      })
      setToast('Đã gỡ thiết bị nhận thông báo.')
    } catch (cause) {
      setActionError(cause instanceof Error ? cause.message : 'Không thể gỡ thiết bị.')
    }
  }

  const unread = notifications.filter((n) => !n.readAt).length

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="TRUNG TÂM THÔNG BÁO"
        title="Thông báo"
        description="Xem các nhắc nhở mới nhất và quản lý kênh nhận thông báo của bạn."
        actions={
          <button className="button secondary" onClick={() => void load()}>
            Làm mới
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />
      {actionError && <div className="form-error" role="alert">{actionError}</div>}

      <Tabs
        active={tab}
        onChange={setTab}
        items={[
          { id: 'inbox', label: 'Hộp thư thông báo', count: unread },
          { id: 'settings', label: 'Kênh & Thiết bị nhận' },
        ]}
      />

      {loading && <LoadingCard text="Đang tải thông báo..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}

      {!loading && !error && tab === 'inbox' && (
        <section className="records-section">
          {notifications.length === 0 ? (
            <EmptyCard title="Chưa có thông báo nào" description="Mọi nhắc lịch khám, tái khám và nhắc uống thuốc sẽ hiển thị tại đây." />
          ) : (
            <div className="item-card-list">
              {notifications.map((item) => (
                <article key={item.id} className={`item-card ${item.readAt ? '' : 'item-card-unread'}`}>
                  <div className="item-card-head">
                    <div>
                      <span className="eyebrow">{notificationKindLabel(item.kind)}</span>
                      <strong>{item.title}</strong>
                    </div>
                    <StatusPill status={item.readAt ? 'read' : 'unread'} />
                  </div>
                  <p>{item.body}</p>
                  <div className="item-card-foot">
                    <span>
                      {notificationChannelLabel(item.channel)} · {formatDateTime(item.sentAt ?? item.createdAt)}
                    </span>
                    {!item.readAt && (
                      <button className="link-button" onClick={() => void handleRead(item.id)}>
                        Đánh dấu đã đọc
                      </button>
                    )}
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      )}

      {!loading && !error && tab === 'settings' && prefs && (
        <div className="two-col-grid">
          <form className="panel-card" onSubmit={handleSavePrefs}>
            <span className="eyebrow">KÊNH NHẬN</span>
            <h2>Tuỳ chọn kênh thông báo</h2>
            <div className="checkbox-stack">
              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={prefs.inAppEnabled}
                  onChange={(e) => setPrefs({ ...prefs, inAppEnabled: e.target.checked })}
                />
                <span>Trong ứng dụng (In-app)</span>
              </label>
              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={prefs.pushEnabled}
                  onChange={(e) => setPrefs({ ...prefs, pushEnabled: e.target.checked })}
                />
                <span>Thông báo đẩy (cần đăng ký thiết bị)</span>
              </label>
              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={prefs.emailEnabled}
                  onChange={(e) => setPrefs({ ...prefs, emailEnabled: e.target.checked })}
                />
                <span>Email</span>
              </label>
              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={prefs.smsEnabled}
                  onChange={(e) => setPrefs({ ...prefs, smsEnabled: e.target.checked })}
                />
                <span>Tin nhắn SMS</span>
              </label>
            </div>
            <div className="drawer-actions">
              <button type="submit" className="button primary" disabled={saving}>
                {saving ? 'Đang lưu...' : 'Lưu cài đặt'}
              </button>
            </div>
          </form>

          <form className="panel-card" onSubmit={handleRegisterDevice}>
            <span className="eyebrow">THIẾT BỊ</span>
            <h2>Đăng ký thiết bị nhận thông báo</h2>
            <div className="metric-form inline-form">
              <label>
                Nền tảng
                <select value={platform} onChange={(e) => setPlatform(e.target.value)}>
                  <option value="web">Trình duyệt Web</option>
                  <option value="android">Android</option>
                  <option value="ios">iOS</option>
                </select>
              </label>
              <label>
                Mã thiết bị (Push token)
                <input
                  required
                  value={token}
                  onChange={(e) => setToken(e.target.value)}
                  placeholder="Nhập mã thông báo đẩy của thiết bị"
                />
              </label>
              <button type="submit" className="button primary" disabled={saving}>
                Đăng ký thiết bị
              </button>
            </div>

            {devices.length > 0 && (
              <div className="item-card-list" style={{ marginTop: 16 }}>
                {devices.map((dev) => (
                  <article key={dev.id} className="item-card">
                    <div className="item-card-head">
                      <strong>Thiết bị #{dev.id} ({dev.platform})</strong>
                      <button type="button" className="link-button danger-link" onClick={() => void handleRevokeDevice(dev.id)}>
                        Gỡ thiết bị
                      </button>
                    </div>
                    <p className="muted-line">Đăng ký lúc: {formatDateTime(dev.createdAt)}</p>
                  </article>
                ))}
              </div>
            )}
          </form>
        </div>
      )}
    </div>
  )
}
