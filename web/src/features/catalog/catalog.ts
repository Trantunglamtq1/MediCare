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
  stats?: { label: string; value: string; tone: 'teal' | 'lilac' | 'peach' }[]
  columns?: { key: string; label: string }[]
  rows?: TableRow[]
  primaryAction?: string
  helper?: string
}

export const roleLabels: Record<ClientRole, string> = {
  patient: 'Bệnh nhân',
  doctor: 'Bác sĩ',
  admin: 'Quản trị',
}

export const roleNavigation: Record<ClientRole, { to: string; label: string; icon: string }[]> = {
  patient: [
    { to: '/', label: 'Tổng quan', icon: '⌂' },
    { to: '/doctor-search', label: 'Tìm bác sĩ', icon: '⌕' },
    { to: '/booking', label: 'Đặt lịch khám', icon: '+' },
    { to: '/appointments', label: 'Lịch hẹn', icon: '◷' },
    { to: '/visits', label: 'Lịch sử khám', icon: '▣' },
    { to: '/results', label: 'Kết quả & đơn thuốc', icon: '◫' },
    { to: '/reminders', label: 'Nhắc lịch', icon: '◌' },
    { to: '/medication-reminders', label: 'Nhắc uống thuốc', icon: '♥' },
    { to: '/health-metrics', label: 'Chỉ số sức khỏe', icon: '⌁' },
  ],
  doctor: [
    { to: '/', label: 'Tổng quan', icon: '⌂' },
    { to: '/doctor-schedule', label: 'Lịch làm việc', icon: '▦' },
    { to: '/doctor-appointments', label: 'Lịch hẹn', icon: '◷' },
    { to: '/medical-records', label: 'Bệnh án', icon: '▣' },
    { to: '/prescriptions', label: 'Đơn thuốc', icon: '◫' },
    { to: '/followups', label: 'Tái khám', icon: '↻' },
    { to: '/notifications', label: 'Thông báo', icon: '♢' },
  ],
  admin: [
    { to: '/', label: 'Tổng quan', icon: '⌂' },
    { to: '/specialties', label: 'Chuyên khoa', icon: '✦' },
    { to: '/doctors', label: 'Bác sĩ', icon: '♧' },
    { to: '/patients', label: 'Bệnh nhân', icon: '◎' },
    { to: '/notifications', label: 'Thông báo', icon: '♢' },
  ],
}

const rows = {
  specialties: [
    { name: 'Tim mạch', code: 'CARDIO', status: 'Đang hoạt động', updated: '08.12.2026' },
    { name: 'Nội tổng quát', code: 'GENERAL', status: 'Đang hoạt động', updated: '07.12.2026' },
    { name: 'Da liễu', code: 'DERMA', status: 'Đang hoạt động', updated: '06.12.2026' },
  ],
  doctors: [
    { name: 'BS. Trần Minh Anh', specialty: 'Tim mạch', clinic: 'Cơ sở trung tâm', status: 'Đang hoạt động' },
    { name: 'BS. Nguyễn Hoàng Nam', specialty: 'Nội tổng quát', clinic: 'Cơ sở phía Tây', status: 'Đang hoạt động' },
    { name: 'BS. Lê Thu Hà', specialty: 'Da liễu', clinic: 'Cơ sở trung tâm', status: 'Tạm khóa' },
  ],
  patients: [
    { name: 'Linh Nguyễn', email: 'linh.nguyen@example.com', lastVisit: '08.12.2026', status: 'Đang hoạt động' },
    { name: 'Minh Phạm', email: 'minh.pham@example.com', lastVisit: '06.12.2026', status: 'Đang hoạt động' },
    { name: 'Hương Trần', email: 'huong.tran@example.com', lastVisit: '01.12.2026', status: 'Đang hoạt động' },
  ],
  visits: [
    { date: '08.12.2026', doctor: 'BS. Trần Minh Anh', clinic: 'Cơ sở trung tâm', status: 'Đã hoàn tất' },
    { date: '21.11.2026', doctor: 'BS. Nguyễn Hoàng Nam', clinic: 'Cơ sở phía Tây', status: 'Đã hoàn tất' },
    { date: '04.10.2026', doctor: 'BS. Lê Thu Hà', clinic: 'Cơ sở trung tâm', status: 'Đã hoàn tất' },
  ],
  appointments: [
    { date: '12.12.2026 · 09:30', doctor: 'BS. Trần Minh Anh', type: 'Khám định kỳ', status: 'Đã xác nhận' },
    { date: '18.12.2026 · 14:00', doctor: 'BS. Nguyễn Hoàng Nam', type: 'Tái khám', status: 'Chờ xác nhận' },
  ],
  records: [
    { date: '08.12.2026', title: 'Khám tim mạch định kỳ', doctor: 'BS. Trần Minh Anh', status: 'Đã công bố' },
    { date: '21.11.2026', title: 'Khám nội tổng quát', doctor: 'BS. Nguyễn Hoàng Nam', status: 'Đã công bố' },
  ],
  prescriptions: [
    { date: '08.12.2026', title: 'Đơn thuốc #RX-20261208', doctor: 'BS. Trần Minh Anh', status: 'Đang dùng' },
    { date: '21.11.2026', title: 'Đơn thuốc #RX-20261121', doctor: 'BS. Nguyễn Hoàng Nam', status: 'Đã hoàn tất' },
  ],
  reminders: [
    { time: '09:00 · 12.12.2026', title: 'Khám tim mạch', detail: 'BS. Trần Minh Anh', status: 'Sắp tới' },
    { time: '20:00 mỗi ngày', title: 'Uống Vitamin D3', detail: 'Theo kế hoạch của bạn', status: 'Đang bật' },
  ],
}

