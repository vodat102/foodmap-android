# Thiết kế cơ sở dữ liệu (Room) – FoodMap MVP

- Trạng thái: **Bản nháp – chờ cả hai thành viên duyệt qua PR** (T1-02)
- Ngày: 01/12/2026
- Căn cứ: `docs/product-spec.md` v0.3 (mục 6.1, 6.3, 6.4, 8), ADR-001, ADR-002, `docs/course-requirements.md`
- Phạm vi: Giai đoạn 1 (MVP, offline). Không có entity Review (ADR-002, spec 7.4).

Tài liệu này là nguồn chuẩn khi viết `@Entity`, `@Dao` (T1-04 → T1-07), seed JSON (T1-08) và SeedLoader (T1-09). **Code khác tài liệu thì sửa tài liệu trước, trong cùng PR.**

---

## 1. Tổng quan

| Bảng | Entity | Loại dữ liệu | Nguồn | Người code |
|---|---|---|---|---|
| `restaurants` | `Restaurant` | Chỉ đọc | Seed JSON | Diễn (T1-04) |
| `foods` | `Food` | Chỉ đọc | Seed JSON | Diễn (T1-04) |
| `restaurant_foods` | `RestaurantFood` | Chỉ đọc | Seed JSON (`menu` của từng quán) | Diễn (T1-04) |
| `check_ins` | `CheckIn` | **Người dùng tạo** – thêm/xem/sửa/xóa | Camera + GPS + form | Đạt (T1-05) |
| `favorites` | `Favorite` | Người dùng tạo – thêm/xóa | Nút Yêu thích | Diễn (T1-06) |

`AppDatabase` (singleton, `version = 1`, `exportSchema = true`) gom cả 5 entity – Đạt (T1-07). Hàm DAO đồng bộ chạy trên luồng nền `util/AppExecutors.io()`.

Vị trí code (theo `AGENTS.md`): entity trong `data/local/entity/`, DAO trong `data/local/dao/`, `AppDatabase` và `SeedLoader` trong `data/local/`, hàm chuẩn hóa `TextNormalizer.normalize` và `DistanceCalculator` trong `util/`.

**Thực thể chính đáp ứng yêu cầu CRUD của môn học là `CheckIn`.**

## 2. Sơ đồ quan hệ (ERD)

```mermaid
erDiagram
    restaurants ||--o{ restaurant_foods : "bán"
    foods       ||--o{ restaurant_foods : "có ở"
    restaurants |o--o{ check_ins        : "gắn với (có thể không)"
    restaurants ||--o| favorites        : "được lưu"

    restaurants {
        long id PK
        String name
        String nameNormalized
        String address
        double latitude
        double longitude
        int priceMin
        int priceMax
        double rating
        int openMinutes
        int closeMinutes
        String imageName
    }
    foods {
        long id PK
        String name
        String nameNormalized
        String category
    }
    restaurant_foods {
        long restaurantId PK, FK
        long foodId PK, FK
        int price
    }
    check_ins {
        long id PK
        String photoPath
        Double latitude
        Double longitude
        long capturedAt
        Long restaurantId FK
        String caption
        int rating
        long createdAt
        long updatedAt
    }
    favorites {
        long restaurantId PK, FK
        long savedAt
    }
```

Quan hệ:

- **Restaurant – Food: nhiều-nhiều**, qua bảng trung gian `restaurant_foods`. Một quán bán nhiều món, một món có ở nhiều quán, và **mỗi quán bán một món với giá riêng**, nên giá nằm ở bảng trung gian.
- **Restaurant – CheckIn: một-nhiều, không bắt buộc.** Check-in có thể không gắn quán nào (không có quán phù hợp, hoặc không có vị trí).
- **Restaurant – Favorite: một-một, không bắt buộc.** Mỗi quán được lưu tối đa một lần, nên `restaurantId` vừa là khóa chính vừa là khóa ngoại.

## 3. Chi tiết từng bảng

