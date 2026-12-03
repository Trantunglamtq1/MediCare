# Checklist chức năng và API MediCare

**Cập nhật**: 2026-12-03. **Phạm vi**: Admin/Bác sĩ trên website và bệnh nhân trên client sử dụng backend chung.
**Yêu cầu mới nhất**: bỏ quản lý hồ sơ người thân; áp dụng Clean Architecture, SOLID và báo rõ design pattern sử dụng.

## 1. Phạm vi đã chốt

- Bỏ chức năng tạo/quản lý hồ sơ người thân, liên kết người thân và đặt lịch hộ trong đợt này.
- Giữ Admin xem/khóa tài khoản bệnh nhân; giữ hồ sơ cá nhân của chính bệnh nhân.
- Giữ bác sĩ quản lý bệnh án, kê đơn, chỉ định tái khám; giữ bệnh nhân xem tiền sử/bệnh án/đơn thuốc.
- Các chức năng trong hai ảnh đều giữ mức ưu tiên cao; thứ tự dưới đây phản ánh phụ thuộc triển khai.
- Đợt hiện tại hoàn thiện backend/API trước. Màn hình web/Android được nối vào các API đã kiểm chứng sau.
- Kho thuốc, hóa đơn/thanh toán và các module khác từng có trong schema không phải API của checklist này; không xóa bảng/dữ liệu hiện hữu vì thay đổi phạm vi.
- Routes dưới đây là hợp đồng dự kiến. Trước mỗi chức năng chốt request/response, quyền, trạng thái, validation và lỗi; thay đổi hợp đồng phải cập nhật cùng checklist/OpenAPI.

## 2. Trạng thái thực tế

- Baseline database: commit `9697064` đã được kiểm thử/push; `develop` đang có baseline này.
- Prototype backend trước đây được giữ local trên `codex/backend-booking`, checkpoint `4949ea4`; chưa được công nhận hoàn thành hoặc push như một feature đã kiểm chứng.
- Prototype gộp nền/xác thực/đặt lịch phải được tách và điều chỉnh Clean Architecture theo F00/F01/F08; không merge/cherry-pick toàn bộ như một chức năng đã xong.
- Hiện **0/20 hạng mục triển khai API hoàn thành**. Có code prototype hoặc có schema không đủ để đánh dấu hoàn thành.
- Tài liệu này là checklist tiến độ/chấp nhận tính năng; không phải checklist chất lượng yêu cầu của một stage Spec Kit.

## 3. Thứ tự và nhánh dự kiến

Chỉ tạo nhánh khi bắt đầu hạng mục; bảng này không có nghĩa đã tạo sẵn tất cả nhánh.

| Hoàn thành | Mã | Chức năng | Vai trò | Nhánh riêng | Phụ thuộc |
| --- | --- | --- | --- | --- | --- |
| [ ] | F00 | Nền tảng backend Java và Flyway | Nền tảng | `codex/feature-00-backend-foundation` | Baseline DB |
| [ ] | F01 | Đăng ký, đăng nhập và phân quyền dùng chung | Admin, bác sĩ, bệnh nhân | `codex/feature-01-identity-access` | F00 |
| [ ] | F02 | Admin quản lý chuyên khoa | Admin | `codex/feature-02-admin-specialties` | F01 |
| [ ] | F03 | Admin quản lý bác sĩ và tài khoản bác sĩ | Admin | `codex/feature-03-admin-doctors` | F01, F02 |
| [ ] | F04 | Admin xem và khóa tài khoản bệnh nhân | Admin | `codex/feature-04-admin-patients` | F01 |
| [ ] | F05 | Bệnh nhân quản lý thông tin cá nhân | Bệnh nhân | `codex/feature-05-patient-profile` | F01 |
| [ ] | F06 | Tìm kiếm bác sĩ và chuyên khoa | Bệnh nhân | `codex/feature-06-doctor-search` | F02, F03 |
| [ ] | F07 | Bác sĩ thiết lập và xem lịch làm việc | Bác sĩ | `codex/feature-07-doctor-schedules` | F03 |
| [ ] | F08 | Bệnh nhân đặt lịch khám | Bệnh nhân | `codex/feature-08-patient-booking` | F01, F06, F07 |
| [ ] | F09 | Bác sĩ xem, xác nhận hoặc từ chối lịch hẹn | Bác sĩ | `codex/feature-09-doctor-appointment-review` | F07, F08 |
| [ ] | F10 | Bệnh nhân quản lý lịch hẹn | Bệnh nhân | `codex/feature-10-patient-appointments` | F08, F09 |
| [ ] | F11 | Bác sĩ xem tiền sử và lập bệnh án | Bác sĩ | `codex/feature-11-doctor-medical-records` | F09 |
| [ ] | F12 | Bác sĩ kê đơn thuốc | Bác sĩ | `codex/feature-12-doctor-prescriptions` | F11 |
| [ ] | F13 | Bác sĩ chỉ định tái khám | Bác sĩ, bệnh nhân | `codex/feature-13-follow-up-orders` | F11 |
| [ ] | F14 | Bệnh nhân xem lịch sử khám | Bệnh nhân | `codex/feature-14-patient-visit-history` | F11 |
| [ ] | F15 | Bệnh nhân xem bệnh án và đơn thuốc | Bệnh nhân | `codex/feature-15-patient-medical-results` | F11, F12 |
| [ ] | F16 | Nền tảng thông báo và thiết bị nhận | Hỗ trợ các chức năng nhắc | `codex/feature-16-notification-foundation` | F01 |
| [ ] | F17 | Nhắc lịch khám và tái khám | Bệnh nhân | `codex/feature-17-appointment-reminders` | F09, F10, F13, F16 |
| [ ] | F18 | Nhắc uống thuốc và ghi nhận lần uống | Bệnh nhân | `codex/feature-18-medication-reminders` | F12, F16 |
| [ ] | F19 | Theo dõi chỉ số sức khỏe | Bệnh nhân | `codex/feature-19-health-metrics` | F01, F05 |

