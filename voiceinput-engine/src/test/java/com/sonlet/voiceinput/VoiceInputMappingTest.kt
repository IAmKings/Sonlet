package com.sonlet.voiceinput

import com.sonlet.app.dictation.core.DictationErrorCode
import com.sonlet.app.dictation.core.DictationPhase
import com.sonlet.app.dictation.core.DictationUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceInputMappingTest {

    @Test
    fun `phase maps one to one`() {
        val pairs = listOf(
            DictationPhase.PREPARING to VoiceInputPhase.PREPARING,
            DictationPhase.READY to VoiceInputPhase.READY,
            DictationPhase.STARTING to VoiceInputPhase.STARTING,
            DictationPhase.RECORDING to VoiceInputPhase.RECORDING,
            DictationPhase.TRANSCRIBING to VoiceInputPhase.TRANSCRIBING,
            DictationPhase.CANCELLING to VoiceInputPhase.CANCELLING,
            DictationPhase.ERROR to VoiceInputPhase.ERROR,
        )
        pairs.forEach { (internalPhase, publicPhase) ->
            assertEquals(publicPhase, internalPhase.toVoiceInputPhase())
        }
    }

    @Test
    fun `state carries duration capped and level`() {
        val state = DictationUiState(
            phase = DictationPhase.RECORDING,
            sessionId = 7L,
            durationMs = 1234L,
            durationCapped = true,
            volumeLevel = 0.42f,
        ).toVoiceInputState()

        assertEquals(VoiceInputPhase.RECORDING, state.phase)
        assertEquals(7L, state.sessionId)
        assertEquals(1234L, state.durationMs)
        assertTrue(state.capped)
        assertEquals(0.42f, state.level, 0.0001f)
        assertNull(state.error)
    }

    @Test
    fun `model errors become ModelUnavailable`() {
        listOf(
            DictationErrorCode.MODEL_NOT_FOUND,
            DictationErrorCode.MODEL_CORRUPTED,
            DictationErrorCode.MODEL_LOAD_FAILED,
        ).forEach { code ->
            val error = code.toVoiceInputError()
            assertTrue("$code -> $error", error is VoiceInputError.ModelUnavailable)
        }
    }

    @Test
    fun `permission errors become RecordingPermissionMissing`() {
        assertEquals(
            VoiceInputError.RecordingPermissionMissing,
            DictationErrorCode.MIC_PERMISSION_DENIED.toVoiceInputError(),
        )
        assertEquals(
            VoiceInputError.RecordingPermissionMissing,
            DictationErrorCode.MIC_PERMISSION_REVOKED.toVoiceInputError(),
        )
    }

    @Test
    fun `audio errors become AudioReadFailed`() {
        assertTrue(DictationErrorCode.AUDIO_READ_FAILED.toVoiceInputError() is VoiceInputError.AudioReadFailed)
        assertTrue(DictationErrorCode.AUDIO_INIT_FAILED.toVoiceInputError() is VoiceInputError.AudioReadFailed)
    }

    @Test
    fun `busy and decode failures stay internal`() {
        val busy = DictationErrorCode.MIC_BUSY.toVoiceInputError()
        assertEquals(VoiceInputError.Internal("recorder busy"), busy)
        assertTrue(DictationErrorCode.ASR_DECODE_FAILED.toVoiceInputError() is VoiceInputError.Internal)
        assertTrue(DictationErrorCode.UNSUPPORTED_AUDIO_FORMAT.toVoiceInputError() is VoiceInputError.Internal)
    }

    @Test
    fun `error code is attached to state`() {
        val state = DictationUiState(
            phase = DictationPhase.ERROR,
            errorCode = DictationErrorCode.MODEL_LOAD_FAILED,
        ).toVoiceInputState()

        assertTrue(state.error is VoiceInputError.ModelUnavailable)
    }
}

class StartBlockedReasonTest {

    @Test
    fun `ready device has no blocker`() {
        assertNull(startBlockedReason(abiSupported = true, hasRecordPermission = true, released = false))
    }

    @Test
    fun `released wins over everything`() {
        assertEquals(
            VoiceInputError.Internal("released"),
            startBlockedReason(abiSupported = false, hasRecordPermission = false, released = true),
        )
    }

    @Test
    fun `unsupported abi is reported before permission`() {
        assertEquals(
            VoiceInputError.UnsupportedAbi,
            startBlockedReason(abiSupported = false, hasRecordPermission = false, released = false),
        )
    }

    @Test
    fun `missing permission is reported when abi is fine`() {
        assertEquals(
            VoiceInputError.RecordingPermissionMissing,
            startBlockedReason(abiSupported = true, hasRecordPermission = false, released = false),
        )
    }
}
