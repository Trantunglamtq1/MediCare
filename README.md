# MediCare

Hệ thống đặt lịch khám, quản lý hồ sơ sức khỏe và đặt cọc thanh toán VietQR theo kiến trúc **Clean Architecture**, gồm 4 thành phần chính: **Backend (Java 25 / Spring Boot)**, **Web (React / TypeScript)**, **Android (Kotlin / Jetpack Compose)** và **Database (SQLite / Flyway)**.

## Cấu trúc thư mục

```text
MediCare/
├── android/               # Ứng dụng Android cho bệnh nhân (Kotlin + Jetpack Compose)
├── backend/               # REST API & nghiệp vụ (Java 25 + Spring Boot + JPA + Flyway)
├── web/                   # Ứng dụng Web cho Bệnh nhân, Bác sĩ, Quản trị viên (React + Vite)
├── database/              # Migration SQL (001 -> 013), công cụ manage.py & Python tests
├── docker/                # Dockerfile, cấu hình Nginx proxy và hướng dẫn Docker
├── tools/                 # Script hỗ trợ phát triển (seed-dev.ps1 nạp dữ liệu mẫu tiếng Việt)
├── .github/workflows/     # CI tự động chạy kiểm thử Backend và Database
├── docker-compose.yml     # Chạy đồng bộ Backend + Web bằng Docker
└── README.md
```

> **Tài liệu & cấu hình chỉ lưu local (Git bỏ qua):** `docs/`, `AGENTS.md`, `.agents/`, `.specify/`, `.cache/`, `.env` và các file `*.sqlite` không được theo dõi trong Git. Không dùng `git add -f` để đưa các thư mục này lên GitHub.

## Kiến trúc và chức năng hiện có

| Thành phần | Công nghệ & phạm vi đã hoàn thiện | Kiểm thử |
| --- | --- | --- |
| **Database** | SQLite dùng chung, 13 migration (`001_initial.sql` → `013_appointment_deposits.sql`), khóa ngoại, trigger bảo vệ lịch sử và đặt lịch, bảng cấu hình/giao dịch đặt cọc. Xem [database/README.md](database/README.md). | 44 bài test Python (`unittest`) |
| **Backend** | Java 25 (LTS), Spring Boot, Hibernate (`validate`), Flyway, tổ chức theo Clean Architecture (`domain` / `application` / `adapter`). Đầy đủ API F00–F23: xác thực Bearer token + RBAC, quản trị chuyên khoa/cơ sở/bác sĩ/bệnh nhân/thuốc, hồ sơ cá nhân, tìm bác sĩ, đặt/hủy/đổi lịch, ca làm việc, duyệt lịch, bệnh án, đơn thuốc, tái khám, nhắc lịch, nhắc uống thuốc, chỉ số sức khỏe, thông báo và **đặt cọc lịch khám + tạo mã VietQR EMVCo (CRC-16)**. Xem [backend/README.md](backend/README.md). | 136 bài test Java (bao gồm `ArchitectureTests`, `MigrationTests`, `VietQrPayloadTests`, `DepositUseCaseTests`, `DepositHttpTests`) |
| **Web** | React 19, TypeScript, Vite (Nginx reverse proxy `/api/*` trong Docker). Giao diện tiếng Việt đầy đủ cho cả 3 vai trò **Bệnh nhân**, **Bác sĩ** và **Quản trị viên**, kèm màn hình tạo/quét mã VietQR đặt cọc và trang cấu hình/đối soát đặt cọc cho Admin. | `tsc -b && vite build` |
| **Android** | Kotlin, Jetpack Compose, lưu token mã hóa bằng `EncryptedSharedPreferences`. Giao diện tiếng Việt đầy đủ cho **Bệnh nhân**: đăng nhập/đăng ký, tìm bác sĩ, đặt lịch gom nhóm theo ngày với khung 30 phút giờ hành chính, hủy/đổi lịch, **đặt cọc & hiển thị mã VietQR bằng ZXing**, lịch sử khám, kết quả & đơn thuốc, nhắc lịch/nhắc uống thuốc, chỉ số sức khỏe, thông báo và hồ sơ cá nhân. Xem [android/README.md](android/README.md). | `gradlew.bat assembleDebug` |

