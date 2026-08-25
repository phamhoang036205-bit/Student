# Quản lý trung tâm dịch vụ sinh viên đại học — Đề 5

Bài tập lớn môn Cơ sở dữ liệu: từ mô tả yêu cầu → **mô hình EER** → **mô hình dữ liệu
hướng đối tượng** (áp 5 quy tắc chuyển đổi) → **chương trình Java + MongoDB**.

Trung tâm dịch vụ sinh viên tiếp nhận yêu cầu hỗ trợ của sinh viên (xin giấy xác nhận,
mượn thiết bị học tập, tư vấn học vụ), phân công nhân viên xử lý theo đúng bộ phận, và
phản hồi kết quả cho sinh viên.

**Tài liệu kèm theo:**

| File | Nội dung |
|---|---|
| [`../EER part 1/quanly.drawio`](../EER%20part%201/quanly.drawio) | Mô hình EER — 6 thực thể, 7 quan hệ, 3 chuyên biệt hoá |
| [`../Object-Oriented Model/Object-Oriented Data Model.drawio`](../Object-Oriented%20Model/Object-Oriented%20Data%20Model.drawio) | Mô hình hướng đối tượng, có ghi rõ quy tắc nào áp vào đâu |
| [`DEMO.md`](DEMO.md) | Kịch bản trình bày — 8 luồng bấm phím theo thứ tự |

**Mục lục**

