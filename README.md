# MediCare

Kho mã nguồn MediCare, được tổ chức cho ứng dụng Android, backend, web và cơ sở dữ liệu.

## Cấu trúc thư mục

```text
MediCare/
├── android/
├── backend/
├── web/
├── database/
├── docs/
├── .github/
│   └── workflows/
├── .gitignore
├── AGENTS.md
└── README.md
```

| Thư mục | Mục đích |
| --- | --- |
| `android/` | Mã nguồn ứng dụng Android |
| `backend/` | Mã nguồn API và xử lý nghiệp vụ |
| `web/` | Mã nguồn giao diện web |
| `database/` | Schema, migration và dữ liệu mẫu |
| `docs/` | Tài liệu local, không theo dõi bằng Git |
| `.github/workflows/` | Cấu hình GitHub Actions |

`docs/`, `AGENTS.md` và công cụ phát triển chỉ tồn tại local, không có trong checkout từ GitHub.

## Trạng thái

Đã thiết kế database SQLite dùng chung cho backend, Android và web: 34 bảng nghiệp vụ,
schema có phiên bản, dữ liệu giả lập và kiểm tra tích hợp. Backend Java 25 (LTS)/Spring Boot
đã có health API và Flyway tiếp quản database có kiểm chứng/sao lưu. Kiểm thử tự động
và GitHub Actions đi cùng mã nguồn. Android/web và API nghiệp vụ sẽ được triển khai tiếp.

Xem [hướng dẫn chạy backend](backend/README.md).

## Database SQLite

Xem [hướng dẫn database](database/README.md). Thiết kế, ERD và từ điển dữ liệu
nằm trong `docs/database/` trên máy làm việc, không được đưa lên GitHub.

```powershell
python database/manage.py init
python database/manage.py demo
python -m unittest discover -s database/tests -v
```

Cần Python 3.10+ với SQLite 3.37+; không cần thư viện ngoài. Các tệp database nằm trong
`database/data/` và không được commit. Backend được định hướng Java/Spring Boot,
Hibernate/JPA và Flyway theo Clean Architecture. Công nghệ giao diện sẽ được chốt ở bước tương ứng.

## Tài liệu và cấu hình phát triển local

`docs/` chứa đặc tả, kế hoạch, checklist, nghiệp vụ, thiết kế và báo cáo chỉ lưu local.
Các feature artifact nằm tại `docs/specs/`; checklist API và kiến trúc nằm trong
`docs/api/` và `docs/architecture/`. Không dùng `git add -f` để đưa các tài liệu này lên GitHub.

`AGENTS.md`, `.agents/`, `.specify/` và `.cache/` là công cụ/trạng thái phát triển local, cũng được Git bỏ qua.
Các README hướng dẫn chạy, mã ứng dụng, migration SQL, kiểm thử và cấu hình build vẫn được version.
Một checkout mới cần thiết lập công cụ và nhận tài liệu local riêng nếu cần tiếp tục workflow phát triển.

## Làm việc với dự án

- Tham khảo `AGENTS.md` trước khi phát triển tính năng.
- Lưu cấu hình bí mật ở môi trường local; không commit mật khẩu, token hoặc dữ liệu cá nhân.
- Bổ sung hướng dẫn cài đặt, chạy và kiểm thử khi từng thành phần được triển khai.

## Chạy toàn bộ dự án bằng Docker

Yêu cầu: Docker Desktop đang ở trạng thái **Engine running**.

```powershell
docker compose build
docker compose up -d
docker compose ps
```

Địa chỉ sau khi chạy:

- Web: http://localhost:3000
- Backend health: http://localhost:8080/actuator/health
- SQLite được lưu trong Docker volume `medicare-data`.

Web Docker dùng Nginx proxy `/api/*` đến backend nên không cần bật CORS riêng.
Chi tiết Docker xem tại [docker/README.md](docker/README.md).

## Chạy riêng từng thành phần

Backend yêu cầu JDK 25:

```powershell
cd backend
.\mvnw.cmd -B -ntp clean verify
$env:MEDICARE_DB_PATH='E:\Medicare\database\data\backend-local.sqlite'
java -jar target\medicare-backend-0.1.0-SNAPSHOT.jar
```

Web chạy với API thật qua Vite proxy `/api` đến backend:

```powershell
cd web
npm.cmd ci
npm.cmd run dev
```

Mở `http://localhost:5173`, đăng nhập bằng tài khoản backend; frontend không còn
dùng dữ liệu demo cho các workspace đã có API.

