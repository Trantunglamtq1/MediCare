import { useEffect, useState, type FormEvent } from 'react'
import {
  confirmAdminDeposit,
  getAdminDepositSettings,
  listAdminDeposits,
  refundAdminDeposit,
  updateAdminDepositSettings,
  type DepositOrder,
  type DepositSettings,
} from '../../shared/api/deposits'
import { depositStatusLabel, formatDateTime, formatVnd } from '../../shared/format'
import { Drawer, EmptyCard, ErrorCard, LoadingCard, PageHeader, StatusPill, Tabs, Toast } from '../../shared/components/UiPrimitives'
import { DepositQrCard } from '../../shared/components/QrCodeCard'

export default function AdminDepositsPage() {
  const [tab, setTab] = useState<'list' | 'settings'>('list')
  const [deposits, setDeposits] = useState<DepositOrder[]>([])
  const [settings, setSettings] = useState<DepositSettings | null>(null)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [toast, setToast] = useState('')
  const [busy, setBusy] = useState(false)
  const [detail, setDetail] = useState<DepositOrder | null>(null)
  const [refundTarget, setRefundTarget] = useState<DepositOrder | null>(null)
  const [refundReason, setRefundReason] = useState('')

  // Settings form state
  const [defaultAmount, setDefaultAmount] = useState('100000')
  const [expiryMinutes, setExpiryMinutes] = useState('15')
  const [bankBin, setBankBin] = useState('970436')
  const [bankName, setBankName] = useState('Vietcombank')
  const [accountNumber, setAccountNumber] = useState('1029384756')
  const [accountHolder, setAccountHolder] = useState('PHONG KHAM MEDICARE')

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [page, cfg] = await Promise.all([
        listAdminDeposits(statusFilter || undefined, search),
        getAdminDepositSettings(),
      ])
      setDeposits(page.items)
      setSettings(cfg)
      setDefaultAmount(String(cfg.defaultAmountMinor))
      setExpiryMinutes(String(cfg.expiryMinutes))
      setBankBin(cfg.bankBin)
      setBankName(cfg.bankName)
      setAccountNumber(cfg.accountNumber)
      setAccountHolder(cfg.accountHolder)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể tải dữ liệu đặt cọc.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [statusFilter, search])

  async function handleConfirm(dep: DepositOrder) {
    const ref = window.prompt(`Nhập mã tham chiếu ngân hàng cho ${dep.code} (để trống sẽ tự sinh):`, '')
    if (ref === null) return
    setBusy(true)
    setError('')
    try {
      await confirmAdminDeposit(dep.id, dep.version, ref.trim() || undefined)
      setToast(`Đã xác nhận đã nhận cọc cho ${dep.code}.`)
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể xác nhận thanh toán.')
    } finally {
      setBusy(false)
    }
  }

  async function handleRefundSubmit(event: FormEvent) {
    event.preventDefault()
    if (!refundTarget) return
    setBusy(true)
    setError('')
    try {
      await refundAdminDeposit(refundTarget.id, refundTarget.version, refundReason.trim())
      setRefundTarget(null)
      setRefundReason('')
      setToast('Đã ghi nhận hoàn cọc thành công.')
      await load()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể hoàn cọc.')
    } finally {
      setBusy(false)
    }
  }

  async function handleSaveSettings(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const updated = await updateAdminDepositSettings({
        defaultAmountMinor: Number(defaultAmount),
        expiryMinutes: Number(expiryMinutes),
        bankBin,
        bankName,
        accountNumber,
        accountHolder,
      })
      setSettings(updated)
      setToast('Đã cập nhật cấu hình đặt cọc & tài khoản VietQR.')
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Không thể lưu cấu hình đặt cọc.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page-content">
      <PageHeader
        eyebrow="QUẢN TRỊ TÀI CHÍNH"
        title="Đặt cọc & Thanh toán QR"
        description="Cấu hình mức cọc mặc định, tài khoản nhận VietQR, xác nhận chuyển khoản và xử lý hoàn cọc."
        actions={
          <button className="button secondary" onClick={() => void load()}>
            Làm mới
          </button>
        }
      />

      <Toast message={toast} onClose={() => setToast('')} />

      <Tabs
        active={tab}
        onChange={setTab}
        items={[
          { id: 'list', label: 'Giao dịch đặt cọc', count: deposits.length },
          { id: 'settings', label: 'Cấu hình mức cọc & VietQR' },
        ]}
      />

      {loading && <LoadingCard text="Đang tải dữ liệu đặt cọc..." />}
      {!loading && error && <ErrorCard message={error} onRetry={() => void load()} />}

      {!loading && !error && tab === 'list' && (
        <>
          <div className="filter-bar">
            <div className="search-bar">
              <span>⌕</span>
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Tìm mã cọc, nội dung CK, mã lịch hoặc tên bệnh nhân..."
              />
            </div>
            <select className="filter-select" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="">Tất cả trạng thái</option>
              <option value="pending">Chờ thanh toán</option>
              <option value="paid">Đã thanh toán</option>
              <option value="expired">Hết hạn</option>
              <option value="refunded">Đã hoàn cọc</option>
              <option value="cancelled">Đã huỷ</option>
            </select>
          </div>

          <section className="records-section">
            {deposits.length === 0 ? (
              <EmptyCard title="Chưa có giao dịch đặt cọc nào" description="Các giao dịch tạo mã VietQR từ bệnh nhân sẽ hiển thị tại đây." />
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Mã cọc</th>
                      <th>Bệnh nhân</th>
                      <th>Lịch hẹn</th>
                      <th>Số tiền</th>
                      <th>Nội dung CK</th>
                      <th>Trạng thái</th>
                      <th>Ngày tạo</th>
                      <th><span className="sr-only">Thao tác</span></th>
                    </tr>
                  </thead>
                  <tbody>
                    {deposits.map((dep) => (
                      <tr key={dep.id}>
                        <td><strong>{dep.code}</strong></td>
                        <td>{dep.patientName}</td>
                        <td>{dep.appointmentCode}</td>
                        <td><strong>{formatVnd(dep.amountMinor)}</strong></td>
                        <td>{dep.transferContent}</td>
                        <td><StatusPill status={dep.status} label={depositStatusLabel(dep.status)} /></td>
                        <td>{formatDateTime(dep.createdAt)}</td>
                        <td>
                          <div className="row-actions">
                            <button className="link-button" onClick={() => setDetail(dep)}>Chi tiết</button>
                            {dep.status === 'pending' && (
                              <button className="link-button" disabled={busy} onClick={() => void handleConfirm(dep)}>
                                Xác nhận đã thu
                              </button>
                            )}
                            {dep.status === 'paid' && (
                              <button
                                className="link-button danger-link"
                                disabled={busy}
                                onClick={() => {
                                  setRefundTarget(dep)
                                  setRefundReason('')
                                }}
                              >
                                Hoàn cọc
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}

      {!loading && !error && tab === 'settings' && settings && (
        <form className="panel-card" onSubmit={handleSaveSettings}>
          <span className="eyebrow">CẤU HÌNH PHÒNG KHÁM</span>
          <h2>Mức tiền cọc mặc định & Tài khoản thụ hưởng VietQR</h2>
          <div className="metric-form inline-form">
            <div className="form-grid">
              <label>
                Mức đặt cọc mặc định (VND)
                <input
                  type="number"
                  min={10000}
                  max={100000000}
                  step={1000}
                  required
                  value={defaultAmount}
                  onChange={(e) => setDefaultAmount(e.target.value)}
                />
              </label>
              <label>
                Thời hạn hiệu lực mã QR (phút)
                <input
                  type="number"
                  min={5}
                  max={1440}
                  required
                  value={expiryMinutes}
                  onChange={(e) => setExpiryMinutes(e.target.value)}
                />
              </label>
              <label>
                Mã BIN ngân hàng (NAPAS)
                <input required value={bankBin} onChange={(e) => setBankBin(e.target.value)} placeholder="VD: 970436 (Vietcombank)" />
              </label>
              <label>
                Tên ngân hàng
                <input required value={bankName} onChange={(e) => setBankName(e.target.value)} placeholder="VD: Vietcombank" />
              </label>
              <label>
                Số tài khoản nhận tiền
                <input required value={accountNumber} onChange={(e) => setAccountNumber(e.target.value)} />
              </label>
              <label>
                Tên chủ tài khoản (không dấu)
                <input required value={accountHolder} onChange={(e) => setAccountHolder(e.target.value)} />
              </label>
            </div>
            <div className="drawer-actions">
              <button type="submit" className="button primary" disabled={busy}>
                {busy ? 'Đang lưu...' : 'Lưu cấu hình đặt cọc'}
              </button>
            </div>
          </div>
        </form>
      )}

      {detail && (
        <Drawer eyebrow="CHI TIẾT GIAO DỊCH" title={detail.code} onClose={() => setDetail(null)}>
          <DepositQrCard deposit={detail} allowPatientActions={false} />
        </Drawer>
      )}

      {refundTarget && (
        <Drawer eyebrow="HOÀN TIỀN ĐẶT CỌC" title={refundTarget.code} onClose={() => setRefundTarget(null)}>
          <form className="metric-form drawer-form" onSubmit={handleRefundSubmit}>
            <p className="lead">
              Hoàn trả <strong>{formatVnd(refundTarget.amountMinor)}</strong> cho bệnh nhân {refundTarget.patientName} (Lịch hẹn {refundTarget.appointmentCode}).
            </p>
            <label>
              Lý do hoàn cọc
              <textarea
                required
                rows={3}
                value={refundReason}
                onChange={(e) => setRefundReason(e.target.value)}
                placeholder="VD: Bệnh nhân huỷ lịch trước 24 giờ theo quy định"
              />
            </label>
            <div className="drawer-actions">
              <button type="button" className="button secondary" onClick={() => setRefundTarget(null)}>Huỷ</button>
              <button type="submit" className="button primary" disabled={busy}>
                {busy ? 'Đang xử lý...' : 'Xác nhận hoàn cọc'}
              </button>
            </div>
          </form>
        </Drawer>
      )}
    </div>
  )
}