## 4. Checklist chi tiết theo chức năng

Các checkbox API và nghiệm thu chỉ được đánh dấu khi có code đúng phạm vi, kiểm thử đạt và bằng chứng commit đã push.

### F00 — Nền tảng backend Java và Flyway

- [ ] Hoàn thành F00: `codex/feature-00-backend-foundation`.
- **Vai trò**: Nền tảng. **Phụ thuộc**: baseline database.
- **Pattern dự kiến**: Adapter cho SQLite/Flyway và transaction wiring ở infrastructure. Repository port nghiệp vụ chỉ tạo khi use case đầu tiên thực sự cần ở F01; không dựng interface rỗng sẵn.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /actuator/health — kiểm tra ứng dụng; không lộ chi tiết nhạy cảm.

**Nghiệm thu**:

- [ ] Build được bằng Maven Wrapper/JDK đã chọn, cấu hình theo môi trường và chạy được JAR.
- [ ] Dựng ranh giới Clean Architecture, wiring Spring ở ngoài và kiểm tra dependency bằng ArchUnit.
- [ ] SQLite/Flyway tạo database mới và tiếp quản bản legacy hợp lệ có sao lưu; từ chối schema/checksum sai; rollback và khởi động lại an toàn.
- [ ] Migration SQL là nguồn chuẩn; Hibernate validate ánh xạ; không tự update schema; không tự seed bệnh nhân demo vào database làm việc.
- [ ] Không đưa API đăng nhập/đặt lịch vào nhánh nền; chỉ giữ thành phần nền thực sự cần cho các chức năng sau.

### F01 — Đăng ký, đăng nhập và phân quyền dùng chung

- [ ] Hoàn thành F01: `codex/feature-01-identity-access`.
- **Vai trò**: Admin, bác sĩ, bệnh nhân. **Phụ thuộc**: F00.
- **Pattern dự kiến**: Repository và Adapter; có thể dùng Factory để tạo account/session hợp lệ. Việc inject PasswordHasher/TokenProvider là DIP; không tự gọi đó là Strategy nếu chưa có thuật toán thay thế thực tế.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] POST /api/v1/auth/register — bệnh nhân tự đăng ký; không tự chọn vai trò.
- [ ] POST /api/v1/auth/login — đăng nhập cho ba vai trò.
- [ ] POST /api/v1/auth/logout — thu hồi phiên hiện tại.
- [ ] GET /api/v1/auth/me — danh tính, vai trò và trạng thái phiên hiện tại.

**Nghiệm thu**:

- [ ] Bootstrap tài khoản admin đầu tiên theo cấu hình an toàn; không hardcode mật khẩu vào repo.
- [ ] Bác sĩ do admin tạo ở F03; chỉ bệnh nhân được tự đăng ký.
- [ ] Mật khẩu được hash; token chỉ lưu digest; có hết hạn/thu hồi và từ chối tài khoản bị khóa.
- [ ] Kiểm thử thành công/thất bại, email trùng, dữ liệu sai, 401/403, leo thang vai trò và khóa tài khoản; có giới hạn thử đăng nhập phù hợp phạm vi triển khai.
- [ ] Application nhận danh tính qua port/input thuần Java, không đọc trực tiếp SecurityContext trong domain/application.

### F02 — Admin quản lý chuyên khoa