Android dùng cùng backend. Với Android Emulator, base URL mặc định là
`http://10.0.2.2:8080`; thiết bị thật cần đổi sang địa chỉ LAN của máy chạy backend.
Sau khi cài Android SDK và Gradle, chạy `gradlew.bat assembleDebug` trong thư mục
`android`. Workspace Android hiện đã nối auth, profile, visits, results, reminders,
notifications và health metrics với API thật.

## Tài khoản local để kiểm thử role

Không có tài khoản production hoặc mật khẩu cố định được commit trong repository.
Các tài khoản trong test Java chỉ tồn tại trong database tạm của test.

### Admin

Tạo admin lần đầu bằng bootstrap. Đặt các biến môi trường **trước lần chạy đầu
tiên**:

```powershell
$env:MEDICARE_BOOTSTRAP_ENABLED='true'
$env:MEDICARE_ADMIN_EMAIL='admin@local.test'
$env:MEDICARE_ADMIN_PASSWORD='Admin@123456'
$env:MEDICARE_ADMIN_NAME='Local Admin'
docker compose up -d
```

Đăng nhập API bằng `MEDICARE_ADMIN_EMAIL` và `MEDICARE_ADMIN_PASSWORD` bạn vừa đặt:

```powershell
$adminLogin = @{ email=$env:MEDICARE_ADMIN_EMAIL; password=$env:MEDICARE_ADMIN_PASSWORD } | ConvertTo-Json
$adminSession = Invoke-RestMethod `
  -Uri 'http://localhost:8080/api/v1/auth/login' `
  -Method Post `
  -ContentType 'application/json' `
  -Body $adminLogin
$adminSession.token
```

Không dùng mật khẩu mẫu này cho môi trường chia sẻ hoặc production.

### Patient

Patient được đăng ký qua F01; ví dụ PowerShell:

```powershell
$body = @{ email='patient@local.test'; fullName='Patient'; password='Patient@1234' } | ConvertTo-Json
Invoke-RestMethod `
  -Uri 'http://localhost:8080/api/v1/auth/register' `
  -Method Post `
  -ContentType 'application/json' `
  -Body $body
```

Đăng nhập API để nhận Bearer token:

```powershell
$login = @{ email='patient@local.test'; password='Patient@1234' } | ConvertTo-Json
$session = Invoke-RestMethod `
  -Uri 'http://localhost:8080/api/v1/auth/login' `
  -Method Post `
  -ContentType 'application/json' `
  -Body $login
$session.token
```

Web và Android hiện dùng API auth thật; khi test backend thủ công, dùng token trả về
từ `/api/v1/auth/login` trong header
`Authorization: Bearer <token>`.

### Doctor

Backend hiện không tạo sẵn doctor account khi khởi động. Doctor phải được admin
provision qua API F03 và cần `specialtyIds`/`clinicIds` hợp lệ. Database Docker
sạch cũng chưa có sẵn clinic/specialty demo và hiện chưa có admin API tạo clinic,
vì vậy chưa có doctor email/password mặc định nào có thể đăng nhập ngay.

Muốn test role doctor, cần bổ sung dữ liệu clinic/specialty hợp lệ trước, sau đó
admin gọi `POST /api/v1/admin/doctors` với email, mật khẩu và các ID tương ứng.
Không dùng `database/seeds/demo.sql` trực tiếp cho database backend đang chạy vì
script đó thuộc luồng database demo riêng và có thể làm sai ownership/migration.

Các giá trị như `doctor@example.com` và `Synthetic-password-123` chỉ là fixture
trong HTTP test database tạm thời; chúng không đăng nhập được vào database Docker.

### Demo SQL accounts

`database/seeds/demo.sql` chỉ chứa dữ liệu minh họa và các user demo bị đặt trạng
thái `disabled`, không có mật khẩu sử dụng được. Không dùng chúng để đăng nhập.

## Reset database Docker

Lệnh sau xóa toàn bộ SQLite volume local và cần được xem là thao tác destructive:

```powershell
docker compose down -v
docker compose up -d --build
```

### 8. Authentication, authorization và dữ liệu thật

MediCare dùng Bearer token do backend cấp tại `/api/v1/auth/login`. Web lưu session trong
`sessionStorage`; Android lưu token trong `EncryptedSharedPreferences`. Mọi request client
đều tự gắn `Authorization: Bearer ...`; khi token hết hạn, client xoá session và yêu cầu đăng
nhập lại.

