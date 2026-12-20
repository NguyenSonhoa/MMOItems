# Nhật ký thay đổi MMOItems

## 2026-12-20 · Kiểm tra cài đặt Leaf 26.3

- Thêm `tools/KiemTraJar.java` để xác định tên JAR không đọc được, phát hiện bản thiếu hoặc trùng và đối chiếu SHA-256 của MMOItems cùng MythicLib với Release R1.
- Trên Leaf 26.3 build 39 cục bộ, bản MythicLib bị cắt ngắn gây lỗi ZIP rồi lỗi thiếu phụ thuộc. Sau khi thay bằng JAR nguyên vẹn, cả bốn lượt kiểm tra vật phẩm trước và sau `/mi reload` qua hai lần khởi động đều đạt. Lần chạy cuối chỉ với hai JAR cũng nạp được 45 loại vật phẩm.
- Giữ nguyên mã plugin, hai JAR và tag R1. Chưa triển khai lên TEST hoặc MAIN.

## 2026-12-20 · 6.10.1-paper26.3-r1

### Tương thích Paper 26.3

- Dựa trên [MMOItems 30206018](https://gitlab.com/phoenix-dvpmt/mmoitems/-/commit/30206018fdf923e591775559f8b9ebd697387da6). Tách API Paper 26.3 khỏi phần biên dịch Spigot. Kiểm tra khả năng ghi và đọc lại NBT bằng vật phẩm tạm trước khi nạp công thức. Nếu MythicLib thiếu hàm chuyển đổi, plugin dừng sớm và báo cần thay bản phù hợp.
- Dựng MythicLib đi kèm từ bản 1.7.1 #108 và [mã nguồn 9a37da47](https://gitlab.com/phoenix-dvpmt/mythiclib/-/commit/9a37da4709181f47bf91ea3269d1fb748f62d61e). Đổi lời gọi `asCraftMirror` thành `asBukkitMirror` trong bước tạo vật phẩm từ NBT. Bản gốc lỗi khi đăng ký công thức trên Paper 26.3.
- Khi đặt thời gian sử dụng, giữ động tác uống, âm thanh, hạt và hiệu ứng sẵn có. Sửa lỗi xử lý `{name}` trong bộ định dạng Paper. Bổ sung tên hiệu ứng Hơi thở của ốc anh vũ cho ngôn ngữ mặc định và tiếng Việt.
- Bỏ qua thống kê tùy chọn khi MythicLib không còn hàm khởi tạo bStats cũ. Không đổi cơ chế lưu dữ liệu, chỉ số hay giá vật phẩm.

### Cài đặt

- Dùng Java 25 và Paper 26.3. Sao lưu JAR, cấu hình và dữ liệu hiện có trước khi thay. Khi máy chủ đã dừng, thay hai JAR cũ bằng đúng một bản MMOItems và một bản MythicLib trong gói, giữ nguyên thư mục dữ liệu rồi khởi động lại. Không cần chuyển đổi dữ liệu.
- MythicLib đi kèm chỉ dành cho Paper 26.3. Phiên bản trong `plugin.yml` vẫn là `1.7.1-SNAPSHOT`. Đối chiếu tên tệp và SHA-256 trong gói. Nếu máy chủ đã dùng bản MythicLib khác, kiểm tra các plugin dùng chung trước khi thay.

### Kiểm thử và triển khai

- Maven trên JDK 25, MockBukkit 4.134.1 và JUnit 6.1.3 chạy 3 test, đạt 3, lỗi 0, bỏ qua 0. Kiểm tra JAR và chạy trên Paper 26.3 build 277 cục bộ.
- Tạo `SWORD:KATANA`, ghi và xóa thẻ tùy chỉnh, tuần tự hóa và đọc lại sau `/mi reload`. Kiếm giữ đủ 13 thẻ gốc, phẩm RARE, sát thương 7 và mô tả. Danh sách giữ 35 công thức tùy chỉnh và 2 công thức ẩn. Xô sữa dùng trong 0,75 giây giữ âm thanh, động tác uống và hiệu ứng.
- Máy thử không cài MMOCore. Sáu mẫu dùng chỉ số mở rộng và ba kỹ năng mặc định của MythicLib (`AMBERS`, `NEPTUNE_GIFT`, `SNEAKY_PICKY`) báo thiếu khi khởi động. Chưa kiểm tra toàn bộ bộ plugin Tu Tiên hoặc thao tác từ client.
- Chưa triển khai hay khởi động lại TEST và MAIN.
