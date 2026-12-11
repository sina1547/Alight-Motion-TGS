package app.absentmotion.tgs.json

class JsonParseException(message: String, val position: Int) : Exception("$message at offset $position")

/** Bounded-depth recursive-descent JSON parser with no external dependencies. */
object JsonParser {
    private const val MAX_DEPTH = 256
    fun parse(text: String): JsonValue {
        val parser = Parser(text)
        parser.skipBom()
        val value = parser.value(0)
        parser.skipWhitespace()
        if (!parser.atEnd()) parser.fail("Unexpected trailing content")
        return value
    }

    private class Parser(private val source: String) {
        private var position = 0
        fun atEnd() = position >= source.length
        fun skipBom() { if (source.startsWith("\uFEFF")) position = 1 }
        fun skipWhitespace() { while (position < source.length && source[position] in charArrayOf(' ', '\n', '\r', '\t')) position++ }
        fun fail(message: String): Nothing = throw JsonParseException(message, position)

        fun value(depth: Int): JsonValue {
            if (depth > MAX_DEPTH) fail("Nesting too deep")
            skipWhitespace()
            if (atEnd()) fail("Unexpected end of input")
            return when (val c = source[position]) {
                '{' -> obj(depth)
                '[' -> array(depth)
                '"' -> JsonStr(string())
                't' -> literal("true", JsonBool(true))
                'f' -> literal("false", JsonBool(false))
                'n' -> literal("null", JsonNull)
                else -> if (c == '-' || c in '0'..'9') number() else fail("Unexpected character '$c'")
            }
        }

        private fun literal(word: String, value: JsonValue): JsonValue {
            if (!source.startsWith(word, position)) fail("Invalid literal")
            position += word.length
            return value
        }

        private fun obj(depth: Int): JsonObj {
            position++
            val result = JsonObj()
            skipWhitespace()
            if (position < source.length && source[position] == '}') { position++; return result }
            while (true) {
                skipWhitespace()
                if (atEnd() || source[position] != '"') fail("Expected string key")
                val key = string()
                skipWhitespace()
                if (atEnd() || source[position] != ':') fail("Expected ':'")
                position++
                result.fields[key] = value(depth + 1)
                skipWhitespace()
                if (atEnd()) fail("Unterminated object")
                when (source[position]) {
                    ',' -> position++
                    '}' -> { position++; return result }
                    else -> fail("Expected ',' or '}'")
                }
            }
        }

        private fun array(depth: Int): JsonArr {
            position++
            val result = JsonArr()
            skipWhitespace()
            if (position < source.length && source[position] == ']') { position++; return result }
            while (true) {
                result.items += value(depth + 1)
                skipWhitespace()
                if (atEnd()) fail("Unterminated array")
                when (source[position]) {
                    ',' -> position++
                    ']' -> { position++; return result }
                    else -> fail("Expected ',' or ']'")
                }
            }
        }

        private fun string(): String {
            position++
            val result = StringBuilder()
            while (true) {
                if (atEnd()) fail("Unterminated string")
                when (val c = source[position++]) {
                    '"' -> return result.toString()
                    '\\' -> {
                        if (atEnd()) fail("Bad escape")
                        when (val escaped = source[position++]) {
                            '"' -> result.append('"')
                            '\\' -> result.append('\\')
                            '/' -> result.append('/')
                            'b' -> result.append('\b')
                            'f' -> result.append('\u000C')
                            'n' -> result.append('\n')
                            'r' -> result.append('\r')
                            't' -> result.append('\t')
                            'u' -> {
                                if (position + 4 > source.length) fail("Bad unicode escape")
                                val code = source.substring(position, position + 4).toIntOrNull(16) ?: fail("Bad unicode escape")
                                result.append(code.toChar())
                                position += 4
                            }
                            else -> fail("Bad escape '$escaped'")
                        }
                    }
                    else -> if (c.code < 0x20) fail("Unescaped control character") else result.append(c)
                }
            }
        }

        private fun number(): JsonNum {
            val start = position
            if (source[position] == '-') position++
            if (position >= source.length) fail("Invalid number")
            if (source[position] == '0') position++ else {
                if (source[position] !in '1'..'9') fail("Invalid number")
                while (position < source.length && source[position] in '0'..'9') position++
            }
            var decimal = false
            if (position < source.length && source[position] == '.') {
                decimal = true; position++
                val digits = position
                while (position < source.length && source[position] in '0'..'9') position++
                if (digits == position) fail("Invalid fraction")
            }
            if (position < source.length && source[position] in charArrayOf('e', 'E')) {
                decimal = true; position++
                if (position < source.length && source[position] in charArrayOf('+', '-')) position++
                val digits = position
                while (position < source.length && source[position] in '0'..'9') position++
                if (digits == position) fail("Invalid exponent")
            }
            val token = source.substring(start, position)
            if (!decimal) token.toLongOrNull()?.let { return JsonNum(it) }
            val value = token.toDoubleOrNull()?.takeIf { it.isFinite() } ?: throw JsonParseException("Invalid number '$token'", start)
            return JsonNum(value)
        }
    }
}
