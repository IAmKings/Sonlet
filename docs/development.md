# 开发与发布

面向改动 Sonlet 源码的人。产品怎么用、算法长什么样，见 [README](../README.md)。

仓库代码以 [MIT](../LICENSE) 发布；`docs/licenses/` 下的第三方许可与 `LICENSE` 是两回事，不能互相替代。

## 工程结构

三个 Gradle 模块，边界按「能不能脱离 Android 运行」切：

```
voiceinput-api/     零 Android UI 依赖的契约层
  dictation/core/   DictationController、会话守卫、文本后处理、草稿
  audio/capture/    AudioCapture 接口与数据类
  audio/vad/        SpeechSegmenter 接口
  asr/api/          AsrEngine 抽象、结果与错误契约
  asr/model/        ModelLocation / ModelLocator / ModelInspector 契约

voiceinput-engine/  依赖 native 与 Android API 的实现层
  com/k2fsa/sherpa/ sherpa-onnx Kotlin 绑定(随库)
  jniLibs/          libsherpa-onnx-jni.so / libonnxruntime.so(仅 arm64-v8a)
  audio/capture/    AudioRecord 采集、路由中断观察
  audio/vad/        Silero VAD 离线分段
  asr/sherpa/       SenseVoice 引擎实现与模型摘要校验
  asr/model/        AssetModelLocator、随包模型体检

app/                宿主:UI、Compose、更新、ModelShelf 集成
  feature/dictation/ Compose 编辑页、ViewModel、权限交互
  feature/settings/  模型设置面板
  feature/update/    应用内更新弹窗、节流与日志
  dictation/core/    TextInsertionPolicy(依赖 Compose)、DraftKeeper、TextMetrics
  ui/theme/          设计规范映射的 Material 3 主题
```

`api` 不允许依赖 Compose/View/资源；`engine` 通过 `api(project(":voiceinput-api"))` 暴露契约。
M0 只搬移不改行为，M1 起把 `DictationController` 收成 internal 并用 `VoiceInputSession` 包装。

## 语音输入 SDK(0.x,接口未冻结)

`voiceinput-api` + `voiceinput-engine` + `voiceinput-modelshelf` 三个模块给宿主接入用,模型由宿主提供、SDK 不自带。
### 依赖坐标(JitPack)

```kotlin
repositories { maven("https://jitpack.io") }

dependencies {
    // 只用推理与采集
    implementation("com.github.IAmKings.Sonlet:voiceinput-engine:voiceinput-0.1.3")
    // 需要共享模型库再引这一行(会带 ModelShelf SDK)
    implementation("com.github.IAmKings.Sonlet:voiceinput-modelshelf:voiceinput-0.1.3")
}
```

坐标格式是 `com.github.IAmKings.Sonlet:<模块>:<tag>`:版本就是 tag 名(`voiceinput-0.1.3`),不是 `0.1.2`。`voiceinput-api` 会作为传递依赖自动带入。

JitPack 按 tag 缓存构建结果,配置改错后**必须换新 tag**才会重建;仓库里的 `jitpack.yml` 负责删掉本地 JBR 路径并跑 `publishToMavenLocal`。



```kotlin
val session = VoiceInput.open(
    context = context,
    config = VoiceInputConfig(maxDurationMs = 30_000),
    modelProvider = { VoiceInputModel.Ready(ModelLocation.Bundled("sensevoice/model.int8.onnx", "sensevoice/tokens.txt")) },
)
session.state.collect { if (it.phase == VoiceInputPhase.READY) session.start() }
session.results.collect { println(it.text) }
// 宿主:用户结束录音时 session.finish();页面销毁时 session.release()
```

模块划分:`voiceinput-api`(纯 Kotlin 契约)→ `voiceinput-engine`(推理与采集)→ `voiceinput-modelshelf`(可选,ModelShelf 共享模型库适配)。

ModelShelf SDK 只在 Release 上以 aar 分发,而**库模块不允许直接依赖本地 aar**,所以适配模块用的是从 aar 里取出的 `classes.jar`;aar 清单里的 `INTERNET`/`ACCESS_NETWORK_STATE` 实际由 app 声明(见 `AndroidManifest.xml`),混淆规则抄在 `voiceinput-modelshelf/consumer-rules.pro`。

三条契约:

