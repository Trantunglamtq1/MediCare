import { useState } from 'react'
import type { FeatureDefinition } from './catalog'

function Stats({ stats }: Pick<FeatureDefinition, 'stats'>) {
  if (!stats?.length) return null
  return <div className="metric-summary compact-summary">{stats.map((stat) => <article className={`summary-card accent-${stat.tone}`} key={stat.label}><div className="summary-icon">✦</div><div><span>{stat.label}</span><strong>{stat.value}</strong><small>Đồng bộ từ backend</small></div></article>)}</div>
}

export default function FeatureWorkspacePage({ feature }: { feature: FeatureDefinition }) {
  const [message, setMessage] = useState('')
  const [search, setSearch] = useState('')
  const visibleRows = feature.rows?.filter((row) => Object.values(row).join(' ').toLowerCase().includes(search.toLowerCase()))
  const available = feature.status === 'available'
  const action = () => setMessage(available ? 'Đã mở biểu mẫu thao tác. Bước tiếp theo sẽ nối mutation API.' : 'Màn hình đã sẵn sàng; đang chờ backend contract hoàn tất.')

  return <div className="page-content workspace-page">
    <div className="page-heading"><div><span className="eyebrow">{feature.eyebrow}</span><h1>{feature.title}</h1><p className="lead">{feature.description}</p></div>{feature.primaryAction && <button className="button primary" onClick={action}><span className="button-plus">+</span>{feature.primaryAction}</button>}</div>
    <div className={`feature-status ${available ? 'is-available' : 'is-planned'}`}><span>{available ? '●' : '○'}</span><div><strong>{available ? 'API đã sẵn sàng' : 'UI đã thiết kế, chờ API'}</strong><small>{feature.api}</small></div></div>
    {feature.helper && <div className="demo-banner"><span>✦</span><div><strong>Phạm vi đang chờ</strong><p>{feature.helper}</p></div></div>}
    {message && <div className="action-toast" role="status">{message}<button onClick={() => setMessage('')} aria-label="Đóng thông báo">×</button></div>}
    <Stats stats={feature.stats} />
    {feature.id === 'doctor-search' && <div className="doctor-results"><div className="search-bar"><span>⌕</span><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Tìm theo tên, chuyên khoa hoặc cơ sở" /><button className="button secondary" onClick={action}>Tìm kiếm</button></div>{['BS. Trần Minh Anh', 'BS. Nguyễn Hoàng Nam', 'BS. Lê Thu Hà'].map((doctor, index) => <article className="doctor-card" key={doctor}><div className="doctor-avatar">{index === 0 ? 'TA' : index === 1 ? 'NN' : 'LH'}</div><div><h3>{doctor}</h3><p>{['Tim mạch', 'Nội tổng quát', 'Da liễu'][index]} · Cơ sở trung tâm</p><span className="rating">★★★★★ <small>4.{8 - index}/5</small></span></div><button className="button secondary" onClick={action}>Xem lịch</button></article>)}</div>}
    {feature.id === 'booking' && <div className="booking-panel"><div className="booking-step active"><span>1</span><div><strong>Chọn bác sĩ</strong><p>BS. Trần Minh Anh · Tim mạch</p></div></div><div className="booking-step active"><span>2</span><div><strong>Chọn ngày</strong><div className="date-pills"><button className="date-pill selected">12<br /><small>Thg 12</small></button><button className="date-pill">13<br /><small>Thg 12</small></button><button className="date-pill">14<br /><small>Thg 12</small></button></div></div></div><div className="booking-step"><span>3</span><div><strong>Khung giờ còn trống</strong><div className="slot-grid">{['09:00', '09:30', '10:00', '14:00', '14:30', '15:00'].map((slot) => <button key={slot} className={slot === '09:30' ? 'slot selected' : 'slot'}>{slot}</button>)}</div></div></div><button className="button primary" onClick={action}>Xác nhận đặt lịch</button></div>}
    {feature.columns && <section className="records-section workspace-records"><div className="section-heading"><div><span className="eyebrow">DANH SÁCH</span><h2>{feature.title}</h2></div><div className="list-tools"><div className="table-search"><span>⌕</span><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Tìm kiếm" /></div><button className="button secondary" onClick={action}>Bộ lọc</button></div></div><div className="table-wrap"><table><thead><tr>{feature.columns.map((column) => <th key={column.key}>{column.label}</th>)}<th><span className="sr-only">Thao tác</span></th></tr></thead><tbody>{visibleRows?.map((row, index) => <tr key={`${feature.id}-${index}`}>{feature.columns?.map((column) => <td key={column.key}>{column.key === 'status' ? <span className={`status-pill status-${row[column.key].includes('Đã') || row[column.key].includes('Hoạt') || row[column.key].includes('bật') ? 'good' : 'pending'}`}>{row[column.key]}</span> : row[column.key]}</td>)}<td><button className="link-button" onClick={action}>Xem chi tiết</button></td></tr>)}</tbody></table></div></section>}
    {!feature.columns && !['doctor-search', 'booking'].includes(feature.id) && <div className="state-card"><strong>Workspace đã sẵn sàng</strong><span>Component và trạng thái API của feature đã được tạo.</span><button className="button primary" onClick={action}>{feature.primaryAction ?? 'Mở màn hình'}</button></div>}
  </div>
}
