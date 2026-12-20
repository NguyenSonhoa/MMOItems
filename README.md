# MMOItems 6.10.1 cho Paper 26.3

Bản dùng nội bộ dựa trên [mã nguồn Phoenix Development](https://gitlab.com/phoenix-dvpmt/mmoitems/-/tree/30206018fdf923e591775559f8b9ebd697387da6).
Giữ nguyên [giấy phép](LICENSE) của tác giả. Xem [nhật ký thay đổi](CHANGELOG.md) trước khi cài.

### Kiểm tra bản R1 trên Leaf 26.3

Nếu log báo `zip END header not found` rồi báo thiếu `MythicLib`, hãy kiểm tra từng JAR.
Lỗi ZIP có thể đến từ bất kỳ JAR nào. MMOItems cần MythicLib để khởi động.

1. Dừng máy chủ và sao lưu hai JAR cùng thư mục dữ liệu.
2. Gói ZIP của Release R1 đã có thư mục `plugins/`. Giải nén ở thư mục gốc máy chủ.
   Giữ đúng một JAR cho mỗi plugin ngay trong `plugins/`, tránh lồng thành `plugins/plugins/`.
3. Từ thư mục mã nguồn, dùng JDK 25 chạy lệnh dưới đây với đường dẫn đến thư mục plugin.

```sh
java tools/KiemTraJar.java /duong-dan-may-chu/plugins
```

Công cụ chỉ đọc các JAR trực tiếp trong thư mục, kiểm tra khả năng mở tệp và đọc mô tả plugin.
Với MMOItems và MythicLib, công cụ còn kiểm tra trùng tên và so SHA-256 với đúng hai JAR
đã phát hành ở R1. Bản tự biên dịch có thể khác SHA-256 dù vẫn hoạt động.
Mã thoát `0` cho biết kiểm tra đạt, `1` báo lỗi tệp hoặc sai bộ JAR và `2` báo thiếu thư mục.
Sau khi sửa xong, khởi động lại máy chủ để nạp cả hai plugin.

### Dựng hai JAR

Dùng JDK 25, Maven 3.9 và Python 3.9 trở lên. Đặt `JAVA_HOME` tới JDK 25.
Cần các API tích hợp do dự án gốc khai báo trong Maven. Kho này không chứa JAR phụ thuộc.

```sh
mvn -B verify
python tools/build_mythiclib_26_3.py
```

Chạy theo thứ tự trên vì Maven dọn thư mục `target` khi khởi tạo.
Maven chạy MockBukkit, rồi đóng gói `target/MMOItems-6.10.1-paper26.3-r1.jar`.
Module Paper dùng API 26.3 build 277. Phần dùng chung giữ API Spigot và mức `api-version` cũ
để các ánh xạ tên cũ tiếp tục hoạt động.

Script tạo `target/paper-26.3/MythicLib-1.7.1-paper26.3-r1.jar` trong bước riêng.
Script tải mã nguồn bộ chuyển đổi từ GitLab, MythicLib #108 từ Phoenix và Paper #277 từ PaperMC,
kiểm SHA-256 từng đầu vào, rồi dùng Paperclip để chuẩn bị thư viện biên dịch trong thư mục tạm.
Chỉ nội dung lớp `VersionWrapper_26_1_2$CraftNBTItem` khác bản #108. Script không khởi động máy chủ.

### Kiểm thử Paper cục bộ

Dùng máy chủ Paper 26.3 #277 cô lập với dữ liệu mẫu mặc định và hai JAR trên.
Để dựng công cụ kiểm thử, chạy `./tools/qa/build.ps1 -PaperLibraries <đường-dẫn-tới-thư-mục-libraries-của-Paper>`
bằng PowerShell trên Windows. Chỉ đặt `target/qa/MMOItemsQA.jar` trên máy thử cục bộ.
Sau khi khởi động, chạy lần lượt `miqa`, `mi reload`, đợi tải xong rồi chạy lại `miqa` trong console.
Kiểm tra hai dòng `MIQA PASS`, lần sau có `previous=true` và số công thức giữ nguyên.
Gỡ công cụ kiểm thử khi xong.

## Tài liệu dự án gốc

### Useful Links

- Purchase the plugin here: https://www.spigotmc.org/resources/mmoitems.39267/
- Development builds: https://phoenixdevt.fr/devbuilds
- Official documentation: https://gitlab.com/phoenix-dvpmt/mmoitems/-/wikis/home
- Discord Support: https://phoenixdevt.fr/discord
- Other plugins: https://www.spigotmc.org/resources/authors/indyuce.253965/

### Using MMOItems as dependency

Register the PhoenixDevelopment public repository:

```
<repository>
    <id>phoenix</id>
    <url>https://nexus.phoenixdevt.fr/repository/maven-public/</url>
</repository>
```

And then add both `MythicLib-dist` and `MMOItems-API` as dependencies:

```
<dependency>
    <groupId>io.lumine</groupId>
    <artifactId>MythicLib-dist</artifactId>
    <version>1.6.2-SNAPSHOT</version>
    <scope>provided</scope>
    <optional>true</optional>
</dependency>

<dependency>
    <groupId>net.Indyuce</groupId>
    <artifactId>MMOItems-API</artifactId>
    <version>6.9.5-SNAPSHOT</version>
    <scope>provided</scope>
</dependency>
```
