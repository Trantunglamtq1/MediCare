import type { ReactNode } from 'react'
import { statusLabel, statusTone } from '../format'

export function StatusPill({ status, label }: { status?: string | null; label?: string }) {
  const tone = statusTone(status)
  return <span className={`status-pill status-${tone}`}>{label ?? statusLabel(status)}</span>
}

export function PageHeader({
  eyebrow,
  title,
  description,
  actions,
}: {
  eyebrow: string
  title: string
  description?: string
  actions?: ReactNode
}) {
  return (
    <div className="page-heading">
      <div>
        <span className="eyebrow">{eyebrow}</span>
        <h1>{title}</h1>
        {description && <p className="lead">{description}</p>}
      </div>
      {actions && <div className="workspace-actions">{actions}</div>}
    </div>
  )
}

export function LoadingCard({ text = 'Đang tải dữ liệu...' }: { text?: string }) {
  return (
    <div className="state-card">
      <div className="spinner" />
      <span>{text}</span>
    </div>
  )
}

export function ErrorCard({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="state-card error-state">
      <strong>Không thể tải dữ liệu</strong>
      <span>{message}</span>
      {onRetry && (
        <button className="button secondary" onClick={onRetry}>
          Thử lại
        </button>
      )}
    </div>
  )
}

export function EmptyCard({ title, description, action }: { title: string; description: string; action?: ReactNode }) {
  return (
    <div className="state-card">
      <strong>{title}</strong>
      <span>{description}</span>
      {action}
    </div>
  )
}

export function Toast({ message, onClose }: { message: string; onClose: () => void }) {
  if (!message) return null
  return (
    <div className="action-toast" role="status">
      <span>{message}</span>
      <button type="button" onClick={onClose} aria-label="Đóng thông báo">
        ×
      </button>
    </div>
  )
}

export function Drawer({
  title,
  eyebrow,
  onClose,
  children,
}: {
  title: string
  eyebrow?: string
  onClose: () => void
  children: ReactNode
}) {
  return (
    <div
      className="drawer-backdrop"
      role="presentation"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose()
      }}
    >
      <aside className="drawer" aria-label={title}>
        <div className="drawer-body">
          <div className="drawer-heading">
            <div>
              {eyebrow && <span className="eyebrow">{eyebrow}</span>}
              <h2>{title}</h2>
            </div>
            <button type="button" className="icon-button" onClick={onClose} aria-label="Đóng">
              ×
            </button>
          </div>
          {children}
        </div>
      </aside>
    </div>
  )
}

export function Tabs<T extends string>({
  items,
  active,
  onChange,
}: {
  items: { id: T; label: string; count?: number }[]
  active: T
  onChange: (id: T) => void
}) {
  return (
    <div className="tab-strip" role="tablist">
      {items.map((item) => (
        <button
          key={item.id}
          type="button"
          role="tab"
          aria-selected={active === item.id}
          className={`tab-button ${active === item.id ? 'active' : ''}`}
          onClick={() => onChange(item.id)}
        >
          {item.label}
          {item.count !== undefined && <span className="tab-count">{item.count}</span>}
        </button>
      ))}
    </div>
  )
}

export function DetailGrid({ items }: { items: { label: string; value?: string | number | null }[] }) {
  return (
    <dl className="detail-grid">
      {items.map((item) => (
        <div key={item.label} className="detail-item">
          <dt>{item.label}</dt>
          <dd>{item.value !== undefined && item.value !== null && String(item.value).trim() !== '' ? String(item.value) : '—'}</dd>
        </div>
      ))}
    </dl>
  )
}