- [ ] Hoàn thành F02: `codex/feature-02-admin-specialties`.
- **Vai trò**: Admin. **Phụ thuộc**: F01.
- **Pattern dự kiến**: Repository và Adapter; use case riêng cho từng thao tác, không thêm generic CRUD service chỉ để dùng chung.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/admin/specialties — danh sách/phân trang.
- [ ] POST /api/v1/admin/specialties — thêm.
- [ ] PATCH /api/v1/admin/specialties/{id} — sửa.
- [ ] DELETE /api/v1/admin/specialties/{id} — xóa mục chưa được tham chiếu.

**Nghiệm thu**:

- [ ] Mã chuyên khoa không trùng; kiểm tra tên/mã và quyền admin.
- [ ] Mục đang được tham chiếu không xóa cứng, trả xung đột; giữ toàn vẹn dữ liệu.
- [ ] Kiểm thử CRUD, phân trang, tham chiếu, truy cập sai vai trò và ghi audit.

### F03 — Admin quản lý bác sĩ và tài khoản bác sĩ

- [ ] Hoàn thành F03: `codex/feature-03-admin-doctors`.
- **Vai trò**: Admin. **Phụ thuộc**: F01, F02.
- **Pattern dự kiến**: Repository/Adapter; Factory tạo bác sĩ/account khi cần gom bất biến; transaction boundary cho thao tác nhiều bảng.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/admin/doctors — danh sách/lọc/phân trang.
- [ ] GET /api/v1/admin/doctors/{id} — chi tiết quản trị.
- [ ] POST /api/v1/admin/doctors — tạo tài khoản, hồ sơ bác sĩ và phân công/chuyên khoa hợp lệ.
- [ ] PATCH /api/v1/admin/doctors/{id} — cập nhật thông tin được phép.
- [ ] PATCH /api/v1/admin/doctors/{id}/status — khóa/mở tài khoản.

**Nghiệm thu**:

- [ ] Không lộ password hash/token; không cấp vai trò admin qua payload bác sĩ.
- [ ] Tạo account/profile/role/phân công trong cùng giao dịch; lỗi ở bước sau phải rollback.
- [ ] Khóa chặn đăng nhập và đặt lịch mới với bác sĩ đó; thu hồi phiên liên quan.
- [ ] Lịch/bệnh án đã có được giữ nguyên để xử lý theo luồng lịch hẹn, không xóa ngầm.

### F04 — Admin xem và khóa tài khoản bệnh nhân

- [ ] Hoàn thành F04: `codex/feature-04-admin-patients`.
- **Vai trò**: Admin. **Phụ thuộc**: F01.
- **Pattern dự kiến**: Repository và Adapter; áp dụng hợp đồng port và transaction, không thêm pattern riêng nếu không có nhu cầu.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/admin/patients — tìm kiếm/phân trang tài khoản bệnh nhân.
- [ ] GET /api/v1/admin/patients/{id} — thông tin tài khoản được phép.
- [ ] PATCH /api/v1/admin/patients/{id}/status — khóa/mở tài khoản.

**Nghiệm thu**:

- [ ] Chức năng này được GIỮ; chỉ hồ sơ người thân bị bỏ.
- [ ] Khóa thu hồi phiên và chặn đăng nhập/đặt lịch mới; không xóa lịch sử khám/bệnh án.
- [ ] Quyền quản trị tài khoản không mặc nhiên cấp quyền đọc nội dung bệnh án.
- [ ] Kiểm thử phạm vi dữ liệu, quyền, trạng thái khóa và audit.

### F05 — Bệnh nhân quản lý thông tin cá nhân

- [ ] Hoàn thành F05: `codex/feature-05-patient-profile`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F01.
- **Pattern dự kiến**: Repository/Adapter; Value Object cho dữ liệu có bất biến khi cần, mapper rõ giữa domain/JPA/DTO.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/me/profile — hồ sơ cá nhân của tài khoản đăng nhập.
- [ ] PATCH /api/v1/me/profile — họ tên, ngày sinh, giới tính, điện thoại/địa chỉ trong phạm vi được chốt.

**Nghiệm thu**:

- [ ] Suy ra chủ sở hữu từ phiên đăng nhập; không cho chọn patientId của người khác.
- [ ] Không cho sửa role, định danh hoặc email đăng nhập qua endpoint profile.
- [ ] Kiểm tra trường dữ liệu, ghi audit thay đổi và từ chối sửa hồ sơ người khác.

### F06 — Tìm kiếm bác sĩ và chuyên khoa

- [ ] Hoàn thành F06: `codex/feature-06-doctor-search`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F02, F03.
- **Pattern dự kiến**: Repository/query port và Adapter; Specification chỉ khi bộ lọc thực sự phức tạp, để trong persistence adapter nếu dùng API của JPA.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/specialties — danh mục được phép tra cứu.
- [ ] GET /api/v1/doctors — tìm theo tên/chuyên khoa/cơ sở, phân trang.
- [ ] GET /api/v1/doctors/{id} — thông tin bác sĩ phục vụ đặt lịch.
- [ ] GET /api/v1/clinics — cơ sở phục vụ bộ lọc/đặt lịch.

