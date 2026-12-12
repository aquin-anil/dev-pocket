package com.example.domain

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import org.xml.sax.InputSource
import java.io.StringReader
import java.io.StringWriter
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

data class DiffLine(
    val prefix: String, // " ", "+", "-"
    val text: String,
    val leftLine: Int?,
    val rightLine: Int?
)

object DevToolsEngine {

    // 1. JSON Formatter
    fun formatJson(input: String, indentSpaces: Int = 2): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter JSON input to format."))
        return try {
            val formatted = when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(indentSpaces)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(indentSpaces)
                else -> return Result.failure(IllegalArgumentException("JSON must start with '{' or '['."))
            }
            Result.success(formatted)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Invalid JSON syntax."))
        }
    }

    // 2. JSON Validator
    fun validateJson(input: String): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter JSON input to validate."))
        return try {
            val summary = when {
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    "Valid JSON Object\n• Top-level keys: ${obj.length()}\n• Keys: ${obj.keys().asSequence().toList().joinToString(", ")}\n• Byte size: ${trimmed.toByteArray().size} bytes"
                }
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    "Valid JSON Array\n• Element count: ${arr.length()}\n• Byte size: ${trimmed.toByteArray().size} bytes"
                }
                else -> return Result.failure(IllegalArgumentException("JSON root must be an object '{...}' or array '[...]'."))
            }
            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Validation Error: ${e.localizedMessage}"))
        }
    }

    // 3. JSON Minifier
    fun minifyJson(input: String): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter JSON input to minify."))
        return try {
            val minified = when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString()
                trimmed.startsWith("[") -> JSONArray(trimmed).toString()
                else -> return Result.failure(IllegalArgumentException("JSON must start with '{' or '['."))
            }
            Result.success(minified)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Invalid JSON syntax."))
        }
    }

    // 4. HTML Formatter
    fun formatHtml(input: String): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter HTML markup to format."))
        val tokens = Regex("(<[^>]+>|[^<]+)").findAll(trimmed).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()
        val voidTags = setOf("br", "hr", "img", "input", "meta", "link", "area", "base", "col", "embed", "source", "track", "wbr")
        val sb = StringBuilder()
        var indent = 0
        for (token in tokens) {
            if (token.startsWith("</")) {
                indent = (indent - 1).coerceAtLeast(0)
                sb.append("  ".repeat(indent)).append(token).append('\n')
            } else if (token.startsWith("<")) {
                val tagName = token.removePrefix("<").substringBefore(" ").substringBefore(">").substringBefore("/").lowercase()
                val selfClosing = token.endsWith("/>") || token.startsWith("<!") || token.startsWith("<?") || tagName in voidTags
                sb.append("  ".repeat(indent)).append(token).append('\n')
                if (!selfClosing) indent++
            } else {
                sb.append("  ".repeat(indent)).append(token).append('\n')
            }
        }
        return Result.success(sb.toString().trimEnd())
    }

    // 5. CSS Formatter
    fun formatCss(input: String): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter CSS code to format."))
        val normalized = trimmed.replace(Regex("\\s+"), " ")
        val sb = StringBuilder()
        var indent = 0
        for (ch in normalized) {
            when (ch) {
                '{' -> {
                    sb.append(" {\n")
                    indent++
                    sb.append("  ".repeat(indent))
                }
                '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append('\n').append("  ".repeat(indent)).append("}\n")
                    if (indent > 0) sb.append("  ".repeat(indent))
                }
                ';' -> {
                    sb.append(";\n").append("  ".repeat(indent))
                }
                else -> sb.append(ch)
            }
        }
        val cleaned = sb.toString().lines().joinToString("\n") { it.trimEnd() }.replace(Regex("\n{3,}"), "\n\n").trim()
        return Result.success(cleaned)
    }

    // 6. JavaScript Formatter
    fun formatJavaScript(input: String): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter JavaScript code to format."))
        val sb = StringBuilder()
        var indent = 0
        var inString: Char? = null
        var escaped = false
        var i = 0
        while (i < trimmed.length) {
            val ch = trimmed[i]
            if (escaped) {
                sb.append(ch)
                escaped = false
                i++
                continue
            }
            if (inString != null) {
                sb.append(ch)
                if (ch == '\\') escaped = true
                else if (ch == inString) inString = null
                i++
                continue
            }
            when (ch) {
                '"', '\'', '`' -> {
                    inString = ch
                    sb.append(ch)
                }
                '{' -> {
                    sb.append(" {\n")
                    indent++
                    sb.append("  ".repeat(indent))
                }
                '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append('\n').append("  ".repeat(indent)).append("}")
                    if (i + 1 < trimmed.length && trimmed[i + 1] !in listOf(';', ',', ')', '\n')) {
                        sb.append('\n').append("  ".repeat(indent))
                    }
                }
                ';' -> {
                    sb.append(";\n").append("  ".repeat(indent))
                }
                '\n' -> {
                    if (sb.isNotEmpty() && sb.last() != '\n') {
                        sb.append('\n').append("  ".repeat(indent))
                    }
                }
                ' ' -> {
                    if (sb.isNotEmpty() && sb.last() != ' ' && sb.last() != '\n') {
                        sb.append(' ')
                    }
                }
                else -> sb.append(ch)
            }
            i++
        }
        return Result.success(sb.toString().lines().joinToString("\n") { it.trimEnd() }.replace(Regex("\n{3,}"), "\n\n").trim())
    }

    // 7. XML Formatter
    fun formatXml(input: String): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter XML content to format."))
        return try {
            val factory = DocumentBuilderFactory.newInstance()
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(InputSource(StringReader(trimmed)))
            doc.documentElement.normalize()
            val transformer = TransformerFactory.newInstance().newTransformer().apply {
                setOutputProperty(OutputKeys.INDENT, "yes")
                setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2")
                setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, if (trimmed.startsWith("<?xml")) "no" else "yes")
            }
            val writer = StringWriter()
            transformer.transform(DOMSource(doc), StreamResult(writer))
            Result.success(writer.toString().trim())
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("XML Parse Error: ${e.localizedMessage}"))
        }
    }

    // 8. SQL Formatter
    fun formatSql(input: String): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter SQL query to format."))
        val majorKeywords = listOf(
            "SELECT", "FROM", "WHERE", "INNER JOIN", "LEFT JOIN", "RIGHT JOIN", "FULL JOIN", "JOIN",
            "ON", "GROUP BY", "HAVING", "ORDER BY", "LIMIT", "OFFSET", "INSERT INTO", "VALUES",
            "UPDATE", "SET", "DELETE FROM", "CREATE TABLE", "ALTER TABLE", "DROP TABLE", "UNION ALL", "UNION"
        )
        var result = trimmed.replace(Regex("\\s+"), " ")
        for (kw in majorKeywords.sortedByDescending { it.length }) {
            result = result.replace(Regex("(?i)\\b${Regex.escape(kw)}\\b")) { "\n$kw" }
        }
        result = result.replace(Regex("(?i)\\b(AND|OR)\\b")) { "\n  ${it.value.uppercase()}" }
        result = result.replace(Regex(",\\s*"), ",\n  ")
        return Result.success(result.trim())
    }

    // 10. Regex Tester
    fun testRegex(pattern: String, text: String, ignoreCase: Boolean, multiline: Boolean): Result<String> {
        if (pattern.isEmpty()) return Result.failure(IllegalArgumentException("Enter a regular expression pattern."))
        return try {
            val options = mutableSetOf<RegexOption>()
            if (ignoreCase) options.add(RegexOption.IGNORE_CASE)
            if (multiline) options.add(RegexOption.MULTILINE)
            val regex = Regex(pattern, options)
            val matches = regex.findAll(text).toList()
            if (matches.isEmpty()) {
                return Result.success("0 matches found.")
            }
            val sb = StringBuilder()
            sb.appendLine("Found ${matches.size} match(es):")
            matches.forEachIndexed { idx, m ->
                sb.appendLine("\nMatch #${idx + 1} [${m.range.first}..${m.range.last}]: \"${m.value}\"")
                if (m.groups.size > 1) {
                    for (g in 1 until m.groups.size) {
                        sb.appendLine("  Group $g: \"${m.groups[g]?.value ?: "null"}\"")
                    }
                }
            }
            Result.success(sb.toString().trim())
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Regex Syntax Error: ${e.localizedMessage}"))
        }
    }

    // 11 & 12. Base64 Encode / Decode
    fun encodeBase64(input: String, urlSafe: Boolean = false): Result<String> {
        val flags = if (urlSafe) Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING else Base64.NO_WRAP
        return Result.success(Base64.encodeToString(input.toByteArray(Charsets.UTF_8), flags))
    }

    fun decodeBase64(input: String, urlSafe: Boolean = false): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter Base64 text to decode."))
        return try {
            val flags = if (urlSafe) Base64.URL_SAFE else Base64.DEFAULT
            val decoded = Base64.decode(trimmed, flags)
            Result.success(String(decoded, Charsets.UTF_8))
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid Base64 string: ${e.localizedMessage}"))
        }
    }

    // 13 & 14. URL Encode / Decode
    fun encodeUrl(input: String): Result<String> =
        Result.success(URLEncoder.encode(input, "UTF-8").replace("+", "%20"))

    fun decodeUrl(input: String): Result<String> = try {
        Result.success(URLDecoder.decode(input, "UTF-8"))
    } catch (e: Exception) {
        Result.failure(IllegalArgumentException("Malformed URL encoding: ${e.localizedMessage}"))
    }

    // 15. UUID Generator
    fun generateUuids(count: Int, uppercase: Boolean, noHyphens: Boolean): String {
        val n = count.coerceIn(1, 50)
        return (1..n).joinToString("\n") {
            var u = UUID.randomUUID().toString()
            if (noHyphens) u = u.replace("-", "")
            if (uppercase) u = u.uppercase(Locale.US)
            u
        }
    }

    // 16. Hash Generator
    fun generateHashes(input: String): Map<String, String> {
        val bytes = input.toByteArray(Charsets.UTF_8)
        return linkedMapOf(
            "MD5" to digest("MD5", bytes),
            "SHA-1" to digest("SHA-1", bytes),
            "SHA-256" to digest("SHA-256", bytes),
            "SHA-512" to digest("SHA-512", bytes)
        )
    }

    private fun digest(alg: String, bytes: ByteArray): String {
        return MessageDigest.getInstance(alg).digest(bytes).joinToString("") { "%02x".format(it) }
    }

    // 17. Text Diff Checker (LCS line diff)
    fun computeLineDiff(left: String, right: String): List<DiffLine> {
        val a = left.lines()
        val b = right.lines()
        val n = a.size
        val m = b.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1 else max(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val out = mutableListOf<DiffLine>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            if (a[i] == b[j]) {
                out.add(DiffLine(" ", a[i], i + 1, j + 1))
                i++; j++
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                out.add(DiffLine("-", a[i], i + 1, null))
                i++
            } else {
                out.add(DiffLine("+", b[j], null, j + 1))
                j++
            }
        }
        while (i < n) {
            out.add(DiffLine("-", a[i], i + 1, null))
            i++
        }
        while (j < m) {
            out.add(DiffLine("+", b[j], null, j + 1))
            j++
        }
        return out
    }

    // 18. Case Converter
    fun convertCases(input: String): Map<String, String> {
        val words = input
            .replace(Regex("([a-z])([A-Z])"), "$1 $2")
            .split(Regex("[\\s_\\-]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyMap()

        val camel = words.mapIndexed { idx, w ->
            val low = w.lowercase(Locale.US)
            if (idx == 0) low else low.replaceFirstChar { it.titlecase(Locale.US) }
        }.joinToString("")
        val pascal = words.joinToString("") { w -> w.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) } }
        val snake = words.joinToString("_") { it.lowercase(Locale.US) }
        val screaming = words.joinToString("_") { it.uppercase(Locale.US) }
        val kebab = words.joinToString("-") { it.lowercase(Locale.US) }
        val title = words.joinToString(" ") { w -> w.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) } }

        return linkedMapOf(
            "camelCase" to camel,
            "PascalCase" to pascal,
            "snake_case" to snake,
            "SCREAMING_SNAKE" to screaming,
            "kebab-case" to kebab,
            "Title Case" to title,
            "UPPERCASE" to input.uppercase(Locale.US),
            "lowercase" to input.lowercase(Locale.US)
        )
    }

    // 19 & 32. Word & Character Counter
    fun countWordsAndChars(input: String): String {
        val chars = input.length
        val charsNoSpace = input.count { !it.isWhitespace() }
        val utf8Bytes = input.toByteArray(Charsets.UTF_8).size
        val words = if (input.isBlank()) 0 else input.trim().split(Regex("\\s+")).size
        val lines = if (input.isEmpty()) 0 else input.lines().size
        val sentences = if (input.isBlank()) 0 else input.split(Regex("[.!?]+")).count { it.isNotBlank() }
        val paragraphs = if (input.isBlank()) 0 else input.split(Regex("\\n\\s*\\n")).count { it.isNotBlank() }
        val digits = input.count { it.isDigit() }
        val letters = input.count { it.isLetter() }
        val readMinutes = max(1, (words / 200.0).roundToInt())

        return buildString {
            appendLine("Words: $words")
            appendLine("Characters (with spaces): $chars")
            appendLine("Characters (no spaces): $charsNoSpace")
            appendLine("UTF-8 Bytes: $utf8Bytes")
            appendLine("Letters: $letters | Digits: $digits")
            appendLine("Lines: $lines | Sentences: $sentences | Paragraphs: $paragraphs")
            append("Estimated Reading Time: ${if (words == 0) "0 min" else "~$readMinutes min"}")
        }
    }

    // 20. Timestamp Converter
    fun convertTimestamp(input: String): Result<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Enter Unix epoch (sec/ms) or ISO-8601 date."))
        return try {
            val instant = if (trimmed.all { it.isDigit() || it == '-' }) {
                val num = trimmed.toLong()
                if (abs(num) > 10_000_000_000L) Instant.ofEpochMilli(num) else Instant.ofEpochSecond(num)
            } else {
                Instant.parse(trimmed)
            }
            val utc = DateTimeFormatter.ISO_INSTANT.format(instant)
            val local = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
                .withZone(ZoneId.systemDefault())
                .format(instant)
            val rfc = DateTimeFormatter.RFC_1123_DATE_TIME
                .withZone(ZoneId.of("UTC"))
                .format(instant)
            Result.success(
                buildString {
                    appendLine("Unix Seconds: ${instant.epochSecond}")
                    appendLine("Unix Millis: ${instant.toEpochMilli()}")
                    appendLine("ISO-8601 (UTC): $utc")
                    appendLine("Local Time: $local")
                    append("RFC-1123: $rfc")
                }
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Use epoch seconds (e.g. 1765550000), millis, or ISO-8601 (2026-12-12T10:00:00Z)."))
        }
    }

    // 21. Color Converter
    fun convertColor(hexInput: String): Result<Pair<Int, String>> {
        val clean = hexInput.trim().removePrefix("#")
        if (clean.length !in setOf(6, 8) || !clean.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            return Result.failure(IllegalArgumentException("Enter a 6-digit or 8-digit HEX color (e.g. #06B6D4)."))
        }
        val argb = if (clean.length == 6) (0xFF000000L or clean.toLong(16)).toInt() else clean.toLong(16).toInt()
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        val a = (argb ushr 24) and 0xFF

        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val delta = maxC - minC

        val hue = when {
            delta == 0f -> 0f
            maxC == rf -> 60f * (((gf - bf) / delta) % 6f)
            maxC == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }.let { if (it < 0) it + 360f else it }

        val l = (maxC + minC) / 2f
        val sHsl = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f))
        val sHsv = if (maxC == 0f) 0f else delta / maxC

        val k = 1f - maxC
        val c = if (k >= 1f) 0f else (1f - rf - k) / (1f - k)
        val m = if (k >= 1f) 0f else (1f - gf - k) / (1f - k)
        val y = if (k >= 1f) 0f else (1f - bf - k) / (1f - k)

        val summary = buildString {
            appendLine("HEX: #${clean.uppercase(Locale.US)}")
            appendLine("RGB: rgb($r, $g, $b)" + if (a < 255) " | alpha=${(a / 255f * 100).roundToInt()}%" else "")
            appendLine("HSL: hsl(${hue.roundToInt()}°, ${(sHsl * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)")
            appendLine("HSV: hsv(${hue.roundToInt()}°, ${(sHsv * 100).roundToInt()}%, ${(maxC * 100).roundToInt()}%)")
            append("CMYK: cmyk(${(c * 100).roundToInt()}%, ${(m * 100).roundToInt()}%, ${(y * 100).roundToInt()}%, ${(k * 100).roundToInt()}%)")
        }
        return Result.success(argb to summary)
    }

    // Utility 4: JWT Decoder
    fun decodeJwt(token: String): Result<String> {
        val parts = token.trim().split(".")
        if (parts.size < 2 || parts.size > 3) {
            return Result.failure(IllegalArgumentException("JWT must contain 2 or 3 dot-separated Base64URL parts."))
        }
        return try {
            val headerRaw = String(Base64.decode(parts[0], Base64.URL_SAFE), Charsets.UTF_8)
            val payloadRaw = String(Base64.decode(parts[1], Base64.URL_SAFE), Charsets.UTF_8)
            val headerPretty = JSONObject(headerRaw).toString(2)
            val payloadJson = JSONObject(payloadRaw)
            val payloadPretty = payloadJson.toString(2)

            val expNote = if (payloadJson.has("exp")) {
                val expSec = payloadJson.optLong("exp", 0L)
                val expInstant = Instant.ofEpochSecond(expSec)
                val expired = expInstant.isBefore(Instant.now())
                "\nExpiration (exp): $expInstant (${if (expired) "EXPIRED" else "ACTIVE"})"
            } else ""

            Result.success(
                "HEADER:\n$headerPretty\n\nPAYLOAD:\n$payloadPretty$expNote\n\nSIGNATURE:\n${parts.getOrElse(2) { "(none)" }}"
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Failed to decode JWT: ${e.localizedMessage}"))
        }
    }

    // Utility 5: SemVer Comparator
    fun compareVersions(v1: String, v2: String): Result<String> {
        val semverRegex = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:-([0-9A-Za-z.-]+))?(?:\\+.*)?$")
        val m1 = semverRegex.matchEntire(v1.trim())
            ?: return Result.failure(IllegalArgumentException("Version 1 '$v1' is not valid SemVer (e.g. 1.4.2 or 2.0.0-beta.1)."))
        val m2 = semverRegex.matchEntire(v2.trim())
            ?: return Result.failure(IllegalArgumentException("Version 2 '$v2' is not valid SemVer (e.g. 1.4.2 or 2.0.0-beta.1)."))

        val nums1 = listOf(m1.groupValues[1].toInt(), m1.groupValues[2].toInt(), m1.groupValues[3].toInt())
        val nums2 = listOf(m2.groupValues[1].toInt(), m2.groupValues[2].toInt(), m2.groupValues[3].toInt())
        var cmp = 0
        for (i in 0..2) {
            if (nums1[i] != nums2[i]) {
                cmp = nums1[i].compareTo(nums2[i])
                break
            }
        }
        if (cmp == 0) {
            val pre1 = m1.groupValues[4]
            val pre2 = m2.groupValues[4]
            cmp = when {
                pre1.isEmpty() && pre2.isEmpty() -> 0
                pre1.isEmpty() -> 1
                pre2.isEmpty() -> -1
                else -> pre1.compareTo(pre2)
            }
        }
        val relation = when {
            cmp > 0 -> "${v1.trim()} is NEWER than ${v2.trim()} (>)"
            cmp < 0 -> "${v1.trim()} is OLDER than ${v2.trim()} (<)"
            else -> "${v1.trim()} and ${v2.trim()} are EQUAL (=)"
        }
        return Result.success(relation)
    }

    // Utility 3: Cron Generator & Explainer
    fun explainCron(minute: String, hour: String, dom: String, month: String, dow: String): Pair<String, String> {
        val expr = "${minute.trim().ifBlank { "*" }} ${hour.trim().ifBlank { "*" }} ${dom.trim().ifBlank { "*" }} ${month.trim().ifBlank { "*" }} ${dow.trim().ifBlank { "*" }}"
        val minDesc = when {
            minute == "*" -> "every minute"
            minute.startsWith("*/") -> "every ${minute.removePrefix("*/")} minutes"
            else -> "at minute $minute"
        }
        val hrDesc = when {
            hour == "*" -> "of every hour"
            hour.startsWith("*/") -> "every ${hour.removePrefix("*/")} hours"
            else -> "past hour $hour"
        }
        val domDesc = if (dom == "*") "" else ", on day $dom of the month"
        val monDesc = if (month == "*") "" else ", in month $month"
        val dowDesc = if (dow == "*") "" else ", on weekday $dow"
        val explanation = "Runs $minDesc $hrDesc$domDesc$monDesc$dowDesc."
        return expr to explanation
    }

    // Utility 6: Lorem Ipsum Generator
    fun generateLorem(paragraphs: Int, devMode: Boolean): String {
        val classic = listOf(
            "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.",
            "Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat.",
            "Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur.",
            "Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
        )
        val dev = listOf(
            "Asynchronous coroutines dispatch non-blocking I/O pipelines across immutable state streams with deterministic backpressure.",
            "Containerized microservices negotiate mTLS handshakes over zero-trust ingress gateways while caching read-heavy schemas.",
            "Indexed relational tables enforce referential integrity through normalized foreign keys and atomic ACID transactions.",
            "Declarative UI nodes recompose efficiently when observable view models emit structural diffs to the render tree."
        )
        val pool = if (devMode) dev else classic
        return (0 until paragraphs.coerceIn(1, 10)).joinToString("\n\n") { i ->
            pool[i % pool.size] + " " + pool[(i + 1) % pool.size]
        }
    }

    // Utility 7: Random Data Generator
    fun generateRandomData(kind: String, count: Int): String {
        val firstNames = listOf("Ava", "Liam", "Maya", "Noah", "Zara", "Ethan", "Nora", "Kai")
        val lastNames = listOf("Patel", "Chen", "Kim", "Silva", "Kowalski", "Nguyen", "Sato", "Diaz")
        val n = count.coerceIn(1, 25)
        return when (kind) {
            "Users JSON" -> {
                val arr = JSONArray()
                repeat(n) {
                    val fn = firstNames.random()
                    val ln = lastNames.random()
                    arr.put(JSONObject().apply {
                        put("id", UUID.randomUUID().toString())
                        put("name", "$fn $ln")
                        put("email", "${fn.lowercase()}.${ln.lowercase()}${Random.nextInt(10, 99)}@devmail.io")
                        put("role", listOf("developer", "maintainer", "reviewer").random())
                    })
                }
                arr.toString(2)
            }
            "IPv4 Addresses" -> (1..n).joinToString("\n") {
                "${Random.nextInt(10, 223)}.${Random.nextInt(0, 255)}.${Random.nextInt(0, 255)}.${Random.nextInt(1, 254)}"
            }
            "MAC Addresses" -> (1..n).joinToString("\n") {
                (1..6).joinToString(":") { "%02X".format(Random.nextInt(0, 256)) }
            }
            else -> (1..n).joinToString("\n") {
                val fn = firstNames.random()
                val ln = lastNames.random()
                "$fn $ln <${fn.lowercase()}.${ln.lowercase()}${Random.nextInt(1, 999)}@devmail.io>"
            }
        }
    }

    // Utility 8: HTML Entity Converter
    fun encodeHtmlEntities(input: String): String = buildString {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> if (ch.code > 127) append("&#${ch.code};") else append(ch)
            }
        }
    }

    fun decodeHtmlEntities(input: String): String {
        var out = input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
        out = Regex("&#(\\d+);").replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null) code.toChar().toString() else m.value
        }
        out = Regex("&#x([0-9a-fA-F]+);").replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null) code.toChar().toString() else m.value
        }
        return out
    }

    // Utility 9: Text Converter
    fun transformText(input: String, mode: String): Result<String> {
        return when (mode) {
            "Text -> Binary" -> Result.success(input.toByteArray(Charsets.UTF_8).joinToString(" ") { "%8s".format(Integer.toBinaryString(it.toInt() and 0xFF)).replace(' ', '0') })
            "Binary -> Text" -> try {
                val bytes = input.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.map { it.toInt(2).toByte() }.toByteArray()
                Result.success(String(bytes, Charsets.UTF_8))
            } catch (_: Exception) {
                Result.failure(IllegalArgumentException("Enter space-separated 8-bit binary bytes (e.g. 01001000 01101001)."))
            }
            "Text -> Hex" -> Result.success(input.toByteArray(Charsets.UTF_8).joinToString(" ") { "%02X".format(it) })
            "Hex -> Text" -> try {
                val clean = input.replace(Regex("\\s+"), "")
                val bytes = clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                Result.success(String(bytes, Charsets.UTF_8))
            } catch (_: Exception) {
                Result.failure(IllegalArgumentException("Enter valid hexadecimal pairs (e.g. 48 65 6C 6C 6F)."))
            }
            "Reverse" -> Result.success(input.reversed())
            "Sort Lines" -> Result.success(input.lines().sorted().joinToString("\n"))
            "Deduplicate Lines" -> Result.success(input.lines().distinct().joinToString("\n"))
            else -> Result.success(input.trim())
        }
    }

    // Utility 1 & 2 Reference Catalogs
    val gitCommandCatalog = listOf(
        "git init" to "Initialize a new local Git repository.",
        "git clone <url>" to "Clone a remote repository to your device.",
        "git status -s" to "Show concise status of modified and untracked files.",
        "git checkout -b <branch>" to "Create and switch to a new branch.",
        "git switch -c <branch>" to "Modern command to create and switch branches.",
        "git add -p" to "Interactively stage specific hunks of changes.",
        "git commit -m \"<msg>\"" to "Record staged changes with a commit message.",
        "git commit --amend --no-edit" to "Add staged changes into the previous commit.",
        "git pull --rebase origin main" to "Fetch and replay local commits on top of origin/main.",
        "git stash push -m \"<note>\"" to "Temporarily shelve uncommitted changes.",
        "git stash pop" to "Restore and drop the latest stashed changes.",
        "git reset --soft HEAD~1" to "Undo last commit while keeping changes staged.",
        "git cherry-pick <sha>" to "Apply a specific commit onto current branch.",
        "git log --oneline --graph -n 15" to "Show compact commit graph for recent history.",
        "git diff --staged" to "Inspect changes queued for the next commit."
    )

    val linuxCommandCatalog = listOf(
        "ls -lah" to "List all files with permissions, sizes, and hidden entries.",
        "grep -rn \"pattern\" ." to "Recursively search text pattern with line numbers.",
        "find . -name \"*.kt\"" to "Find files matching a filename pattern.",
        "chmod 755 script.sh" to "Set rwxr-xr-x permissions on a file.",
        "ps aux | grep node" to "Find running processes matching 'node'.",
        "kill -9 <pid>" to "Force-terminate a process by PID.",
        "df -h" to "Show disk space usage in human-readable units.",
        "du -sh *" to "Calculate total size of each folder in current directory.",
        "curl -iL <url>" to "Send HTTP request showing response headers and following redirects.",
        "tar -czvf archive.tar.gz dir/" to "Compress a directory into a .tar.gz archive.",
        "tail -f /var/log/app.log" to "Stream live appended lines from a log file.",
        "lsof -i :8080" to "Inspect which process is listening on TCP port 8080.",
        "ssh -i key.pem user@host" to "Connect securely to a remote server using an identity key."
    )
}
