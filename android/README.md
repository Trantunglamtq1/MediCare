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
   17 hoặc JDK 25. Android module hiện compile với Java/Kotlin target 17.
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

Nếu muốn chạy bằng terminal, cần bổ sung wrapper sau khi Gradle đã sẵn sàng:

```powershell
cd E:\Medicare\android
gradle wrapper --gradle-version 8.9
.\gradlew.bat assembleDebug
```

Nếu chỉ dùng Android Studio, không cần cài Gradle global sau khi project có wrapper;
chỉ cần Sync rồi Run. Nếu Android Studio báo thiếu SDK, mở SDK Manager và cài đúng
API 35 như các bước trên.

## API base URL

- Android Emulator: `http://10.0.2.2:8080`.
- Thiết bị thật: đổi `ApiEnvironment` sang địa chỉ LAN của máy chạy backend, ví dụ
  `http://192.168.1.10:8080`, và cho phép firewall port 8080.
