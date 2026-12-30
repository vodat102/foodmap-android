# Test case: Check-in và Nhật ký (S4-01)

- **Bản kiểm thử:** `main` tại commit `f3383e4`, bản debug.
- **Thiết bị:** máy ảo Android API 37, màn hình 1080 × 2400. Riêng CI-29 chạy trên điện thoại
  Redmi Note 15, Android 17.
- **Ngày chạy:** 29/12/2026; CI-29 chạy ngày 30/12/2026 trên `main` tại `86c236c`.
- **Kết quả:** 29 ca đạt, 0 ca lỗi, 2 ca chưa chạy.

Cột kết quả ghi **Đạt** khi app cho đúng kết quả mong đợi và không crash. Với các ca lưu, sửa, xóa trên máy ảo,
bảng `check_ins` và thư mục ảnh cũng được đọc lại để đối chiếu.

## 1. Quyền Camera và Vị trí

| Mã | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|
| CI-01 | Mở Check-in, từ chối quyền Camera lần đầu | Hiện "Cần quyền Camera", có nút Cấp quyền và Mở Cài đặt | Đạt |
| CI-02 | Từ chối quyền Camera lần thứ hai | Báo quyền đang bị chặn, chỉ còn nút Mở Cài đặt; bấm vào thì mở trang Cài đặt | Đạt |
| CI-03 | Bật lại quyền Camera rồi quay về app | Khung chụp hiện ra, không cần mở lại app | Đạt |
| CI-04 | Từ chối quyền Vị trí rồi chụp | Có dải thông báo; vẫn chụp được; form ghi rõ ảnh không có vị trí vì thiếu quyền | Đạt |
| CI-05 | Chỉ cho phép vị trí gần đúng rồi chụp | Gắn vị trí kèm sai số (khoảng 2000 m); không tự gợi ý quán vì sai số quá lớn | Đạt |

## 2. Vị trí và gợi ý quán

| Mã | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|
| CI-06 | Có GPS, chụp ở gần một quán | Gắn vị trí; hiện quán gần nhất kèm khoảng cách | Đạt |
| CI-07 | Tắt Vị trí trên máy rồi chụp và lưu | Báo Vị trí đang tắt; vẫn lưu được; tọa độ là `null` | Đạt |
| CI-08 | Bật Vị trí nhưng không bắt được GPS (1) | Hiện "Đang lấy vị trí…", nút Lưu bị khóa; sau khoảng 10 giây báo không lấy được và cho lưu, tọa độ là `null` | Đạt |
| CI-09 | Tự chọn một quán khác trong danh sách | Form hiện quán vừa chọn; lưu đúng quán đó | Đạt |
| CI-10 | Đang có gợi ý, chọn "Không gắn quán" | Form hiện "Không gắn quán", không quay lại quán gợi ý | Đạt |

## 3. Chụp, nhập liệu và lưu

| Mã | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|
| CI-11 | Bấm nút chụp hai lần liên tiếp | Chỉ tạo một ảnh | Đạt |
| CI-12 | Chụp rồi bấm Chụp lại | Quay về khung chụp; file ảnh cũ bị xóa | Đạt |
| CI-13 | Chụp rồi bấm Back, không lưu | Về Trang chủ; file ảnh bị xóa; Nhật ký không đổi | Đạt |
| CI-14 | Bấm Lưu khi chưa chọn sao | Báo "Hãy chọn số sao, từ 1 đến 5."; không lưu | Đạt |
| CI-15 | Nhập caption 201 ký tự rồi bấm Lưu | Báo "Cảm nhận tối đa 200 ký tự."; không lưu | Đạt |
| CI-16 | Nhập caption đúng 200 ký tự, bấm Lưu hai lần liên tiếp | Lưu được, chỉ tạo một check-in, chuyển sang Nhật ký | Đạt |
| CI-17 | Caption chỉ có khoảng trắng | Lưu được, caption là `null`, thẻ không có dòng trống | Đạt |
| CI-18 | Xoay màn hình khi đang nhập | Giữ nguyên ảnh, vị trí, caption và số sao | Đạt |
| CI-19 | Xoay màn hình đúng lúc đang lưu (2) | Chỉ tạo một check-in, vẫn chuyển sang Nhật ký | Đạt |

