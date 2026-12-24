# Cafe Order – Ứng dụng Android đặt món cho quán cà phê

Kotlin · Room (SQLite) · MVVM · giao diện XML + ViewBinding · chạy hoàn toàn offline.

## Cách mở và chạy
1. Cài **Android Studio** bản mới (Koala 2024.1 trở lên) và dùng JDK 17 (có sẵn trong Android Studio).
2. `File ▸ Open…` chọn thư mục **CoffeeOrderApp** (thư mục chứa `settings.gradle.kts`).
3. Chờ Gradle Sync xong (lần đầu cần mạng để tải thư viện).
4. Chọn máy ảo (Device Manager ▸ Create Device, API 24 trở lên) hoặc cắm điện thoại, bấm **Run ▶**.

## Tài khoản dùng thử (tạo sẵn ở lần chạy đầu)
| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Quản trị viên | admin | admin123 |
| Nhân viên | nhanvien | nhanvien123 |
| Khách hàng | khach | khach123 |

Khách mới có thể tự đăng ký ở màn hình đăng nhập.

## Chức năng
- **Khách hàng**: đăng ký/đăng nhập, xem thực đơn có ảnh theo danh mục, tìm món, bấm vào món để xem chi tiết, thêm vào giỏ (chọn số lượng), đặt món (ăn tại chỗ chọn bàn / mang đi), xem lịch sử và trạng thái đơn.
- **Nhân viên**: xem danh sách đơn (lọc theo trạng thái), xác nhận, chuyển sang đang chế biến, hoàn thành, thanh toán, hủy đơn.
- **Quản trị viên**: quản lý món (kèm chọn ảnh từ thư viện), danh mục, bàn, tài khoản nhân viên; thống kê doanh thu theo ngày (30 ngày) và theo tháng (12 tháng).
- Nút **Đăng xuất** nằm ở góc phải thanh tiêu đề.

## Cấu trúc mã nguồn (`app/src/main/java/com/quang/coffeeorder`)
| Thư mục | Nội dung |
|---|---|
| `data/` | Entity, DAO, `AppDatabase`, Repository (interface + cài đặt), dữ liệu mẫu |
| `domain/` | `Account` (lớp trừu tượng) và `Customer`/`Staff`/`Admin`; `Cart`, `CartItem` |
| `ui/` | `MainActivity`, ViewModel, Fragment, adapter dùng chung |
| `util/` | Băm mật khẩu SHA-256, định dạng tiền và ngày |

Ánh xạ với thiết kế Phase 1: 6 bảng `users`, `categories`, `products`, `dining_tables`, `orders`, `order_items`.

## Ghi chú
- Muốn đặt lại dữ liệu mẫu: gỡ app khỏi máy ảo (hoặc `Clear storage`) rồi chạy lại.
- Ảnh món được sao chép vào bộ nhớ trong của app và hiển thị bằng thư viện Coil. Món dữ liệu mẫu chưa có ảnh nên hiện hình ly cà phê mặc định; vào tab **Món ▸ Sửa** để chọn ảnh (trên máy ảo, kéo thả ảnh vào cửa sổ máy ảo để có ảnh trong thư viện).
- Không xóa được bàn đang có khách, danh mục còn món, hoặc món đã nằm trong đơn hàng (hãy tắt "Còn món").