Quy ước: kiểu Java nguyên thủy (`long`, `int`, `double`) = **NOT NULL**; kiểu đối tượng (`Long`, `Double`, `String`) có thể null nếu ghi "Có" ở cột Null.

### 3.1. `restaurants` (chỉ đọc)

| Cột | Kiểu Java | Null | Ràng buộc / Ghi chú |
|---|---|---|---|
| `id` | `long` | Không | Khóa chính, **lấy từ seed** (`autoGenerate = false`) |
| `name` | `String` | Không | Tên quán |
| `nameNormalized` | `String` | Không | `name` đã bỏ dấu + chữ thường, SeedLoader tự tính. Dùng để tìm kiếm |
| `address` | `String` | Không | |
| `latitude` | `double` | Không | −90 … 90 |
| `longitude` | `double` | Không | −180 … 180 |
| `priceMin` | `int` | Không | VND, giá thấp nhất trong menu. `priceMin ≤ priceMax` |
| `priceMax` | `int` | Không | VND, giá cao nhất trong menu |
| `rating` | `double` | Không | 0 … 5, lấy từ seed |
| `openMinutes` | `int` | Không | Số phút tính từ 0h, 0 … 1439. Ví dụ 06:30 → 390 |
| `closeMinutes` | `int` | Không | 0 … 1439. **`closeMinutes < openMinutes` nghĩa là quán mở qua đêm** |
| `imageName` | `String` | Có | Tên file trong `assets/images/`; hiện dùng 7 hình minh họa theo loại món chính của quán. `null` → ảnh mặc định |

### 3.2. `foods` (chỉ đọc)

| Cột | Kiểu Java | Null | Ràng buộc / Ghi chú |
|---|---|---|---|
| `id` | `long` | Không | Khóa chính, lấy từ seed |
| `name` | `String` | Không | Tên món, ví dụ "Bún bò" |
| `nameNormalized` | `String` | Không | Ví dụ "bun bo", SeedLoader tự tính |
| `category` | `String` | Không | Danh mục, ví dụ "Bún/Phở". **Có index** (duyệt theo danh mục ở Trang chủ) |

Món **không có cột giá**, vì giá phụ thuộc quán (xem `restaurant_foods.price`).

### 3.3. `restaurant_foods` (chỉ đọc, bảng trung gian)

| Cột | Kiểu Java | Null | Ràng buộc / Ghi chú |
|---|---|---|---|
| `restaurantId` | `long` | Không | Khóa ngoại → `restaurants.id`, `onDelete = CASCADE` |
| `foodId` | `long` | Không | Khóa ngoại → `foods.id`, `onDelete = CASCADE`. **Có index** |
| `price` | `int` | Không | VND, giá món tại quán này, > 0 |

- Khóa chính kép `(restaurantId, foodId)`: một món chỉ xuất hiện một lần trong menu của một quán.
- Không có cột `isAvailable`: seed là dữ liệu tĩnh, món có trong `menu` của quán coi như đang bán.
- `restaurantId` không cần index riêng vì là cột đầu của khóa chính kép. `foodId` cần index, nếu không Room sẽ cảnh báo lúc build.

### 3.4. `check_ins` (người dùng tạo – CRUD)

| Cột | Kiểu Java | Null | Ràng buộc / Ghi chú |
|---|---|---|---|
| `id` | `long` | Không | Khóa chính, `autoGenerate = true` |
| `photoPath` | `String` | Không | Đường dẫn file ảnh trong `getFilesDir()`. Room chỉ lưu đường dẫn, không lưu ảnh |
| `latitude` | `Double` | **Có** | Tự động lúc chụp. `null` khi người dùng từ chối quyền vị trí hoặc không lấy được GPS |
| `longitude` | `Double` | **Có** | Như trên |
| `capturedAt` | `long` | Không | Epoch millis, tự động lúc chụp |
| `restaurantId` | `Long` | **Có** | Khóa ngoại → `restaurants.id`, `onDelete = SET_NULL`. **Có index**. `null` = không gắn quán |
| `caption` | `String` | Có | **Tối đa 200 ký tự** |
| `rating` | `int` | Không | **Bắt buộc, 1 … 5** |
| `createdAt` | `long` | Không | Epoch millis, lúc lưu lần đầu |
| `updatedAt` | `long` | Không | Epoch millis, cập nhật mỗi lần sửa |