export const featureDefinitions: Record<string, FeatureDefinition> = {
  profile: { id: 'profile', role: 'patient', eyebrow: 'HỒ SƠ CÁ NHÂN', title: 'Hồ sơ của tôi', description: 'Quản lý thông tin cá nhân dùng trong các cuộc hẹn và hồ sơ sức khỏe.', api: '/api/v1/me/profile', status: 'available', primaryAction: 'Chỉnh sửa hồ sơ', stats: [{ label: 'Trạng thái hồ sơ', value: 'Đầy đủ', tone: 'teal' }, { label: 'Bảo mật', value: 'Tốt', tone: 'lilac' }], helper: 'Thông tin cá nhân chỉ thuộc về tài khoản đang đăng nhập.' },
  specialties: { id: 'specialties', role: 'admin', eyebrow: 'QUẢN TRỊ HỆ THỐNG', title: 'Chuyên khoa', description: 'Quản lý danh mục chuyên khoa đang phục vụ bệnh nhân.', api: '/api/v1/admin/specialties', status: 'available', primaryAction: 'Thêm chuyên khoa', stats: [{ label: 'Tổng chuyên khoa', value: '12', tone: 'teal' }, { label: 'Đang hoạt động', value: '11', tone: 'lilac' }], columns: [{ key: 'name', label: 'Tên chuyên khoa' }, { key: 'code', label: 'Mã' }, { key: 'status', label: 'Trạng thái' }, { key: 'updated', label: 'Cập nhật' }], rows: rows.specialties },
  doctors: { id: 'doctors', role: 'admin', eyebrow: 'QUẢN TRỊ HỆ THỐNG', title: 'Đội ngũ bác sĩ', description: 'Tạo, cập nhật và kiểm soát trạng thái tài khoản bác sĩ.', api: '/api/v1/admin/doctors', status: 'available', primaryAction: 'Thêm bác sĩ', stats: [{ label: 'Bác sĩ đang hoạt động', value: '36', tone: 'teal' }, { label: 'Chuyên khoa', value: '12', tone: 'lilac' }], columns: [{ key: 'name', label: 'Bác sĩ' }, { key: 'specialty', label: 'Chuyên khoa' }, { key: 'clinic', label: 'Cơ sở' }, { key: 'status', label: 'Trạng thái' }], rows: rows.doctors },
  patients: { id: 'patients', role: 'admin', eyebrow: 'QUẢN TRỊ HỆ THỐNG', title: 'Tài khoản bệnh nhân', description: 'Tìm kiếm, xem và quản lý trạng thái tài khoản bệnh nhân.', api: '/api/v1/admin/patients', status: 'available', primaryAction: 'Tìm bệnh nhân', stats: [{ label: 'Tổng bệnh nhân', value: '2,481', tone: 'teal' }, { label: 'Đăng ký tháng này', value: '128', tone: 'peach' }], columns: [{ key: 'name', label: 'Bệnh nhân' }, { key: 'email', label: 'Email' }, { key: 'lastVisit', label: 'Lần khám gần nhất' }, { key: 'status', label: 'Trạng thái' }], rows: rows.patients },
  'doctor-search': { id: 'doctor-search', role: 'patient', eyebrow: 'TÌM KIẾM CHĂM SÓC', title: 'Tìm bác sĩ', description: 'Tìm theo chuyên khoa, tên bác sĩ hoặc cơ sở phù hợp.', api: '/api/v1/doctors', status: 'planned', primaryAction: 'Đặt lịch với bác sĩ', helper: 'F06 đang chờ backend hoàn tất.' },
  booking: { id: 'booking', role: 'patient', eyebrow: 'ĐẶT LỊCH KHÁM', title: 'Chọn thời gian khám', description: 'Chọn bác sĩ và khung giờ phù hợp với bạn.', api: '/api/v1/me/appointments', status: 'planned', primaryAction: 'Xác nhận đặt lịch', helper: 'F08 đang chờ backend hoàn tất.' },
  appointments: { id: 'appointments', role: 'patient', eyebrow: 'LỊCH HẸN CỦA TÔI', title: 'Lịch hẹn', description: 'Xem, hủy hoặc yêu cầu đổi lịch các cuộc hẹn của bạn.', api: '/api/v1/me/appointments', status: 'planned', primaryAction: 'Đặt lịch mới', columns: [{ key: 'date', label: 'Thời gian' }, { key: 'doctor', label: 'Bác sĩ' }, { key: 'type', label: 'Loại khám' }, { key: 'status', label: 'Trạng thái' }], rows: rows.appointments, helper: 'F10 đang chờ backend hoàn tất.' },
  visits: { id: 'visits', role: 'patient', eyebrow: 'LỊCH SỬ CHĂM SÓC', title: 'Lịch sử khám', description: 'Xem lại những lần khám và thông tin cơ sở, bác sĩ.', api: '/api/v1/me/visits', status: 'available', columns: [{ key: 'date', label: 'Ngày khám' }, { key: 'doctor', label: 'Bác sĩ' }, { key: 'clinic', label: 'Cơ sở' }, { key: 'status', label: 'Trạng thái' }], rows: rows.visits },
  results: { id: 'results', role: 'patient', eyebrow: 'HỒ SƠ SỨC KHỎE', title: 'Kết quả & đơn thuốc', description: 'Đọc bệnh án đã công bố và hướng dẫn dùng thuốc của bác sĩ.', api: '/api/v1/me/medical-records · /api/v1/me/prescriptions', status: 'available', columns: [{ key: 'date', label: 'Ngày' }, { key: 'title', label: 'Nội dung' }, { key: 'doctor', label: 'Bác sĩ' }, { key: 'status', label: 'Trạng thái' }], rows: rows.records },
  reminders: { id: 'reminders', role: 'patient', eyebrow: 'NHẮC LỊCH', title: 'Nhắc lịch khám', description: 'Không bỏ lỡ lịch khám và các mốc tái khám sắp tới.', api: '/api/v1/me/appointment-reminders', status: 'available', primaryAction: 'Thiết lập nhắc lịch', columns: [{ key: 'time', label: 'Thời gian' }, { key: 'title', label: 'Nội dung' }, { key: 'detail', label: 'Chi tiết' }, { key: 'status', label: 'Trạng thái' }], rows: rows.reminders },
  'medication-reminders': { id: 'medication-reminders', role: 'patient', eyebrow: 'QUẢN LÝ THUỐC', title: 'Nhắc uống thuốc', description: 'Theo dõi kế hoạch uống thuốc và ghi nhận từng lần uống.', api: '/api/v1/me/medication-reminders', status: 'available', primaryAction: 'Tạo kế hoạch nhắc', columns: [{ key: 'time', label: 'Thời gian' }, { key: 'title', label: 'Thuốc' }, { key: 'detail', label: 'Hướng dẫn' }, { key: 'status', label: 'Trạng thái' }], rows: rows.reminders },
  'doctor-schedule': { id: 'doctor-schedule', role: 'doctor', eyebrow: 'LỊCH LÀM VIỆC', title: 'Lịch làm việc', description: 'Thiết lập khung giờ và theo dõi lịch làm việc của bạn.', api: '/api/v1/doctor/work-shifts', status: 'planned', primaryAction: 'Thêm khung giờ', helper: 'F07 đang chờ backend hoàn tất.' },
  'doctor-appointments': { id: 'doctor-appointments', role: 'doctor', eyebrow: 'LỊCH KHÁM ĐƯỢC PHÂN CÔNG', title: 'Duyệt lịch hẹn', description: 'Xác nhận hoặc từ chối lịch hẹn theo quyền được phân công.', api: '/api/v1/doctor/appointments', status: 'planned', primaryAction: 'Lọc theo ngày', columns: [{ key: 'date', label: 'Thời gian' }, { key: 'doctor', label: 'Bệnh nhân' }, { key: 'type', label: 'Loại khám' }, { key: 'status', label: 'Trạng thái' }], rows: rows.appointments, helper: 'F09 đang chờ backend hoàn tất.' },
  'medical-records': { id: 'medical-records', role: 'doctor', eyebrow: 'HỒ SƠ LÂM SÀNG', title: 'Bệnh án', description: 'Lập, chỉnh sửa và hoàn tất bệnh án trong phạm vi lượt khám.', api: '/api/v1/doctor/medical-records', status: 'planned', primaryAction: 'Tạo bệnh án', columns: [{ key: 'date', label: 'Ngày' }, { key: 'title', label: 'Bệnh nhân' }, { key: 'doctor', label: 'Lượt khám' }, { key: 'status', label: 'Trạng thái' }], rows: rows.records, helper: 'F11 đang chờ backend hoàn tất.' },
  prescriptions: { id: 'prescriptions', role: 'doctor', eyebrow: 'ĐIỀU TRỊ', title: 'Đơn thuốc', description: 'Tạo, xem và cập nhật đơn thuốc theo bệnh án được phân công.', api: '/api/v1/doctor/prescriptions', status: 'available', primaryAction: 'Tạo đơn thuốc', columns: [{ key: 'date', label: 'Ngày' }, { key: 'title', label: 'Đơn thuốc' }, { key: 'doctor', label: 'Bệnh nhân' }, { key: 'status', label: 'Trạng thái' }], rows: rows.prescriptions },
  followups: { id: 'followups', role: 'doctor', eyebrow: 'THEO DÕI ĐIỀU TRỊ', title: 'Chỉ định tái khám', description: 'Tạo và theo dõi các chỉ định tái khám đã được ghi nhận.', api: '/api/v1/doctor/follow-ups', status: 'available', primaryAction: 'Tạo chỉ định', columns: [{ key: 'date', label: 'Ngày dự kiến' }, { key: 'title', label: 'Bệnh nhân' }, { key: 'doctor', label: 'Ghi chú' }, { key: 'status', label: 'Trạng thái' }], rows: rows.reminders },
  notifications: { id: 'notifications', role: 'patient', eyebrow: 'TRUNG TÂM THÔNG BÁO', title: 'Thông báo', description: 'Xem thông báo và đánh dấu những nội dung đã đọc.', api: '/api/v1/me/notifications', status: 'available', columns: [{ key: 'time', label: 'Thời gian' }, { key: 'title', label: 'Nội dung' }, { key: 'detail', label: 'Nguồn' }, { key: 'status', label: 'Trạng thái' }], rows: rows.reminders },
}
