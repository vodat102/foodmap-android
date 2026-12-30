# Test case: Khám phá và Yêu thích (S4-02)

- **Bản kiểm thử:** `main` tại commit `f33bf2a`, bản debug (code giống `86c236c`).
- **Thiết bị:** máy ảo Android API 37; một số ca chạy thêm trên điện thoại Redmi Note 15, Android 17.
- **Ngày chạy:** 30/12/2026.
- **Kết quả:** 33 ca đạt, 0 ca lỗi. Cột Ghi chú ghi rõ thiết bị và phần chưa thử của từng ca.
- (1) Chạy trên bản thử nghiệm được sửa tạm để giả lập tình huống. Phần sửa tạm không nằm trong mã nguồn của dự án.

- **Kết quả chạy unit test JVM (`.\gradlew.bat --no-daemon testDebugUnitTest`):**
  - **Toàn bộ repo:** `BUILD SUCCESSFUL` — **112 tests** trên 19 class test: **112 pass, 0 fail, 0 skip**.
  - **Các class test liên quan trực tiếp (69 tests pass + 3 tests `ResourceTest` pass):**
    - `data/local/SeedLoaderTest.java` (`SeedLoaderTest`): 7 tests (7 pass, 0 fail, 0 skip)
    - `data/repository/RestaurantRepositoryTest.java` (`RestaurantRepositoryTest`): 5 tests (5 pass, 0 fail, 0 skip)
    - `ui/search/SearchFilterTest.java` (`SearchFilterTest`): 7 tests (7 pass, 0 fail, 0 skip)
    - `ui/restaurant/RestaurantFormattersTest.java` (`RestaurantFormattersTest`): 5 tests (5 pass, 0 fail, 0 skip)
    - `util/DirectionsHelperTest.java` (`DirectionsHelperTest`): 5 tests (5 pass, 0 fail, 0 skip)
    - `util/DistanceCalculatorTest.java` (`DistanceCalculatorTest`): 15 tests (15 pass, 0 fail, 0 skip)
    - `util/LocationHelperTest.java` (`LocationHelperTest`): 5 tests (5 pass, 0 fail, 0 skip)
    - `util/PermissionStatusTest.java` (`PermissionStatusTest`): 10 tests (10 pass, 0 fail, 0 skip)
    - `util/TextNormalizerTest.java` (`TextNormalizerTest`): 10 tests (10 pass, 0 fail, 0 skip)
    - `util/ResourceTest.java` (`ResourceTest`): 3 tests (3 pass, 0 fail, 0 skip)

---

## 1. Seed lỗi / thiếu dữ liệu

