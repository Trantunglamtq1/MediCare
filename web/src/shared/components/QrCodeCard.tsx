import { useEffect, useState } from 'react'
import QRCode from 'qrcode'
import {
  cancelPatientDeposit,
  confirmPatientDepositSandbox,
  type DepositOrder,
} from '../api/deposits'
import { formatDateTime, formatVnd } from '../format'
import { DetailGrid, StatusPill } from './UiPrimitives'

export function DepositQrCard({
  deposit,
  allowPatientActions = true,
  onUpdated,
}: {
  deposit: DepositOrder
  allowPatientActions?: boolean
  onUpdated?: (next: DepositOrder) => void
}) {
  const [qrUrl, setQrUrl] = useState('')
  const [nowSec, setNowSec] = useState(() => Math.floor(Date.now() / 1000))
  const [busy, setBusy] = useState(false)
  const [copied, setCopied] = useState(false)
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
    const timer = window.setInterval(() => setNowSec(Math.floor(Date.now() / 1000)), 1000)
    return () => window.clearInterval(timer)
  }, [deposit.status])

  const remaining = Math.max(0, deposit.expiresAt - nowSec)
  const mins = String(Math.floor(remaining / 60)).padStart(2, '0')
  const secs = String(remaining % 60).padStart(2, '0')

  async function copyContent() {
    await navigator.clipboard.writeText(deposit.transferContent)
    setCopied(true)
    window.setTimeout(() => setCopied(false), 2000)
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
        <StatusPill status={deposit.status} />
      </div>

      {error && <div className="form-error">{error}</div>}

      {deposit.status === 'pending' && (
        <div className="qr-canvas-wrap">
          {qrUrl ? <img src={qrUrl} alt={`Mã VietQR ${deposit.code}`} className="qr-image" /> : <div className="spinner" />}
          <span className={`qr-countdown ${remaining === 0 ? 'expired' : ''}`}>
            {remaining > 0 ? `Hết hạn sau ${mins}:${secs}` : 'Mã QR đã hết hạn'}
          </span>
          <small>Mở ứng dụng ngân hàng bất kỳ để quét mã VietQR hoặc chuyển khoản theo thông tin bên dưới.</small>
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
        <button type="button" className="button secondary" onClick={() => void copyContent()}>
          {copied ? '✓ Đã sao chép nội dung CK' : 'Sao chép nội dung CK'}
        </button>
        {allowPatientActions && deposit.status === 'pending' && remaining > 0 && (
          <>
            <button type="button" className="button primary" disabled={busy} onClick={() => void handleSandboxConfirm()}>
              {busy ? 'Đang xác nhận...' : 'Xác nhận đã chuyển khoản (Sandbox)'}
            </button>
            <button type="button" className="button secondary danger-link" disabled={busy} onClick={() => void handleCancel()}>
              Huỷ yêu cầu cọc
            </button>
          </>
        )}
      </div>
    </div>
  )
}