Backend là nơi quyết định quyền cuối cùng: `patient` chỉ thao tác dữ liệu của chính mình,
`doctor` chỉ thao tác lịch/bệnh án được phân công, còn `admin` quản trị chuyên khoa, bác sĩ
và trạng thái bệnh nhân. UI chỉ ẩn nút không phù hợp; không được coi việc ẩn nút là cơ chế bảo mật.

Các thao tác ghi hiện có trên Web gồm: cập nhật hồ sơ; đặt, huỷ và đổi lịch; cài đặt nhắc lịch;
tạo/dừng/ghi nhận nhắc uống thuốc; đánh dấu thông báo; CRUD chuyên khoa; tạo/cập nhật/khoá bác sĩ;
khoá bệnh nhân; tạo ca làm việc; duyệt/từ chối lịch; tạo bệnh án; tạo đơn thuốc; và tạo lịch tái khám.
Android patient cũng có hồ sơ, đặt/huỷ lịch, nhắc lịch, nhắc thuốc và đánh dấu thông báo.
Mỗi thao tác gửi request thật tới backend và được ghi vào SQLite.

Chạy seed một lần sau khi backend sẵn sàng:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\seed-dev.ps1 `
  -AdminEmail admin@local.test -AdminPassword Admin@123456
```

Script gọi API thật qua backend để tạo hoặc tái sử dụng toàn bộ fixture nghiệp vụ: hai patient,
một cơ sở khám, hai chuyên khoa, một bác sĩ, hai ca khám tương lai, hai lịch hẹn, một bệnh án
đã hoàn tất, một thuốc và một đơn thuốc. Database nằm trong named volume `medicare-data`;
chạy lại script không tạo bản ghi nghiệp vụ trùng. Không dùng `docker compose down -v` nếu muốn
giữ dữ liệu test. Dữ liệu này là synthetic để kiểm thử, không phải dữ liệu bệnh nhân thật.

## Hướng dẫn người dùng: đăng nhập và kiểm thử Web/Android

Phần này là checklist chạy thử từ đầu đến cuối. Làm theo đúng thứ tự để tránh bỏ sót
chức năng hoặc nhầm dữ liệu demo với dữ liệu thật.

### 1. Khởi động backend Docker

Yêu cầu Docker Desktop đang ở trạng thái **Engine running**. Với backend đã chạy sẵn:

```powershell
docker compose ps
```

Service `backend` phải có port tương tự `0.0.0.0:8080->8080/tcp`. Kiểm tra health:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

Nếu chưa chạy:

```powershell
docker compose up -d --build
docker compose ps
```

Web Docker chạy tại `http://localhost:3000`; backend chạy tại
`http://localhost:8080`. Web Docker proxy `/api/*` vào backend nên người dùng không cần
cấu hình CORS.

### 2. Tạo dữ liệu demo và tài khoản đăng nhập

Chạy từ thư mục gốc repository sau khi backend đã sẵn sàng:

```powershell
cd E:\Medicare
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\seed-dev.ps1 `
  -AdminEmail admin@local.test -AdminPassword Admin@123456
```

Script gọi API thật để tạo/reuse các bản ghi trên và cập nhật hồ sơ, cài đặt nhắc lịch và tùy chọn
thông báo cho patient chính. Nếu database đã có dữ liệu cũ, script giữ nguyên dữ liệu đó và dùng
các mã cố định/idempotency key để tìm lại bản ghi.

Các tài khoản seed dùng để đăng nhập:

```text
patient@local.test   / Patient@1234   / patient
patient2@local.test  / Patient@1234   / patient
doctor@local.test    / Doctor@12345   / doctor
admin@local.test     / Admin@123456   / admin
```

`admin@local.test` được tạo khi bootstrap bằng các biến sau:

```text
Email:    admin@local.test
Password: Admin@123456
Role:     admin
```

Với database đã tồn tại, bootstrap không reset mật khẩu admin. Khi đó phải dùng mật khẩu
admin đã tạo trước đó hoặc tạo lại database local. Tạo admin mới trên database sạch:

```powershell
$env:MEDICARE_BOOTSTRAP_ENABLED='true'
$env:MEDICARE_ADMIN_EMAIL='admin@local.test'
$env:MEDICARE_ADMIN_PASSWORD='Admin@123456'
$env:MEDICARE_ADMIN_NAME='Admin'
docker compose up -d
```

Truyền credential admin trong cùng terminal để script thực hiện các bước admin/doctor:

```powershell
$env:MEDICARE_ADMIN_EMAIL='admin@local.test'
$env:MEDICARE_ADMIN_PASSWORD='Admin@123456'
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\seed-dev.ps1
```

Không dùng các user trong `database/seeds/demo.sql` hoặc user trong Java HTTP tests để
đăng nhập; đó là fixture test hoặc user disabled.

### 3. Chạy Web

#### Cách A: Web Docker

Mở `http://localhost:3000`.

