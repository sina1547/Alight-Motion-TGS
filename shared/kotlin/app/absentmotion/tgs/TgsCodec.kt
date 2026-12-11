package app.absentmotion.tgs

import app.absentmotion.tgs.json.JsonObj
import app.absentmotion.tgs.json.JsonParseException
import app.absentmotion.tgs.json.JsonParser
import app.absentmotion.tgs.json.JsonWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipException

/** Reads/writes Telegram TGS (gzip-compressed Lottie JSON) and plain Lottie JSON. */
object TgsCodec {
    const val MAX_JSON_BYTES = 32 * 1024 * 1024
    fun isGzip(bytes: ByteArray) = bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()

    fun read(bytes: ByteArray): TgsDocument {
        val json = if (isGzip(bytes)) gunzip(ByteArrayInputStream(bytes)) else bytes
        require(json.size <= MAX_JSON_BYTES) { "File is too large to open" }
        return fromJson(json.toString(Charsets.UTF_8))
    }

    fun read(input: InputStream): TgsDocument = read(input.readLimited(MAX_JSON_BYTES.toLong() + 1))

    fun fromJson(json: String): TgsDocument {
        val root = try { JsonParser.parse(json) }
        catch (error: JsonParseException) { throw IllegalArgumentException("Invalid Lottie JSON: ${error.message}", error) }
        require(root is JsonObj) { "Invalid Lottie file: top level is not an object" }
        return TgsDocument(root)
    }

    fun toJson(document: TgsDocument): String = JsonWriter.write(document.root)

    fun writeTgs(document: TgsDocument): ByteArray {
        val json = toJson(document).toByteArray(Charsets.UTF_8)
        require(json.size <= MAX_JSON_BYTES) { "Lottie document exceeds the TGS JSON limit" }
        val output = ByteArrayOutputStream(json.size / 3 + 64)
        object : GZIPOutputStream(output) { init { def.setLevel(9) } }.use { it.write(json) }
        return output.toByteArray()
    }

    private fun gunzip(input: InputStream): ByteArray {
        try {
            GZIPInputStream(input).use { return it.readLimited(MAX_JSON_BYTES.toLong() + 1).also {
                require(it.size <= MAX_JSON_BYTES) { "File is too large after decompression" }
            } }
        } catch (error: ZipException) {
            throw IllegalArgumentException("Not a valid TGS gzip stream: ${error.message}", error)
        } catch (error: IOException) {
            throw IllegalArgumentException("Could not read TGS file: ${error.message}", error)
        }
    }

    private fun InputStream.readLimited(limit: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            require(total <= limit) { "Input exceeds the allowed size" }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }
}
