# Sprint 02–04 (24/12 – 30/12)

Một file chung cho Sprint 2, 3 và 4. Sprint 1 trễ 17 ngày và môn học kết thúc sớm hơn dự kiến (báo cáo cuối kỳ 02/01/2027), nên nhóm nén ba sprint còn lại vào 24/12 – 30/12.

| Sprint | Kế hoạch cũ | Lịch nén | Code merge xong |
|---|---|---|---|
| 2 – Khám phá quán, camera và GPS | đến 14/12 | 24/12 – 28/12 | 28/12 |
| 3 – Check-in, Nhật ký, Yêu thích | đến 20/12 | 26/12 – 28/12 | 28/12 |
| 4 – Kiểm thử, sửa lỗi, tài liệu | đến 28/12 | 29/12 – 30/12 | Đang làm (30/12) |

## Goal

- **Sprint 2:** tìm quán, lọc, xem chi tiết và mở chỉ đường được; chụp được ảnh kèm giờ và tọa độ.
- **Sprint 3:** MVP đủ 6 màn hình: lưu, xem, sửa, xóa check-in; lưu và bỏ lưu quán yêu thích.
- **Sprint 4:** xử lý ca biên, test chéo trên máy thật, sửa lỗi, hoàn thiện tài liệu.

## Stories

Trạng thái tính đến ngày 30/12/2026.

### Sprint 2

| ID | Owner | Status |
|---|---|---|
| S2-01 RestaurantRepository, FoodRepository | Diễn | Xong – PR #70 |
| S2-02 Trang chủ: danh mục, quán gần, nút Check-in | Diễn | Xong – PR #75 |
| S2-03 Tìm kiếm theo tên món | Diễn | Xong – PR #73 |
| S2-04 Bộ lọc khoảng cách, giá, rating | Diễn | Xong – PR #79 |
| S2-05 Chi tiết quán | Diễn | Xong – PR #79 |
| S2-06 Nút Chỉ đường | Diễn | Xong – PR #85 |
| S2-07 Layout Nhật ký | Diễn | Xong – PR #74 |
| S2-08 Quyền Camera và Vị trí | Đạt | Xong – PR #71 |
| S2-09 Layout Chụp Check-in, CameraX | Đạt | Xong – PR #72 |
| S2-10 Ghi giờ và tọa độ lúc chụp | Đạt | Xong – PR #77 |
| S2-11 Review chéo cuối tuần | Cả nhóm | Gộp vào S3-11 |

### Sprint 3

| ID | Owner | Status |
|---|---|---|
| S3-01 CheckInRepository | Đạt | Xong – PR #78 |
| S3-02 Gợi ý và chọn quán | Đạt | Xong – PR #83 |
| S3-03 Nhập và lưu check-in | Đạt | Xong – PR #81 |
| S3-04 Nhật ký ăn uống | Đạt | Xong – PR #82 |
| S3-05 Sửa caption, số sao | Đạt | Xong – PR #84 |
| S3-06 Xóa check-in | Đạt | Xong – PR #84 |
| S3-07 Nút Yêu thích ở Chi tiết quán | Diễn | Xong – PR #76, #79 |
| S3-08 Màn Yêu thích | Diễn | Xong – PR #76 |
| S3-09 Vị trí thật cho Trang chủ và bộ lọc | Diễn | Xong – PR #75, #79, #80 |
| S3-10 Check-in mẫu để demo | Đạt | Xong – tạo trên máy demo, không nạp sẵn trong app |
| S3-11 Demo MVP, khóa lược đồ database | Cả nhóm | Chờ cả nhóm demo |

### Sprint 4

| ID | Owner | Status |
|---|---|---|
| S4-01 Test case và ca biên Check-in, Nhật ký | Đạt | Xong – PR #86 |
| S4-02 Test case và ca biên Khám phá, Yêu thích | Diễn | Xong – PR #87, 33/33 ca đạt |
| S4-03 Unit test kiểm tra caption, số sao | Đạt | Xong – PR #81 |
| S4-04 Unit test bộ lọc | Diễn | Xong – PR #79 |
| S4-05 Test chéo phần Khám phá, Yêu thích | Đạt | Xong – 16/16 ca đạt |
| S4-06 Test chéo phần Check-in, Nhật ký | Diễn | Chưa xong |
| S4-07 Sửa lỗi Check-in, Nhật ký | Đạt | Chờ kết quả S4-06 |
| S4-08 Sửa lỗi Khám phá, Chi tiết, Yêu thích | Diễn | Chưa xong |
| S4-09 README | Diễn | Chưa xong |
| S4-10 Tài liệu Sprint 2–4 | Cả nhóm | Xong khi PR chứa file này được merge |

