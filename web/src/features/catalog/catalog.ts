export type ClientRole = 'patient' | 'doctor' | 'admin'
export type TableRow = Record<string, string>

export type FeatureDefinition = {
  id: string
  role: ClientRole
  eyebrow: string
  title: string
  description: string
  api: string
  status: 'available' | 'planned'
  columns?: { key: string; label: string }[]
  primaryAction?: string
  helper?: string
}

export const roleLabels: Record<ClientRole, string> = { patient: 'Bệnh nhân', doctor: 'Bác sĩ', admin: 'Quản trị' }

export const roleNavigation: Record<ClientRole, { to: string; label: string; icon: string }[]> = {
  patient: [
    { to: '/', label: 'Tổng quan', icon: '⌂' }, { to: '/doctor-search', label: 'Tìm bác sĩ', icon: '⌕' },
    { to: '/booking', label: 'Đặt lịch khám', icon: '+' }, { to: '/appointments', label: 'Lịch hẹn', icon: '◷' },
    { to: '/visits', label: 'Lịch sử khám', icon: '▣' }, { to: '/results', label: 'Kết quả & đơn thuốc', icon: '◫' },
    { to: '/reminders', label: 'Nhắc lịch', icon: '◌' }, { to: '/medication-reminders', label: 'Nhắc uống thuốc', icon: '♥' },
    { to: '/health-metrics', label: 'Chỉ số sức khỏe', icon: '⌁' }, { to: '/notifications', label: 'Thông báo', icon: '♢' },
  ],
  doctor: [
    { to: '/', label: 'Tổng quan', icon: '⌂' }, { to: '/doctor-schedule', label: 'Lịch làm việc', icon: '▦' },
    { to: '/doctor-appointments', label: 'Lịch hẹn', icon: '◷' }, { to: '/medical-records', label: 'Bệnh án', icon: '▣' },
    { to: '/prescriptions', label: 'Đơn thuốc', icon: '◫' }, { to: '/followups', label: 'Tái khám', icon: '↻' },
  ],
  admin: [
    { to: '/', label: 'Tổng quan', icon: '⌂' }, { to: '/specialties', label: 'Chuyên khoa', icon: '✦' },
    { to: '/doctors', label: 'Bác sĩ', icon: '♧' }, { to: '/patients', label: 'Bệnh nhân', icon: '◎' },
  ],
}

const columns = {
  specialties: [{ key: 'name', label: 'Tên chuyên khoa' }, { key: 'code', label: 'Mã' }, { key: 'status', label: 'Trạng thái' }],
  doctors: [{ key: 'name', label: 'Bác sĩ' }, { key: 'specialty', label: 'Chuyên khoa' }, { key: 'clinic', label: 'Cơ sở' }, { key: 'status', label: 'Trạng thái' }],
  patients: [{ key: 'name', label: 'Bệnh nhân' }, { key: 'email', label: 'Email' }, { key: 'status', label: 'Trạng thái' }],
  appointments: [{ key: 'date', label: 'Thời gian' }, { key: 'doctor', label: 'Bác sĩ' }, { key: 'status', label: 'Trạng thái' }],
  visits: [{ key: 'date', label: 'Ngày khám' }, { key: 'doctor', label: 'Bác sĩ' }, { key: 'clinic', label: 'Cơ sở' }, { key: 'status', label: 'Trạng thái' }],
  records: [{ key: 'date', label: 'Ngày' }, { key: 'title', label: 'Nội dung' }, { key: 'doctor', label: 'Bác sĩ' }, { key: 'status', label: 'Trạng thái' }],
  reminders: [{ key: 'time', label: 'Thời gian' }, { key: 'title', label: 'Nội dung' }, { key: 'detail', label: 'Chi tiết' }, { key: 'status', label: 'Trạng thái' }],
}