## Yêu cầu môi trường

- **Chạy nhanh bằng Docker:** Docker Desktop (trạng thái **Engine running**).
- **Chạy/kiểm thử Backend local:** JDK 25 (Maven Wrapper `./mvnw` tự tải Maven 3.9.9).
- **Chạy/build Web local:** Node.js 20+ và `npm`.
- **Build/chạy Android local:** Android Studio, Android SDK API 35, Gradle **JDK 17 hoặc JDK 21** (không dùng JDK 25 cho Android Gradle Plugin hiện tại).
- **Kiểm thử Database:** Python 3.10+ (SQLite 3.37+, không cần thư viện ngoài).

## Khởi chạy nhanh với Docker

### 1. Tạo tài khoản Admin lần đầu (bootstrap) và chạy hệ thống

Tạo file `.env` ở thư mục gốc (chỉ lưu local, không commit) hoặc đặt biến môi trường trước lần chạy đầu tiên:

```powershell
$env:MEDICARE_BOOTSTRAP_ENABLED='true'
$env:MEDICARE_ADMIN_EMAIL='admin@local.test'
$env:MEDICARE_ADMIN_PASSWORD='Admin@123456'
$env:MEDICARE_ADMIN_NAME='Quản trị viên MediCare'

docker compose up -d --build
docker compose ps
```

Kiểm tra backend đã sẵn sàng:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

Địa chỉ truy cập:

- **Web (Docker):** `http://localhost:3000` (Nginx tự proxy `/api/*` sang backend, không cần cấu hình CORS)
- **Backend API:** `http://localhost:8080`
- **SQLite volume:** `medicare-data` (mount tại `/var/lib/medicare`). Chi tiết xem [docker/README.md](docker/README.md).

> Với database đã tồn tại, bootstrap sẽ không ghi đè mật khẩu admin cũ. Không dùng mật khẩu mẫu này cho môi trường production.

### 2. Nạp dữ liệu mẫu tiếng Việt (idempotent)

Sau khi backend ở trạng thái `UP`, chạy script seed một lần từ thư mục gốc repository:

```powershell
cd E:\Medicare
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\seed-dev.ps1 `
  -AdminEmail admin@local.test -AdminPassword Admin@123456
```

*(Nếu đã khai báo `MEDICARE_ADMIN_EMAIL` và `MEDICARE_ADMIN_PASSWORD` trong file `.env` local hoặc biến môi trường shell, có thể chạy trực tiếp `.\tools\seed-dev.ps1` mà không cần truyền tham số.)*

Script gọi API thật của backend để tạo hoặc tái sử dụng dữ liệu kiểm thử tiếng Việt (chạy lại không tạo trùng lặp):

- **8 chuyên khoa tiếng Việt:** Nội tổng quát, Tim mạch, Nhi khoa, Da liễu, Tai Mũi Họng, Cơ Xương Khớp, Thần kinh, Sản Phụ khoa.
- **3 cơ sở khám tại Hà Nội:** Phòng khám Đa khoa MediCare Trung tâm, Cơ sở Cầu Giấy, Cơ sở Thanh Xuân.
- **6 bác sĩ** và **5 bệnh nhân**.
- **Ca khám 30 phút trong giờ hành chính:** `08:00–11:30` và `13:30–17:00` (múi giờ `Asia/Ho_Chi_Minh`) cho 5 ngày tới (tùy chỉnh qua `-DaysAhead`).
- **3 lịch hẹn đã đặt sẵn cho `patient@local.test`** (gồm lịch chờ xác nhận và đã xác nhận để kiểm thử hủy/đổi lịch), kèm 1 bệnh án đã hoàn tất, đơn thuốc, lịch tái khám, kế hoạch nhắc uống thuốc và giao dịch đặt cọc VietQR mẫu (1 đã thanh toán, 1 đang chờ thanh toán).

#### Tài khoản kiểm thử sau khi seed

| Vai trò | Email | Mật khẩu | Ghi chú |
| --- | --- | --- | --- |
| **Admin** | `admin@local.test` | `Admin@123456` | Tạo qua bootstrap |
| **Bác sĩ chính** | `doctor@local.test` | `Doctor@12345` | Ngoài ra còn 5 bác sĩ: `doctor.timmach`, `doctor.nhi`, `doctor.dalieu`, `doctor.tmh`, `doctor.cxk` (`@local.test`) |
| **Bệnh nhân chính** | `patient@local.test` | `Patient@1234` | Ngoài ra còn `patient2@local.test` → `patient5@local.test` (cùng mật khẩu) |

> Không dùng các user trong `database/seeds/demo.sql` để đăng nhập vì chúng ở trạng thái `disabled` và chỉ phục vụ kiểm thử schema SQLite độc lập.

## Chạy và kiểm thử từng thành phần

### Backend (JDK 25)

```powershell
cd E:\Medicare\backend
.\mvnw.cmd -B -ntp clean verify