| Mã | Nhóm | Tiền điều kiện | Các bước | Kết quả mong đợi | Trạng thái | Ghi chú |
|---|---|---|---|---|---|---|
| DF-01 | Seed lỗi | Bản build test có `foodmap_seed.json` sai cú pháp JSON (hoặc file rỗng), app cài mới (DB chưa có dữ liệu) | Mở app lần đầu để `SeedLoader.seedIfNeeded` chạy rồi quan sát Trang chủ | `SeedLoader` bắt `JsonParseException`/`IllegalArgumentException` và ghi log, không crash; Trang chủ không trắng trơn mà hiện empty state (`Chưa có quán phù hợp`) | Đạt | Máy ảo, bản có seed sai cú pháp (1): log lỗi, hiện "Chưa có quán phù hợp" |
| DF-02 | Seed lỗi | Bản build test thiếu file `assets/foodmap_seed.json` hoặc JSON thiếu mảng `foods` / `restaurants` | Mở app lần đầu trên dữ liệu sạch | `SeedLoader` bắt `IOException`/`IllegalArgumentException`, hủy lần nạp, không crash; Trang chủ hiện empty state + chip `Tất cả` | Đạt | Máy ảo, bản thiếu file seed (1): không crash, hiện empty state và chip `Tất cả`. Chưa thử JSON thiếu mảng `foods`/`restaurants` |
| DF-03 | Seed lỗi | Seed có bản ghi `food` hoặc `restaurant` trùng `id`, thiếu `name`/`address`/`category`, hoặc tên chỉ gồm dấu câu (`normalizedName` rỗng) | Nạp seed có trộn bản ghi lỗi và bản ghi hợp lệ | Bản ghi lỗi bị bỏ qua và ghi log cảnh báo; các bản ghi hợp lệ còn lại vẫn nạp thành công và hiển thị | Đạt | Máy ảo, bản trộn bản ghi lỗi (1): trùng `id`, thiếu trường, tên chỉ có dấu câu đều bị bỏ qua và ghi log |
| DF-04 | Seed lỗi | Seed có quán bị `priceMin > priceMax`, `priceMin < 0`, `rating` ngoài `[0..5]` / `NaN`, hoặc tọa độ ngoài `[-90..90]` / `[-180..180]` | Nạp seed có các quán vi phạm ràng buộc kèm ít nhất 1 quán hợp lệ | Các quán sai bị bỏ qua, không crash; quán hợp lệ vẫn hiển thị trên Trang chủ | Đạt | Máy ảo, bản trộn bản ghi lỗi (1): sai giá, rating 9.0, vĩ độ 200, giờ 25:00 đều bị bỏ qua; quán đúng vẫn hiện |
| DF-05 | Seed lỗi | Seed có quán `menu` rỗng, `foodId` không tồn tại, `price <= 0`, hoặc trùng `foodId` trong cùng menu | Nạp seed và mở Chi tiết quán hợp lệ còn lại | Món sai bị bỏ qua; quán không còn món hợp lệ bị bỏ qua; quán hợp lệ chỉ hiển thị các món đúng | Đạt | Máy ảo, bản trộn bản ghi lỗi (1): quán menu rỗng hoặc chỉ có món sai bị bỏ qua; quán còn lại chỉ hiện món đúng |
| DF-06 | DB rỗng | Bảng `restaurants`, `foods`, `favorites` đều rỗng | Lần lượt mở Trang chủ, vào Tìm kiếm (gõ từ khóa bất kỳ), và chuyển sang tab Yêu thích | Không màn hình nào crash hay trắng trơn: Trang chủ hiện `layout_empty` + chip `Tất cả`; Tìm kiếm hiện `tv_hint` rồi `layout_empty`; Yêu thích hiện `layout_empty` | Đạt | Máy ảo, bản thiếu file seed (1): cả 3 màn đều hiện empty state |

## 2. Trang chủ & Vị trí (US-005, US-006)

