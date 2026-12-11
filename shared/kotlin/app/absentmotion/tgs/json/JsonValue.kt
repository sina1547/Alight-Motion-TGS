package app.absentmotion.tgs.json

/** Lossless JSON tree used by the TGS document model. Unknown Lottie fields remain intact. */
sealed interface JsonValue
data object JsonNull : JsonValue
data class JsonBool(val value: Boolean) : JsonValue
data class JsonNum(val value: Number) : JsonValue
data class JsonStr(val value: String) : JsonValue

class JsonArr(val items: MutableList<JsonValue> = mutableListOf()) : JsonValue {
    override fun equals(other: Any?) = other is JsonArr && items == other.items
    override fun hashCode() = items.hashCode()
}

class JsonObj(val fields: LinkedHashMap<String, JsonValue> = LinkedHashMap()) : JsonValue {
    operator fun get(key: String): JsonValue? = fields[key]
    operator fun set(key: String, value: JsonValue) { fields[key] = value }
    fun remove(key: String): JsonValue? = fields.remove(key)
    fun has(key: String) = fields.containsKey(key)
    fun obj(key: String): JsonObj? = fields[key] as? JsonObj
    fun arr(key: String): JsonArr? = fields[key] as? JsonArr
    fun string(key: String): String? = (fields[key] as? JsonStr)?.value
    fun double(key: String): Double? = (fields[key] as? JsonNum)?.value?.toDouble()
    fun int(key: String): Int? = (fields[key] as? JsonNum)?.value?.let { n ->
        n.toDouble().takeIf { it.isFinite() && it >= Int.MIN_VALUE && it <= Int.MAX_VALUE }?.toInt()
    }
    fun putString(key: String, value: String) { fields[key] = JsonStr(value) }
    fun putInt(key: String, value: Int) { fields[key] = JsonNum(value.toLong()) }
    fun putDouble(key: String, value: Double) { require(value.isFinite()); fields[key] = JsonNum(value) }
}

fun JsonValue.deepCopy(): JsonValue = when (this) {
    is JsonArr -> JsonArr(items.mapTo(mutableListOf()) { it.deepCopy() })
    is JsonObj -> JsonObj(LinkedHashMap<String, JsonValue>().also { copy -> fields.forEach { (k, v) -> copy[k] = v.deepCopy() } })
    else -> this
}
