import { useEffect, useState } from 'react'
import QRCode from 'qrcode'
import {
  cancelPatientDeposit,
  confirmPatientDepositSandbox,
  getPatientDeposit,
  type DepositOrder,
} from '../api/deposits'
import { depositStatusLabel, formatDateTime, formatVnd } from '../format'
import { DetailGrid, StatusPill } from './UiPrimitives'

export function DepositQrCard({
  deposit,
  allowPatientActions = true,
  onUpdated,
  onCreateNew,
}: {
  deposit: DepositOrder
  allowPatientActions?: boolean
  onUpdated?: (next: DepositOrder) => void
  onCreateNew?: () => void
}) {
  const [qrUrl, setQrUrl] = useState('')
  const [nowSec, setNowSec] = useState(() => Math.floor(Date.now() / 1000))
  const [busy, setBusy] = useState(false)
  const [copiedField, setCopiedField] = useState<'content' | 'account' | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    void QRCode.toDataURL(deposit.qrPayload, {
      width: 240,
      margin: 2,
      color: { dark: '#14362e', light: '#ffffff' },
    }).then((url) => {
      if (active) setQrUrl(url)
    })
    return () => {
      active = false
    }
  }, [deposit.qrPayload])

  useEffect(() => {
    if (deposit.status !== 'pending') return
    let active = true
    let syncedExpiry = false
    let ticks = 0
    const tick = () => {
      const now = Math.floor(Date.now() / 1000)
      setNowSec(now)
      if (now >= deposit.expiresAt && !syncedExpiry) {
        syncedExpiry = true
        window.clearInterval(timer)
        if (allowPatientActions) {
          void getPatientDeposit(deposit.id)
            .then((refreshed) => {
              if (active) onUpdated?.(refreshed)
            })
            .catch(() => {
              // Keep local expired state if network refresh fails.
            })
        }
        return
      }
      if (allowPatientActions && ticks > 0 && ticks % 5 === 0) {
        void getPatientDeposit(deposit.id)
          .then((refreshed) => {
            if (active && (refreshed.status !== deposit.status || refreshed.version !== deposit.version)) {
              onUpdated?.(refreshed)
            }
          })
          .catch(() => {
            // Silent poll retry on transient errors.
          })
      }
      ticks += 1
    }
    const timer = window.setInterval(tick, 1000)
    tick()
    return () => {
      active = false
      window.clearInterval(timer)
    }
  }, [deposit.id, deposit.status, deposit.version, deposit.expiresAt, allowPatientActions])

  const remaining = Math.max(0, deposit.expiresAt - nowSec)
  const mins = String(Math.floor(remaining / 60)).padStart(2, '0')
  const secs = String(remaining % 60).padStart(2, '0')
  const isPendingActive = deposit.status === 'pending' && remaining > 0
  const isExpired = deposit.status === 'expired' || (deposit.status === 'pending' && remaining <= 0)
  const effectiveStatus = isExpired ? 'expired' : deposit.status

  async function copyText(text: string, field: 'content' | 'account') {
    await navigator.clipboard.writeText(text)
    setCopiedField(field)
    window.setTimeout(() => setCopiedField((prev) => (prev === field ? null : prev)), 2000)
  }

  function downloadQrImage() {
    if (!qrUrl) return
    const link = document.createElement('a')
    link.href = qrUrl
    link.download = `VietQR-${deposit.code}.png`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
  }

  async function handleSandboxConfirm() {
    setBusy(true)
    setError('')
    try {
      const updated = await confirmPatientDepositSandbox(deposit.id, deposit.version)
      onUpdated?.(updated)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể xác nhận thanh toán.')
    } finally {
      setBusy(false)
    }
  }

  async function handleCancel() {
    if (!window.confirm('Huỷ yêu cầu đặt cọc QR này?')) return
    setBusy(true)
    setError('')
    try {
      const updated = await cancelPatientDeposit(deposit.id, deposit.version)
      onUpdated?.(updated)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể huỷ yêu cầu đặt cọc.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="qr-payment-box">
      <div className="qr-payment-header">
        <div>
          <span className="eyebrow">VIETQR · {deposit.code}</span>
          <strong>{formatVnd(deposit.amountMinor)}</strong>
        </div>
        <StatusPill status={effectiveStatus} label={depositStatusLabel(effectiveStatus)} />
      </div>

      {error && <div className="form-error">{error}</div>}

      {isPendingActive && (
        <div className="qr-canvas-wrap">
          {qrUrl ? <img src={qrUrl} alt={`Mã VietQR ${deposit.code}`} className="qr-image" /> : <div className="spinner" />}
          <span className="qr-countdown">{`Hết hạn sau ${mins}:${secs}`}</span>
          <small>Mở ứng dụng ngân hàng bất kỳ để quét mã VietQR hoặc chuyển khoản theo thông tin bên dưới.</small>
        </div>
      )}

      {isExpired && (
        <div className="form-error">
          <strong>Mã QR đặt cọc đã hết hạn.</strong> Vui lòng tạo mã VietQR mới để tiếp tục đặt cọc cho lịch hẹn này.
        </div>
      )}

      {deposit.status === 'paid' && (
        <div className="qr-paid-banner">
          <strong>Đã xác nhận thanh toán đặt cọc</strong>
          <span>Mã giao dịch: {deposit.providerReference || '—'} · {formatDateTime(deposit.paidAt)}</span>
        </div>
      )}

      <DetailGrid
        items={[
          { label: 'Ngân hàng thụ hưởng', value: `${deposit.bankName} (BIN ${deposit.bankBin})` },
          { label: 'Số tài khoản', value: deposit.accountNumber },
          { label: 'Chủ tài khoản', value: deposit.accountHolder },
          { label: 'Số tiền', value: formatVnd(deposit.amountMinor) },
          { label: 'Nội dung chuyển khoản', value: deposit.transferContent },
          { label: 'Mã lịch hẹn', value: deposit.appointmentCode },
          ...(deposit.refundReason ? [{ label: 'Lý do hoàn cọc', value: deposit.refundReason }] : []),
        ]}
      />

      <div className="qr-actions">
        {isPendingActive && qrUrl && (
          <button type="button" className="button secondary" onClick={downloadQrImage}>
            Tải ảnh QR (.png)
          </button>
        )}
        <button type="button" className="button secondary" onClick={() => void copyText(deposit.accountNumber, 'account')}>
          {copiedField === 'account' ? '✓ Đã sao chép STK' : 'Sao chép STK'}
        </button>
        <button type="button" className="button secondary" onClick={() => void copyText(deposit.transferContent, 'content')}>
          {copiedField === 'content' ? '✓ Đã sao chép nội dung CK' : 'Sao chép nội dung CK'}
        </button>
        {allowPatientActions && isPendingActive && (
          <>
            <button type="button" className="button primary" disabled={busy} onClick={() => void handleSandboxConfirm()}>
              {busy ? 'Đang xác nhận...' : 'Xác nhận đã chuyển khoản (Sandbox)'}
            </button>
            <button type="button" className="button secondary danger-link" disabled={busy} onClick={() => void handleCancel()}>
              Huỷ yêu cầu cọc
            </button>
          </>
        )}
        {allowPatientActions && (isExpired || deposit.status === 'cancelled') && onCreateNew && (
          <button type="button" className="button primary" onClick={onCreateNew}>
            Tạo mã VietQR mới
          </button>
        )}
      </div>
    </div>
  )
}
