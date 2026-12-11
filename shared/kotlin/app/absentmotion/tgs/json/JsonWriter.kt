package app.absentmotion.tgs.json

/** Compact JSON writer; preserves object order and numeric integer/decimal representation. */
object JsonWriter {
    fun write(value: JsonValue): String = StringBuilder().also { append(it, value) }.toString()
    private fun append(out: StringBuilder, value: JsonValue) {
        when (value) {
            JsonNull -> out.append("null")
            is JsonBool -> out.append(if (value.value) "true" else "false")
            is JsonNum -> {
                val number = value.value
                require(number.toDouble().isFinite()) { "Non-finite JSON number" }
                out.append(if (number is Double || number is Float) number.toString() else number.toLong().toString())
            }
            is JsonStr -> appendString(out, value.value)
            is JsonArr -> {
                out.append('[')
                value.items.forEachIndexed { index, item -> if (index > 0) out.append(','); append(out, item) }
                out.append(']')
            }
            is JsonObj -> {
                out.append('{')
                var first = true
                value.fields.forEach { (key, item) ->
                    if (!first) out.append(',')
                    first = false
                    appendString(out, key); out.append(':'); append(out, item)
                }
                out.append('}')
            }
        }
    }
    private fun appendString(out: StringBuilder, value: String) {
        out.append('"')
        value.forEach { c ->
            when (c) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (c.code < 0x20 || c == '\u2028' || c == '\u2029') out.append("\\u").append(c.code.toString(16).padStart(4, '0')) else out.append(c)
            }
        }
        out.append('"')
    }
}
