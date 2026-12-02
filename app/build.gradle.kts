import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// 签名配置来自 rootProject/keystore.properties(本地自建、CI 从 Secrets 还原),不入库
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}
val releaseStoreFile = keystoreProperties.getProperty("storeFile")
    ?.takeIf { it.isNotBlank() }
    ?.let { rootProject.file(it) }
// 只有 keystore 文件真的存在才启用签名,占位符或路径打错时回落到 unsigned
val hasReleaseSigning = releaseStoreFile?.exists() == true

// 版本号由 CI 按 tag 注入(见 .github/workflows/release.yml),本地构建沿用下方默认值
val sonletVersionName = providers.gradleProperty("sonletVersionName").orNull
val sonletVersionCode = providers.gradleProperty("sonletVersionCode").orNull?.toInt()

// 模型分发方式:bundled(模型打进 APK) / managed(模型由 ModelShelf 共享库下载)
val modelDistribution = providers.gradleProperty("modelDistribution").getOrElse("bundled")
val isBundledDistribution = modelDistribution == "bundled"

android {
    namespace = "com.sonlet.app"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.sonlet.app"
        minSdk = 26
        targetSdk = 35
        versionCode = sonletVersionCode ?: 118
        versionName = sonletVersionName ?: "0.1.18"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // 变体代号供 ModelLocator 选择模型来源(见 asr/model/ModelLocator.kt)
        buildConfigField("String", "MODEL_DISTRIBUTION", "\"$modelDistribution\"")
        // PRD D-04:首发仅 arm64-v8a
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    sourceSets.getByName("main") {
        // managed 变体不带 239 MB 模型,首次启动由 ModelShelf 下载到共享目录
        if (isBundledDistribution) {
            assets.srcDir("src/bundled/assets")
        }
    }

    if (!hasReleaseSigning) {
        logger.lifecycle("未配置可用的签名密钥(keystore.properties 与 keystore 文件),Release 构建将不签名")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // 签名取自 keystore.properties;缺失时产出 unsigned APK,不会静默用 debug 证书
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    sourceSets.named("main") {
        assets.directories.add(rootProject.file("docs/licenses").absolutePath)
    }

    androidResources {
        // 模型按 PRD §11.1 随包内置;不压缩以便 mmap 加载(openFd 需要未压缩存储)
        noCompress += listOf("onnx", "txt")
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }
}

// Kotlin 2.4 起 `kotlinOptions.jvmTarget` 已移除,统一走 compilerOptions DSL
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":voiceinput-api"))
    implementation(project(":voiceinput-engine"))
    implementation(libs.androidx.core.ktx)
    implementation("com.github.IAmKings.ReleaseKite:releasekite:v0.1.0")
    // ModelShelf 共享模型库(二进制入库,校验见 scripts/verify_shelf_libs.sh)
    implementation(files("libs/modelshelf-sdk-0.1.0-beta.12.aar"))
    implementation(files("libs/modelshelf-core-0.1.0-beta.12.jar"))
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
