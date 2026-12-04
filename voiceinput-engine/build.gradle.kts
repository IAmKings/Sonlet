plugins {
    id("com.android.library")
    `maven-publish`
}

android {
    publishing {
        singleVariant("release")
    }

    namespace = "com.sonlet.voiceinput.engine"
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
    api(project(":voiceinput-api"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// JitPack 用 group/version + maven-publish 产出坐标:
// com.github.IAmKings.Sonlet:<module>:<version>
group = "com.github.IAmKings.Sonlet"
version = providers.gradleProperty("voiceinputVersion").getOrElse("0.1.0-SNAPSHOT")

publishing {
    publications {
        create<MavenPublication>("release") {
            afterEvaluate { from(components["release"]) }
        }
    }
}
