package com.manicpanic82.survivor.domain.speech

import com.manicpanic82.survivor.data.platform.BluetoothProbeMapping
import com.manicpanic82.survivor.domain.CapabilityState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechMappingTest {
    @Test fun `recognizer availability mapping`() {
        assertEquals(SpeechAvailability.Available("en-GB"), SpeechRecognitionMapping.availability(true))
        val unavailable = SpeechRecognitionMapping.availability(false)
        assertTrue(unavailable is SpeechAvailability.Unavailable)
        assertEquals(
            "Speech recognition is not available on this device",
            (unavailable as SpeechAvailability.Unavailable).reason,
        )
    }

    @Test fun `network recognizer errors map to honest network reason and are retryable`() {
        for (code in listOf(1, 2, 4, 11)) {
            assertEquals(SpeechRecognitionMapping.NETWORK_REASON, SpeechRecognitionMapping.errorMessage(code))
            assertTrue("code $code should be retryable", SpeechRecognitionMapping.isRetryable(code))
            assertEquals(
                SpeechAvailability.Unavailable(SpeechRecognitionMapping.NETWORK_REASON),
                SpeechRecognitionMapping.errorAvailability(code),
            )
        }
    }

    @Test fun `no match and timeout are retryable with plain guidance`() {
        assertEquals("No speech recognised — try again", SpeechRecognitionMapping.errorMessage(7))
        assertTrue(SpeechRecognitionMapping.isRetryable(7))
        assertTrue(SpeechRecognitionMapping.errorMessage(6).contains("No speech heard"))
        assertTrue(SpeechRecognitionMapping.isRetryable(6))
        assertTrue(SpeechRecognitionMapping.isRetryable(8))
    }

    @Test fun `permission and unsupported language errors are not retryable`() {
        assertEquals("Microphone permission is missing for voice input", SpeechRecognitionMapping.errorMessage(9))
        assertFalse(SpeechRecognitionMapping.isRetryable(9))
        assertFalse(SpeechRecognitionMapping.isRetryable(5))
        assertFalse(SpeechRecognitionMapping.isRetryable(12))
        assertFalse(SpeechRecognitionMapping.isRetryable(13))
        assertTrue(SpeechRecognitionMapping.errorMessage(12).contains("not supported"))
    }

    @Test fun `tts language result mapping`() {
        assertTrue(SpeechSynthesisMapping.languageAvailable(0))
        assertTrue(SpeechSynthesisMapping.languageAvailable(1))
        assertTrue(SpeechSynthesisMapping.languageAvailable(2))
        assertFalse(SpeechSynthesisMapping.languageAvailable(-1))
        assertFalse(SpeechSynthesisMapping.languageAvailable(-2))
        assertEquals(
            SpeechAvailability.Available("en-GB"),
            SpeechSynthesisMapping.availability(initSucceeded = true, languageResult = 0),
        )
        assertTrue(
            SpeechSynthesisMapping.availability(initSucceeded = true, languageResult = -2)
                is SpeechAvailability.Unavailable
        )
        assertTrue(
            SpeechSynthesisMapping.availability(initSucceeded = false, languageResult = 0)
                is SpeechAvailability.Unavailable
        )
    }

    @Test fun `blank text is a tts no-op`() {
        assertFalse(SpeechSynthesisMapping.shouldSpeak(""))
        assertFalse(SpeechSynthesisMapping.shouldSpeak("   "))
        assertTrue(SpeechSynthesisMapping.shouldSpeak("Stay warm and signal"))
    }
}

class BluetoothProbeMappingTest {
    @Test fun `probe never reports available transport`() {
        assertTrue(BluetoothProbeMapping.capability(false, false) is CapabilityState.Unavailable)
        assertEquals(
            "Bluetooth is not present on this device",
            (BluetoothProbeMapping.capability(false, false) as CapabilityState.Unavailable).detail,
        )
        val off = BluetoothProbeMapping.capability(true, false)
        assertTrue(off is CapabilityState.Degraded)
        assertTrue((off as CapabilityState.Degraded).detail.contains("turned off"))
        val on = BluetoothProbeMapping.capability(true, true)
        assertTrue(on is CapabilityState.Degraded)
        assertTrue((on as CapabilityState.Degraded).detail.contains("no scan or connect"))
    }
}