| Mã | Nhóm | Tiền điều kiện | Các bước | Kết quả mong đợi | Trạng thái | Ghi chú |
|---|---|---|---|---|---|---|
| DF-07 | Trang chủ & Vị trí | App chưa có quyền Vị trí, mở app lần đầu | Mở Trang chủ; khi hộp thoại quyền hiện ra, bấm **Từ chối** 1 lần | Hiện banner `"Chưa cấp quyền vị trí..."` kèm nút `Cấp quyền`; tiêu đề là `"Quán nổi bật theo đánh giá"`; danh sách sắp theo rating, ẩn khoảng cách (không dùng tọa độ giả `(0, 0)`) | Đạt | Máy ảo |
| DF-08 | Trang chủ & Vị trí | App chưa có quyền Vị trí, hộp thoại xin quyền đang mở | Bấm nút **Back** hệ thống (hoặc chạm ngoài hộp thoại) để đóng dialog mà không bấm Từ chối | Trạng thái vẫn là `PERMISSION_DENIED` (nút `Cấp quyền` vẫn còn, không bị coi là chặn vĩnh viễn); bấm `Cấp quyền` vẫn mở lại được dialog hệ thống | Đạt | Máy ảo, bấm Back để đóng hộp thoại |
| DF-09 | Trang chủ & Vị trí | Đã từ chối quyền Vị trí 1 lần | Bấm `Cấp quyền` trên banner và **Từ chối** lần thứ 2; sau đó bấm `Mở Cài đặt`, bật quyền Vị trí rồi quay lại app | Sau lần từ chối thứ 2, banner đổi nút thành `Mở Cài đặt`; khi bật quyền rồi quay lại app (`onResume`), Trang chủ tự lấy vị trí và chuyển sang `"Quán gần bạn"` kèm khoảng cách | Đạt | Máy ảo; quyền được bật lại bằng lệnh `adb`, không bấm trong trang Cài đặt |
| DF-10 | Trang chủ & Vị trí | Đã cấp quyền Vị trí, nhưng tắt công tắc **Vị trí (GPS)** của máy | Mở Trang chủ (hoặc bật app khi GPS đang tắt); quan sát banner và bấm `Bật vị trí` | Hiện banner `"GPS đang tắt..."` + nút `Bật vị trí`; bấm vào mở Cài đặt vị trí; danh sách vẫn hiển thị theo rating và ẩn khoảng cách | Đạt | Máy ảo; bật lại vị trí rồi quay về app thì tự hiện khoảng cách |
| DF-11 | Trang chủ & Vị trí | Đã cấp quyền và bật GPS, nhưng vị trí không khả dụng (`UNAVAILABLE`, hết timeout 10s hoặc mất tín hiệu) | Mở Trang chủ khi thiết bị không trả về vị trí | Banner hiện `"Không lấy được vị trí hiện tại..."` + nút `Thử lại`; danh sách không crash, không dùng `(0, 0)`; bấm `Thử lại` kích hoạt lấy vị trí lại | Đạt | Máy ảo, bản không trả về vị trí sau 10 giây (1) |
| DF-12 | Trang chủ & Vị trí | Danh sách danh mục món rỗng hoặc chỉ có 1 danh mục | Mở Trang chủ và quan sát dải chip danh mục | Không crash; luôn có chip `Tất cả` được chọn mặc định và lọc được bình thường | Đạt | Máy ảo, database không có danh mục (1): chỉ còn chip `Tất cả`. Chưa thử trường hợp đúng 1 danh mục |
| DF-13 | Trang chủ & Vị trí | Đã cấp quyền Vị trí | Mở Trang chủ lúc đang chờ lấy GPS (`LocationState.LOADING`), lập tức chuyển sang tab Nhật ký/Yêu thích hoặc mở Tìm kiếm, hoặc xoay màn hình | `LocationHelper.cancel()` hủy request cũ trong `onDestroyView`; không crash hay lỗi giao diện khi callback trả về muộn | Đạt | Máy ảo, bản không trả về vị trí (1): đổi tab, xoay màn hình và mở Tìm kiếm khi đang chờ |

## 3. Tìm kiếm & Bộ lọc (US-004, US-010..012)

