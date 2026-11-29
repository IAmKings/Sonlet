package com.sonlet.app

import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 技术 spike(计划 S0):验证 ModelShelf 返回的 FileDescriptor 能否以
 * /proc/self/fd/<fd> 的形式交给 OfflineRecognizer 的 file 模式。
 *
 * 模型与 tokens 由 adb push 到应用私有外部目录:
 *   /data/user/0/com.sonlet.app/files/spike/model.int8.onnx(run-as 拷入)
 *   /data/user/0/com.sonlet.app/files/spike/tokens.txt
 * 缺失时用例 skip,不阻塞常规回归。
 */
@RunWith(AndroidJUnit4::class)
class ProcFdModelLoadSpikeTest {

    @Test
    fun modelLoadsThroughProcFdPath() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.filesDir, "spike")
        val modelFile = File(dir, "model.int8.onnx")
        val tokensFile = File(dir, "tokens.txt")
        Log.i(TAG, "externalDir=${context.getExternalFilesDir(null)} model=${modelFile.absolutePath} exists=${modelFile.exists()} canRead=${modelFile.canRead()}")
        assumeTrue("spike 资产缺失,跳过", modelFile.exists() && tokensFile.exists())

        val descriptor = ParcelFileDescriptor.open(modelFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val procPath = "/proc/self/fd/${descriptor.fd}"
        Log.i(TAG, "opening via $procPath size=${modelFile.length()}")

        val config = OfflineRecognizerConfig(
            modelConfig = OfflineModelConfig(
                senseVoice = OfflineSenseVoiceModelConfig(
                    model = procPath,
                    language = "auto",
                    useInverseTextNormalization = true,
                ),
                tokens = tokensFile.absolutePath,
                numThreads = 2,
                provider = "cpu",
            ),
        )

        val recognizer = OfflineRecognizer(assetManager = null, config = config)
        try {
            val samples = FloatArray(16_000) // 1 秒静音
            val stream = recognizer.createStream()
            stream.acceptWaveform(samples, 16_000)
            recognizer.decode(stream)
            val text = recognizer.getResult(stream)
            Log.i(TAG, "decode via proc fd ok result='${text.text}'")
            assertTrue(true)
        } finally {
            recognizer.release()
            descriptor.close()
        }
    }

    private companion object {
        const val TAG = "SonletSpike"
    }
}
