# Kịch bản demo — 7 luồng trình bày

Tổng thời lượng khoảng 12 phút. Luồng 1–6 là phần chính, luồng 7–8 tuỳ chọn nếu còn thời gian.

## Chuẩn bị

1. MongoDB phải đang chạy: `Get-Service MongoDB` → `Running`.
   Nếu `Stopped` thì mở PowerShell quyền Administrator và chạy `Start-Service MongoDB`.
2. Chạy `run.bat`. Lần đầu, nếu database còn trống, chương trình tự nạp dữ liệu mẫu
   và ghi luôn vào MongoDB.

Mỗi luồng dưới đây là dãy phím bấm theo thứ tự, kèm điều cần chỉ ra khi trình bày.

> **Diễn lại từ đầu.** Các luồng 2–5 có sửa dữ liệu, nên nếu muốn chạy lại đúng như
> lần đầu: `10 → 4 → c` (xoá sạch database), rồi `0 → k` để **thoát mà không lưu**,
> sau đó chạy lại `run.bat`. Nếu thoát bằng `0 → c` thì dữ liệu trong bộ nhớ sẽ được
> ghi trở lại và database không còn trống nữa.

> **Về mã yêu cầu.** Kịch bản dưới đây giả định database đang ở trạng thái mới nạp
> mẫu, tức đã có `YC001`–`YC007` nên yêu cầu bạn tạo ở luồng 2 sẽ là `YC008`. Nếu
> trước đó bạn đã tạo thêm vài yêu cầu thì mã sẽ khác — chương trình in mã ngay sau
> khi tạo, cứ dùng mã đó thay cho `YC008`.

---

## Luồng 1 — Toàn cảnh dữ liệu và cảnh báo (1 phút)

```
9  →  7        (Tra cứu & thống kê → Bảng thống kê tổng hợp)
```

**Nói gì:** bảng `[2] Yêu cầu theo loại` chính là ba **lớp con** của `YeuCau`.
Bảng `[3]` cho thấy Hành chính và Hỗ trợ kỹ thuật giữ những việc khác nhau — hệ quả
của `coTheXuLy()`. Mục `[5] Cảnh báo` có 1 yêu cầu quá hạn và 1 phiếu mượn trễ hẹn,
tính ra từ `hanXuLy` (do `soNgayXuLyToiDa()` của từng lớp con quyết định).

---

## Luồng 2 — Kế thừa và đa hình khi gửi yêu cầu (2 phút)

```
5  →  SV001  →  LO001  →  2                    (nhóm Giấy tờ)
   →  Xin giấy xác nhận để mở thẻ ATM
   →  Xác nhận sinh viên  →  2
```

**Nói gì:** chọn nhóm `2` nên chương trình tạo đối tượng lớp `GiayTo`, hỏi thêm
*loại giấy* và *số bản* — hai thuộc tính chỉ lớp này có. Hạn xử lý tự ra **3 ngày**
vì `GiayTo.soNgayXuLyToiDa()` trả về 3. Nếu chọn nhóm `1` (Học vụ) sẽ hỏi *môn học*,
*học kỳ* và hạn là 5 ngày; nhóm `3` hỏi ngày mượn/trả và hạn 1 ngày.

Chương trình còn tự gợi ý danh sách nhân viên đủ điều kiện, sắp theo số việc đang làm.

Xem lại lớp Java thật của đối tượng vừa tạo:

```
9  →  4  →  YC008
```

Dòng tiêu đề in `[lớp Java: GiayTo]`.

---

## Luồng 3 — Quy tắc nghiệp vụ chặn phân công sai bộ phận (1 phút)

```
6  →  YC008  →  NV003        (Ngô Tiến Khoa — Hỗ trợ kỹ thuật)
```

**Kết quả mong đợi — bị từ chối:**

```
[X] Ngô Tiến Khoa (Hỗ trợ kỹ thuật) không xử lý được yêu cầu loại "Giấy tờ"
    — Hỗ trợ kỹ thuật nhận chỉ yêu cầu Mượn thiết bị.
```

**Nói gì:** đây chính là `HoTroKyThuat.coTheXuLy()` trả về `false`. Lưu ý danh sách
in ra trước đó chỉ có NV001 và NV002 — chương trình đã lọc sẵn bằng cùng phương thức đó.

Phân công lại cho đúng người:

```
6  →  YC008  →  NV001
```

Trạng thái chuyển *Chờ xử lý* → *Đang xử lý*.

---

## Luồng 4 — Phản hồi và đa hình chỉ có ở lớp con (2 phút)

```
7  →  YC008  →  NV001
   →  Đã in 2 bản, sinh viên đến nhận tại phòng A101
   →  3                                    (trạng thái Đã xử lý)
```

**Nói gì:** ngoài phản hồi được ghi vào lịch sử và trạng thái yêu cầu được cập nhật,
chương trình còn in ra **giấy xác nhận**:

```
===== GIẤY XÁC NHẬN SINH VIÊN =====
Sinh viên : Nguyễn Văn An (SV001)
Lớp/Khoa  : CNTT-K18 - Công nghệ thông tin
Số bản    : 2
Người cấp : Đỗ Thị Hoa (NV001)
```

Khối này chỉ xuất hiện khi hội đủ ba điều kiện: yêu cầu là `GiayTo`, trạng thái là
*Đã xử lý*, và người xử lý là `HanhChinh` — vì `inGiayXacNhan()` chỉ tồn tại ở
`HanhChinh`, không có ở `HoTroKyThuat`.

Thử tiếp một quy tắc khác — phản hồi bằng nhân viên không phụ trách:

```
7  →  YC002  →  NV001
```

→ báo lỗi: *Yêu cầu YC002 do Bùi Quang Huy phụ trách, Đỗ Thị Hoa không thể phản hồi.*

---

## Luồng 5 — Quan hệ N:M và class trung gian PhieuMuon (2 phút)

Xem thiết bị đang cho mượn:

```
3  →  1
```

TB001 và TB002 đang ở tình trạng *Đã cho mượn*, có dòng phụ ghi rõ đang cho ai mượn
và hẹn trả ngày nào — TB002 báo **TRỄ 6 ngày** (dữ liệu mẫu đặt hạn trả lùi 6 ngày so
với ngày chạy, nên con số này luôn đúng bất kể hôm nay là ngày mấy).

Thử cấp một thiết bị đang hỏng:

```
8  →  1  →  YC003  →  TB005
```

→ báo lỗi: *Thiết bị TB005 (Máy chiếu BenQ MS550) đang ở tình trạng "Hỏng", không thể
cho mượn.* Lưu ý TB005 cũng không nằm trong danh sách "thiết bị khả dụng" in ra trước đó.

Nhận trả thiết bị:

```
8  →  2  →  PM001
```

**Nói gì:** `PhieuMuon` là hiện thực của **quy tắc chuyển đổi số 4**. Nó giữ ba tham
chiếu (thiết bị, sinh viên, yêu cầu) để khử hai quan hệ N:M của mô hình EER, và mang
luôn các thuộc tính vốn thuộc về quan hệ: `ngayMuon`, `ngayTraDuKien`, `ngayTraThucTe`
(**quy tắc số 5**). Nhờ vậy mới trả lời được câu hỏi "sinh viên nào mượn thiết bị nào,
từ ngày nào, đã trả chưa, trễ mấy ngày" — điều một quan hệ N:M thuần không làm được.

Xem chuỗi liên kết đầy đủ của một yêu cầu mượn:

```
9  →  4  →  YC004
```

In ra cả người gửi, người xử lý, loại yêu cầu, lịch sử phản hồi và phiếu mượn gắn kèm.

---

## Luồng 6 — Lưu trữ trên MongoDB (2 phút)

Menu `10` có 4 mục:

```
  1. Lưu vào MongoDB          3. Xem số document từng collection
  2. Nạp lại từ MongoDB       4. Xoá sạch database
```

```
10  →  1        (lưu vào MongoDB — in luôn số document từng collection)
10  →  2  →  c  (nạp lại từ MongoDB, cần xác nhận vì sẽ ghi đè bộ nhớ)
```

Sau khi nạp lại, mở chi tiết một yêu cầu mượn để chứng minh liên kết đã phục hồi đúng:

```
9  →  4  →  YC004
```

Vẫn thấy đủ người gửi, người xử lý, loại yêu cầu và phiếu mượn kèm số ngày trễ.

**Mở MongoDB Compass** (hoặc `mongosh`) tới `mongodb://127.0.0.1:27017`, database
`qltt_trungtam_dichvu`, và chỉ ra hai điểm:

**a) Khoá chính của thực thể được dùng luôn làm `_id`** — không sinh thêm khoá thứ hai.

**b) Kế thừa được biểu diễn bằng trường `kieu`,** và mỗi lớp con chỉ ghi thêm đúng các
trường của riêng nó. So sánh ba document trong collection `yeucau`:

```js
db.yeucau.findOne({ kieu: "GIAYTO" })   // có loaiGiay, soBanCan
db.yeucau.findOne({ kieu: "HOCVU"  })   // có monHocLienQuan, hocKy
db.yeucau.findOne({ kieu: "MUONTB" })   // có ngayMuonDuKien, ngayTraDuKien
```

**Nói gì:** ba lớp con `GiayTo` / `HocVu` / `MuonThietBi` nằm chung một collection
nhưng mỗi document chỉ mang trường của lớp mình. Nếu dùng bảng quan hệ thì phải chọn
giữa một bảng nhiều cột `NULL` hoặc ba bảng con kèm phép nối — đây là chỗ MongoDB
khớp với mô hình hướng đối tượng thuận hơn.

Xem các chỉ mục đã tạo:

```js
db.yeucau.getIndexes()      // _id_, trangThai_1, maSinhVien_1
```

---

## Luồng 7 — Cấu hình kết nối không nằm trong code (2 phút)