| Mã | Nhóm | Tiền điều kiện | Các bước | Kết quả mong đợi | Trạng thái | Ghi chú |
|---|---|---|---|---|---|---|
| DF-14 | Tìm kiếm & Lọc | Mở màn Tìm kiếm & Lọc từ Trang chủ | Lần lượt nhập: `"Bún bò"`, `"bun bo"`, `"  BÚN   BÒ  "` | Cả 3 cách nhập đều trả về đúng các quán có món/tên khớp không phân biệt dấu, hoa/thường và khoảng trắng | Đạt | Máy ảo: `bun bo`, `" BUN   BO "` đều ra 5 quán; điện thoại: `bún bò` và `bun bo` ra cùng 5 quán |
| DF-15 | Tìm kiếm & Lọc | Đang ở màn Tìm kiếm (thử cả 2 trường hợp: chưa bật lọc và đang bật 1 bộ lọc hợp lệ) | Nhập chuỗi chỉ gồm dấu câu `"---"` hoặc `"()"` → chờ kết quả → xóa sạch về `""` | Khi gõ `"---"`/`"()"`: hiện empty state (`Không tìm thấy quán phù hợp`), không trả toàn bộ quán; khi xóa về `""`: quay về gợi ý ban đầu (`IDLE`) nếu chưa bật lọc, hoặc trả lại danh sách theo bộ lọc đang bật (không bị kẹt ở empty state) | Đạt | Máy ảo, thử `"---"` khi chưa lọc và khi đang bật 3 bộ lọc |
| DF-16 | Tìm kiếm & Lọc | Có vị trí GPS | Mở `Lọc`, nhập khoảng giá hợp lệ (vd `20000`–`50000`), chọn rating `≥ 4.0★`, chọn bán kính `≤ 3 km` → bấm `Áp dụng` → sau đó bấm `Xóa lọc` | Sau khi áp dụng: nút lọc hiện `Lọc (3)`, hiện nút `Xóa lọc`, danh sách lọc đúng cả 3 điều kiện; sau `Xóa lọc`: xóa toàn bộ tiêu chí và khôi phục trạng thái ban đầu | Đạt | Máy ảo: ra đúng 13 quán như tính từ file seed; xoay màn hình vẫn giữ bộ lọc |
| DF-17 | Tìm kiếm & Lọc | Đang ở màn Tìm kiếm | Nhập từ khóa không tồn tại (vd `"monanxyz"`) hoặc bật bộ lọc quá hẹp không quán nào thỏa | Hiện `layout_empty` với tiêu đề `"Không tìm thấy quán phù hợp"` và phụ đề tương ứng (tìm kiếm hoặc bộ lọc), không trắng màn hình | Đạt | Máy ảo (`monanxyz`), điện thoại (`sushi`) |
| DF-18 | Tìm kiếm & Lọc | Đang mở `FilterBottomSheetFragment` | Lần lượt thử: giá âm (`-1000`), chữ cái (`abc`), số tràn `int` (`999999999999`), và `min > max` (`50000` / `20000`) rồi bấm `Áp dụng` | Hiển thị lỗi tương ứng ngay trên ô nhập giá (`TextInputLayout`), BottomSheet không đóng, không áp dụng lọc sai và không crash | Đạt | Máy ảo: số tràn và `min > max` báo lỗi đúng. Bàn phím số không nhập được dấu `-` và chữ, hai ca này kiểm tra bằng `SearchFilterTest` |
| DF-19 | Tìm kiếm & Lọc | Chưa cấp quyền Vị trí hoặc GPS tắt / chưa lấy được vị trí | Vào Tìm kiếm & Lọc rồi bấm mở `Lọc` | Hiện dòng `"Chưa có vị trí GPS nên tạm tắt lọc theo khoảng cách."`; 3 chip `≤ 1 km`, `≤ 3 km`, `≤ 5 km` bị vô hiệu hóa; chip `Không giới hạn` được chọn sẵn | Đạt | Máy ảo |

## 4. Chi tiết quán & Chỉ đường (US-007, US-008, US-009)