Quy tắc nghiệp vụ (spec 6.1):

- **Không sửa được** `photoPath`, `latitude`, `longitude`, `capturedAt`. DAO không có hàm cập nhật các cột này. Màn hình sửa chỉ đổi `caption`, `rating`, `updatedAt`.
- Xóa check-in thì **xóa cả file ảnh** (T3-06).
- Room **không hỗ trợ ràng buộc CHECK** bằng annotation, nên giới hạn caption (≤ 200) và rating (1–5) được **validate ở tầng ViewModel/Repository** trước khi lưu, có unit test (T4-03).

### 3.5. `favorites` (người dùng tạo)

| Cột | Kiểu Java | Null | Ràng buộc / Ghi chú |
|---|---|---|---|
| `restaurantId` | `long` | Không | Khóa chính **và** khóa ngoại → `restaurants.id`, `onDelete = CASCADE` |
| `savedAt` | `long` | Không | Epoch millis. Danh sách Yêu thích sắp mới nhất lên đầu |

## 4. Các quyết định thiết kế

| # | Quyết định | Lý do |
|---|---|---|
| 1 | Restaurant/Food lấy ID từ seed; CheckIn tự sinh ID | `menu` trong seed tham chiếu `foodId`, nên ID phải ổn định giữa các lần nạp |
| 2 | Giá món nằm ở `restaurant_foods.price`; quán có `priceMin`/`priceMax` | Cùng một món mỗi quán một giá. Bộ lọc khoảng giá dùng `priceMin`/`priceMax` của quán |
| 3 | JSON ghi giờ `"HH:mm"`, Room lưu số phút từ 0h | JSON dễ nhập tay; so sánh số nguyên đơn giản; biểu diễn được quán mở qua đêm |
| 4 | Danh mục là cột text trong `foods` | MVP chỉ cần duyệt theo danh mục, không cần bảng riêng |
| 5 | Cột `nameNormalized` cho Restaurant và Food | Tìm kiếm có dấu/không dấu bằng SQL `LIKE` (T2-03). SQLite không có hàm bỏ dấu, nên phải tính sẵn |
| 6 | Ảnh quán trong `assets/images/`, cột `imageName` | App chạy offline (ADR-001); thiếu ảnh dùng ảnh mặc định |
| 7 | Tọa độ check-in cho phép null | Người dùng từ chối quyền vị trí vẫn check-in được (T3-02). Lưu 0,0 sẽ sai nghĩa |
| 8 | `check_ins.restaurantId` nullable, `SET_NULL` | Không có quán phù hợp vẫn lưu check-in (spec 6.1) |
| 9 | Caption ≤ 200 ký tự; rating bắt buộc 1–5 | Một con số chung cho validate (T3-03) và unit test (T4-03) |
| 10 | Thời gian lưu `long` epoch millis | Không cần TypeConverter, dễ sắp xếp và giải thích |
| 11 | DAO lọc giá + rating; Repository tính khoảng cách | SQLite trên Android không đảm bảo có hàm lượng giác cho Haversine; vị trí người dùng thay đổi nên không lưu sẵn khoảng cách được |
| 12 | `version = 1`, `exportSchema = true`; quy tắc đổi lược đồ ở mục 7 | File schema JSON là bằng chứng thiết kế; tránh mất dữ liệu demo |

Đã cân nhắc và không dùng: commit file `.db` lên GitHub (file database nằm trong bộ nhớ app trên máy, cài lại app không ghi đè, file nhị phân không merge được); database trên cloud như Neon (trái ADR-001 offline, phải có backend và xử lý mất mạng). Database cloud để dành cho Giai đoạn 2.

