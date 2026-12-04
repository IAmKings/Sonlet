plugins {
    id("com.android.library")
    // api 里有供 Compose 使用的状态类(DictationUiState),
    // 需要 Compose 编译器生成 $stable 字段,否则宿主模块的生成代码找不到它
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.sonlet.voiceinput.api"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)
    // 只为让 Compose 编译器生成 $stable;运行期由宿主模块提供,不传递给使用方
    compileOnly(platform(libs.androidx.compose.bom))
    compileOnly("androidx.compose.runtime:runtime")
    testCompileOnly(platform(libs.androidx.compose.bom))
    testCompileOnly("androidx.compose.runtime:runtime")

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