#### Cách B: Web development server

```powershell
cd E:\Medicare\web
npm.cmd ci
npm.cmd run dev
```

Mở `http://localhost:5173`. Vite proxy `/api` về backend `localhost:8080`.

#### Đăng nhập Web

1. Mở trang Login.
2. Nhập `patient@local.test` và `Patient@1234`.
3. Bấm **Đăng nhập**.
4. Kiểm tra tên, email và role hiển thị ở sidebar.
5. Bấm **Đăng xuất**, sau đó đăng nhập lại để kiểm tra session.
6. Muốn kiểm tra đăng ký, bấm **Đăng ký ngay**, nhập họ tên, email mới và mật khẩu
   tối thiểu 12 ký tự.

### 4. Checklist chức năng Web theo role

#### Patient — tài khoản `patient@local.test`

| Feature | Menu/màn hình | Cách kiểm thử | Kết quả cần thấy |
| --- | --- | --- | --- |
| F01 | Đăng nhập/đăng ký | Login, logout, đăng ký email mới | Session backend được tạo/xóa |
| F05 | Hồ sơ của tôi | Mở **Hồ sơ**, sửa họ tên/ngày sinh/giới tính/số điện thoại/địa chỉ, lưu rồi tải lại | Dữ liệu được PATCH và hiển thị lại |
| F06 | Tìm bác sĩ | Mở **Tìm bác sĩ**, tìm theo tên/chuyên khoa/cơ sở, làm mới | Danh sách lấy từ `/api/v1/doctors` |
| F08 | Đặt lịch khám | Mở **Đặt lịch khám**, kiểm tra availability/lịch hẹn trả về | Danh sách lịch của tài khoản; form đặt lịch chi tiết phụ thuộc dữ liệu availability |
| F10 | Lịch hẹn | Mở **Lịch hẹn**, tìm kiếm và làm mới | Chỉ thấy lịch của patient hiện tại |
| F14 | Lịch sử khám | Mở **Lịch sử khám** | Danh sách visit từ backend |
| F15 | Kết quả & đơn thuốc | Mở **Kết quả & đơn thuốc** | Bệnh án và đơn thuốc đã được backend công bố |
| F17 | Nhắc lịch | Mở **Nhắc lịch** | Các nhắc lịch/tái khám của tài khoản |
| F18 | Nhắc uống thuốc | Mở **Nhắc uống thuốc** | Kế hoạch nhắc và trạng thái lấy từ backend |
| F19 | Chỉ số sức khỏe | Mở **Chỉ số sức khỏe** | Danh sách, lọc loại đo, thêm, sửa và ẩn lần đo |
| F16 | Thông báo | Mở **Thông báo**, bấm **Đánh dấu đã đọc** | `readAt` được cập nhật trên backend |

F19 là workspace có thao tác đầy đủ nhất trên Web. Khi thêm huyết áp, nhập cả tâm thu
và tâm trương; các loại được hỗ trợ là `weight`, `height`, `heart_rate`,
`blood_pressure` và `blood_glucose`.

#### Admin — tài khoản `admin@local.test`

Đăng xuất patient rồi đăng nhập admin. Sidebar phải đổi sang workspace quản trị:

| Feature | Menu/màn hình | Cách kiểm thử |
| --- | --- | --- |
| F02 | Chuyên khoa | Kiểm tra danh sách 2 chuyên khoa demo, tìm kiếm, làm mới; thử tạo/sửa/xoá nếu cần |
| F03 | Đội ngũ bác sĩ | Kiểm tra danh sách bác sĩ và trạng thái tài khoản |
| F04 | Tài khoản bệnh nhân | Kiểm tra danh sách patient, tìm kiếm và trạng thái |

Sau seed, admin thấy clinic, hai specialty, doctor và patient thật trong database. Các thao tác
quản trị gửi request thật; backend mới là nơi kiểm tra quyền, không chỉ dựa vào việc ẩn nút.

#### Doctor — tài khoản `doctor@local.test`

Đăng xuất admin rồi đăng nhập doctor. Bộ seed đã gán bác sĩ vào clinic và specialty, đồng thời
tạo sẵn hai ca làm và hai lịch hẹn tương lai:

| Feature | Menu/màn hình | Trạng thái kiểm thử |
| --- | --- | --- |
| F07 | Lịch làm việc | Tải ca thật, thử tạo/sửa/huỷ ca; dữ liệu đi qua `/api/v1/doctor/work-shifts` |
| F09 | Lịch hẹn được phân công | Tải lịch, thử duyệt/từ chối; backend cập nhật trạng thái thật |
| F11 | Bệnh án | Dùng appointment ID để tạo/cập nhật/hoàn tất bệnh án thật |
| F12 | Đơn thuốc | Dùng record ID và medication ID để tạo/cập nhật/huỷ đơn thuốc thật |
| F13 | Chỉ định tái khám | Dùng record ID để tạo lịch tái khám và kiểm tra ở patient |

### 5. Chạy Android

Mở Android Studio và chọn thư mục:

```text
E:\Medicare\android
```

Không mở riêng thư mục `app`. Chọn Gradle JDK 17 tại (JDK 21 đi kèm Android Studio
cũng đã được kiểm tra; không dùng JDK 25 cho Android Gradle Plugin hiện tại):

```text
File → Settings → Build, Execution, Deployment → Gradle
```

Tạo/chạy emulator API 35 trong **Tools → Device Manager**, sau đó chọn cấu hình `app`
và bấm nút **Run**. Android Emulator gọi backend Docker trên máy host qua:

```text
http://10.0.2.2:8080
```

Nếu chạy bằng terminal:

```cmd
cd /d E:\Medicare\android
call gradlew.bat installDebug
adb shell am start -n com.medicare.android/.MainActivity
```

#### Đăng nhập Android

1. Chờ Gradle Sync hoàn tất.
2. Bấm **Run** và chọn emulator.
3. Nhập `patient@local.test` / `Patient@1234`.
4. Bấm **Đăng nhập**.
5. Nếu chưa có tài khoản, chuyển sang **Tạo tài khoản patient** và đăng ký email mới.

#### Checklist chức năng Android

| Nhóm | Vị trí | Cách kiểm thử |
| --- | --- | --- |
| F01 | Màn hình đăng nhập | Login, đăng ký patient, đóng/mở app để kiểm tra session mã hóa |
| Tổng quan | Home | Kiểm tra lời chào, role và các shortcut |
| F19 | Thanh dưới → **Sức khỏe** | Tải danh sách, bấm **Ghi nhận cân nặng**, nhập kg và ghi chú, lưu rồi kiểm tra dòng mới |
| F06 | Shortcut **Tìm bác sĩ** | Tải danh sách bác sĩ thật từ backend |
| F08/F10 | Shortcut/luồng **Đặt lịch**, **Lịch hẹn** | Tải dữ liệu lịch của patient |
| F14 | Thanh dưới → **Lịch khám** | Tải lịch sử visit |
| F15 | Shortcut **Kết quả** | Tải bệnh án/đơn thuốc đã công bố |
| F17/F18 | Thanh dưới → **Nhắc nhở** hoặc shortcut tương ứng | Tải nhắc lịch và nhắc uống thuốc |
| F16 | Shortcut **Thông báo** | Tải danh sách thông báo |
| F05 | Thanh dưới → **Hồ sơ** | Tải thông tin profile |

Android hiện là patient client. Các màn hình danh sách gọi API thật và hiển thị trạng
thái backend; thao tác tạo/sửa/xóa đầy đủ hiện tập trung ở F19 và đăng nhập/profile.
Android chưa có workspace admin/doctor.

### 6. Nếu màn hình báo lỗi

- `Connection refused` hoặc `Không thể kết nối backend`: kiểm tra
  `docker compose ps`, port `8080` và dùng `10.0.2.2:8080` trên emulator.
- Web không mở được API: thử `http://localhost:8080/actuator/health` và xem log bằng
  `docker compose logs -f backend`.
- Android Gradle lỗi Java: chọn JDK 17 hoặc JDK 21, không dùng JDK 25 để chạy Android Gradle Plugin.
- Dữ liệu rỗng: chạy lại `tools/seed-dev.ps1`; script không xóa dữ liệu cũ.
- Đăng nhập admin thất bại: database đã bootstrap bằng mật khẩu khác; dùng credential
  cũ hoặc reset volume bằng `docker compose down -v` rồi bootstrap lại.

### 7. Dừng và reset môi trường local

Dừng container nhưng giữ dữ liệu:

```powershell
docker compose down
```

Xóa cả database Docker và tạo lại từ đầu — thao tác này có tính destructive:

```powershell
docker compose down -v
docker compose up -d --build
```