## 5. Định dạng seed JSON (`app/src/main/assets/foodmap_seed.json`)

```json
{
  "seedVersion": 1,
  "foods": [
    { "id": 1, "name": "Bún bò", "category": "Bún/Phở" },
    { "id": 2, "name": "Cơm tấm", "category": "Cơm" }
  ],
  "restaurants": [
    {
      "id": 1,
      "name": "Quán ví dụ A",
      "address": "Đường ví dụ, Linh Trung, Thủ Đức",
      "latitude": 10.8700,
      "longitude": 106.8030,
      "priceMin": 40000,
      "priceMax": 45000,
      "rating": 4.3,
      "open": "06:00",
      "close": "21:30",
      "image": "r001.jpg",
      "menu": [
        { "foodId": 1, "price": 40000 },
        { "foodId": 2, "price": 45000 }
      ]
    }
  ]
}
```

### 5.1. Ánh xạ JSON → bảng

| JSON | Bảng / cột | Xử lý của SeedLoader |
|---|---|---|
| `foods[]` | `foods` | `nameNormalized = normalize(name)` |
| `restaurants[]` | `restaurants` | `nameNormalized = normalize(name)`; `open`/`close` → `openMinutes`/`closeMinutes`; `image` → `imageName` |
| `restaurants[].menu[]` | `restaurant_foods` | Mỗi phần tử thành một dòng `(restaurantId, foodId, price)` |

Yêu cầu dữ liệu (T1-08): ≥ 30 quán, ≥ 40 món, tọa độ thật quanh ĐHQG/Thủ Đức. `priceMin`/`priceMax` phải khớp giá thấp nhất/cao nhất trong `menu`.

### 5.2. Kiểm tra dữ liệu lỗi khi nạp (T1-09, yêu cầu "dữ liệu lỗi")

| Trường hợp | Xử lý |
|---|---|
| File không tồn tại hoặc JSON sai cú pháp | Không crash: ghi log, không nạp gì, màn hình hiện thông báo lỗi / empty state |
| Thiếu `id` hoặc `name` | Bỏ qua bản ghi đó, ghi log |
| Tọa độ ngoài phạm vi, `priceMin > priceMax`, `rating` ngoài 0–5, giờ sai định dạng `HH:mm` | Bỏ qua quán đó, ghi log |
| `menu` tham chiếu `foodId` không tồn tại | Bỏ qua dòng menu đó, ghi log |

Gợi ý cho T1-09:

- Nạp theo thứ tự `foods` → `restaurants` → `restaurant_foods`, **trong một transaction** (`runInTransaction`). Lỗi giữa chừng thì không để lại dữ liệu dở dang.
- "Chỉ nạp 1 lần": kiểm tra bảng `restaurants` rỗng thì mới nạp.

## 6. Các truy vấn chính (để kiểm tra lược đồ đáp ứng đủ luồng)

| Màn hình / luồng | Truy vấn | Việc |
|---|---|---|
| Tìm kiếm (Flow 1) | Quán có tên khớp **hoặc** bán món có tên khớp `nameNormalized LIKE '%' \|\| :q \|\| '%'` (query đã qua `normalize`) | T1-04, T2-03 |
| Bộ lọc | `priceMin <= :maxPrice AND priceMax >= :minPrice AND rating >= :minRating` (khoảng giá **giao nhau** là khớp) | T1-04, T2-04 |
| Khoảng cách | Repository tính bằng `DistanceCalculator`, bỏ quán vượt bán kính, sắp gần → xa. Mức bán kính: 1 / 3 / 5 km / Không giới hạn | T1-11, T2-04 |
| Trang chủ (Flow 2) | Danh sách danh mục (`SELECT DISTINCT category`); quán theo danh mục (JOIN `restaurant_foods`, `foods`) | T2-01, T2-02 |
| Chi tiết quán | Quán theo `id`; menu = `foods` JOIN `restaurant_foods` lấy kèm `price` | T2-05 |
| Nhật ký (Flow 4) | `check_ins` LEFT JOIN `restaurants` (lấy tên quán, có thể null), `ORDER BY capturedAt DESC` | T3-04 |
| Gợi ý quán khi check-in | Lấy tất cả quán, Repository tính khoảng cách tới vị trí chụp, chọn quán gần nhất trong bán kính 200 m; sai số vị trí trên 100 m hoặc không rõ thì không gợi ý | T3-02 |
| Yêu thích | `favorites` JOIN `restaurants`, `ORDER BY savedAt DESC`; kiểm tra đã lưu theo `restaurantId` | T1-06, T3-07, T3-08 |

