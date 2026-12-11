package com.example.foodmap.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "foods",
        indices = {@Index("category")}
)
public class Food {
    @PrimaryKey(autoGenerate = false)
    private long id;
    @NonNull
    private String name;
    @NonNull
    private String nameNormalized;
    @NonNull
    private String category;

    public Food() {
        // Room cần constructor mặc định không tham số để khởi tạo đối tượng từ Cursor
    }

    @Ignore
    public Food(long id, @NonNull String name, @NonNull String nameNormalized, @NonNull String category) {
        this.id = id;
        this.name = name;
        this.nameNormalized = nameNormalized;
        this.category = category;
    }

    public long getId() {
        return id;
    }

    @NonNull
    public String getName() {
        return name;
    }

    @NonNull
    public String getNameNormalized() {
        return nameNormalized;
    }

    @NonNull
    public String getCategory() {
        return category;
    }

    public void setId(long id) {
        this.id = id;
    }

    public void setName(@NonNull String name) {
        this.name = name;
    }

    public void setNameNormalized(@NonNull String nameNormalized) {
        this.nameNormalized = nameNormalized;
    }

    public void setCategory(@NonNull String category) {
        this.category = category;
    }
}