**Nghiệm thu**:

- [ ] Chỉ hiển thị bác sĩ/phân công phù hợp, không lộ thông tin đăng nhập hay dữ liệu bệnh nhân.
- [ ] Bộ lọc kết hợp, thứ tự ổn định, giới hạn kích thước trang và xử lý không tìm thấy.
- [ ] Query/filter của application thuần Java; JpaSpecification/Pageable không vượt qua boundary.

### F07 — Bác sĩ thiết lập và xem lịch làm việc

- [ ] Hoàn thành F07: `codex/feature-07-doctor-schedules`.
- **Vai trò**: Bác sĩ. **Phụ thuộc**: F03.
- **Pattern dự kiến**: Repository/Adapter; Value Object TimeRange và Factory khi tạo ca; domain policy cho bất biến khung giờ.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/doctor/work-shifts — lịch làm việc của bác sĩ đăng nhập.
- [ ] POST /api/v1/doctor/work-shifts — tạo khung giờ.
- [ ] PATCH /api/v1/doctor/work-shifts/{id} — sửa khung giờ hợp lệ.
- [ ] DELETE /api/v1/doctor/work-shifts/{id} — bỏ khung chưa có lịch; ca đã được tham chiếu xử lý theo quy tắc an toàn.

**Nghiệm thu**:

- [ ] Chỉ quản lý lịch của chính bác sĩ đó và phân công còn hiệu lực.
- [ ] Không chồng khung giờ của cùng bác sĩ, kể cả khác cơ sở; kiểm tra UTC/múi giờ và khoảng thời gian.
- [ ] Không làm mất/đổi ngầm lịch bệnh nhân khi sửa/xóa ca đã được tham chiếu.
- [ ] Kiểm thử sửa/xóa đồng thời và các ràng buộc database.

### F08 — Bệnh nhân đặt lịch khám

- [ ] Hoàn thành F08: `codex/feature-08-patient-booking`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F01, F06, F07.
- **Pattern dự kiến**: Repository/Adapter, Factory cho Appointment và TimeRange; transaction boundary. Chốt chính sách trạng thái cùng F09, chưa mặc định triển khai GoF State.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/doctors/{id}/availability — khung khả dụng theo khoảng ngày.
- [ ] POST /api/v1/me/appointments — đặt cho chính người đăng nhập, có Idempotency-Key.
- [ ] GET /api/v1/me/appointments/{id} — chi tiết lịch thuộc người đăng nhập.

**Nghiệm thu**:

- [ ] Không có chọn người thân/đặt hộ trong payload; không tin patientId do client gửi.
- [ ] Kiểm tra bác sĩ/ca hoạt động, giờ còn chỗ, xung đột cả bác sĩ lẫn bệnh nhân, và thời gian liền kề.
- [ ] Lịch mới chờ bác sĩ xác nhận; trạng thái và ràng buộc DB phải đồng nhất.
- [ ] Cùng key/cùng nội dung trả lịch cũ; key khác nội dung trả xung đột; giao dịch bao gồm lịch, dedup và audit.
- [ ] Test tranh chấp hai request và đọc chéo bệnh nhân; lỗi không để lại bản ghi một phần.

### F09 — Bác sĩ xem, xác nhận hoặc từ chối lịch hẹn

- [ ] Hoàn thành F09: `codex/feature-09-doctor-appointment-review`.
- **Vai trò**: Bác sĩ. **Phụ thuộc**: F07, F08.
- **Pattern dự kiến**: Repository/Adapter và domain transition policy; GoF State chỉ khi có đủ hành vi phụ thuộc trạng thái để cần tách lớp, phải thông báo trước.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/doctor/appointments — lịch khám của bác sĩ theo ngày/trạng thái.
- [ ] GET /api/v1/doctor/appointments/{id} — chi tiết lịch được phân công.
- [ ] POST /api/v1/doctor/appointments/{id}/confirm — xác nhận.
- [ ] POST /api/v1/doctor/appointments/{id}/reject — từ chối và ghi lý do.

**Nghiệm thu**:

- [ ] Bác sĩ chỉ quyết định lịch của chính mình; trạng thái chuyển hợp lệ, có chống ghi đè đồng thời.
- [ ] Từ chối phải giải phóng khung giờ và lưu lịch sử/quyết định, không xóa bản ghi.
- [ ] Migration/trigger phải được cập nhật và test nếu thêm trạng thái mới.
- [ ] Sự kiện thay đổi lịch được cung cấp cho nhắc lịch ở F17; chưa gửi thông báo thật trong test.

### F10 — Bệnh nhân quản lý lịch hẹn

