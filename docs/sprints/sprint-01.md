# Sprint 01 (30/11 – 06/12)

Kế hoạch: 30/11 – 06/12/2026. Thực tế: việc cuối cùng (S1-09, S1-12) merge ngày 23/12/2026, trễ 17 ngày.

## Goal

Dựng khung app: Room, seed JSON, Bottom Navigation, khung 6 màn hình; nộp đề cương.

## Stories

| ID | Owner | Status |
|---|---|---|
| S1-01 Nộp đề cương | Cả nhóm | Xong |
| S1-02 Thiết kế CSDL Room | Cả nhóm | Xong – PR #4 |
| S1-03 Thêm thư viện (Room, Lifecycle, Gson, CameraX, Location) | Đạt | Xong – PR #58 |
| S1-04 Entity + DAO: Restaurant, Food, RestaurantFood | Diễn | Xong – PR #60 |
| S1-05 Entity + DAO: CheckIn | Đạt | Xong – PR #61 |
| S1-06 Entity + DAO: Favorite | Diễn | Xong – PR #62 |
| S1-07 AppDatabase, Resource, AppExecutors | Đạt | Xong – PR #65 |
| S1-08 Seed JSON | Diễn | Xong – PR #64 |
| S1-09 SeedLoader | Diễn | Xong – PR #67 |
| S1-10 MainActivity, Bottom Navigation, khung 6 màn hình | Diễn | Xong – PR #66 |
| S1-11 DistanceCalculator, TextNormalizer | Đạt | Xong – PR #59 |
| S1-12 LocationHelper | Đạt | Xong – PR #68 |
| S1-13 Review chéo + tài liệu sprint | Cả nhóm | Xong khi PR chứa file này được merge |

## Review (what was demoed)

Demo trên `main` tại commit `bebef19`, emulator API 37, app cài mới:

| Bước | Kết quả |
|---|---|
| Mở app lần đầu | Seed nạp đủ 35 quán, 50 món, 129 dòng menu; không lỗi khóa ngoại |
| Chuyển tab Trang chủ → Nhật ký → Yêu thích → Trang chủ | Đúng màn hình, không crash |
| Đóng rồi mở lại app | Không nạp trùng, số dòng giữ nguyên |
| Xoay màn hình | Giữ đúng màn hình, không crash |

Kiểm tra tự động: `assembleDebug` thành công, 43 unit test và 8 test `AppDatabaseTest` đều qua, lint 0 lỗi (9 cảnh báo).

Chưa có trong sprint này: các màn hình mới là khung, chưa hiển thị dữ liệu quán từ Room. Phần này thuộc Sprint 2.

## Retro (keep / change)

**Keep**

- Người còn lại review mọi PR. 7 PR bị yêu cầu sửa và được sửa trước khi merge, ví dụ: tên quán chuẩn hóa sai làm tìm kiếm không ra (#67), callback vị trí vẫn chạy sau khi hủy (#68).
- Chạy thử trên emulator khi review, không chỉ đọc code.
- Thống nhất thiết kế CSDL (`docs/database-design.md`) trước khi code, nên entity của hai người ghép vào `AppDatabase` được ngay.

**Change**

- Bắt đầu code sớm hơn: thư viện (S1-03) đến 08/12 mới có, sau ngày kết thúc sprint, nên mọi việc phía sau bị dồn.
- Review trong vòng 24 giờ. Các PR #64, #66, #67, #68 đều mất khoảng 5 ngày từ lúc mở đến lúc merge.
- CI xanh chưa chắc code đúng: PR #62 xanh nhưng DAO sai kiểu, vì lúc đó chưa có `AppDatabase` để Room kiểm tra. Người mở PR phải tự chạy thử phần mình.
- Hai PR cùng sửa `MainActivity` (#66, #67) bị conflict. Báo trước khi sửa file dùng chung và merge lần lượt.

**Quyết định và việc chuyển tiếp**

- S3-09: không có vị trí thì không sắp theo khoảng cách, ẩn số km, sắp theo rating, tắt bộ lọc khoảng cách, kèm thông báo và nút bật lại quyền/vị trí. Không dùng tọa độ mặc định thay cho vị trí thật (chốt ở PR #68).
- SeedLoader: quán thiếu `latitude`/`longitude` trong JSON đang được nạp ở (0, 0), cần bỏ qua và ghi log.
- Seed: thống nhất cách viết tên và địa chỉ quán (id 10, 16, 35).