| Mã | Nhóm | Tiền điều kiện | Các bước | Kết quả mong đợi | Trạng thái | Ghi chú |
|---|---|---|---|---|---|---|
| DF-20 | Chi tiết & Chỉ đường | Mở `RestaurantDetailFragment` với `restaurantId <= 0L` (vd `-1L`, `0L`) hoặc ID không có trong DB | Điều hướng tới `RestaurantDetailFragment` với ID không hợp lệ | Hiện `layout_error` (`"Không tìm thấy quán ăn này."`) + nút `Thử lại`; ẩn nút `Chỉ đường` và icon Yêu thích; không crash / không trắng màn | Đạt | Máy ảo, bản mở Chi tiết với id `-1` và `99999` (1) |
| DF-21 | Chi tiết & Chỉ đường | Quán có `image == null`, file ảnh không tồn tại/hỏng, hoặc tên ảnh chứa `..` / `/` | Mở màn Chi tiết quán (và kết quả Tìm kiếm) của quán đó | `AssetImageLoader` chặn path traversal và hiển thị ảnh mặc định (`bg_restaurant_placeholder`), không crash; các thông tin tên, địa chỉ, giá, rating, menu hiển thị đủ | Đạt | Máy ảo, sửa `imageName` trong database thành `../../secret.jpg` và tên file không tồn tại |
| DF-22 | Chi tiết & Chỉ đường | Quán tồn tại trong DB nhưng không có món nào trong `restaurant_foods` | Mở Chi tiết quán của quán không có thực đơn | Hiện `"Quán chưa có thực đơn."`, ẩn `rv_menu`, thông tin quán và nút `Chỉ đường` vẫn hiển thị bình thường | Đạt | Máy ảo, xóa thực đơn của một quán trong database |
| DF-23 | Chi tiết & Chỉ đường | Quán có giờ mở qua đêm (`close < open`, vd `16:00` – `01:00`) | Mở Chi tiết quán của quán mở qua đêm | Mục Giờ mở cửa hiển thị `"16:00 – 01:00 (qua đêm)"` | Đạt | Điện thoại (Tiệm Lẩu Bò Trăm Rưỡi); phần định dạng có `RestaurantFormattersTest` |
| DF-24 | Chi tiết & Chỉ đường | Quán có tọa độ `null`, `NaN`, `Infinity`, hoặc ngoài `[-90..90]` / `[-180..180]` | Mở Chi tiết quán và bấm nút `Chỉ đường` | Không crash, không gọi Intent sai; hiện Snackbar `"Quán chưa có tọa độ để chỉ đường."` | Đạt | Máy ảo, sửa vĩ độ trong database thành 200 và tắt Vị trí. Khi bật Vị trí thì xem điểm 8 ở mục 6 |
| DF-25 | Chi tiết & Chỉ đường | Thiết bị / Emulator có cài Google Maps | Mở Chi tiết một quán hợp lệ rồi bấm `Chỉ đường` | Mở ứng dụng Google Maps với đúng tọa độ quán (`google.navigation:q=lat,lng`) | Đạt | Máy ảo và điện thoại |
| DF-26 | Chi tiết & Chỉ đường | Thiết bị / Emulator không có (hoặc đã vô hiệu hóa) Google Maps, nhưng có trình duyệt web | Mở Chi tiết một quán hợp lệ rồi bấm `Chỉ đường` | Tự fallback sang trình duyệt web với URL `https://www.google.com/maps/dir/?api=1&destination=lat,lng` | Đạt | Máy ảo, tắt Google Maps: mở Chrome với đường dẫn `google.com/maps` |
| DF-27 | Chi tiết & Chỉ đường | Thiết bị / Emulator không có cả Google Maps lẫn trình duyệt web | Mở Chi tiết một quán hợp lệ rồi bấm `Chỉ đường` | Không crash; trả về `NO_APP_AVAILABLE` và hiện Snackbar `"Không thể mở ứng dụng bản đồ hoặc trình duyệt."` | Đạt | Máy ảo, tắt cả Google Maps và Chrome |
| DF-28 | Chi tiết & Chỉ đường | Đang mở Chi tiết quán (cả lúc đang xem chi tiết lẫn lúc đang báo lỗi) | Xoay màn hình ngang ↔ dọc | Giao diện dựng lại đầy đủ, giữ nguyên dữ liệu quán, thực đơn và trạng thái icon Yêu thích; không trắng màn hình | Đạt | Máy ảo, xoay khi đang xem chi tiết; chưa thử xoay ở màn báo lỗi |

## 5. Yêu thích (US-016, US-017)

