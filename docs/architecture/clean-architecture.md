# Clean Architecture, SOLID và cách chọn pattern cho MediCare

**Ngày**: 2026-12-03. **Trạng thái**: quy tắc áp dụng cho các feature sắp triển khai;
chưa phải tuyên bố prototype backend đã được chuyển đổi hoặc kiểm thử kiến trúc xong.

## 1. Ranh giới và chiều phụ thuộc

Backend Java/Spring Boot được chia module nghiệp vụ, triển khai chung trước:
identity, patients, scheduling, clinical, prescriptions, followup, notifications, healthmetrics.
Các module dùng cùng database chuẩn qua backend; client không truy cập trực tiếp SQLite.

```mermaid
flowchart LR
    HTTP[HTTP controller / request-response DTO] --> APP[Application: use cases + ports]
    APP --> DOMAIN[Domain: entities, value objects, policies]
    INFRA[JPA, SQLite, token, provider adapters] --> APP
    INFRA --> DOMAIN
    BOOT[Spring configuration / composition root] --> HTTP
    BOOT --> INFRA
```

Mũi tên là phụ thuộc mã nguồn. Application gọi một port; implementation được ghép ở ngoài.
Domain/application không import Spring, JPA, JDBC/SQL, Servlet, Jackson hoặc lớp infrastructure.
Framework validation/serialization thuộc HTTP adapter; bất biến nghiệp vụ phải được kiểm tra
trong domain/use case để lời gọi ngoài HTTP cũng đúng.

```text
com.medicare/
  bootstrap/                         # entry point, wiring, framework config
  scheduling/
    domain/                          # Appointment, TimeRange, policies, domain events
    application/
      port/in/                       # BookAppointment, ConfirmAppointment...
      port/out/                      # AppointmentRepository, transaction/event ports khi cần
      usecase/                       # triển khai các use case thuần Java
      model/                         # command/result/page types thuần Java
    adapter/in/web/                  # controllers, HTTP DTOs, auth -> application input
    adapter/out/persistence/         # JpaEntity, Spring Data repositories, mapping adapters
    infrastructure/                 # transaction wiring và cấu hình phụ thuộc module
  identity/ ...                      # cùng nguyên tắc, không ép module nào cũng có lớp rỗng
```

- Domain entity thể hiện nghiệp vụ; `AppointmentJpaEntity` ánh xạ database ở persistence adapter.
  Hai loại có thể cần mapper; không tạo domain aggregate cho mọi bảng chỉ để khớp số bảng SQL.
- Repository port phục vụ đúng use case, không extends `JpaRepository` và không trả
  `Pageable`, `Page`, JPA `Specification`, lazy proxy hoặc entity persistence ra lớp trong.
- HTTP chỉ xử lý transport/validation/quyền bước đầu; use case kiểm tra quyền/chủ sở hữu
  và nghiệp vụ, domain bảo vệ bất biến. Response chỉ dùng DTO có các trường được phép.
- `SecurityContextHolder` và framework principal không đi vào domain/application. Web/auth
  adapter chuyển thành dữ liệu actor thuần Java hoặc triển khai port nhận diện actor.
- Clock dùng `java.time.Clock` hoặc phụ thuộc thời gian cần thiết, không tự bọc lại chỉ để có interface.
- Giao dịch nhiều bảng được bao quanh tại biên use case bằng infrastructure transaction adapter/
  wrapper sử dụng Spring transaction facilities. Không để annotation Spring lọt vào lớp trong,
  và không đẩy logic nghiệp vụ vào repository/controller để tránh việc này.
- Module gọi API/port công khai của module khác hoặc sử dụng định danh/sự kiện phù hợp;
  không truy cập repository nội bộ của nhau tùy tiện. Không áp dụng microservices ngoài phạm vi.

Quy tắc chiều phụ thuộc theo [Clean Architecture của Robert C. Martin](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html).

## 2. SOLID phải kiểm chứng được

| Nguyên tắc | Áp dụng | Bằng chứng cần có |
| --- | --- | --- |
| Single Responsibility | Use case có một nhiệm vụ rõ: đặt, xác nhận, hủy...; controller xử lý HTTP | Test use case độc lập, không có một service ôm toàn bộ dự án |
| Open/Closed | Mở rộng provider/kênh nhắc qua port/adapter; chọn Strategy khi thật sự có nhiều cách xử lý | Thêm provider không sửa domain/use case lõi; test hợp đồng |
| Liskov Substitution | Adapter tuân thủ ý nghĩa thành công/lỗi, ownership, thời gian và giao dịch của port | Cùng contract tests cho implementation thay thế phù hợp |
| Interface Segregation | Port nhỏ theo nhu cầu đọc/ghi/use case; không interface khổng lồ | Không có implementation phải ném unsupported vì bị ép chức năng không cần |
| Dependency Inversion | Application/domain định nghĩa abstraction; Spring/JPA/provider triển khai ở ngoài | Architecture tests chặn import sai chiều và dependency cycle |

DI là cơ chế ghép phụ thuộc; DTO là kiểu dữ liệu qua biên; chúng không tự chứng minh toàn bộ
SOLID hoặc việc dùng một design pattern.

## 3. Pattern dự kiến và điều kiện dùng

Chưa có pattern nào trong bảng này được đánh dấu đã triển khai trên nhánh checklist.
Mỗi feature phải báo lại tên/vị trí thực tế, có thể bỏ một đề xuất nếu không giải quyết vấn đề.

