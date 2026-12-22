package ir.sina.tgsstudio.interop

import ir.sina.tgsstudio.document.LottieDocument
import ir.sina.tgsstudio.document.json.JsonObj
import ir.sina.tgsstudio.editor.EditorSession
import ir.sina.tgsstudio.export.Exporter
import ir.sina.tgsstudio.export.Issue
import ir.sina.tgsstudio.export.Validator
import ir.sina.tgsstudio.parser.TgsCodec
import ir.sina.tgsstudio.renderer.Scene
import ir.sina.tgsstudio.renderer.SceneBuilder

object NativeTgsEngine {
    const val MAX_TGS_BYTES = 128 * 1024 * 1024

    fun open(bytes: ByteArray): NativeTgsSession {
        require(bytes.isNotEmpty() && bytes.size <= MAX_TGS_BYTES) {
            "TGS file must be between 1 byte and 64 MB."
        }
        return NativeTgsSession(EditorSession(TgsCodec.read(bytes)))
    }

    fun parseJson(json: String): NativeTgsSession =
        NativeTgsSession(EditorSession(TgsCodec.fromJson(json)))

    fun fromDocument(document: LottieDocument): NativeTgsSession =
        NativeTgsSession(EditorSession(document))
}

class NativeTgsSession internal constructor(
    val editor: EditorSession,
) {
    val document: LottieDocument get() = editor.doc
    val width: Int get() = document.width
    val height: Int get() = document.height
    val frameRate: Double get() = document.frameRate
    val inPoint: Double get() = document.inPoint
    val outPoint: Double get() = document.outPoint
    val durationFrames: Double get() = document.durationFrames
    val durationSeconds: Double get() = document.durationSeconds

    fun sceneAt(frame: Double): Scene {
        require(frame.isFinite()) { "Frame must be finite." }
        return SceneBuilder(document).build(frame)
    }

    fun validate(): List<Issue> = Validator.validate(document)

    fun exportTgs(): ByteArray = Exporter.tgs(document)

    fun exportJson(): String = TgsCodec.toJson(document)
}
