plugins {
    id("com.android.library")
    `maven-publish`
    // api 里有供 Compose 使用的状态类(DictationUiState),
    // 需要 Compose 编译器生成 $stable 字段,否则宿主模块的生成代码找不到它
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    publishing {
        singleVariant("release")
    }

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

// 公开 API 基线。binary-compatibility-validator 在 Gradle 9.9 上应用成功但不注册任务
// (0.18.1 仍按 Gradle 8 的 TaskContainer 注册),这里用 javap 直接产出基线:
//   ./gradlew :voiceinput-api:apiDump   # 有意改 API 后刷新基线
//   ./gradlew :voiceinput-api:apiCheck  # CI 用:基线漂移即失败
val apiBaselineDir = layout.projectDirectory.dir("api")

// AGP 9 把 Kotlin 产物放在 built_in_kotlinc/…,不是旧的 tmp/kotlin-classes
fun classesDir(): File =
    layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")
        .get().asFile

fun publicApiSignature(): String {
    val javap = File(System.getProperty("java.home"), "bin/javap").absolutePath
    val classFiles = classesDir().walkTopDown()
        .filter { it.isFile && it.extension == "class" && !it.name.contains('$') }
        .sortedBy { it.path }
    return buildString {
        appendLine("# voiceinput-api 公开 API 基线(由 :voiceinput-api:apiDump 生成,勿手改)")
        classFiles.forEach { file ->
            val binaryName = file.relativeTo(classesDir()).path
                .removeSuffix(".class")
                .replace(File.separatorChar, '.')
            val proc = ProcessBuilder(javap, "-public", "-classpath", classesDir().absolutePath, binaryName)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            appendLine()
            appendLine(out.trim().lines().filterNot { it.startsWith("Compiled from") }.joinToString("\n"))
        }
    }
}

val apiDump = tasks.register("apiDump") {
    dependsOn("compileDebugKotlin")
    val out = apiBaselineDir.file("voiceinput-api.api")
    outputs.file(out)
    doLast {
        out.asFile.parentFile.mkdirs()
        out.asFile.writeText(publicApiSignature())
        logger.lifecycle("已写入 API 基线: ${out.asFile.relativeTo(projectDir)}")
    }
}

tasks.register("apiCheck") {
    dependsOn("compileDebugKotlin")
    val baseline = apiBaselineDir.file("voiceinput-api.api")
    outputs.upToDateWhen { false }
    doLast {
        require(baseline.asFile.exists()) { "缺少 API 基线,先跑 :voiceinput-api:apiDump" }
        val expected = baseline.asFile.readText().trimEnd()
        val actual = publicApiSignature().trimEnd()
        if (expected != actual) {
            throw GradleException(
                "公开 API 与基线不一致。确认是有意修改后执行 :voiceinput-api:apiDump 并提交 api/voiceinput-api.api\n" +
                    "diff 片段:\n" + expected.lines().zip(actual.lines())
                        .firstOrNull { (a, b) -> a != b }
                        ?.let { (a, b) -> "- $a\n+ $b" }
            )
        }
    }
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