export const featureDefinitions: Record<string, FeatureDefinition> = {
  profile: { id: 'profile', role: 'patient', eyebrow: 'HỒ SƠ CÁ NHÂN', title: 'Hồ sơ của tôi', description: 'Quản lý thông tin cá nhân của tài khoản đang đăng nhập.', api: '/api/v1/me/profile', status: 'available', primaryAction: 'Chỉnh sửa hồ sơ' },
  specialties: { id: 'specialties', role: 'admin', eyebrow: 'QUẢN TRỊ HỆ THỐNG', title: 'Chuyên khoa', description: 'Danh mục chuyên khoa từ backend.', api: '/api/v1/admin/specialties', status: 'available', columns: columns.specialties, primaryAction: 'Thêm chuyên khoa' },
  doctors: { id: 'doctors', role: 'admin', eyebrow: 'QUẢN TRỊ HỆ THỐNG', title: 'Đội ngũ bác sĩ', description: 'Danh sách và trạng thái tài khoản bác sĩ.', api: '/api/v1/admin/doctors', status: 'available', columns: columns.doctors, primaryAction: 'Thêm bác sĩ' },
  patients: { id: 'patients', role: 'admin', eyebrow: 'QUẢN TRỊ HỆ THỐNG', title: 'Tài khoản bệnh nhân', description: 'Tìm kiếm và quản lý trạng thái tài khoản bệnh nhân.', api: '/api/v1/admin/patients', status: 'available', columns: columns.patients },
  'doctor-search': { id: 'doctor-search', role: 'patient', eyebrow: 'TÌM KIẾM CHĂM SÓC', title: 'Tìm bác sĩ', description: 'Tìm bác sĩ từ dữ liệu discovery backend.', api: '/api/v1/doctors', status: 'available', primaryAction: 'Làm mới danh sách' },
  booking: { id: 'booking', role: 'patient', eyebrow: 'ĐẶT LỊCH KHÁM', title: 'Lịch khám', description: 'Các lịch hẹn của tài khoản hiện tại; chọn availability để đặt lịch.', api: '/api/v1/me/appointments', status: 'available', columns: columns.appointments },
  appointments: { id: 'appointments', role: 'patient', eyebrow: 'LỊCH HẸN CỦA TÔI', title: 'Lịch hẹn', description: 'Xem lịch hẹn thuộc tài khoản hiện tại.', api: '/api/v1/me/appointments', status: 'available', columns: columns.appointments },
  visits: { id: 'visits', role: 'patient', eyebrow: 'LỊCH SỬ CHĂM SÓC', title: 'Lịch sử khám', description: 'Lịch sử khám do backend trả về.', api: '/api/v1/me/visits', status: 'available', columns: columns.visits },
  results: { id: 'results', role: 'patient', eyebrow: 'HỒ SƠ SỨC KHỎE', title: 'Kết quả & đơn thuốc', description: 'Bệnh án và đơn thuốc được backend công bố.', api: '/api/v1/me/medical-records · /api/v1/me/prescriptions', status: 'available', columns: columns.records },
  reminders: { id: 'reminders', role: 'patient', eyebrow: 'NHẮC LỊCH', title: 'Nhắc lịch khám', description: 'Các nhắc lịch được tạo từ lịch hẹn/tái khám.', api: '/api/v1/me/appointment-reminders', status: 'available', columns: columns.reminders },
  'medication-reminders': { id: 'medication-reminders', role: 'patient', eyebrow: 'QUẢN LÝ THUỐC', title: 'Nhắc uống thuốc', description: 'Kế hoạch uống thuốc của tài khoản hiện tại.', api: '/api/v1/me/medication-reminders', status: 'available', columns: columns.reminders },
  'doctor-schedule': { id: 'doctor-schedule', role: 'doctor', eyebrow: 'LỊCH LÀM VIỆC', title: 'Lịch làm việc', description: 'Lịch làm việc của bác sĩ hiện tại.', api: '/api/v1/doctor/work-shifts', status: 'available', columns: columns.appointments },
  'doctor-appointments': { id: 'doctor-appointments', role: 'doctor', eyebrow: 'LỊCH KHÁM ĐƯỢC PHÂN CÔNG', title: 'Duyệt lịch hẹn', description: 'Lịch hẹn được phân công cho bác sĩ hiện tại.', api: '/api/v1/doctor/appointments', status: 'available', columns: columns.appointments },
  'medical-records': { id: 'medical-records', role: 'doctor', eyebrow: 'HỒ SƠ LÂM SÀNG', title: 'Bệnh án', description: 'Chi tiết bệnh án cần appointment/patient id theo backend.', api: '/api/v1/doctor/medical-records', status: 'planned', helper: 'Backend chưa cung cấp endpoint list bệnh án cho workspace tổng quát.' },
  prescriptions: { id: 'prescriptions', role: 'doctor', eyebrow: 'ĐIỀU TRỊ', title: 'Đơn thuốc', description: 'Đơn thuốc cần medical-record id theo backend.', api: '/api/v1/doctor/prescriptions', status: 'planned', helper: 'Backend hiện cung cấp create/get/update theo medical-record/prescription id.' },
  followups: { id: 'followups', role: 'doctor', eyebrow: 'THEO DÕI ĐIỀU TRỊ', title: 'Chỉ định tái khám', description: 'Các chỉ định tái khám của bác sĩ.', api: '/api/v1/doctor/follow-ups', status: 'available', columns: columns.reminders },
  notifications: { id: 'notifications', role: 'patient', eyebrow: 'TRUNG TÂM THÔNG BÁO', title: 'Thông báo', description: 'Thông báo của tài khoản hiện tại.', api: '/api/v1/me/notifications', status: 'available', columns: columns.reminders },
}