$env:MEDICARE_DB_PATH='E:\Medicare\database\data\backend-local.sqlite'
java -jar target\medicare-backend-0.1.0-SNAPSHOT.jar
```

### Web (Vite Dev Server)

```powershell
cd E:\Medicare\web
npm.cmd ci
npm.cmd run dev
```

Mở `http://localhost:5173` (Vite tự proxy `/api` sang `http://localhost:8080`). Để kiểm tra build production: `npm.cmd run build`.

### Android (Kotlin / Jetpack Compose)

1. Mở thư mục `E:\Medicare\android` trong Android Studio (không mở riêng thư mục `app`).
2. Vào **File → Settings → Build, Execution, Deployment → Gradle** và chọn **JDK 17** hoặc **JDK 21** (ví dụ JDK 21 đi kèm Android Studio; **không dùng JDK 25**).
3. Khởi chạy Emulator API 35 trong **Device Manager** rồi bấm **Run**.
   - Android Emulator kết nối backend host tại `http://10.0.2.2:8080`.
   - Thiết bị thật cần trỏ về địa chỉ LAN của máy chạy backend (ví dụ `http://192.168.1.10:8080`) và mở firewall cổng `8080`.

Build/cài đặt từ dòng lệnh PowerShell:

```powershell
cd E:\Medicare\android
$env:JAVA_HOME='C:\Program Files\Android\openjdk\jdk-21.0.8'
.\gradlew.bat assembleDebug --no-daemon
# Nếu đã mở Emulator/thiết bị ADB:
.\gradlew.bat installDebug --no-daemon
adb shell am start -n com.medicare.android/.MainActivity
```

### Database SQLite & kiểm thử

```powershell
cd E:\Medicare
python -m unittest discover -s database/tests -v
```

Để khởi tạo hoặc kiểm tra bản demo SQLite độc lập (không áp dụng cho file DB đang do Flyway của backend quản lý):

```powershell
python database/manage.py init
python database/manage.py demo
python database/manage.py check --db database/data/medicare.demo.sqlite
```

## Luồng đặt cọc & thanh toán mã QR VietQR (F23)

MediCare hỗ trợ đặt cọc lịch khám bằng mã QR chuẩn **VietQR EMVCo** (tự sinh chuỗi EMVCo + checksum CRC-16 CCITT-FALSE tại backend và render ảnh QR trực tiếp trên Web/Android):

- **Bệnh nhân (Web & Android):**
  - Ngay sau khi đặt lịch thành công hoặc tại màn hình **Lịch hẹn** / **Đặt cọc**, chọn tạo/xem yêu cầu đặt cọc (`POST /api/v1/me/appointments/{id}/deposit`).
  - Màn hình hiển thị mã QR quét bằng app ngân hàng, tên ngân hàng, số tài khoản, tên chủ tài khoản, số tiền cọc (VND), mã nội dung chuyển khoản duy nhất và hạn thanh toán.
  - Hỗ trợ nút **Xác nhận thanh toán (Sandbox)** (`POST /api/v1/me/deposits/{id}/confirm-sandbox`) để kiểm thử trạng thái đã thanh toán ngay trong môi trường dev.