| Pattern/cách tổ chức | Khi cần | Feature dự kiến | Điều kiện và giới hạn |
| --- | --- | --- | --- |
| Repository | Tách nhu cầu dữ liệu nghiệp vụ khỏi JPA/SQL | F01 trở đi khi có use case cần persistence | Port có ngữ nghĩa, adapter che Spring Data; không bọc generic CRUD thừa hoặc dựng interface rỗng sẵn |
| Adapter | Tách HTTP, persistence, password/token và provider khỏi lớp trong | F00 trở đi | Interface ở lớp trong, implementation/framework ở ngoài |
| Factory / factory method | Tạo aggregate/value object có bất biến | F07/F08/F11/F12/F18/F19 khi phù hợp | Giữ đơn giản; constructor đã đủ thì không tạo hệ thống factory phức tạp |
| Strategy | Thực sự có nhiều kênh hoặc thuật toán thay thế | F16–F18 khi có nhiều kênh | Có nhiều implementation/policy khác nhau, không đổi tên một service thành Strategy |
| State hoặc transition policy | Quản lý các chuyển trạng thái và hành vi lịch hẹn/hồ sơ | F09/F10/F11 | Bắt đầu với policy/bảng chuyển; chỉ dùng GoF State tách lớp khi hành vi đủ phức tạp |
| Domain Events và Transactional Outbox khi cần | Lưu ý định gửi/nhắc cùng giao dịch rồi xử lý bền vững | F16–F18 | Sự kiện nội bộ không tự đảm bảo độ bền; outbox/queue cần retry/dedup và test crash/restart; không mặc định thêm broker |
| Decorator | Bọc use case bằng transaction/audit nếu cách này thực sự giữ boundary | F00/F01/feature ghi nhiều bảng khi cần | Chỉ báo đã dùng nếu có wrapper thực tế; không thêm lớp wrapper vô nghĩa |

Không đưa vào mặc định: Singleton tự quản, generic UnitOfWork bọc lại ORM, Abstract Factory/
Builder cho mọi DTO, event bus/broker, CQRS hai database hoặc hàng chục service rỗng.

## 4. Cách thông báo pattern cho người dùng

Trước triển khai một feature, gửi cập nhật ngắn gồm: tên pattern, vấn đề cần giải quyết,
module/lớp dự kiến và ảnh hưởng kiểm thử. Ví dụ cho F08 (dự kiến):

> F08 dự kiến dùng Repository để tách lưu lịch hẹn khỏi JPA, Adapter để nối HTTP/persistence
> với use case, và factory method tạo Appointment hợp lệ. Tôi sẽ báo lại các lớp và test
> sau khi hoàn thành; hiện đây chưa phải xác nhận đã triển khai.

Trong feature report/PR phải có bảng:

| Pattern thực tế | Lý do | Lớp/đường dẫn | Test minh chứng | Thay đổi so với dự kiến |
| --- | --- | --- | --- | --- |
| Chưa có trên nhánh tài liệu | — | — | — | — |

Gửi kết quả sau feature: API đã hoàn thiện, test thực tế, nhánh/commit/SHA remote và pattern
thực sự dùng. Thông báo qua chat/report/PR, không gửi email hoặc tin nhắn cho bên thứ ba.

## 5. Kiểm thử và giao dịch

- Unit test domain/use case không khởi động Spring và không cần database/provider thật.
- Persistence/transaction integration tests chạy trên SQLite thật, kiểm tra FK, trạng thái,
  phiên bản, ownership, cạnh tranh, idempotency và rollback ở feature có liên quan.
- API tests chứng minh hợp đồng request/response và phân quyền ba vai trò, không lộ JPA entity.
- Architecture tests bằng ArchUnit hoặc cơ chế tương đương chặn dependency sai chiều,
  framework import trong domain/application và cycle giữa module. Test kiểm tra các lớp thực
  tế và không được pass vì vô tình scan rỗng; khi thêm use case phải được đưa vào phạm vi scan.
- Contract tests xác nhận adapter giữ đúng nghĩa port. Notification tests dùng fake provider;
  không gửi đến người dùng thật.
- Spring transaction wiring phải giữ nguyên tính nguyên tử của booking/dedup/audit và các
  thay đổi nhiều bảng; không nuốt exception để trả thành công sau khi một phần thất bại.
- Schema SQL/Flyway kiểm soát migration; `ddl-auto=validate` kiểm tra các mapping. Không đổi
  migration đã áp dụng để khớp entity; bổ sung phiên bản mới có kiểm thử/backup.

Khả năng kiểm tra layer/cycle được mô tả trong [ArchUnit User Guide](https://www.archunit.org/userguide/html/000_Index.html).
Transaction adapter sử dụng [Spring transaction management](https://docs.spring.io/spring-framework/reference/data-access/transaction.html).

## 6. Áp dụng vào phần đã có

Prototype local `codex/backend-booking` tại checkpoint `4949ea4` đang gom auth/scheduling/
persistence và chưa được xác nhận hoàn tất. Không coi việc có JPA entity/service/controller
trong prototype là đã đạt Clean Architecture.

Khi triển khai F00, chọn lại phần nền phù hợp, dựng boundary và architecture tests trước.
F01 lấy lại logic xác thực có giá trị qua refactor/test; F08 làm tương tự với booking. Không
cherry-pick toàn bộ prototype vào `develop` rồi ghi toàn bộ chức năng đã hoàn thành.

Theo dõi mỗi chức năng tại [checklist API](../api/feature-checklist.md). Bỏ hồ sơ người thân
chỉ là thay đổi phạm vi; không xóa bệnh nhân hoặc bệnh án hiện hữu.
