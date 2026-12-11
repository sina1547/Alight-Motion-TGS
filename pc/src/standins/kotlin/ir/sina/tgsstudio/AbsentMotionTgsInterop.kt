package ir.sina.tgsstudio

/**
 * Desktop-only stand-in for the Android TGS Studio bridge.
 * Android builds resolve the real implementation from :tgsstudio-interop.
 */
object AbsentMotionTgsInterop {
    data class ExportResult(val tgsBytes: ByteArray)

    fun fromAbsentMotionProject(projectXml: ByteArray, fallbackName: String = "AbsentMotion"): ExportResult {
        require(projectXml.isNotEmpty()) { "Project XML is empty." }
        throw IllegalArgumentException("Telegram TGS export is available in the Android build only.")
    }
}