- `start()` 前先看 `canStart()`:返回 `UnsupportedAbi` / `RecordingPermissionMissing` / `Internal` 时不要调用;
- `results` 只收集一次(底层是 Channel,多收集器会分走不同结果);
- `release()` 必须调用,之后 `start()` 被忽略。

## 环境要求

- Android Studio（含 JDK 21 JBR；`gradle.properties` 已指定 `org.gradle.java.home`）
- Android SDK Platform 37、Build Tools 36.0.0 和 Python 3
- arm64-v8a 真机（API 26+）；模拟器仅可验证构建，JNI 冒烟需真机

## 听写状态机

### 命令 × 阶段

`DictationController` 的每条命令先看阶段再决定动作，未列出的组合都是 no-op：

| 命令 | STARTING / RECORDING | TRANSCRIBING | READY | PREPARING | ERROR |
|---|---|---|---|---|---|
| `Start` | — | — | 开始录音 | — | 仅可重试错误时开始 |
| `Finish` | RECORDING 结束；STARTING 记 `pendingFinish` | — | — | — | — |
| `Cancel` | 取消会话并撤销窗口 | 取消并撤销 | 撤销排队结果 | 撤销 | 撤销 |
| `AppBackgrounded` | 同上 | 同上 | 撤销排队结果 | 撤销 | 撤销 |
| `AudioRouteInterrupted` | 取消并提示「音频路由变化」 | 不取消，继续转写 | — | — | — |
| `RetryModel` | — | — | — | 重新准备 | 模型类错误重试 |
| `DismissError` | — | — | — | — | 非模型错误回 READY |

最后两行是关键差异：**取消**在任何阶段都撤销交付窗口，**路由变化**只在采集阶段取消——录完的音频不该因为插拔耳机被丢掉。

### 各层契约

- `AudioCapture`：`start` 分配缓冲；`stop` 返回已采样本与是否达上限；`cancel` 丢弃样本；`dispose` 可重复调用。30 秒上限由采集侧看门狗独立触发，不依赖读循环继续推进。
- `AsrEngine`：`prepare` 幂等；`transcribe` 同一时刻只跑一个 decode；`release` 等待在途 decode 结束；三者都不得在主线程执行。
- `SessionGenerationGuard`：`beginSession` 开窗 → `finishSession` 只清 active、保留窗口 → `confirmDelivered` 成功后关窗；`revoke` / `invalidateAll` 无条件关窗。窗口关掉后 `canApply` 恒为 false。
- `DraftStore`：非空文本走 320 ms 防抖；变空立即 `clear()` 并让排队中的写入失效（单调 `seq` 比对）。

## 模型与依赖

模型二进制不入库，由脚本校验下载（PRD §11）：

```sh
scripts/fetch_model.sh
```

脚本固定下载 `sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2024-07-17`，校验 SHA-256 后把 `model.int8.onnx` 解到 `app/src/bundled/assets/sensevoice/`（只进 bundled 包）、把 `tokens.txt` 解到 `app/src/main/assets/sensevoice/`（两个变体都带），并放置 zh/en 固定样本到 androidTest assets。sherpa-onnx v2.0.1 的 Kotlin API 与 jniLibs 已随仓库提交，版本与哈希见 [third_party_versions.md](third_party_versions.md)。

## 构建、测试与运行

```sh
./gradlew assembleDebug              # 构建
./gradlew testDebugUnitTest          # JVM 单测（状态机/守卫/插入策略/格式/更新日志）
./gradlew connectedDebugAndroidTest  # 真机仪器测试（JNI 冒烟、引擎契约、采集生命周期、端到端）
```

安装到真机：`adb install -r app/build/outputs/apk/debug/app-debug.apk`，或直接在 Android Studio 运行。首次启动会做模型 SHA-256 校验，通过后进入 READY。

跑单测前若想省时间，可只跑某个类：`./gradlew testDebugUnitTest --tests '*TextInsertionPolicyTest'`。

### 两种分发方式

模型默认打进 APK。要构建不带模型的版本（模型改为运行时从共享库下载）：

```bash
./gradlew assembleRelease -PmodelDistribution=managed
```

`bundled`（默认）把 228 MB 模型放在 `app/src/bundled/assets/sensevoice/`，由 `scripts/fetch_model.sh` 拉取；`managed` 不包含该目录，
`BuildConfig.MODEL_DISTRIBUTION` 选择 `AssetModelLocator` 还是 `ShelfModelLocator`。`verify_release_apk.py --variant` 校验两个变体的体积与资产。