- [ ] Hoàn thành F10: `codex/feature-10-patient-appointments`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F08, F09.
- **Pattern dự kiến**: Repository/Adapter, TimeRange/transition policy; idempotency cho thao tác cần retry. Không nhân đôi các lớp State đã có nếu không cần.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/me/appointments — danh sách/lọc lịch hẹn của mình.
- [ ] POST /api/v1/me/appointments/{id}/cancel — hủy khi còn được phép.
- [ ] PATCH /api/v1/me/appointments/{id}/reschedule — yêu cầu đổi lịch.

**Nghiệm thu**:

- [ ] Tái sử dụng GET chi tiết của F08; không tạo endpoint quyền sở hữu mơ hồ.
- [ ] Chốt thời hạn hủy/đổi và trạng thái được phép trước khi code chức năng này.
- [ ] Đổi giờ phải kiểm tra lại khả dụng và quy trình xác nhận; nếu xung đột giữ nguyên lịch cũ.
- [ ] Test ownership, đồng thời, lịch đã hoàn thành/từ chối/hủy và cập nhật ý định nhắc lịch.

### F11 — Bác sĩ xem tiền sử và lập bệnh án

- [ ] Hoàn thành F11: `codex/feature-11-doctor-medical-records`.
- **Vai trò**: Bác sĩ. **Phụ thuộc**: F09.
- **Pattern dự kiến**: Repository/Adapter; aggregate/factory cho lượt khám; policy trạng thái khi chốt hồ sơ, không thêm chữ ký điện tử ngoài phạm vi.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/doctor/patients/{id}/medical-history — tiền sử khi bác sĩ có quyền khám bệnh nhân đó.
- [ ] GET /api/v1/doctor/appointments/{id}/medical-record — bệnh án theo lượt được phân công.
- [ ] POST /api/v1/doctor/appointments/{id}/medical-record — lập bệnh án.
- [ ] PATCH /api/v1/doctor/medical-records/{id} — cập nhật nội dung được phép.
- [ ] POST /api/v1/doctor/medical-records/{id}/complete — hoàn tất lượt theo quy trình được chốt.

**Nghiệm thu**:

- [ ] Giữ chức năng bệnh án theo ảnh; không nhầm với hồ sơ người thân bị loại.
- [ ] Ràng buộc đúng bệnh nhân/lượt/bác sĩ; không cho bác sĩ bất kỳ đọc bệnh án bằng cách đoán ID.
- [ ] Ghi nhận triệu chứng, khám, chẩn đoán và chỉ số theo dữ liệu được đặc tả; không tự tạo gợi ý chẩn đoán.
- [ ] Chốt bản nháp/hoàn tất và cách sửa có lịch sử; không xóa cứng bệnh án tham chiếu.
- [ ] Test dữ liệu nhạy cảm, quyền, phiên bản và toàn vẹn lịch sử.

### F12 — Bác sĩ kê đơn thuốc

- [ ] Hoàn thành F12: `codex/feature-12-doctor-prescriptions`.
- **Vai trò**: Bác sĩ. **Phụ thuộc**: F11.
- **Pattern dự kiến**: Repository/Adapter; Factory cho aggregate Prescription cùng các dòng, domain validation; không dùng Builder nếu constructor/factory đã đủ rõ.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/medications — tra cứu danh mục thuốc theo quyền.
- [ ] POST /api/v1/doctor/medical-records/{id}/prescriptions — tạo đơn và các dòng thuốc.
- [ ] GET /api/v1/doctor/prescriptions/{id} — xem đơn được phép.
- [ ] PATCH /api/v1/doctor/prescriptions/{id} — sửa đơn trong trạng thái cho phép.
- [ ] POST /api/v1/doctor/prescriptions/{id}/cancel — hủy có lý do/lịch sử.

**Nghiệm thu**:

- [ ] Liên kết đúng bệnh nhân/lượt/bác sĩ; chỉ bác sĩ có quyền được kê/sửa.
- [ ] Kiểm tra danh mục, số lượng, đơn vị và hướng dẫn do bác sĩ nhập; không sinh liều hay khuyến nghị điều trị tự động.
- [ ] Tạo/cập nhật nhiều dòng trong cùng transaction; bảo toàn đơn đã sử dụng.
- [ ] Chốt dữ liệu danh mục thuốc đầu vào trước khi triển khai, không dùng thuốc giả lập làm dữ liệu thật.

### F13 — Bác sĩ chỉ định tái khám