- **Quản trị viên (Web):**
  - Tại mục **Đặt cọc & VietQR**, cấu hình tài khoản ngân hàng nhận cọc (`GET/PATCH /api/v1/admin/deposit-settings`: mã BIN, tên ngân hàng, số tài khoản, chủ tài khoản, số tiền cọc mặc định, thời gian hết hạn, bật/tắt sandbox).
  - Theo dõi danh sách giao dịch (`GET /api/v1/admin/deposits`) và đối soát trạng thái (`PATCH /api/v1/admin/deposits/{id}/status`: xác nhận đã thu `paid`, hoàn tiền `refunded`, hoặc hủy `cancelled`).

## Checklist kiểm thử nhanh theo vai trò

### Web (`http://localhost:3000` hoặc `http://localhost:5173`)

- **Bệnh nhân (`patient@local.test`):** Đăng nhập/đăng ký, cập nhật **Hồ sơ**, **Tìm bác sĩ** theo chuyên khoa tiếng Việt/cơ sở, **Đặt lịch khám** (chọn ngày và khung 30 phút còn trống), **Lịch hẹn** (hủy/đổi lịch/mở mã QR đặt cọc), **Đặt cọc**, **Lịch sử khám**, **Kết quả & đơn thuốc**, **Nhắc lịch**, **Nhắc uống thuốc**, **Chỉ số sức khỏe** (`weight`, `height`, `heart_rate`, `blood_pressure`, `blood_glucose`) và **Thông báo**.
- **Bác sĩ (`doctor@local.test`):** Quản lý **Lịch làm việc** (tạo/sửa/hủy ca), duyệt/từ chối **Lịch hẹn được phân công**, tạo/cập nhật/hoàn tất **Bệnh án**, kê **Đơn thuốc** và tạo **Chỉ định tái khám**.
- **Quản trị viên (`admin@local.test`):** CRUD **Chuyên khoa**, quản lý **Đội ngũ bác sĩ** (tạo/sửa/khóa-mở khóa), quản lý **Tài khoản bệnh nhân** (khóa/mở khóa), và cấu hình/đối soát **Đặt cọc & VietQR**.

### Android (`patient@local.test`)

- Đăng nhập/đăng ký và đóng mở lại app để kiểm tra lưu session mã hóa.
- **Trang chủ**, **Tìm bác sĩ**, **Đặt lịch khám** (chọn bác sĩ → chọn ngày → chọn khung giờ 30 phút → đặt lịch → mở mã QR đặt cọc).
- **Lịch hẹn** (xem danh sách, hủy/đổi lịch, xem/xác nhận đặt cọc VietQR), **Lịch sử khám & Kết quả/Đơn thuốc**, **Nhắc lịch & Nhắc uống thuốc**, **Chỉ số sức khỏe**, **Thông báo**, **Hồ sơ cá nhân**.

## Bảo mật và phân quyền

- Xác thực bằng **Bearer token** trả về từ `/api/v1/auth/login` (Web lưu tại `sessionStorage`, Android lưu tại `EncryptedSharedPreferences`); mật khẩu băm bằng PBKDF2-HMAC-SHA256 và giới hạn số lần đăng nhập sai (`429 Retry-After`).
- Phân quyền được backend kiểm soát nghiêm ngặt theo vai trò (`patient`, `doctor`, `admin`); mọi thao tác nhạy cảm đều ghi nhật ký `audit` trong cùng transaction.

## Xử lý sự cố & quản lý Docker

- **Không kết nối được backend (`Connection refused`):** Kiểm tra Docker Desktop đang chạy, xác nhận `docker compose ps` mở cổng `8080` và kiểm tra log qua `docker compose logs -f backend`. Trên Android Emulator luôn dùng `http://10.0.2.2:8080`.
- **Android Gradle lỗi phiên bản Java:** Đổi Gradle JDK sang **JDK 17** hoặc **JDK 21** (không dùng JDK 25).
- **Dữ liệu trống hoặc thiếu lịch khám:** Chạy lại `.\tools\seed-dev.ps1`.
- **Dừng container nhưng giữ dữ liệu SQLite:**

```powershell
docker compose down
```

- **Xóa toàn bộ database Docker và khởi tạo lại từ đầu (thao tác destructive):**

```powershell
docker compose down -v
docker compose up -d --build
```
