# Hướng dẫn chạy Client — Server trên 2 máy

Tài liệu này mô tả phần kiến trúc mạng vừa bổ sung cho chương trình
**Quản lý trung tâm dịch vụ sinh viên đại học (Đề 5)**.

---

## 1. Chương trình có 3 chế độ chạy

| Lệnh | Chế độ | Chạy ở đâu | Cần MongoDB? |
|------|--------|------------|--------------|
| `.\run.ps1` | Một máy | Máy bất kỳ | Có |
| `.\run-server.ps1` | **Máy chủ** | Máy A | **Có** |
| `.\run-client.ps1` | **Máy client** | Máy B, C… | Không |

Chế độ một máy (`run.ps1`) giữ nguyên như bản gốc — tiện để tự kiểm tra
nghiệp vụ mà không cần đụng tới mạng.

---

## 2. Kiến trúc

```
        MÁY A (máy chủ)                          MÁY B (máy client)
  ┌──────────────────────────┐              ┌──────────────────────────┐
  │  qltt.MainServer         │              │  qltt.MainClient         │
  │    │                     │              │    │                     │
  │  MayChu                  │   TCP/IP     │  KetNoiMayChu            │
  │   ServerSocket(5555) ◄───┼──────────────┼──► Socket(IP_mayA, 5555) │
  │    │                     │   GoiTin     │    │                     │
  │   ClientHandler (thread) │              │  MenuClient              │
  │    │                     │              │   (giao diện nhập liệu)  │
  │  XuLyLenh                │              └──────────────────────────┘
  │    │                     │
  │  TrungTamService         │              ┌──────────────────────────┐
  │    │  (toàn bộ dữ liệu)  │              │  MÁY C (client khác)     │
  │  MongoStore              │◄─────────────┤  cùng nối vào máy A      │
  │    │                     │              └──────────────────────────┘
  │  MongoDB :27017          │
  └──────────────────────────┘
```

**Điểm mấu chốt:** toàn bộ dữ liệu và kết nối MongoDB nằm ở máy chủ. Máy client
không cài MongoDB, không giữ dữ liệu — nó chỉ gửi lệnh và in kết quả nhận về.
Nhờ vậy nhiều client cùng nhìn thấy một kho dữ liệu duy nhất.

---

## 3. Các lớp mới thêm vào

| Lớp | Vai trò |
|-----|---------|
| `qltt.net.GoiTin` | Gói tin trao đổi giữa hai máy (`implements Serializable`) |
| `qltt.net.Lenh` | Danh mục tên lệnh, khai báo tập trung để hai bên không lệch |
| `qltt.net.MayChu` | `ServerSocket`, vòng lặp `accept()`, sinh luồng cho mỗi client |
| `qltt.net.XuLyLenh` | Nhận gói tin → gọi `TrungTamService` → đóng gói kết quả |
| `qltt.net.KetNoiMayChu` | Phía client: giữ socket, cung cấp hàm `goi(lenh, thamSo…)` |
| `qltt.ui.MenuClient` | Giao diện phía client, gọi qua mạng thay vì gọi thẳng service |
| `qltt.MainServer` | Điểm khởi động máy chủ |
| `qltt.MainClient` | Điểm khởi động máy client |

Các lớp cũ (`model/`, `service/`, `persistence/`, `repo/`) **không sửa dòng nào** —
tầng nghiệp vụ viết từ trước dùng lại nguyên vẹn qua mạng.

---

## 4. Các bước chạy thực tế

### Bước 1 — Chuẩn bị máy chủ (máy A)

1. Cài MongoDB, bảo đảm service đang chạy:
   ```powershell
   Get-Service MongoDB
   Start-Service MongoDB      # nếu đang Stopped
   ```

