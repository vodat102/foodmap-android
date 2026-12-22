# Locked decisions (do not change without an ADR)

Everything below is already decided in `docs/product-spec.md` v0.3, `docs/database-design.md`,
`docs/adr/` and `docs/course-requirements.md`. Follow it as written. Do not "improve" it with a
newer or more popular choice. If a task seems to need something that breaks a rule here, stop,
explain why, and propose an ADR in `docs/adr/` instead of coding it.

## 1. Language and toolchain
- App code is **Java only**, language level **Java 17**
  (`compileOptions` source/target = `JavaVersion.VERSION_17`).
- No Kotlin in the app: no `.kt` files, no `kotlin-android` plugin, no `kapt`, no KSP, no coroutines,
  no `Flow`. Gradle build scripts stay `*.gradle.kts` (Kotlin DSL is the build tool, not app code).
- Do not use Java features newer than 17: no pattern matching for `switch`, record patterns,
  virtual threads, sequenced collections, string templates, unnamed variables.
- `minSdk = 24`: do not use APIs that need a higher level without a version check.
  In particular **no `java.time`** (API 26). Times are `long` epoch millis
  (`System.currentTimeMillis()`); format with `java.text.SimpleDateFormat` / `android.text.format.DateFormat`.
- Annotation processors use `annotationProcessor(...)` (e.g. `room-compiler`), never `kapt`/`ksp`.
- New dependencies go through `gradle/libs.versions.toml` first, then `app/build.gradle.kts`.
  Prefer the plain Java artifact over a `-ktx` one when both exist.

## 2. UI
- XML layouts + View system, AppCompat + Material Components. **No Jetpack Compose.**
- No cross-platform frameworks (React Native, Flutter, ...) — forbidden by the course.
- ViewBinding, not `findViewById`. Lists: RecyclerView + ListAdapter + DiffUtil.
- Exactly **6 MVP screens** (spec 6.3): Trang chủ, Tìm kiếm & Lọc, Chi tiết quán, Chụp Check-in,
  Nhật ký ăn uống, Yêu thích. Trang chủ / Nhật ký / Yêu thích switch with **Bottom Navigation**.
  Do not add screens (login, settings, map, profile, ...) unless a task says so.
- Navigation uses a single `MainActivity` + **manual Fragment transactions** (`FragmentManager` +
  `addToBackStack`), **not** the Jetpack Navigation component (decided in PR #66, S1-10): 3 root
  tabs switch without adding to the back stack; sub-screens add to the back stack and hide
  `BottomNavigationView`.

## 3. Architecture
- MVVM: Activity/Fragment → ViewModel (package per feature) → Repository → DAO (Room).
- No business logic, validation or DB access in Activity/Fragment.
- Async: **LiveData + `Resource<T>`** (LOADING / SUCCESS / ERROR) and an `Executor` for Room / file I/O.
  No RxJava, no coroutines, no `Flow`, no `AsyncTask`.
- Distance is computed in the Repository with `util/DistanceCalculator` (Haversine), **not in SQL**.
- Search uses the `nameNormalized` columns and `util/TextNormalizer.normalize` for user input.

## 4. Data (source of truth: `docs/database-design.md`)
- Storage is **Room only**. No Retrofit/OkHttp/Volley, no Firebase, no REST API, no cloud DB in the MVP.
  Do not store entities in SharedPreferences or files.
- Five entities only: `Restaurant`, `Food`, `RestaurantFood`, `CheckIn`, `Favorite`. **No `Review` entity.**
  Table names, column names, Java types (primitive = NOT NULL, boxed = nullable), keys, indexes and
  `onDelete` rules are exactly as in `database-design.md`. If code must differ, update that doc first,
  in the same PR.
- Restaurant / Food / RestaurantFood are **read-only**, loaded from `app/src/main/assets/foodmap_seed.json`
  once (when `restaurants` is empty) inside one transaction. Bad records are skipped and logged, never crash.
- Price lives in `RestaurantFood.price` (int, VND). `Food` has no price column.
- Opening hours are minutes from 0h (`openMinutes`, `closeMinutes`); `close < open` means open overnight.
- All timestamps are `long` epoch millis. No TypeConverters needed — do not add them.
- `AppDatabase`: `version = 1`, `exportSchema = true`. **Never** `fallbackToDestructiveMigration()`.
  Schema is locked after the week-3 review (20/12/2026); after that, bump the version and write a `Migration`.

## 5. Food Check-in
- Photo **only from the in-app camera (CameraX)**. No gallery picker, no `ACTION_IMAGE_CAPTURE` intent.
- Location from the **Fused Location Provider**.
- `photoPath`, `latitude`, `longitude`, `capturedAt` are set at capture time and **never editable**:
  the DAO has no update for them; the edit screen changes only `caption`, `rating`, `updatedAt`.
- No location → `latitude`/`longitude` are `null` (never `0,0`), and the check-in can still be saved.
- `restaurantId` is nullable: suggest the nearest restaurant, user confirms or picks another, or none.
- Validation in ViewModel/Repository (with unit tests): `caption` ≤ **200** chars, `rating` required **1–5**.
- Photo file in `getFilesDir()`; Room stores only the path. Deleting a check-in deletes the file.
  The timeline loads downsampled thumbnails.

## 6. MVP scope (ADR-002)
- Filters: **distance, price range, rating** only.
- "Chỉ đường" opens the Google Maps app via Intent; no maps app → browser or an error message.
  **No Google Maps SDK, no API key.** The app must build and run with no keys.
- Restaurant detail shows: name, image, address, Chỉ đường, price range, rating, menu, opening hours,
  Favorite button. It does **not** show check-ins.
- Out of scope for the MVP — do not build, stub or "prepare" them: login/account, Firebase, friends/feed/
  reactions/comments, reviews, recommendation / "What should I eat?", admin, analytics, in-app map,
  category or open-now filter, check-ins on restaurant detail.
- During development use a default location around Làng Đại học / Thủ Đức before wiring real GPS.

## 7. Must-handle cases (graded)
- Location denied → app still works: pick restaurant manually, no distance sort.
- Camera denied → message + button to open app Settings.
- No location at check-in → save without a restaurant.
- Empty list or broken seed → empty state / error message, never a blank screen or crash.
- Invalid input → validated with a clear message. Delete check-in / remove favorite → confirmation dialog.

## 8. Not decided yet — ask before choosing
- Image loading library (Glide / Coil / manual `BitmapFactory` downsampling).
- Distance radius options (draft: 1 / 3 / 5 km / Không giới hạn — still open in `database-design.md` §8).
- Anything not covered by this file or the docs: say it is not decided and ask; do not pick silently.
