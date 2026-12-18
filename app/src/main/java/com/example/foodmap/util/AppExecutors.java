package com.example.foodmap.util;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Luồng nền dùng chung cho Room (các hàm DAO đồng bộ) và đọc/ghi file.
 *
 * <p>Main thread chỉ để vẽ giao diện: chạy việc chậm ở đó làm app đứng hình, nên Room báo lỗi nếu
 * gọi hàm DAO đồng bộ trên main thread. Repository gọi DAO qua {@link #io()}:
 * <pre>{@code
 * AppExecutors.io().execute(() -> checkInDao.insert(checkIn));
 * }</pre>
 *
 * <p>Hàm DAO trả về {@code LiveData} thì Room tự chạy nền, không cần lớp này.
 */
public final class AppExecutors {

    /**
     * Chỉ <b>một</b> luồng: các việc chạy lần lượt theo đúng thứ tự gửi vào, ví dụ lưu rồi bỏ lưu
     * một quán liên tiếp không bị đảo thứ tự.
     */
    private static final Executor IO =
            Executors.newSingleThreadExecutor(task -> new Thread(task, "foodmap-io"));

    private AppExecutors() {
        // Lớp tiện ích: chỉ có hàm static, không tạo đối tượng.
    }

    public static Executor io() {
        return IO;
    }
}
