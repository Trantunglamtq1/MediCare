import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ApiError } from '../../shared/api/http'
import { login, registerPatient } from '../../shared/api/auth'

export default function AuthPage() {
  const navigate = useNavigate()
  const [register, setRegister] = useState(false)
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  async function submit(event: React.FormEvent) {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      if (register) await registerPatient(email, fullName, password)
      else await login(email, password)
      navigate('/', { replace: true })
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : 'Không thể kết nối đến backend.')
    } finally {
      setSaving(false)
    }
  }

  return <div className="auth-page"><div className="auth-art"><div className="brand auth-brand"><span className="brand-mark">✦</span><span>Medi<span>Care</span></span></div><div className="auth-quote"><span>“</span><h1>Chăm sóc sức khỏe bắt đầu từ việc lắng nghe chính mình.</h1><p>Một không gian riêng tư để bạn theo dõi, hiểu và chủ động hơn mỗi ngày.</p></div><div className="auth-orbit">✦</div></div><div className="auth-form-wrap"><form className="auth-form" onSubmit={submit}><span className="eyebrow">{register ? 'TẠO TÀI KHOẢN' : 'CHÀO MỪNG TRỞ LẠI'}</span><h1>{register ? 'Bắt đầu hành trình' : 'Đăng nhập MediCare'}</h1><p className="lead">{register ? 'Tạo hồ sơ cá nhân để bắt đầu.' : 'Đăng nhập để tiếp tục chăm sóc sức khỏe của bạn.'}</p>{register && <label>Họ và tên<input required value={fullName} onChange={(event) => setFullName(event.target.value)} placeholder="Nguyễn Văn A" /></label>}<label>Email<input required type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@example.com" /></label><label>Mật khẩu<div className="password-field"><input required minLength={12} type={showPassword ? 'text' : 'password'} value={password} onChange={(event) => setPassword(event.target.value)} placeholder="••••••••••••" /><button type="button" className="password-toggle" onClick={() => setShowPassword(!showPassword)} aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'} title={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}>👁</button></div></label>{error && <div className="form-error" role="alert">{error}</div>}<button className="button primary auth-submit" disabled={saving}>{saving ? 'Đang kết nối…' : register ? 'Tạo tài khoản' : 'Đăng nhập'} <span>→</span></button><p className="auth-switch">{register ? 'Đã có tài khoản?' : 'Chưa có tài khoản?'} <button type="button" onClick={() => { setRegister(!register); setError('') }}>{register ? 'Đăng nhập' : 'Đăng ký ngay'}</button></p><small className="auth-demo-note">Kết nối trực tiếp tới backend MediCare · Không lưu mật khẩu trong trình duyệt.</small></form></div></div>
}
