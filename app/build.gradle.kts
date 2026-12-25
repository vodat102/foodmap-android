plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.foodmap"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.foodmap"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        javaCompileOptions {
            annotationProcessorOptions {
                // Room ghi lược đồ ra app/schemas/*.json; commit file này cùng code
                arguments["room.schemaLocation"] = "$projectDir/schemas"
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        // Java 17 theo .agents/rules/android-java.md (CI cũng chạy JDK 17)
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        // Sinh lớp *Binding từ layout XML, thay cho findViewById
        viewBinding = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // MVVM: ViewModel + LiveData
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)

    // Room: runtime nằm trong app; compiler chỉ chạy lúc build để sinh code DAO/Database
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    // Đọc seed JSON (SeedLoader)
    implementation(libs.gson)

    // Food Check-in: CameraX + vị trí (Fused Location). Không dùng Maps SDK (ADR-002)
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    // CameraX dùng lớp này trong API nhưng không khai báo kèm: thiếu thì javac báo lỗi
    implementation(libs.concurrent.futures)
    implementation(libs.play.services.location)

    testImplementation(libs.junit)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)

    implementation(libs.recyclerview)
}