| Mã | Nhóm | Tiền điều kiện | Các bước | Kết quả mong đợi | Trạng thái | Ghi chú |
|---|---|---|---|---|---|---|
| DF-29 | Yêu thích | Quán chưa nằm trong Yêu thích | Mở Chi tiết quán → bấm icon trái tim để lưu → tắt hẳn app (Force stop) → mở lại app và vào lại tab Yêu thích + Chi tiết quán đó | Khi lưu: icon tim chuyển đỏ, hiện Snackbar `"Đã thêm vào danh sách Yêu thích"`; sau khi mở lại app: quán vẫn còn trong tab Yêu thích và icon tim vẫn sáng | Đạt | Máy ảo và điện thoại |
| DF-30 | Yêu thích | Danh sách Yêu thích đang trống | Chọn tab `Yêu thích` trên Bottom Navigation | Hiện `layout_empty` (`"Chưa có quán yêu thích"` + phụ đề hướng dẫn), ẩn `rv_favorites`, không trắng màn hình | Đạt | Máy ảo |
| DF-31 | Yêu thích | Đang có ít nhất 1 quán trong Yêu thích | Bấm nút bỏ lưu trên item ở tab Yêu thích (hoặc icon tim ở Chi tiết quán) → bấm **Hủy** trên hộp thoại xác nhận | Hộp thoại đóng, quán vẫn còn nguyên trong danh sách Yêu thích | Đạt | Máy ảo và điện thoại; bỏ lưu từ tab Yêu thích |
| DF-32 | Yêu thích | Đang có đúng 1 quán trong Yêu thích | Bấm bỏ lưu quán đó → bấm **Bỏ lưu** trên hộp thoại xác nhận | Xóa quán khỏi bảng `favorites`, hiện Snackbar `"Đã xóa khỏi danh sách Yêu thích"`, danh sách chuyển ngay sang empty state (`"Chưa có quán yêu thích"`) | Đạt | Máy ảo và điện thoại |
| DF-33 | Yêu thích | Đang có ít nhất 1 quán trong Yêu thích | Ở tab Yêu thích, bấm vào thẻ quán | Mở đúng màn Chi tiết quán của quán vừa bấm, hiển thị đủ thông tin và icon trái tim đang ở trạng thái đã lưu | Đạt | Máy ảo |

---

## 6. Hạn chế đã biết / Điểm có thể tinh chỉnh ở S4-08

- **Dữ liệu ảnh quán trong seed hiện tại:** toàn bộ quán trong `app/src/main/assets/foodmap_seed.json` hiện có `"image": null` và chưa có thư mục `assets/images/`, nên mọi màn hình đều rơi về ảnh mặc định (`bg_restaurant_placeholder`); nhánh decode ảnh thật từ assets chưa được kiểm chứng bằng dữ liệu seed mặc định.
- **Các ca `DF-01`..`DF-06`, `DF-20`..`DF-22`, `DF-24`, `DF-27`** không tự xảy ra với seed mặc định trên máy chuẩn, nên được giả lập khi kiểm thử.
- **8 điểm nhỏ đã rà soát trong code (mức độ Nhỏ — không xảy ra crash hay trắng màn hình với dữ liệu nạp từ seed, có thể cân nhắc tinh chỉnh ở S4-08):**
  1. `SeedLoader.java:145-146, 257-271` (**Nhỏ**): `latitude`/`longitude` trong `RestaurantSeed` dùng kiểu nguyên thủy `double`, nên nếu JSON thiếu key tọa độ thì Gson gán mặc định `0.0, 0.0` (vẫn qua kiểm tra `[-90..90]`). Có thể đổi sang `Double` để bỏ qua bản ghi thiếu tọa độ.
  2. `SeedLoader.java:44-75` & `HomeFragment.java:298-303` (**Nhỏ**): khi seed lỗi nặng hoặc thiếu file, app không crash và hiển thị `layout_empty` (`"Chưa có quán phù hợp"`) thay vì thông báo lỗi seed riêng.
  3. `HomeFragment.java:403-412` (**Nhỏ**): `openAppSettings()` và `openLocationSettings()` gọi `startActivity(intent)` chưa bọc `try/catch (ActivityNotFoundException)` (ít rủi ro trên Android chuẩn vì luôn có app Settings).
  4. `HomeFragment.java:106-117` (**Nhỏ**): nếu `LocationState` đang `LOADING`, chưa có quyền, chưa bị chặn và `hasRequestedLocationOnce()` đã là `true` khi view tạo lại mà chưa nhận callback quyền, banner vị trí giữ ẩn (danh sách quán theo đánh giá vẫn hiển thị bình thường).
  5. `SearchResultAdapter.java:94-97` (**Nhỏ**): luôn định dạng `priceMin – priceMax` kể cả khi `priceMin == priceMax` (khác với `HomeRestaurantAdapter.java:97-105` và `RestaurantFormatters.java:33-38` vốn hiển thị 1 mức giá).
  6. `RestaurantDetailFragment.java:238-246` & `FavoriteFragment.java:50-60` (**Nhỏ**): hộp thoại xác nhận bỏ lưu (`MaterialAlertDialogBuilder`) không dùng `DialogFragment`, nên sẽ tự đóng (kèm log `WindowLeaked`) nếu xoay màn hình đúng lúc dialog đang mở; dữ liệu không bị ảnh hưởng.
  7. `FavoriteFragment.java:74-78` (**Nhỏ**): `onDestroyView()` chưa gọi `binding.rvFavorites.setAdapter(null)` trước khi gán `binding = null` (thiếu đồng bộ dọn Adapter so với `HomeFragment` và `SearchFragment`).
  8. `DistanceCalculator.java:54` & `RestaurantRepository.java:217` (**Nhỏ**): nếu database có quán với tọa độ ngoài phạm vi thì Trang chủ crash khi có vị trí. Chỉ xảy ra khi sửa tay database, vì `SeedLoader` đã bỏ qua các quán này lúc nạp (DF-04).