- [Yêu cầu môi trường](#yêu-cầu-môi-trường)
- [Chạy chương trình](#chạy-chương-trình)
- [Cấu hình kết nối](#cấu-hình-kết-nối)
- [Cấu trúc mã nguồn](#cấu-trúc-mã-nguồn)
- [Áp dụng 5 quy tắc chuyển đổi](#áp-dụng-5-quy-tắc-chuyển-đổi-eer--hướng-đối-tượng)
- [Ba cây kế thừa](#ba-cây-kế-thừa)
- [Đa hình được dùng ở đâu](#đa-hình-được-dùng-ở-đâu)
- [Quy tắc nghiệp vụ](#quy-tắc-nghiệp-vụ-được-kiểm-tra)
- [Chức năng](#chức-năng)
- [Lưu trữ trên MongoDB](#lưu-trữ-trên-mongodb)

## Yêu cầu môi trường

- **JDK 17 trở lên** (đã kiểm tra trên JDK 24)
- **MongoDB đang chạy** — mặc định `mongodb://127.0.0.1:27017` (đã kiểm tra trên MongoDB 6.0)
- **Maven** — dự án dùng `pom.xml`, chỉ khai một dependency `mongodb-driver-sync-5.2.1`
  (Maven tự kéo theo `mongodb-driver-core` và `bson`). Mở bằng NetBeans thì **không cần
  cài Maven riêng** vì NetBeans có sẵn Maven đi kèm.

> **Lần biên dịch đầu tiên cần mạng** để Maven tải thư viện về `~/.m2`. Từ lần sau lấy
> trong cache nên chạy offline được.

Kiểm tra MongoDB trên Windows:

```powershell
Get-Service MongoDB        # xem trạng thái
Start-Service MongoDB      # khởi động nếu đang Stopped (cần quyền Administrator)
```

> Dùng `127.0.0.1` chứ không phải `localhost`: trên Windows `localhost` phân giải ra
> IPv6 `::1` trước, mà MongoDB thường chỉ lắng nghe IPv4 nên sẽ chờ vô ích.

## Chạy chương trình

**Windows** — nhấp đôi `run.bat`. Nó mở một cửa sổ PowerShell rồi chạy `run.ps1` trong
đó; `run.ps1` mới là script làm việc thật: đặt UTF-8, tự tạo `config.properties` nếu
chưa có, biên dịch rồi chạy. Chỉ in thông báo khi có vấn đề.

Chạy trực tiếp `run.ps1` cũng được:

```powershell
powershell -ExecutionPolicy Bypass -File run.ps1
```

> **Vì sao phải qua PowerShell mà không chạy thẳng trong `cmd.exe`?**
>
> Hiển thị tiếng Việt cần đủ hai điều kiện: **codepage UTF-8** (`chcp 65001`) và
> **font console có glyph tiếng Việt**. Cửa sổ `cmd.exe` dùng font raster `Terminal`,
> font này không có dải Vietnamese Extended (U+1EA0–U+1EF9) nên `ả ế ị ụ` ra dấu hỏi
> — trong khi `â ê ô` (thuộc Latin-1) vẫn hiện được, tạo ra kiểu lỗi lẫn lộn
> `Qu?n ly sinh viên`.
>
> Đã thử đổi font của `cmd.exe` bằng nhiều cách và **đều không được**: ghi
> `FaceName=Consolas` vào `HKCU\Console`, vào profile riêng của `cmd.exe`, thêm cả
> `FontSize`, tạo profile theo tiêu đề cửa sổ, và gọi `SetCurrentConsoleFontEx`.
> Kiểm tra bằng `GetCurrentConsoleFontEx` thì cửa sổ `cmd.exe` luôn báo
> `Terminal 8x12`, còn cửa sổ PowerShell báo `Consolas 8x16`.
>
> Vì vậy cách chắc chắn nhất là chạy trong cửa sổ PowerShell. Nếu vẫn lỗi font, đặt
> tay: chuột phải thanh tiêu đề → **Properties** → tab **Font** → **Consolas**.

**Mở bằng NetBeans** — `File > Open Project` rồi chọn thư mục `StudentServiceCenter`.
NetBeans nhận ra `pom.xml` và tự cấu hình classpath, không phải khai thư viện bằng tay.
Nhấn **F6** để chạy.

> Cửa sổ **Output** của NetBeans có thể hiện sai tiếng Việt. Khắc phục: `Tools > Options
> > Miscellaneous > Output` đặt font **Consolas**, và thêm `-J-Dfile.encoding=UTF-8` vào
> file `etc/netbeans.conf`. Chạy bằng `run.bat` thì không gặp vấn đề này.

**Dòng lệnh thủ công** bằng Maven:

```bat
mvn package                                          :: biên dịch, gói vào target\
java -Dstdout.encoding=UTF-8 -jar target\student-service-center.jar
mvn exec:java                                        :: hoặc chạy thẳng, không cần gói
```

`mvn package` tạo `target\student-service-center.jar` đã gộp sẵn driver MongoDB bên
trong, nên nộp bài chỉ cần một file jar đó.

### Lần chạy đầu

Nếu database còn trống, chương trình nạp **dữ liệu mẫu** rồi ghi luôn vào MongoDB, nên
có thể demo ngay mà không phải nhập tay:

| | Số lượng |
|---|---|
| Sinh viên | 5 |
| Nhân viên | 3 (2 Hành chính, 1 Hỗ trợ kỹ thuật) |
| Thiết bị | 5 (1 cái đang *Hỏng*, 2 cái *Đã cho mượn*) |
| Loại yêu cầu | 4 |
| Yêu cầu | 7 — trải đủ 4 trạng thái, trong đó **1 cái quá hạn** |
| Phản hồi | 3 |
| Phiếu mượn | 2 — trong đó **1 cái trễ hẹn** |

Dữ liệu mẫu dùng ngày tương đối (`hôm nay - 6 ngày`…) nên phần cảnh báo quá hạn và trễ
hẹn luôn có số liệu thật, bất kể chạy ngày nào.

Từ lần sau, dữ liệu được nạp lại từ database.

Nếu **không kết nối được**, chương trình dừng ngay và in hướng dẫn khắc phục kèm URI
đang dùng — không chạy tiếp ở chế độ mất dữ liệu.

## Cấu hình kết nối

Chuỗi kết nối **không nằm trong mã nguồn**. [`CauHinh`](src/main/java/qltt/util/CauHinh.java) đọc
theo thứ tự ưu tiên giảm dần, dùng cái nào tìm thấy trước:

| # | Nguồn | Cách khai |
|---|---|---|
| 1 | Tham số dòng lệnh | `run.bat mongodb://192.168.1.10:27017 ten_db` |
| 2 | Biến môi trường | `set MONGODB_URI=...` và `set MONGODB_DB=...` |
| 3 | Thuộc tính hệ thống | `java -Dmongodb.uri=... -Dmongodb.db=...` |
| 4 | File `config.properties` | copy từ `config.properties.example` rồi sửa |

**Không có giá trị mặc định.** Hết cả 4 nguồn mà chưa khai thì chương trình **dừng
ngay** kèm hướng dẫn, chứ không tự đoán URI hộ — thà dừng còn hơn âm thầm kết nối vào
một database không phải cái mình muốn.

URI và tên database được lấy **độc lập** với nhau, nên trộn nguồn cũng được — ví dụ URI
lấy từ `config.properties` còn tên database lấy từ biến môi trường.

`run.bat` **tự tạo `config.properties` từ file mẫu** ở lần chạy đầu, nên nhấp đôi là
chạy được luôn. Nếu chạy tay thì copy trước:

```bat
copy config.properties.example config.properties
```

`config.properties` đã được `.gitignore` bỏ qua, nên nếu URI có mật khẩu thì mật khẩu
không bị commit. Bản mẫu `config.properties.example` thì có commit để người khác biết
cần khai những khoá nào.

### Ba hằng số còn lại trong `CauHinh` là gì

Trong [`CauHinh`](src/main/java/qltt/util/CauHinh.java) vẫn còn các hằng số như `"MONGODB_URI"`,
`"mongodb.uri"`, `"config.properties"`. Đây là **tên chỗ chứa** cấu hình, không phải
giá trị cấu hình — chúng buộc phải nằm trong mã nguồn, vì muốn đọc được file thì trước
hết phải biết file tên gì. Không còn hằng số nào chứa URI hay tên database thật.

Khi kết nối được, chương trình vào thẳng menu, không in gì thêm. Chỉ khi **có lỗi**
mới in thông báo, kèm URI và nguồn cấu hình đang dùng để tiện chẩn đoán.

**Mật khẩu luôn được ẩn** khi in ra màn hình hoặc trong thông báo lỗi —
`mongodb://sinhvien:matkhau@host:27017` hiện thành `mongodb://sinhvien:****@host:27017`.

### Vì sao dùng `.properties` mà không phải `.env`

`.properties` là định dạng cấu hình chuẩn của Java, đọc được bằng
[`java.util.Properties`](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Properties.html)
có sẵn trong thư viện chuẩn từ Java 1.0. Spring Boot cũng dùng chính nó
(`application.properties`).

`.env` xuất phát từ hệ sinh thái Node.js / Python (thư viện `dotenv`). Java **không
đọc được `.env` sẵn** — muốn dùng phải thêm thư viện ngoài như `dotenv-java`, hoặc tự
viết hàm phân tích cú pháp. Với bài này thì không đáng: thứ mà `.env` hướng tới là đưa
cấu hình vào **biến môi trường**, mà chương trình đã đọc trực tiếp biến môi trường
`MONGODB_URI` / `MONGODB_DB` ở mức ưu tiên số 2 rồi.

Nên nếu muốn dùng kiểu `.env`, chỉ cần set biến môi trường từ shell là xong, không cần
file:

```bat
set MONGODB_URI=mongodb://127.0.0.1:27017
set MONGODB_DB=qltt_trungtam_dichvu
run.bat
```

## Cấu trúc mã nguồn

28 file `.java`, chia 6 tầng:

```
src/main/java/qltt/
├── Main.java              điểm khởi động, mở kết nối, nạp dữ liệu ban đầu
├── model/                 13 class + 3 enum + interface CoMa
│                          → hiện thực mô hình hướng đối tượng
├── repo/                  Repository<T> generic + InMemoryRepository
├── service/               TrungTamService (quy tắc nghiệp vụ), NghiepVuException
├── persistence/           MongoStore (lưu/nạp MongoDB), LuuTruException
├── ui/                    ConsoleMenu — giao diện dòng lệnh
└── util/                  CauHinh (cấu hình kết nối), InputHelper (nhập có
                           kiểm tra), DuLieuMau (dữ liệu demo)

pom.xml                    khai báo dependency + cách đóng gói (Maven)
target/                    kết quả biên dịch, Maven tự tạo — không commit
config.properties.example  bản mẫu cấu hình kết nối
run.ps1                    biên dịch + chạy (script chính)
run.bat                    mở cửa sổ PowerShell rồi gọi run.ps1
```

Chiều phụ thuộc luôn một chiều, không có vòng:

```
        ┌──────────── ui ────────────┐
        │             │              │
        ↓             ↓              ↓
     service    persistence        util
        │             │
        ↓             ↓
      repo  ────→  model  ←─────────┘
```

`model/` không import tầng nào khác — hoàn toàn độc lập, đúng tinh thần của mô hình dữ
liệu. `repo/` chỉ phụ thuộc vào interface `CoMa`.

Đối tượng nằm trong bộ nhớ khi chương trình chạy (qua `Repository<T>`), MongoDB là
nơi lưu bền. `MongoStore` là **ranh giới duy nhất** biết tới MongoDB — `model/`,
`repo/`, `service/` và `ui/` không import gói `com.mongodb` nào. Nhờ vậy muốn đổi sang
cách lưu khác (file, SQL) thì chỉ cần thay một class.

## Áp dụng 5 quy tắc chuyển đổi EER → hướng đối tượng

| Quy tắc | Nội dung | Hiện thực trong code |
|---|---|---|
| **QT1** | Thực thể → class | 6 thực thể (`SinhVien`, `YeuCau`, `LoaiYeuCau`, `NhanVien`, `PhanHoi`, `ThietBi`) + lớp cha `NguoiDung` |
| **QT2** | Thuộc tính → field `private` + getter/setter | Toàn bộ model; khóa chính lộ ra qua `CoMa.getMa()` |
| **QT3** | Quan hệ 1:N → phía N giữ tham chiếu đơn, phía 1 giữ `List` | `YeuCau.nguoiGui / nguoiXuLy / loai` ↔ `SinhVien.dsYeuCau`, `NhanVien.dsYeuCau`, `LoaiYeuCau.dsYeuCau`, `YeuCau.dsPhanHoi` |
| **QT4** | Quan hệ N:M → class trung gian | `PhieuMuon` khử cả `LIEN_QUAN` (YeuCau–ThietBi) và `DUOC_MUON_BOI` (ThietBi–SinhVien) |
| **QT5** | Thuộc tính của quan hệ → chuyển sang class phía N | `YeuCau.trangThai` (vốn thuộc quan hệ `XU_LY`); `PhieuMuon.ngayMuon / ngayTraDuKien / ngayTraThucTe` |
| **+** | Chuyên biệt hoá / tổng quát hoá → kế thừa | 3 cây kế thừa, lớp cha `abstract` |

## Ba cây kế thừa

```
NguoiDung (abstract)          YeuCau (abstract)              NhanVien (abstract)
├── SinhVien                  ├── HocVu        (hạn 5 ngày)  ├── HoTroKyThuat
└── NhanVien (abstract)        ├── GiayTo       (hạn 3 ngày)  └── HanhChinh
                              └── MuonThietBi  (hạn 1 ngày)
```

`NguoiDung → NhanVien → HoTroKyThuat` là ví dụ kế thừa **hai tầng**.

## Đa hình được dùng ở đâu

| Phương thức | Nơi khai báo | Ý nghĩa khi override |
|---|---|---|
| `soNgayXuLyToiDa()` | `YeuCau` (abstract) | Học vụ 5 ngày, Giấy tờ 3 ngày, Mượn thiết bị 1 ngày → quyết định `hanXuLy` và cảnh báo quá hạn |
| `moTaChiTiet()` | `YeuCau` (abstract) | Mỗi loại in ra các thuộc tính riêng của mình |
| `tenLoaiYeuCau()` | `YeuCau` (abstract) | Nhãn hiển thị trong bảng danh sách |
| `coTheXuLy(YeuCau)` | `NhanVien` (abstract) | Hành chính chỉ nhận Học vụ/Giấy tờ, Hỗ trợ kỹ thuật chỉ nhận Mượn thiết bị — chặn phân công sai bộ phận |
| `phamViXuLy()` | `NhanVien` (abstract) | Câu mô tả phạm vi, dùng trong thông báo khi phân công sai |
| `hienThiThongTin()`, `vaiTro()` | `NguoiDung` (abstract) | Sinh viên in lớp/khoa, nhân viên in bộ phận và số việc đang làm |

Ngoài ra có hai phương thức **chỉ tồn tại ở lớp con**, được gọi qua `instanceof`
pattern matching:

- `HanhChinh.inGiayXacNhan(GiayTo)` — in giấy xác nhận khi một yêu cầu `GiayTo` chuyển
  sang trạng thái *Đã xử lý*. `HoTroKyThuat` không có phương thức này.
- `HoTroKyThuat.kiemTraThietBi(ThietBi)` — kiểm tra thiết bị trước khi cho mượn.

## Quy tắc nghiệp vụ được kiểm tra

- Không phân công yêu cầu cho nhân viên sai bộ phận.
- Không phân công lại yêu cầu đã ở trạng thái kết thúc (*Đã xử lý* / *Từ chối*).
- Chỉ nhân viên đang phụ trách mới phản hồi được yêu cầu đó.
- Không phản hồi yêu cầu chưa được phân công.
- Không cho mượn thiết bị đang *Hỏng* hoặc *Đã cho mượn*.
- Không trả hai lần cùng một phiếu mượn.
- Không xoá sinh viên còn yêu cầu, nhân viên còn việc, thiết bị đang cho mượn,
  loại yêu cầu còn được tham chiếu.

Mọi vi phạm ném `NghiepVuException` (checked) và được tầng giao diện bắt để in
thông báo tiếng Việt, chương trình không dừng.

## Chức năng

1. Quản lý sinh viên — xem / thêm / sửa / xoá
2. Quản lý nhân viên — xem / thêm / sửa / xoá
3. Quản lý thiết bị — xem / thêm / đổi tình trạng / xoá
4. Quản lý loại yêu cầu — xem / thêm / sửa / xoá
5. Gửi yêu cầu hỗ trợ — chọn nhóm để tạo đúng lớp con, kèm gợi ý phân công
6. Phân công xử lý — chỉ liệt kê nhân viên đủ điều kiện, ít việc nhất trước
7. Tạo phản hồi — ghi lịch sử và cập nhật trạng thái yêu cầu
8. Mượn / trả thiết bị — tạo và tất toán `PhieuMuon`
9. Tra cứu & thống kê — theo trạng thái, theo sinh viên, quá hạn, trễ hẹn, bảng tổng hợp
10. Lưu / nạp MongoDB — lưu, nạp lại, xem số document từng collection, xoá sạch database

## Lưu trữ trên MongoDB

Database mặc định `qltt_trungtam_dichvu`, mỗi thực thể một collection:

| Collection | `_id` | Ghi chú |
|---|---|---|
| `loai` | `MaLoai` | |
| `sinhvien` | `MaSV` | |
| `nhanvien` | `MaNV` | `kieu`: `HTKT` / `HC` |
| `thietbi` | `MaTB` | |
| `yeucau` | `MaYC` | `kieu`: `HOCVU` / `GIAYTO` / `MUONTB` |
| `phanhoi` | `MaPH` | |
| `phieumuon` | `MaPhieu` | hiện thực class trung gian khử N:M |

**Khoá chính của thực thể được dùng luôn làm `_id`** nên không phát sinh khoá thứ hai.

**Kế thừa → trường phân biệt `kieu`.** Vì MongoDB không cố định lược đồ, mỗi lớp con
chỉ ghi thêm đúng những trường của riêng nó — `monHocLienQuan` / `hocKy` chỉ xuất hiện
ở document `kieu: "HOCVU"`, `loaiGiay` / `soBanCan` chỉ ở `GIAYTO`, `ngayMuonDuKien` /
`ngayTraDuKien` chỉ ở `MUONTB`. Đây là điểm MongoDB thuận hơn bảng quan hệ, vốn phải
chọn giữa một bảng nhiều cột `NULL` hoặc ba bảng con kèm phép nối.

```json
// yeucau — kieu: GIAYTO
{ "_id": "YC001", "kieu": "GIAYTO", "ngayGui": ISODate("2026-08-25T00:00:00Z"),
  "noiDung": "Xin giấy xác nhận sinh viên để làm thẻ xe bus",
  "trangThai": "DA_XU_LY", "hanXuLy": ISODate("2026-08-28T00:00:00Z"),
  "maSinhVien": "SV001", "maNhanVien": "NV001", "maLoai": "LO001",
  "loaiGiay": "Xác nhận sinh viên", "soBanCan": 2 }
```

**Tham chiếu ghi bằng mã** (`maSinhVien`, `maNhanVien`, `maLoai`, `maYeuCau`,
`maThietBi`) rồi nối lại thành đối tượng khi nạp, theo thứ tự phụ thuộc:
`loai → sinhvien → nhanvien → thietbi → yeucau → phanhoi → phieumuon`.
Riêng `trangThai` của yêu cầu được áp lại **sau cùng**, vì `themPhanHoi()` sẽ ghi đè
trạng thái theo phản hồi cuối cùng.

**Ngày tháng.** BSON chỉ có kiểu ngày-giờ theo mốc UTC, còn nghiệp vụ chỉ quan tâm tới
ngày. Cả hai chiều đổi kiểu đều quy ước 00:00 UTC nên không bị lệch một ngày.

**Chỉ mục.** Ngoài `_id`, tạo thêm `yeucau.trangThai`, `yeucau.maSinhVien` và
`phieumuon.ngayTraThucTe` — là các trường dùng nhiều nhất ở phần tra cứu & thống kê.

**Lỗi kết nối** được bọc thành `LuuTruException` (checked) với thời gian chờ rút xuống
3 giây thay vì 30 giây mặc định của driver, và thông điệp được rút gọn thành câu tiếng
Việt thay vì cả cụm dump trạng thái cluster.

## Xử lý sự cố

| Hiện tượng | Nguyên nhân & cách sửa |
|---|---|
| `Connection refused` | MongoDB chưa chạy. `Start-Service MongoDB` (cần quyền Administrator). |
| Kết nối treo lâu rồi mới báo lỗi | Đang dùng `localhost` trong URI. Đổi sang `127.0.0.1` — trên Windows `localhost` thử IPv6 `::1` trước, mà MongoDB thường chỉ lắng nghe IPv4. |
| Tiếng Việt hiện thành `Qu?n ly`, `D?CH V?` | Đang chạy trong cửa sổ `cmd.exe` (font raster `Terminal` thiếu glyph). Dùng `run.bat` để nó mở cửa sổ PowerShell, hoặc chuột phải thanh tiêu đề → Properties → Font → **Consolas**. |
| Tiếng Việt hiện thành `?????` toàn bộ | Codepage chưa phải UTF-8. Chạy `chcp 65001` trước, hoặc dùng `run.bat`. |
| Chữ thành ký tự rác `QU▌▌ỐN L|¥`, `▒ó` | Có giá trị `CodePage` trong `HKCU\Console` làm hỏng bảng mã. Xoá đi: `reg delete "HKCU\Console" /v CodePage /f`, rồi mở lại cửa sổ. |
| `Khong tim thay Maven` | Chưa cài Maven và cũng chưa cài NetBeans. Mở dự án bằng NetBeans (có Maven sẵn), hoặc cài Maven rồi thêm vào `PATH`. |
| `Could not resolve dependencies` khi biên dịch lần đầu | Maven cần mạng để tải thư viện về `~/.m2`. Kiểm tra kết nối rồi chạy lại; từ lần sau không cần mạng nữa. |
| `ClassNotFoundException: com.mongodb...` | Đang chạy bằng `-cp target\classes` mà thiếu thư viện. Dùng `java -jar target\student-service-center.jar` (jar đã gộp sẵn driver) hoặc `mvn exec:java`. |
| Chạy đúng máy mình nhưng máy khác không có MongoDB | Chương trình bắt buộc phải có MongoDB. Nếu cần chạy offline thì phải viết thêm một cài đặt lưu trữ khác thay cho `MongoStore`. |
| `Chưa khai URI kết nối` / `Chưa khai tên database` | Chưa có cấu hình. Chạy `copy config.properties.example config.properties` (hoặc cứ chạy `run.bat`, nó tự tạo). |
| Kết nối vào database không như mong đợi | Vào menu `10 → 1` để xem dòng `Nguồn dữ liệu:` đang trỏ đâu. Nhớ kiểm tra biến môi trường `MONGODB_URI` / `MONGODB_DB` còn sót không (`set MONGODB_DB=` để xoá). |
| Muốn quay lại dữ liệu mẫu ban đầu | `10 → 4 → c` (xoá sạch database), rồi `0 → k` (thoát **không** lưu), sau đó chạy lại. |
