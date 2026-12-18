package ir.sina.tgsstudio

object AbsentMotionTgsInterop {
    data class ExportResult(val tgsBytes: ByteArray)

    fun fromAbsentMotionProject(projectXml: ByteArray, fallbackName: String = "TGS Motion"): ExportResult {
        require(projectXml.isNotEmpty()) { "Project XML is empty." }
        throw IllegalArgumentException("Telegram TGS export is available in the Android build only.")
    }
}
