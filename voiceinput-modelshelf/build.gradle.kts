// ModelShelf 适配层:只在这里依赖 ModelShelf SDK,不想用共享模型库的宿主可以不引这个模块
plugins {
    id("com.android.library")
    `maven-publish`
}

android {
    publishing {
        singleVariant("release")
    }

    namespace = "com.sonlet.voiceinput.modelshelf"
    compileSdk = 37
    compileSdkMinor = 1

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
    api(project(":voiceinput-engine"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.core.ktx)
    // ModelShelf SDK 只在 Release 上以 aar 分发,而库模块不能直接依赖本地 aar,
    // 这里用从 aar 里取出的 classes.jar;Manifest 里的 INTERNET/ACCESS_NETWORK_STATE
    // 由 app 声明,混淆规则抄在 consumer-rules.pro
    // 库模块不能直接依赖 .aar(AGP 报 Direct local .aar ... not supported when building an AAR),
    // 故存 aar 里的 classes.jar;见 docs/development.md「ModelShelf 适配模块」
    implementation(files("libs/modelshelf-sdk-0.1.3.jar"))
    implementation(files("libs/modelshelf-core-0.1.3.jar"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// JitPack 用 group/version + maven-publish 产出坐标:
// com.github.IAmKings.Sonlet:<module>:<version>
group = "com.github.IAmKings.Sonlet"
version = providers.gradleProperty("voiceinputVersion").getOrElse("0.1.3")

publishing {
    publications {
        create<MavenPublication>("release") {
            afterEvaluate { from(components["release"]) }
        }
    }
}