## 7. Gợi ý đưa vào báo cáo S5-02 & Ca trọng tâm test chéo S4-05

- **Gợi ý đưa vào báo cáo S5-02:**
  - Kết quả chạy bộ unit test JUnit (`112/112` pass, gồm `SeedLoaderTest`, `RestaurantRepositoryTest`, `SearchFilterTest`, `DirectionsHelperTest`, `RestaurantFormattersTest`, `TextNormalizerTest`, `LocationHelperTest`, `PermissionStatusTest`, `DistanceCalculatorTest`, `ResourceTest`).
  - Nhóm minh chứng xử lý biên & tính ổn định offline: Trang chủ vẫn hoạt động bình thường khi từ chối quyền vị trí hoặc tắt GPS (không tọa độ giả `(0, 0)`); Tìm kiếm chịu tải dấu câu/tiếng Việt không dấu và validate đầu vào giá; Chỉ đường fallback từ Google Maps sang trình duyệt và báo lỗi an toàn khi thiếu cả hai; Yêu thích có xác nhận trước khi xóa và quay về empty state khi rỗng.
- **Ca trọng tâm gợi ý cho Đạt test chéo (S4-05) trên Emulator/máy thật:**
  - `DF-07`, `DF-09`, `DF-10`, `DF-13` (quyền Vị trí, GPS tắt, thoát màn khi đang chờ GPS ở Trang chủ).
  - `DF-14`, `DF-15`, `DF-16`, `DF-18`, `DF-19` (tìm kiếm tiếng Việt + dấu câu rồi xóa về rỗng, lọc kết hợp + `Xóa lọc`, validation giá, khóa lọc khoảng cách khi thiếu GPS).
  - `DF-23`, `DF-25`, `DF-26`, `DF-28` (giờ mở qua đêm, Chỉ đường có Maps vs tắt Maps fallback trình duyệt, xoay màn hình Chi tiết quán).
  - `DF-29`, `DF-31`, `DF-32`, `DF-33` (lưu bền vững sau khi tắt app, Hủy vs Bỏ lưu về empty state, mở đúng Chi tiết quán từ Yêu thích).
