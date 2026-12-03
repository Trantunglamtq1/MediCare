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
schema có phiên bản, dữ liệu giả lập và kiểm tra tích hợp. Backend Java 21/Spring Boot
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
