plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.jetbrains.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)

    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}
android {

    namespace = "com.baidaidai.rootless_store.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    buildFeatures {
        aidl = true
    }
}

dependencies {

    // Basic JitPack AndroidX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.documentfile)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.datastore.preferences)





    // Other
    testImplementation(libs.junit)
    testImplementation("io.mockk:mockk:1.14.11")
    testImplementation("io.ktor:ktor-client-mock:3.5.0")
    implementation(libs.core)
    implementation(libs.api)
    implementation(libs.provider)
    implementation(libs.material)

    implementation(libs.kotlinx.serialization.json)

    // Room Libs
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)

    // Hilt Libs
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // Paging Libs
    implementation(libs.androidx.paging.runtime)

    // Ktor Libs
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.android)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    // Coroutine
    implementation(libs.kotlinx.coroutines.android)

    // kotlin-result
    implementation("com.michael-bull.kotlin-result:kotlin-result:2.3.1")
    implementation("com.michael-bull.kotlin-result:kotlin-result-coroutines:2.3.1")

    // bouncy castle
    implementation("org.bouncycastle:bcprov-jdk18on:1.86")  // 基础密码学算法
    implementation("org.bouncycastle:bcpkix-jdk18on:1.86")  // 高级证书API

    // LiteRT LLM
    implementation(libs.litertlm.android)

    // Json serialization
    api(libs.kotlinx.serialization.json)

    // Json chema - ktor
    implementation("io.ktor:ktor-openapi-schema:3.6.1")

    // Local Modules
    implementation(project(":illusioncube"))
    implementation(project(":domain"))
    implementation(project(":core"))

}
