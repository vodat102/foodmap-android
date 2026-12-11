package com.example.foodmap.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "restaurants")
public class Restaurant {
    @PrimaryKey(autoGenerate = false)
    private long id;
    @NonNull
    private String name;
    @NonNull
    private String nameNormalized;
    @NonNull
    private String address;
    private double latitude;
    private double longitude;
    private int priceMin;
    private int priceMax;
    private double rating;
    private int openMinutes;
    private int closeMinutes;
    @Nullable
    private String imageName;

    public Restaurant(){

    }
    @Ignore
    public Restaurant(long id, @NonNull String name, @NonNull String nameNormalized, @NonNull String address, double latitude, double longitude, int priceMin, int priceMax, double rating, int openMinutes, int closeMinutes, @Nullable String imageName) {
        this.id = id;
        this.name = name;
        this.nameNormalized = nameNormalized;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.priceMin = priceMin;
        this.priceMax = priceMax;
        this.rating = rating;
        this.openMinutes = openMinutes;
        this.closeMinutes = closeMinutes;
        this.imageName = imageName;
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
    public String getAddress() {
        return address;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public int getPriceMin() {
        return priceMin;
    }

    public int getPriceMax() {
        return priceMax;
    }

    public double getRating() {
        return rating;
    }

    public int getOpenMinutes() {
        return openMinutes;
    }

    public int getCloseMinutes() {
        return closeMinutes;
    }

    @Nullable
    public String getImageName() {
        return imageName;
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

    public void setAddress(@NonNull String address) {
        this.address = address;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public void setPriceMin(int priceMin) {
        this.priceMin = priceMin;
    }

    public void setPriceMax(int priceMax) {
        this.priceMax = priceMax;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public void setOpenMinutes(int openMinutes) {
        this.openMinutes = openMinutes;
    }

    public void setCloseMinutes(int closeMinutes) {
        this.closeMinutes = closeMinutes;
    }

    public void setImageName(@Nullable String imageName) {
        this.imageName = imageName;
    }
}
