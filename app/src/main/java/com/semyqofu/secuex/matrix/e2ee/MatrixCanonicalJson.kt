package com.semyqofu.secuex.matrix.e2ee

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import java.math.BigDecimal

/**
 * Serializes JSON according to Matrix Specification Appendix B (Canonical JSON):
 * - Object keys sorted lexicographically by UTF-16 code unit
 * - No insignificant whitespace
 * - No HTML character escaping
 */
object MatrixCanonicalJson {

    fun encode(jsonString: String): String {
        val element = JsonParser.parseString(jsonString)
        return encode(element)
    }

    fun encode(element: JsonElement): String {
        val sb = StringBuilder()
        writeElement(element, sb)
        return sb.toString()
    }

    private fun writeElement(el: JsonElement, sb: StringBuilder) {
        when {
            el.isJsonNull || el is JsonNull -> sb.append("null")
            el.isJsonPrimitive -> writePrimitive(el.asJsonPrimitive, sb)
            el.isJsonArray -> writeArray(el.asJsonArray, sb)
            el.isJsonObject -> writeObject(el.asJsonObject, sb)
        }
    }

    private fun writeObject(obj: JsonObject, sb: StringBuilder) {
        sb.append('{')
        val sortedKeys = obj.keySet().sorted()
        sortedKeys.forEachIndexed { index, key ->
            if (index > 0) sb.append(',')
            writeString(key, sb)
            sb.append(':')
            writeElement(obj.get(key), sb)
        }
        sb.append('}')
    }

    private fun writeArray(arr: JsonArray, sb: StringBuilder) {
        sb.append('[')
        for (i in 0 until arr.size()) {
            if (i > 0) sb.append(',')
            writeElement(arr[i], sb)
        }
        sb.append(']')
    }

    private fun writePrimitive(prim: JsonPrimitive, sb: StringBuilder) {
        when {
            prim.isBoolean -> sb.append(prim.asBoolean)
            prim.isNumber -> {
                val bd = prim.asBigDecimal
                val normalized = bd.stripTrailingZeros()
                if (normalized.scale() <= 0) {
                    sb.append(normalized.toBigInteger().toString())
                } else {
                    sb.append(normalized.toPlainString())
                }
            }
            else -> writeString(prim.asString, sb)
        }
    }

    private fun writeString(value: String, sb: StringBuilder) {
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format("\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }
}
