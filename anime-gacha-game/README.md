# Anime Gacha Realm — Hệ thống Quản lý Bộ sưu tập Thẻ Gacha (Client/Server)

Dự án Java Desktop hoàn chỉnh bao gồm ứng dụng **Client/Server** sử dụng Socket TCP/IP, lập trình đa luồng (Multi-threading), giao diện JavaFX đẹp mắt, kết nối cơ sở dữ liệu PostgreSQL, các biện pháp bảo mật như hashing mật khẩu, mã hóa dữ liệu nhạy cảm, cơ chế phân quyền người dùng (Admin/User), import/export danh mục dạng XML và dashboard thống kê trực quan.

## 🛠 Yêu cầu hệ thống & Thư viện sử dụng
- Java SDK 17
- Maven 3.x
- PostgreSQL Database
- **JavaFX**: Giao diện người dùng
- **Gson**: Tuần tự hóa JSON truyền qua Socket
- **PostgreSQL JDBC Driver**: Kết nối DB

---

## 🔑 Tài khoản thử nghiệm mặc định
Hệ thống tự động khởi tạo các tài khoản sau khi server khởi chạy:
- **Tài khoản Admin (Toàn quyền quản lý)**:
  - Username: `admin`
  - Password: `admin123`
- **Tài khoản Người chơi thông thường**:
  - Username: `user1`
  - Password: `user123`

---

## 🚀 Hướng dẫn Cài đặt & Chạy ứng dụng

### Bước 1: Khởi tạo Cơ sở dữ liệu PostgreSQL
1. Đảm bảo rằng PostgreSQL đang chạy trên máy của bạn.
2. Tạo một cơ sở dữ liệu trống tên là `gacha_db`.
3. Chạy các lệnh SQL khởi tạo bảng và dữ liệu mẫu có trong file [init_database.sql](file:///c:/Users/Admin/.gemini/antigravity-ide/scratch/anime-gacha-game/init_database.sql):
   ```sql
   -- Sử dụng công cụ pgAdmin hoặc terminal psql để thực thi file init_database.sql
   ```

### Bước 2: Cấu hình Hệ thống
Bạn có thể thay đổi các thông số kết nối cơ sở dữ liệu và cổng chạy server trong file [config.properties](file:///c:/Users/Admin/.gemini/antigravity-ide/scratch/anime-gacha-game/src/main/resources/config.properties).

### Bước 3: Chạy ứng dụng Server
Chạy lệnh Maven dưới đây tại thư mục gốc của dự án để khởi động Game Server:
```bash
mvn exec:java -Dexec.mainClass="com.gacha.server.GameServer"
```
Server sẽ tự động khởi chạy và lắng nghe kết nối tại cổng cấu hình (mặc định là `9020`).

### Bước 4: Chạy ứng dụng Client
Mở một terminal khác tại thư mục gốc của dự án và chạy ứng dụng Client:
```bash
mvn javafx:run
```
Giao diện đăng nhập sẽ hiển thị. Bạn có thể đăng nhập bằng tài khoản mẫu `admin`/`admin123` hoặc tự tạo tài khoản mới qua chức năng đăng ký.

---

## 🌟 Các tính năng chính của hệ thống

1. **🔒 Bảo mật & Xác thực**:
   - Xác thực đăng nhập bằng mật khẩu băm bảo mật.
   - Mã hóa dữ liệu nhạy cảm (Email, Số điện thoại) bằng giải thuật AES trước khi lưu xuống Database.
   - Khóa tài khoản tạm thời trong `15 phút` nếu đăng nhập sai quá `5 lần` liên tiếp.
2. **👥 Phân quyền vai trò (Role-based UI/Access Control)**:
   - **User Role**: Tham gia chat lounge, quay gacha thẻ bài, sắp xếp đội hình, so tài vượt ải, xem bảng xếp hạng.
   - **Admin Role**: Sở hữu toàn bộ quyền của User kèm theo các tab quản lý độc quyền:
     - **Dashboard**: Biểu đồ hình tròn tỷ lệ độ hiếm, biểu đồ cột thống kê các Path (Vận mệnh) và các chỉ số tổng quan hệ thống.
     - **Card Management**: Quản lý CRUD (Thêm, Sửa, Xoá, Tìm kiếm, Lọc, Phân trang) danh mục thẻ bài mẫu của server.
     - **User Management**: Quản lý CRUD (Thêm, Sửa, Xoá, Tìm kiếm, Phân trang, Phân quyền) các tài khoản người chơi.
     - **Import/Export XML**: Xuất danh mục thẻ bài mẫu ra XML để sao lưu hoặc Nhập danh mục thẻ bài hàng loạt thông qua file XML.
3. **📊 Ghi log hệ thống (System Audit Logs)**:
   - Toàn bộ thao tác nhạy cảm (đăng nhập, tạo/xóa thẻ, thay đổi số ngọc,...) đều được lưu trữ vào bảng `system_logs` để dễ dàng kiểm toán.