Thoát chương trình (`0 → k`), rồi chạy lại với database khác **mà không sửa một dòng code nào**:

```bat
run.bat mongodb://127.0.0.1:27017 db_thu_nghiem
```

Chương trình vào menu như thường, nhưng đây là database rỗng nên nó tự nạp dữ liệu mẫu.
Xác nhận đang ở database khác bằng `10 → 1`, dòng đầu in:

```
  Nguồn dữ liệu: mongodb://127.0.0.1:27017/db_thu_nghiem
```

Thử trộn nguồn — URI lấy từ file, tên database lấy từ biến môi trường:

```bat
set MONGODB_DB=db_thu_nghiem_2
run.bat
```

Lại `10 → 1` để thấy nó đang trỏ `db_thu_nghiem_2`.

Và nếu **không khai gì cả** thì chương trình dừng ngay. Lưu ý phải gọi `java` trực
tiếp, vì `run.bat` sẽ tự tạo lại `config.properties` từ file mẫu nên không thấy được lỗi:

```bat
ren config.properties config.properties.tam
set MONGODB_DB=
java -jar target\student-service-center.jar
```

```
[X] Chưa khai URI kết nối.

  Chương trình không dùng giá trị mặc định nào — phải khai rõ theo một
  trong các cách sau (thứ tự ưu tiên từ trên xuống):

    1. Tham số dòng lệnh : run.bat <uri> <ten-db>
    2. Biến môi trường   : set MONGODB_URI=...
    3. Thuộc tính hệ thống: java -Dmongodb.uri=...
    4. File config.properties cạnh chương trình:
                           mongodb.uri=...

  Cách nhanh nhất — copy file mẫu rồi sửa giá trị bên trong:

    copy config.properties.example config.properties
```

Trả lại file sau khi demo: `ren config.properties.tam config.properties`

**Nói gì:** `CauHinh` đọc theo 4 mức ưu tiên — tham số dòng lệnh, biến môi trường,
thuộc tính hệ thống `-D`, file `config.properties`. **Không có giá trị mặc định**: hết
cả 4 nguồn mà chưa khai thì dừng, chứ không âm thầm kết nối vào một database không phải
cái mình muốn. URI và tên database lấy độc lập nhau nên trộn nguồn được. Chuỗi kết nối
không bị hardcode ở đâu cả, và `config.properties` đã được `.gitignore` bỏ qua nên mật
khẩu không bị commit lên git.

Dọn hai database thử nghiệm sau khi demo xong:

```bat
run.bat mongodb://127.0.0.1:27017 db_thu_nghiem
```
rồi `10 → 4 → c` (xoá sạch) và `0 → k`. Làm tương tự với `db_thu_nghiem_2`.
Nhớ `set MONGODB_DB=` để xoá biến môi trường trước khi quay lại demo bình thường.

---

## Luồng 8 (tuỳ chọn) — Xử lý lỗi khi mất kết nối

Chạy chương trình trỏ tới một cổng không có gì lắng nghe:

```bat
run.bat mongodb://127.0.0.1:27099 test
```

**Kết quả mong đợi — dừng sau khoảng 3 giây với hướng dẫn khắc phục:**

```
[X] Không kết nối được MongoDB tại mongodb://127.0.0.1:27099
    — máy chủ từ chối kết nối (Connection refused) — MongoDB chưa chạy hoặc sai host/cổng

  Chương trình lưu dữ liệu trên MongoDB nên cần máy chủ đang chạy.
  Cách kiểm tra trên Windows:
    1. Mở PowerShell với quyền Administrator
    2. Get-Service MongoDB          → xem trạng thái
    3. Start-Service MongoDB        → khởi động nếu đang Stopped

  Nếu MongoDB nằm ở máy/cổng khác, khai theo một trong các cách sau
  (thứ tự ưu tiên từ trên xuống):
    1. Tham số dòng lệnh : run.bat mongodb://<host>:<port> <ten-db>
    2. Biến môi trường   : set MONGODB_URI=mongodb://<host>:<port>
                           set MONGODB_DB=<ten-db>
    3. File config.properties cạnh chương trình:
                           mongodb.uri=mongodb://<host>:<port>
                           mongodb.db=<ten-db>

  Đang dùng: mongodb://127.0.0.1:27099/test
  (nguồn cấu hình: tham số dòng lệnh)
```

**Nói gì:** driver mặc định chờ 30 giây rồi ném ra một thông điệp dài kèm cả trạng thái
cluster. Chương trình rút thời gian chờ xuống 3 giây và bọc lỗi thành
`LuuTruException` với câu tiếng Việt gọn — chứ không để nguyên stack trace đập vào
mặt người dùng.

Nếu URI có mật khẩu thì mật khẩu bị ẩn ở mọi chỗ in ra:

```bat
run.bat mongodb://sinhvien:matkhau@127.0.0.1:27099 test
```

```
[X] Không kết nối được MongoDB tại mongodb://sinhvien:****@127.0.0.1:27099 — ...
```
