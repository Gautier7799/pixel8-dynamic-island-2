package com.novaisland.pro

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyMonitorTest {

    @Test
    fun anOpenCameraIsDetected() {
        val dump = """
            == Camera service events log (most recent first):
            ...
            Active Camera Clients:
              Camera ID: 0 (PID 4242, UID 10123)
              Camera ID: 0 (PID 1111, UID 10111)
        """.trimIndent()

        assertTrue(PrivacyMonitor.parseCamera(dump))
    }

    @Test
    fun anIdleCameraIsNotDetected() {
        val dump = """
            Active Camera Clients:
              (none)
        """.trimIndent()

        assertFalse(PrivacyMonitor.parseCamera(dump))
        assertFalse(PrivacyMonitor.parseCamera(""))
    }

    @Test
    fun anActiveRecordingIsDetected() {
        val dump = """
            Recorders:
              AudioRecordingConfiguration:
                client: android.media.AudioRecord
                active: true
        """.trimIndent()

        assertTrue(PrivacyMonitor.parseMicrophone(dump))
    }

    @Test
    fun anIdleRecorderIsNotDetected() {
        val dump = """
            AudioRecordingConfiguration:
              client: android.media.AudioRecord
              active: false
        """.trimIndent()

        assertFalse(PrivacyMonitor.parseMicrophone(dump))
        assertFalse(PrivacyMonitor.parseMicrophone(""))
    }

    @Test
    fun theStateIsActiveWhenEitherSensorIs() {
        assertFalse(PrivacyState().active)
        assertTrue(PrivacyState(camera = true).active)
        assertTrue(PrivacyState(microphone = true).active)
    }
}