2. Mở cổng 5555 trên tường lửa. **Bắt buộc** nếu client ở máy khác —
   mở PowerShell **quyền Administrator**:
   ```powershell
   New-NetFirewallRule -DisplayName 'QLTT Server' -Direction Inbound `
       -LocalPort 5555 -Protocol TCP -Action Allow
   ```

3. Khởi động máy chủ:
   ```powershell
   .\run-server.ps1
   ```

   Màn hình sẽ in ra địa chỉ IP để điền vào máy client:
   ```
   Dia chi cho may client dien vao:
       192.168.5.133:5555
   ```

   **Ghi lại địa chỉ này.** Máy chủ cứ để chạy, không tắt cửa sổ.

### Bước 2 — Chuẩn bị máy client (máy B)

1. Copy **nguyên thư mục** `StudentServiceCenter` sang máy B
   (qua USB, mạng nội bộ, hoặc `git clone`).

2. Chạy client, truyền địa chỉ IP lấy được ở bước 1:
   ```powershell
   .\run-client.ps1 192.168.5.133
   ```

   Hoặc chạy không tham số, chương trình sẽ hỏi:
   ```powershell
   .\run-client.ps1
   ```

3. Kết nối thành công sẽ thấy:
   ```
   [v] Đã kết nối tới máy chủ trung tâm dịch vụ sinh viên.
   ```

### Bước 3 — Chứng minh dữ liệu dùng chung

Mở client ở **hai máy** (hoặc hai cửa sổ trên cùng một máy) rồi:

1. Máy B: chọn `1` → `2` → thêm một sinh viên mới.
2. Máy C: chọn `1` → `1` → xem danh sách.
3. Sinh viên vừa thêm ở máy B **hiện ra ngay** ở máy C.

Trên màn hình máy chủ sẽ thấy nhật ký ghi lại từng lệnh của từng máy:
```
[20:29:24] [+] Client #2 tu 192.168.5.140 da ket noi (dang co 2 may).
[20:29:24]     #2 SV_THEM          -> OK
```

---

## 5. Thử nhanh trên **một** máy

Không có máy thứ hai vẫn kiểm tra được — mở 3 cửa sổ PowerShell:

```powershell
# Cửa sổ 1 — máy chủ
.\run-server.ps1

# Cửa sổ 2 — client thứ nhất
.\run-client.ps1 127.0.0.1

# Cửa sổ 3 — client thứ hai
.\run-client.ps1 127.0.0.1
```

Thêm dữ liệu ở cửa sổ 2, xem ở cửa sổ 3 — vẫn thấy nhau vì chung một máy chủ.

---

## 6. Khắc phục sự cố

| Hiện tượng | Nguyên nhân & cách xử lý |
|------------|--------------------------|
| `Không kết nối được tới …` | Máy chủ chưa chạy → chạy `.\run-server.ps1` ở máy A |
| Kết nối treo rồi báo timeout | Tường lửa chặn → thêm rule ở mục 4 bước 1.2 |
| `ping` được nhưng client vẫn không vào | Tường lửa chặn riêng cổng 5555, không phải chặn ping |
| Sai IP | Trên máy chủ gõ `ipconfig`, lấy dòng **IPv4 Address** của card đang nối mạng |
| Hai máy khác mạng | Phải cùng LAN/Wi-Fi. Wi-Fi khách sạn/trường thường bật *AP isolation* chặn máy này thấy máy kia |
| `Khong mo duoc cong 5555` | Đã có server khác chạy. Kiểm tra `netstat -ano \| findstr :5555`, hoặc đổi cổng: `.\run-server.ps1 5556` |
| Chữ tiếng Việt bị `?` | Chạy bằng PowerShell, không dùng `cmd.exe` (xem ghi chú trong `run.ps1`) |

---

## 7. Ghi chú kỹ thuật

**Vì sao truyền chuỗi mà không truyền thẳng đối tượng?**
Các lớp mô hình gắn quan hệ hai chiều với nhau (sinh viên giữ danh sách yêu cầu,
yêu cầu giữ ngược lại sinh viên). Nếu serialize một `SinhVien`, Java sẽ kéo theo
gần như toàn bộ đồ thị dữ liệu qua mạng. Ở đây server chỉ gửi phần chữ mà client
cần in ra — nhẹ và không phụ thuộc vào cấu trúc lớp ở hai đầu.

**Vì sao `XuLyLenh.xuLy()` khai báo `synchronized`?**
Mỗi client được phục vụ bởi một luồng riêng nhưng dùng chung một
`TrungTamService`. Các kho dữ liệu bên dưới là `HashMap` — không an toàn khi
nhiều luồng ghi cùng lúc. Khoá toàn cục bảo đảm tại một thời điểm chỉ một lệnh
chạy, tránh hỏng dữ liệu khi hai máy cùng thêm sinh viên.

**Vì sao phải tạo `ObjectOutputStream` trước `ObjectInputStream`?**
`ObjectInputStream` chặn cho tới khi đọc được phần header mà `ObjectOutputStream`
phía kia ghi ra. Nếu cả hai bên cùng tạo input trước thì hai máy chờ nhau vô hạn.
Vì vậy cả `MayChu` lẫn `KetNoiMayChu` đều tạo output rồi `flush()` trước.

**Dữ liệu có mất khi tắt máy chủ không?**
Không. `MainServer` đăng ký một shutdown hook: khi bấm Ctrl+C, JVM ghi dữ liệu
trong bộ nhớ xuống MongoDB trước khi thoát.