### 模型存储位置（managed）

ModelShelf `v0.1.0-beta.12` 起(0.1.x 系列行为相同)，`StorageSelection.Auto` **只恢复已持久化的共享目录授权**；没有授权时
`ModelLibrarySdk.open` 返回 `Rejected(AUTH_REQUIRED / DIRECTORY_AUTH_REQUIRED)`，不再静默落到应用私有目录。
所以 managed 包第一次下载前必须让用户明确选一次，选择记在 `shared_prefs/model_storage.xml`：

| 选择 | 传给 SDK | 存放位置 |
|---|---|---|
| 选择共享文件夹 | `StorageSelection.SharedTree(uri)` | `content://…` 的 SAF 目录，多个 App 复用同一份模型 |
| 仅本应用 | `StorageSelection.AppPrivate` | `filesDir/ModelLibrary`，不共享 |
| 还没选 | `StorageSelection.Auto` | 只恢复历史授权，失败即要求用户选 |

选择器会带 `EXTRA_INITIAL_URI`，默认停在 `Documents/ModelLibrary`：目录名取自 SDK 常量
`SdkContract.DEFAULT_BRAND_DIR`，路径用 `DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Documents/<brand>")` 拼。
SDK 只给目录名、不给绝对路径——SAF 的 tree URI 由存储提供方决定，Android 10 起应用也拿不到任意绝对路径的写权限。

共享目录用 `ACTION_OPEN_DOCUMENT_TREE` + `takePersistableUriPermission(READ|WRITE)` 拿持久授权；
卸载重装后授权被系统清空，重新选同一目录可零网络复用（数据仍在目录里）。
授权失效时 `ShelfModelLocator` 会 `forget()` 已记的选择，让界面重新问一次。

### 模型包内容（managed）

共享库里的模型包由 `scripts/package_model.sh` 生成，清单在 [models/shelf/manifest.json](../models/shelf/manifest.json)：

| 文件 | 大小 | 用途 |
|---|---|---|
| `model.int8.onnx` | 239,233,841 | SenseVoice INT8 权重，`entry` |
| `tokens.txt` | 315,894 | 词表（早期只放在 APK 里，导致 managed 包装完模型起不来） |

`packageDigest` 是 `files[]` 按路径排序后规范化 JSON 的 SHA-256（与 ModelShelf `PackageContentId` 一致），必须与 `ShelfModelCatalog.PACKAGE_DIGEST` 同步，否则库里旧包会被当成新包。

```sh
bash scripts/package_model.sh                        # 产出 dist/models/v1/*
gh release upload models-v1 dist/models/v1/manifest.json --clobber
```

清单里的 `files[].url` 指向上游 HuggingFace（`csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17`，与本仓校验过的权重逐字节相同），所以**我们只托管这一份 400 字节的清单**，不再重复上传 239 MB。`packageDigest` 只吃 `path/sha256/size`，加 `url` 不会改变指纹，已装好的设备不会因此重下。

托管位置变了要同时改两处：`MANIFEST_URL`（指向清单）与清单里每个文件的 `url`。

