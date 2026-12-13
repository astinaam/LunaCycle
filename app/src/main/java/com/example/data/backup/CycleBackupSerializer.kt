package com.example.data.backup

import com.example.data.local.PeriodLogEntity
import java.time.LocalDate

/**
 * Result of parsing an imported LunaCycle JSON backup file.
 */
sealed interface BackupParseResult {
    data class Success(
        val periods: List<PeriodLogEntity>,
        val exportedAt: String?
    ) : BackupParseResult

    data class Error(val message: String) : BackupParseResult
}

/**
 * Pure-Kotlin JSON serializer and parser for LunaCycle offline backups.
 * Keeps zero external runtime dependencies and works identically on Android and JVM tests.
 */
object CycleBackupSerializer {

    private const val APP_IDENTIFIER = "LunaCycle"
    private const val CURRENT_SCHEMA_VERSION = 1

    fun serialize(
        periods: List<PeriodLogEntity>,
        exportedAt: LocalDate = LocalDate.now()
    ): String {
        val sorted = periods.sortedBy { it.startDate }
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"app\": \"").append(APP_IDENTIFIER).append("\",\n")
        sb.append("  \"schemaVersion\": ").append(CURRENT_SCHEMA_VERSION).append(",\n")
        sb.append("  \"exportedAt\": \"").append(exportedAt).append("\",\n")
        sb.append("  \"periods\": [")
        if (sorted.isNotEmpty()) {
            sb.append("\n")
            sorted.forEachIndexed { index, period ->
                sb.append("    {\n")
                sb.append("      \"startDate\": \"").append(period.startDate).append("\",\n")
                if (period.endDate != null) {
                    sb.append("      \"endDate\": \"").append(period.endDate).append("\",\n")
                } else {
                    sb.append("      \"endDate\": null,\n")
                }
                sb.append("      \"notes\": \"").append(escapeJsonString(period.notes)).append("\"\n")
                sb.append("    }")
                if (index < sorted.lastIndex) {
                    sb.append(",")
                }
                sb.append("\n")
            }
            sb.append("  ")
        }
        sb.append("]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun deserialize(rawJson: String): BackupParseResult {
        if (rawJson.isBlank()) {
            return BackupParseResult.Error("The selected backup file is empty.")
        }

        val parsedRoot = try {
            MiniJsonParser(rawJson).parse()
        } catch (e: IllegalArgumentException) {
            return BackupParseResult.Error("Invalid JSON format. Please select a valid LunaCycle backup file.")
        }

        val rootObject = parsedRoot as? Map<*, *>
            ?: return BackupParseResult.Error("Backup file must contain a JSON object.")

        val appName = rootObject["app"] as? String
        if (appName != null && appName != APP_IDENTIFIER) {
            return BackupParseResult.Error("This file does not appear to be a LunaCycle backup.")
        }

        val rawPeriods = rootObject["periods"] as? List<*>
            ?: return BackupParseResult.Error("Backup file is missing the periods list.")

        val exportedAt = rootObject["exportedAt"] as? String
        val periods = mutableListOf<PeriodLogEntity>()

        for ((index, item) in rawPeriods.withIndex()) {
            val map = item as? Map<*, *>
                ?: return BackupParseResult.Error("Entry #${index + 1} in backup is malformed.")

            val startRaw = map["startDate"] as? String
                ?: return BackupParseResult.Error("Entry #${index + 1} is missing a start date.")

            val startDate = runCatching { LocalDate.parse(startRaw) }.getOrNull()
                ?: return BackupParseResult.Error("Entry #${index + 1} has an invalid start date.")

            val endRaw = map["endDate"]
            val endDate = when (endRaw) {
                null -> null
                is String -> {
                    val parsedEnd = runCatching { LocalDate.parse(endRaw) }.getOrNull()
                        ?: return BackupParseResult.Error("Entry #${index + 1} has an invalid end date.")
                    if (parsedEnd.isBefore(startDate)) startDate else parsedEnd
                }
                else -> return BackupParseResult.Error("Entry #${index + 1} has an invalid end date.")
            }

            val notes = (map["notes"] as? String).orEmpty().take(160)

            periods.add(
                PeriodLogEntity(
                    id = 0L,
                    startDate = startDate,
                    endDate = endDate,
                    notes = notes
                )
            )
        }

        return BackupParseResult.Success(
            periods = periods.sortedBy { it.startDate },
            exportedAt = exportedAt
        )
    }

    private fun escapeJsonString(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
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
        return sb.toString()
    }
}

/**
 * Lightweight, spec-compliant recursive descent JSON parser supporting objects, arrays,
 * strings (with Unicode escapes), numbers, booleans, and null.
 */
private class MiniJsonParser(private val text: String) {
    private var pos = 0

    fun parse(): Any? {
        skipWhitespace()
        val value = parseValue()
        skipWhitespace()
        if (pos != text.length) {
            throw IllegalArgumentException("Unexpected trailing characters at position $pos")
        }
        return value
    }

    private fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= text.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (text[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected character '${text[pos]}' at position $pos")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        expect('{')
        skipWhitespace()
        val result = LinkedHashMap<String, Any?>()
        if (peek('}')) {
            pos++
            return result
        }
        while (true) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue()
            result[key] = value
            skipWhitespace()
            when {
                peek(',') -> pos++
                peek('}') -> {
                    pos++
                    return result
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at position $pos")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        skipWhitespace()
        val result = mutableListOf<Any?>()
        if (peek(']')) {
            pos++
            return result
        }
        while (true) {
            result.add(parseValue())
            skipWhitespace()
            when {
                peek(',') -> pos++
                peek(']') -> {
                    pos++
                    return result
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at position $pos")
            }
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (pos < text.length) {
            val ch = text[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= text.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = text[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > text.length) throw IllegalArgumentException("Invalid unicode escape")
                            val hex = text.substring(pos, pos + 4)
                            pos += 4
                            val code = hex.toIntOrNull(16)
                                ?: throw IllegalArgumentException("Invalid unicode hex: $hex")
                            sb.append(code.toChar())
                        }
                        else -> throw IllegalArgumentException("Invalid escape character: $esc")
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (peek('-')) pos++
        while (pos < text.length && text[pos] in '0'..'9') pos++
        var isDecimal = false
        if (peek('.')) {
            isDecimal = true
            pos++
            while (pos < text.length && text[pos] in '0'..'9') pos++
        }
        if (peek('e') || peek('E')) {
            isDecimal = true
            pos++
            if (peek('+') || peek('-')) pos++
            while (pos < text.length && text[pos] in '0'..'9') pos++
        }
        val slice = text.substring(start, pos)
        return if (isDecimal) {
            slice.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $slice")
        } else {
            slice.toLongOrNull() ?: throw IllegalArgumentException("Invalid integer: $slice")
        }
    }

    private fun parseLiteral(literal: String, value: Any?): Any? {
        if (!text.startsWith(literal, pos)) {
            throw IllegalArgumentException("Expected '$literal' at position $pos")
        }
        pos += literal.length
        return value
    }

    private fun expect(expected: Char) {
        if (pos >= text.length || text[pos] != expected) {
            throw IllegalArgumentException("Expected '$expected' at position $pos")
        }
        pos++
    }

    private fun peek(expected: Char): Boolean = pos < text.length && text[pos] == expected

    private fun skipWhitespace() {
        while (pos < text.length && text[pos].isWhitespace()) pos++
    }
}