## 4. Nhật ký: xem, sửa, xóa

| Mã | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|
| CI-20 | Mở Nhật ký khi file ảnh bị mất hoặc bị hỏng | Thẻ hiện biểu tượng thay cho ảnh; các thông tin khác vẫn đủ | Đạt |
| CI-21 | Sửa caption thành 201 ký tự rồi bấm Lưu; sau đó đóng bảng | Báo lỗi ở ô caption; đóng bảng thì dữ liệu cũ giữ nguyên | Đạt |
| CI-22 | Sửa số sao, xoay màn hình và bấm Back đúng lúc đang lưu (2) | Form bị khóa, bảng không đóng giữa chừng; lưu xong thì tự đóng, dữ liệu đúng | Đạt |
| CI-23 | Chọn Xóa rồi bấm Hủy | Check-in còn nguyên | Đạt |
| CI-24 | Xóa đến check-in cuối cùng | Có hỏi lại trước khi xóa; xóa cả bản ghi và file ảnh; hiện "Chưa có check-in nào" | Đạt |

## 5. Bộ nhớ đầy

Cách tạo: ghi file lớn vào máy ảo cho đến khi còn 0 KB trống.

| Mã | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|
| CI-25 | Chụp ảnh khi bộ nhớ đầy | Báo "Không chụp được ảnh. Hãy thử lại."; vẫn ở khung chụp | Đạt |
| CI-26 | Bấm Lưu khi bộ nhớ đầy, giải phóng bộ nhớ rồi bấm Lưu lại | Lần đầu báo lỗi, giữ nguyên form; lần sau lưu được | Đạt |
| CI-27 | Sửa khi bộ nhớ đầy, giải phóng bộ nhớ rồi bấm Lưu lại | Lần đầu báo lỗi, giữ nguyên nội dung đang sửa; lần sau lưu được | Đạt |
| CI-28 | Xóa khi bộ nhớ đầy | Báo "Không xóa được check-in."; check-in và ảnh còn nguyên | Đạt |

## 6. Điện thoại thật

| Mã | Các bước | Kết quả mong đợi | Kết quả |
|---|---|---|---|
| CI-29 | Chụp, gắn quán, lưu, rồi sửa và xóa một check-in | Từng bước chạy đúng, không crash | Đạt |

## 7. Chưa chạy

| Mã | Nội dung | Lý do |
|---|---|---|
| CI-30 | Máy không có camera sau | Chưa có thiết bị hoặc máy ảo phù hợp |
| CI-31 | Camera đang bị ứng dụng khác chiếm | Cần thử trên điện thoại thật |

## 8. Ghi chú

- (1) Chạy trên bản thử nghiệm được sửa tạm để không trả về vị trí sau 10 giây, vì máy ảo luôn có
  GPS. Chưa thử ở nơi mất sóng thật.
- (2) Chạy trên bản thử nghiệm được sửa tạm để mỗi thao tác lưu chậm 5 giây, nhằm kịp xoay màn hình.
  Phần sửa tạm không nằm trong mã nguồn của dự án.
- CI-03, CI-05: quyền được đổi bằng lệnh `adb`, không bấm trong trang Cài đặt.

**Hạn chế đã biết:** có thể còn file thừa trong thư mục ảnh ở hai trường hợp: Android tắt app khi
người dùng đang xem lại ảnh chưa lưu (thừa một ảnh), hoặc chụp khi bộ nhớ đầy (thừa một file tạm
0 byte của CameraX). Nhật ký không bị ảnh hưởng. File thừa mất khi xóa dữ liệu hoặc gỡ app.
