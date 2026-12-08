# MediCare Android

Android patient client dùng Kotlin/Jetpack Compose và gọi backend thật.

## Build bằng Android Studio

1. Mở Android Studio, chọn **Open** và trỏ tới thư mục `E:\Medicare\android`
   (không chọn thư mục `app`).
2. Vào **File → Settings → Languages & Frameworks → Android SDK**:
   - cài Android SDK Platform 35;
   - cài Android SDK Build-Tools;
   - cài Android SDK Platform-Tools;
   - cài Android Emulator và tạo một emulator API 35.
3. Vào **File → Settings → Build, Execution, Deployment → Gradle** và chọn JDK
   17. Android module compile với Java/Kotlin target 17; JDK 25 chỉ dùng cho backend.
4. Bấm **Sync Project with Gradle Files**. Android Studio sẽ tải Gradle/plugin và
   dependency từ Google Maven/Maven Central.
5. Khởi động backend ở máy host tại port 8080, chọn emulator rồi bấm **Run**.
   Emulator truy cập máy host bằng `http://10.0.2.2:8080`.

## Vì sao trước đó không build được

- **Gradle wrapper** là các file `gradlew`, `gradlew.bat` và `gradle/wrapper/*`
  đi cùng repository, giúp mọi máy dùng đúng phiên bản Gradle. Project hiện chưa
  có các file này.
- **Global Gradle** là lệnh `gradle`/`gradle.bat` cài trên máy. Khi không có
  wrapper thì terminal không có lệnh để chạy `assembleDebug`.
- **Android SDK** là bộ platform/build-tools/emulator để biên dịch và chạy APK;
  Android Studio là IDE, không đồng nghĩa SDK đã được cài đủ.

Project đã có Gradle Wrapper. Nếu muốn chạy bằng terminal:

```powershell
cd E:\Medicare\android
.\gradlew.bat assembleDebug
```

Không cần cài Gradle global sau khi project có wrapper; chỉ cần Sync rồi Run. Nếu
Android Studio báo thiếu SDK, mở SDK Manager và cài đúng API 35 như các bước trên.

## API base URL

- Android Emulator: `http://10.0.2.2:8080`.
- Thiết bị thật: đổi `ApiEnvironment` sang địa chỉ LAN của máy chạy backend, ví dụ
  `http://192.168.1.10:8080`, và cho phép firewall port 8080.

## Thao tác thật và session

Sau khi đăng nhập, app gửi Bearer token tới backend; token được lưu trong
`EncryptedSharedPreferences`. Token hết hạn hoặc backend trả 401 sẽ xoá session và đưa người
dùng về màn đăng nhập. Các lỗi 400/401/403/404/409/429/5xx và lỗi mạng đều được hiển thị bằng
tiếng Việt.

Các màn patient có thao tác ghi thật gồm cập nhật hồ sơ, đặt/huỷ lịch, cài đặt nhắc lịch, tạo/dừng
nhắc thuốc, ghi nhận đã uống và đánh dấu thông báo đã đọc. Dữ liệu được backend ghi vào SQLite;
hãy chạy `tools/seed-dev.ps1` ở thư mục gốc một lần để tạo dữ liệu test, sau đó không cần gen lại
nếu volume Docker `medicare-data` vẫn còn.