- [ ] Hoàn thành F13: `codex/feature-13-follow-up-orders`.
- **Vai trò**: Bác sĩ, bệnh nhân. **Phụ thuộc**: F11.
- **Pattern dự kiến**: Repository/Adapter; Factory cho chỉ định hợp lệ; domain event nếu cần nối lịch nhắc ở bước sau.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] POST /api/v1/doctor/medical-records/{id}/follow-ups — chỉ định ngày/khoảng tái khám và ghi chú.
- [ ] GET /api/v1/doctor/follow-ups — theo dõi chỉ định được phép.
- [ ] GET /api/v1/me/follow-ups — bệnh nhân xem chỉ định của mình.

**Nghiệm thu**:

- [ ] Chỉ định tái khám không tự chiếm khung giờ chưa được bệnh nhân đặt/xác nhận.
- [ ] Nếu đặt lịch từ chỉ định, đi qua quy trình kiểm tra khả dụng của F08.
- [ ] Đúng bệnh nhân/bác sĩ, có audit và dữ liệu đầu vào cho nhắc tái khám ở F17.

### F14 — Bệnh nhân xem lịch sử khám

- [ ] Hoàn thành F14: `codex/feature-14-patient-visit-history`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F11.
- **Pattern dự kiến**: Query port/Repository và Adapter; DTO đọc riêng, không cần đưa ORM entity ra API.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/me/visits — lịch sử lượt khám, lọc/phân trang.
- [ ] GET /api/v1/me/visits/{id} — thông tin lượt, bác sĩ/cơ sở/trạng thái.

**Nghiệm thu**:

- [ ] Chỉ dữ liệu của tài khoản hiện tại, không có chọn người thân.
- [ ] Phân biệt lịch hẹn tương lai và lịch sử lượt khám; giữ thứ tự/phân trang ổn định.
- [ ] Test danh sách rỗng, bộ lọc và đọc chéo bệnh nhân.

### F15 — Bệnh nhân xem bệnh án và đơn thuốc

- [ ] Hoàn thành F15: `codex/feature-15-patient-medical-results`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F11, F12.
- **Pattern dự kiến**: Query ports/Repository và Adapter; mapper/DTO giới hạn trường theo quyền.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET /api/v1/me/medical-records — danh sách bệnh án được công bố cho mình.
- [ ] GET /api/v1/me/medical-records/{id} — nội dung bệnh án được phép xem.
- [ ] GET /api/v1/me/prescriptions — danh sách đơn thuốc của mình.
- [ ] GET /api/v1/me/prescriptions/{id} — đơn và hướng dẫn do bác sĩ nhập.

**Nghiệm thu**:

- [ ] Chỉ đọc dữ liệu của mình; không có API để bệnh nhân sửa chẩn đoán/đơn thuốc của bác sĩ.
- [ ] Chốt thời điểm hiển thị bản nháp/đã hoàn tất cùng đặc tả bệnh án.
- [ ] Không lộ bệnh án của người khác, dữ liệu xác thực hoặc ghi chú nội bộ ngoài quyền.

### F16 — Nền tảng thông báo và thiết bị nhận

- [ ] Hoàn thành F16: `codex/feature-16-notification-foundation`.
- **Vai trò**: Hỗ trợ các chức năng nhắc. **Phụ thuộc**: F01.
- **Pattern dự kiến**: Adapter cho provider; Strategy khi có nhiều kênh; Transactional Outbox hoặc hàng đợi bền vững trong DB khi cần ghi ý định gửi cùng transaction. Không mặc định cần Kafka/RabbitMQ.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET/PATCH /api/v1/me/notification-preferences — thiết lập kênh theo phạm vi hỗ trợ.
- [ ] POST /api/v1/me/devices — đăng ký thiết bị nhận thông báo của mình.
- [ ] DELETE /api/v1/me/devices/{id} — bỏ thiết bị thuộc mình.
- [ ] GET /api/v1/me/notifications — danh sách thông báo của mình.
- [ ] PATCH /api/v1/me/notifications/{id}/read — đánh dấu đã đọc.

**Nghiệm thu**:

- [ ] Đây là phần hỗ trợ để nhắc lịch/thuốc, không tự mở rộng sang chiến dịch quảng cáo.
- [ ] Giữ ý định gửi bền vững, trạng thái/retry/dedup; chỉ đánh dấu sent sau khi provider chấp nhận.
- [ ] Adapter provider giả lập cho test; không gửi thông báo đến người dùng thật khi chạy kiểm thử.
- [ ] Bảo vệ token thiết bị, nội dung trên màn hình khóa và quyền thiết bị; chưa bật kênh ngoài khi chưa có cấu hình.

### F17 — Nhắc lịch khám và tái khám

- [ ] Hoàn thành F17: `codex/feature-17-appointment-reminders`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F09, F10, F13, F16.
- **Pattern dự kiến**: Domain Events nối thay đổi lịch với nhắc; Adapter/Strategy kênh gửi và cơ chế gửi bền vững của F16. Chỉ gọi là Observer/Outbox nếu đúng cách được triển khai.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET/PUT /api/v1/me/reminder-settings/appointments — bật/tắt, thời điểm nhắc và múi giờ.
- [ ] GET /api/v1/me/appointment-reminders — các lịch nhắc của mình.
- [ ] Tác vụ nội bộ lên lịch/gửi/retry; không mở endpoint gửi hàng loạt công khai.

