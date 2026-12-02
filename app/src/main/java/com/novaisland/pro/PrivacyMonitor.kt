package com.novaisland.pro

/** Which sensitive sensors are currently in use, as reported by the system through Shizuku. */
data class PrivacyState(val camera: Boolean = false, val microphone: Boolean = false) {
    val active: Boolean get() = camera || microphone
}

/**
 * Reads the camera and microphone state from `dumpsys`. The parsers are pure so the wording of
 * each dump can be tested, and anything unrecognised simply reports "not in use".
 */
object PrivacyMonitor {

    fun read(): PrivacyState = PrivacyState(
        camera = ShizukuBridge.run("dumpsys media.camera")?.let(::parseCamera) ?: false,
        microphone = ShizukuBridge.run("dumpsys audio")?.let(::parseMicrophone) ?: false
    )

    /** `Active Camera Clients:` followed by at least one `Camera ID: n (PID ...)` line. */
    fun parseCamera(dump: String): Boolean =
        Regex("Active Camera Clients:[ \\t]*\\r?\\n(?:[^\\n]*\\n){0,3}?\\s*Camera ID: \\d+ \\(PID")
            .containsMatchIn(dump)

    /** A recording configuration that the system marks as active. */
    fun parseMicrophone(dump: String): Boolean {
        val recording = Regex(
            "AudioRecordingConfiguration[\\s\\S]{0,600}?(?:active: true|isActive: true|state: active)",
            RegexOption.IGNORE_CASE
        )
        return recording.containsMatchIn(dump)
    }
}

/** Hides the status bar through the shell, and always puts it back. */
object StatusBarController {
    private const val KEY = "policy_control"
    private const val HIDDEN = "immersive.status=*"

    fun hide(): Boolean = ShizukuBridge.run("settings put global $KEY $HIDDEN") != null

    fun restore(): Boolean = ShizukuBridge.run("settings delete global $KEY") != null
}