Ví dụ truy vấn tìm kiếm (dùng `LEFT JOIN` để quán chưa có menu vẫn tìm được theo tên quán):

```sql
SELECT DISTINCT r.* FROM restaurants r
LEFT JOIN restaurant_foods rf ON rf.restaurantId = r.id
LEFT JOIN foods f ON f.id = rf.foodId
WHERE r.nameNormalized LIKE '%' || :q || '%'
   OR f.nameNormalized LIKE '%' || :q || '%'
```

Hàm `TextNormalizer.normalize` (trong `util/`, có unit test `TextNormalizerTest`) dùng chung cho SeedLoader và cho chữ người dùng gõ: tách dấu bằng `Normalizer` NFD → xóa dấu kết hợp (`\p{M}`) → **thay tay `đ`/`Đ` → `d`/`D`** (NFD không tách được chữ này) → chuyển chữ thường (`Locale.ROOT`) → thay mọi chuỗi ký tự không phải chữ/số (`[^\p{L}\p{N}]+`, gồm dấu câu và mọi khoảng trắng kể cả `\u00A0`) thành một khoảng trắng đơn → cắt khoảng trắng hai đầu (`trim`).

## 7. Quy tắc thay đổi lược đồ

| # | Quy tắc |
|---|---|
| 12a | Tuần 1–3 giữ `version = 1`. Đổi lược đồ thì **gỡ app (hoặc Clear data)** rồi chạy lại; seed tự nạp lại. Manifest đặt `allowBackup="false"` để Android không khôi phục database cũ khi cài lại app. PR sửa `entity/` dùng scope `(room)` trong tiêu đề và có dòng **"⚠ Đổi lược đồ: gỡ app trước khi chạy"** trong mô tả |
| 12b | **Không** dùng `fallbackToDestructiveMigration()` (xóa dữ liệu mà không báo) |
| 12c | **Khóa lược đồ** tại buổi review cuối Tuần 3 (T3-11, 20/12/2026). Sau mốc này, bắt buộc đổi thì tăng `version` và viết `Migration` |
| 12d | `exportSchema = true`; Room ghi schema vào `app/schemas/` mỗi lần build, file JSON này được commit cùng PR đổi lược đồ |

Gặp lỗi *"Room cannot verify the data integrity"* sau khi `git pull` → không phải lỗi code: gỡ app rồi chạy lại.

## 8. Việc còn mở

- [x] **Cột `isAvailable` của RestaurantFood: không thêm.** Seed là dữ liệu tĩnh nên món có trong `menu` coi như đang bán. Đã sửa dòng tương ứng trong `AGENTS.md`.
- [x] `normalize` + unit test: Đạt làm trong S1-11 (`util/TextNormalizer`), cùng `util/DistanceCalculator`; Diễn review.
- [ ] Xác nhận các mức bán kính lọc: 1 / 3 / 5 km / Không giới hạn.
- [x] Sửa bảng 6.4 trong `docs/product-spec.md`: giá món chuyển từ Food sang RestaurantFood.
- [ ] Sửa tiêu chí T1-04 trong bảng phân công: "Query tìm theo tên món, lọc giá/rating; khoảng cách tính ở Repository".
- [x] Thêm quy tắc 12a vào `docs/CONTRIBUTING.md` (mục 5 "Mở Pull Request" và "Tình huống hay gặp").