**Nghiệm thu**:

- [ ] Sinh lịch nhắc từ lịch khám/chỉ định tái khám hợp lệ; tôn trọng thiết lập người dùng.
- [ ] Hủy/đổi/từ chối lịch phải cập nhật hoặc hủy nhắc cũ; khởi động lại không gửi trùng.
- [ ] Test múi giờ, mốc sát giờ, retry, lỗi provider và cập nhật lịch đồng thời.

### F18 — Nhắc uống thuốc và ghi nhận lần uống

- [ ] Hoàn thành F18: `codex/feature-18-medication-reminders`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F12, F16.
- **Pattern dự kiến**: Repository/Factory cho kế hoạch; Adapter/Strategy và hàng đợi gửi bền vững tái sử dụng từ F16, không tạo một hệ thống gửi thứ hai.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] GET/POST /api/v1/me/medication-reminders — xem/tạo kế hoạch nhắc.
- [ ] PATCH /api/v1/me/medication-reminders/{id} — điều chỉnh hoặc tạm dừng theo lịch sử.
- [ ] DELETE /api/v1/me/medication-reminders/{id} — dừng nhắc, giữ các lần uống đã ghi.
- [ ] POST /api/v1/me/medication-reminders/{id}/intakes — xác nhận/bỏ qua một lần uống.
- [ ] GET /api/v1/me/medication-reminders/{id}/intakes — lịch sử thuộc mình.

**Nghiệm thu**:

- [ ] Nếu gắn dòng đơn thuốc phải đúng thuốc/bệnh nhân; dùng hướng dẫn bác sĩ, không tự tính liều điều trị.
- [ ] Quản lý giờ địa phương, ngày trong tuần, khoảng hiệu lực và múi giờ; thay đổi kế hoạch giữ ý nghĩa lịch sử.
- [ ] Một lần uống không được ghi trùng; dừng nhắc không xóa lịch sử.
- [ ] Test ownership, kế hoạch hết hạn, đổi giờ, retry và provider giả lập.

### F19 — Theo dõi chỉ số sức khỏe

- [ ] Hoàn thành F19: `codex/feature-19-health-metrics`.
- **Vai trò**: Bệnh nhân. **Phụ thuộc**: F01, F05.
- **Pattern dự kiến**: Repository/Adapter và Value Object đo lường; Factory cho lần đo. Strategy chỉ khi nhiều loại đo cần quy tắc khác nhau thực sự.
- **Bằng chứng**: chưa có commit hoàn thành / kết quả test / SHA remote.

**API/phạm vi**:

- [ ] POST /api/v1/me/health-metrics — ghi nhận chỉ số cá nhân.
- [ ] GET /api/v1/me/health-metrics — lọc theo loại/khoảng ngày, phân trang để dựng biểu đồ.
- [ ] GET /api/v1/me/health-metrics/{id} — một lần đo thuộc mình.
- [ ] PATCH /api/v1/me/health-metrics/{id} — sửa theo chính sách lưu vết.
- [ ] DELETE /api/v1/me/health-metrics/{id} — xóa/ngừng hiển thị theo chính sách đã chốt.

**Nghiệm thu**:

- [ ] Chốt loại chỉ số, đơn vị và cấu trúc lần đo trước khi code; ví dụ cân nặng, chiều cao, huyết áp, mạch/đường huyết nếu thuộc phạm vi đã chốt.
- [ ] Đo cá nhân tại nhà là dữ liệu riêng với observations gắn lượt khám; cần migration đúng mô hình.
- [ ] Chỉ sửa/xem dữ liệu của mình; giữ audit theo chính sách; kiểm tra đơn vị và thời điểm đo.
- [ ] Không thêm chẩn đoán/cảnh báo điều trị tự động ngoài yêu cầu.

## 5. Quy tắc phát triển và đóng từng chức năng