清单里每个文件写的是 `files[].urls` 有序多源（[ModelShelf#4](https://github.com/IAmKings/ModelShelf/issues/4)，beta.11 起支持）：**GitHub Release 主源 + hf-mirror 备用**。连接失败、HTTP 非 2xx、长度不符、摘要不符都会切到下一个源；全部失败才报 `TRANSFER_FAILED`，并在 message 里逐源给出原因。

`path/sha256/size` 仍是 `contentId()` 的唯一输入，所以加 `urls`（或换源顺序）不会改变 `packageDigest`，已装设备不会因此重下。

## 发布

### Release 正文写中英两段

从 0.1.20 起,Release 正文固定分成两段,顺序不限,但**标题必须是这两个词**:

```markdown
## 中文
- 修复: 更新提示每次启动都弹
- 功能: 设置页显示模型占用

## English
- Fixed: update prompt repeated on every launch
- Added: model size in settings
```

原因:介绍页(`site/`)是双语的,它按页面语言各取一段,见 `site/index.html` 与 `site/en/index.html` 里的 `pickSection()`。没有分段的旧 release 会走回退:中文页取全文前三条,英文页在检测到中文时只显示一句「Release notes are currently written in Chinese on GitHub.」。

写正文时注意:每条一行、以 `- ` 开头;页面只取前三条,所以把最重要的放前面;页面会自动去掉 `**` 与 `by @user in <url>` 尾巴,不用手工清理。


发布分两步：**候选构建**与**公开动作**。推 tag 只产生候选包，不会自动出现在 Releases 页面。

### 1. 构建候选包

推一个 `vMAJOR.MINOR.PATCH` 形式的 tag，`.github/workflows/release.yml`（Release Candidate）会构建并校验：

```sh
git tag -a v0.1.10 -m "v0.1.10"
git push origin v0.1.10
```

工作流依次：读取已公开版本 → 解析版本 → 还原签名密钥 → 拉取并校验模型 → `testDebugUnitTest`、`lintRelease`、`assembleRelease` → `scripts/verify_release_apk.py` 校验版本、签名证书、模型资产与权限白名单 → 上传 artifact `sonlet-release-apk`。

跑完在该 run 的 Summary 里拿到三样东西：`tag`、`run_id`、候选包 `SHA-256`。

只想演练、不产出候选包以外的副作用：

```sh
gh workflow run "Release Candidate" --ref main -f tag=v0.1.10
```

模型归档约 460MB，按归档 SHA 缓存，重跑不会重复下载。

### 2. 公开发布

在 Actions → Publish 手动触发，填入上一步的 `tag`、`run_id`、`expected_sha256`，以及批准人。该工作流绑定 `release` environment，需要仓库 Settings → Environments → `release` 配置的 Required reviewers 批准后才会执行。

执行时依次校验：`release` environment 存在 → tag 格式 → **tag 指向的提交等于该 run 的 headSha** → 下载 artifact 并重算 **SHA-256 与输入一致** → 创建 Release 并上传附件。

已存在的 Release 不会被覆盖：同名附件摘要相同则直接成功（幂等重跑），摘要不同则失败并保留原附件。

版本号只从 tag 取：versionCode 按 `major*10000 + minor*100 + patch` 计算，次版本与修订号限 0～99，且必须大于**已公开发布**的最大 versionCode（由 `gh release list` 求出，不写死）。`app/build.gradle.kts` 里的默认值只影响本地构建，CI 由 tag 注入。

复核历史包或离线核对时可跳过递增门：

```sh
python3 scripts/verify_release_apk.py v0.1.0 --apk <path> --build-tools <sdk>/build-tools/36.0.0 --published-version-code 0
```

公开发行前，按[发布准备计划](release_readiness_plan.md)与[发布门检查清单](release_checklist.md)记录设备验收、APK 哈希与分发批准。

## Release 签名

Release 包用专用 keystore 签名，参数放在仓库根目录的 `keystore.properties`（已 gitignore，不入库）。首次在本地执行：

```sh
scripts/create_release_keystore.sh
```

脚本在终端里索要口令（输入不回显，也不进命令行参数），生成 `release.jks` 并回填 `keystore.properties`。也可自建 keystore 后手填：

```properties
storeFile=release.jks
storePassword=你的口令
keyAlias=sonlet
keyPassword=你的口令
```

没有可用密钥时 `./gradlew assembleRelease` 产出 `app-release-unsigned.apk` 并打印提示，不会回落到 debug 证书。

`release.jks` 必须备份，升级包沿用已发布证书。CI 需要四个仓库 secret（Settings → Secrets and variables → Actions）：

| secret | 内容 |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | `base64 -i release.jks` 的输出 |
| `RELEASE_STORE_PASSWORD` | keystore 口令 |
| `RELEASE_KEY_ALIAS` | 密钥别名 |
| `RELEASE_KEY_PASSWORD` | 密钥口令 |

## 提交约定

提交标题和说明使用中文，必要的技术名称可保留原文。首次克隆后启用仓库提交钩子（需要 Python 3）：

```sh
git config core.hooksPath .githooks
```

运行提交检查测试：

```sh
python3 -m unittest discover -s tests -v
```

## 依赖与供应链

- 依赖版本全部锁定，见[第三方版本锁定清单](third_party_versions.md)。
- Dependabot 告警全部位于构建工具链（classpath），不进入 APK；定性与复核条件见[dependency_security.md](dependency_security.md)。
- Release 包会校验权限白名单（`scripts/verify_release_apk.py` 的 `ALLOWED_PERMISSIONS`），依赖带入新权限会让发布失败而不是静默放行。
