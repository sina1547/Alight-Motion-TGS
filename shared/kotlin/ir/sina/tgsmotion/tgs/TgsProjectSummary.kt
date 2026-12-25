package ir.sina.tgsmotion.tgs

data class TgsProjectSummary(
    val title: String,
    val width: Int,
    val height: Int,
    val frameRate: Double,
    val durationSeconds: Double,
    val layerCount: Int,
) {
    companion object {
        fun from(document: TgsDocument, fallbackTitle: String = "Telegram Sticker") = TgsProjectSummary(
            title = document.name?.takeIf(String::isNotBlank) ?: fallbackTitle,
            width = document.width,
            height = document.height,
            frameRate = document.frameRate,
            durationSeconds = document.durationSeconds,
            layerCount = document.layerCount,
        )
    }
}