1. Đọc constitution, đặc tả chức năng và [hướng dẫn kiến trúc](../architecture/clean-architecture.md). Chốt các điểm nghiệp vụ còn thiếu trước phần phụ thuộc.
2. Tạo đúng một nhánh feature riêng từ mốc tích hợp phù hợp; không phát triển trực tiếp trên `main`, `develop` hoặc nhánh database.
3. Chạy Spec Kit cho chức năng: constitution → specify → clarify → plan → checklist → tasks → analyze → implement → converge. Tái sử dụng phần đã có và chỉ giữ phạm vi feature đang làm.
4. Trước code, thông báo pattern được chọn, vấn đề giải quyết và nơi dự kiến dùng; ghi quyết định trong tài liệu của feature.
5. Hoàn thiện migration/Entity mapping/domain/use case/adapter/DTO/OpenAPI đúng phần chức năng; không thêm endpoint của chức năng kế tiếp.
6. Kiểm thử domain/use case độc lập framework, contract persistence, API integration trên SQLite thật và architecture rules. Thêm kiểm thử cạnh tranh/idempotency/rollback cho thao tác cần chúng.
7. Chạy regression liên quan; chỉ đánh dấu đạt khi có kết quả thực tế, không bỏ qua test bắt buộc để vượt gate.
8. Kiểm tra không có secret, file SQLite, backup hoặc build artifact trong commit; commit và push nhánh feature lên GitHub, xác minh SHA remote khớp local.
9. Cập nhật checkbox, lệnh/kết quả test, commit, link nhánh/PR, pattern thực tế và hạn chế còn lại của đúng feature.
10. Sau khi feature đã test và push thành công mới bắt đầu feature kế tiếp. Tích hợp/merge vào `develop` theo phạm vi được giao; push không mặc nhiên đồng nghĩa đã merge. `main` dành cho mốc phát hành.
11. Nếu feature sau cần code chưa tích hợp từ feature trước, giải quyết mốc phụ thuộc trước khi tạo nhánh mới; không tự ghi feature trước đã merge hoặc làm dồn nhiều chức năng trên một nhánh.

**Tiêu chí chung cho mọi API**: quyền theo vai trò và chủ sở hữu; đầu vào hợp lệ; DTO giới hạn trường; lỗi 400/401/403/404/409 khi phù hợp; phân trang/lọc có giới hạn; transaction/audit; không lộ SQL/hash/token/nội dung nhạy cảm; tài liệu và test đi kèm.

## 6. Ma trận quyền cơ bản

| Vai trò | Được làm | Ranh giới |
| --- | --- | --- |
| Admin | Quản trị bác sĩ, tài khoản bệnh nhân, chuyên khoa | Không mặc nhiên có quyền xem nội dung bệnh án vì là admin tài khoản |
| Bác sĩ | Lịch của mình; lịch hẹn/lượt khám/bệnh án/đơn thuốc/tái khám được phân công hoặc được cấp quyền | Không sửa/đọc chéo bằng cách đoán ID; quyền xem tiền sử phải được kiểm tra |
| Bệnh nhân | Profile, lịch hẹn, kết quả khám, thuốc, nhắc và chỉ số của chính mình | Danh tính từ phiên; không chọn hồ sơ người khác/người thân trong request |

## 7. Đối chiếu đủ chức năng theo hai ảnh

| Nguồn | Chức năng | Hạng mục |
| --- | --- | --- |
| Admin | Đăng nhập | F01 |
| Admin | Quản lý bác sĩ | F03 |
| Admin | Quản lý bệnh nhân | F04 — GIỮ |
| Admin | Quản lý chuyên khoa | F02 |
| Bác sĩ | Đăng nhập | F01 |
| Bác sĩ | Thiết lập lịch, xem lịch khám, xác nhận/từ chối | F07, F09 |
| Bác sĩ | Xem tiền sử, lập bệnh án, kê đơn, tái khám | F11, F12, F13 |
| Bệnh nhân | Đăng nhập/đăng ký | F01 |
| Bệnh nhân | Quản lý thông tin cá nhân | F05 |
| Bệnh nhân | Tìm bác sĩ/chuyên khoa | F06 |
| Bệnh nhân | Đặt lịch khám | F08 |
| Bệnh nhân | Quản lý lịch hẹn | F10 |
| Bệnh nhân | Xem lịch sử khám | F14 |
| Bệnh nhân | Xem bệnh án/đơn thuốc | F15 |
| Bệnh nhân | Quản lý hồ sơ người thân | LOẠI KHỎI PHẠM VI |
| Bệnh nhân | Nhắc lịch khám/tái khám | F17, nền gửi F16 |
| Bệnh nhân | Nhắc uống thuốc | F18, nền gửi F16 |
| Bệnh nhân | Theo dõi chỉ số sức khỏe | F19 |

## 8. Nhật ký hoàn thành

| Mã | Nhánh/commit | Kiểm thử và ngày | SHA đã xác minh trên GitHub | Pattern thực tế và vị trí | Tích hợp |
| --- | --- | --- | --- | --- | --- |
| — | Chưa có hạng mục API hoàn thành | — | — | — | — |

Bước triển khai đầu tiên sau checklist: **F00 — nền backend với Clean Architecture**; kế tiếp **F01 — xác thực chung**. Prototype chỉ là nguồn tham khảo, cần tách và kiểm chứng lại theo các gate trên.