## Review (what was demoed)

Chạy trên `main`; từ commit `f3383e4` đến `f33bf2a` chỉ thêm tài liệu, code không đổi.

| Phần | Thiết bị | Kết quả |
|---|---|---|
| Trang chủ: vị trí, danh mục | Redmi Note 15, Android 17 | 3/3 ca đạt |
| Tìm kiếm và Lọc | Redmi Note 15, Android 17 | 7/7 ca đạt |
| Chi tiết quán, Chỉ đường | Redmi Note 15, Android 17 | 3/3 ca đạt |
| Yêu thích | Redmi Note 15, Android 17 | 3/3 ca đạt |
| Check-in và Nhật ký | Máy ảo API 37; luồng chính chạy thêm trên Redmi Note 15 | 29 ca đạt, 2 ca chưa chạy ([chi tiết](../test-cases-checkin.md)) |
| Ca biên Khám phá và Yêu thích | Máy ảo API 37; một số ca chạy thêm trên Redmi Note 15 | 33/33 ca đạt ([chi tiết](../test-cases-discovery-favorite.md)) |

Kiểm tra tự động tại `f3383e4`: build thành công, 112 unit test đều qua, lint 0 lỗi (13 cảnh báo).

**Chưa hoàn hảo:**

- Cách hiện rating và giá chưa thống nhất: Trang chủ hiện `4,9`, Chi tiết quán hiện `4.9` (S4-08).
- Quán chưa có ảnh thật, app dùng ảnh thay thế.
- Có thể còn file ảnh thừa khi Android tắt app lúc đang xem lại ảnh chưa lưu; Nhật ký không bị ảnh hưởng.

## Retro (keep / change)

**Keep**

- Review nhanh hơn Sprint 1: 17 trong 18 PR (#70 – #87) merge trong vòng 24 giờ kể từ lúc mở; riêng #83 mất khoảng 40 giờ. Ở Sprint 1, nhiều PR mất khoảng 5 ngày.
- Người review chạy app chứ không chỉ đọc code. 6 PR bị yêu cầu sửa, ví dụ:
  - Bấm Back ở hộp thoại quyền bị hiểu nhầm là đã chặn quyền (#71, #75).
  - Danh sách quán không về đầu khi có vị trí (#75).
  - Bộ lọc kẹt ở màn "không tìm thấy" sau khi xóa từ khóa (#79).
- Xử lý ca biên ngay trong PR tính năng, nên khi chạy 28 ca trên máy ảo ở S4-01 không phải sửa thêm code.
- Dùng chung `PermissionStatus` và `LocationHelper`, nên Trang chủ và Check-in xử lý quyền giống nhau.

**Change**

- Build và chạy thử trước khi mở PR: #73 mở ra khi chưa build được.
- Mô tả PR phải khớp code: #73, #75, #76 và #79 còn chỗ trong mẫu chưa điền hoặc nội dung cũ.
- PR nhỏ và đúng phạm vi: lúc mở, #76 kèm khoảng 45 chuỗi của việc khác; #79 gộp hai tính năng nên khó review hơn.
- `strings.xml` hay bị conflict vì cả hai cùng thêm vào cuối file. Báo trước và merge lần lượt.
- Thử trên điện thoại thật sớm hơn: đến 30/12 nhóm mới test chéo trên máy thật.

**Quyết định trong ba sprint này**

- Không có vị trí thì sắp quán theo rating và ẩn khoảng cách, không dùng tọa độ mặc định.
- Chỉ tự gợi ý quán khi quán đủ gần và vị trí đủ chính xác; người dùng luôn đổi được quán.
- Bộ lọc giá so với khoảng giá của cả quán, không phải giá từng món.
- Lược đồ database giữ ở version 1. Sau 30/12 không thêm tính năng, chỉ sửa lỗi nghiêm trọng nếu có.
