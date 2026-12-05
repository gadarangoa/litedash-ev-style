plugins {
    alias(libs.plugins.android.library)
}

// Pico y placa (Bogotá): solo reglas y fechas, sin interfaz ni dependencias. La pieza y los ajustes viven en :app.
android {
    namespace = "com.irvingguerra.litedash.feature.picoyplaca"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig { minSdk = libs.versions.minSdk.get().toInt() }
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.jvm.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.jvm.get())
    }
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
}

dependencies {
    testImplementation(libs.junit)
}
