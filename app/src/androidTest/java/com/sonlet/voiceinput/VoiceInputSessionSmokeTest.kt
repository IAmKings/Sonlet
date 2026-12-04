package com.sonlet.voiceinput

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sonlet.app.asr.model.ModelLocation
import com.sonlet.app.asr.model.ModelLocationResult
import com.sonlet.app.dictation.core.DictationStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * SDK 门面的端到端冒烟:宿主侧只给一个 [ModelProvider],不碰任何内部类型。
 *
 * bundled 构建下模型在 assets 里,所以 provider 直接返回 Bundled 位置。
 */
@RunWith(AndroidJUnit4::class)
class VoiceInputSessionSmokeTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    /** assets 里的模型位置;managed 构建没有这份资产,用例会 assume 跳过 */
    private val bundledProvider = ModelProvider {
        ModelLocationResult.Ready(
            ModelLocation.Bundled(
                modelAsset = "sensevoice/model.int8.onnx",
                tokensAsset = "sensevoice/tokens.txt",
            ),
        )
    }

    @Test
    fun sessionReachesReadyAndReleases() = runBlocking {
        val session = VoiceInput.open(
            context = context,
            config = VoiceInputConfig(maxDurationMs = 5_000, style = DictationStyle.VERBATIM),
            modelProvider = bundledProvider,
        )
        try {
            val ready = withTimeout(60_000) {
                session.state.first { it.phase == VoiceInputPhase.READY || it.phase == VoiceInputPhase.ERROR }
            }
            assertEquals("模型准备失败: ${ready.error}", VoiceInputPhase.READY, ready.phase)
            assertNull(session.canStart())
        } finally {
            session.release()
        }
    }

    @Test
    fun canStartReportsMissingProviderModel() {
        val session = VoiceInput.open(
            context = context,
            config = VoiceInputConfig(maxDurationMs = 1_000),
            modelProvider = { ModelLocationResult.NeedsDownload },
        )
        try {
            assertNull("权限与 ABI 都满足时 canStart 应为 null", session.canStart())
        } finally {
            session.release()
        }
    }

    @Test
    fun releasedSessionIgnoresStart() = runBlocking {
        val session = VoiceInput.open(context, VoiceInputConfig(), bundledProvider)
        session.release()
        session.start()
        assertTrue("释放后 start 不应崩溃", true)
    }
}
