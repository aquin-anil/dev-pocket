package com.example.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

data class SyntaxPalette(
    val keyword: Color,
    val string: Color,
    val number: Color,
    val comment: Color,
    val typeOrTag: Color,
    val function: Color,
    val defaultText: Color
)

object SyntaxHighlighter {
    val DarkPalette = SyntaxPalette(
        keyword = Color(0xFF38BDF8),
        string = Color(0xFF4ADE80),
        number = Color(0xFFFBBF24),
        comment = Color(0xFF64748B),
        typeOrTag = Color(0xFFC084FC),
        function = Color(0xFF22D3EE),
        defaultText = Color(0xFFE2E8F0)
    )

    val MonokaiPalette = SyntaxPalette(
        keyword = Color(0xFFF92672),
        string = Color(0xFFE6DB74),
        number = Color(0xFFAE81FF),
        comment = Color(0xFF75715E),
        typeOrTag = Color(0xFF66D9EF),
        function = Color(0xFFA6E22E),
        defaultText = Color(0xFFF8F8F2)
    )

    val DraculaPalette = SyntaxPalette(
        keyword = Color(0xFFFF79C6),
        string = Color(0xFFF1FA8C),
        number = Color(0xFFBD93F9),
        comment = Color(0xFF6272A4),
        typeOrTag = Color(0xFF8BE9FD),
        function = Color(0xFF50FA7B),
        defaultText = Color(0xFFF8F8F2)
    )

    val LightPalette = SyntaxPalette(
        keyword = Color(0xFF0284C7),
        string = Color(0xFF15803D),
        number = Color(0xFFB45309),
        comment = Color(0xFF64748B),
        typeOrTag = Color(0xFF7C3AED),
        function = Color(0xFF0369A1),
        defaultText = Color(0xFF0F172A)
    )

    private val KEYWORDS = setOf(
        "fun", "val", "var", "class", "object", "interface", "data", "sealed", "enum", "override",
        "suspend", "return", "if", "else", "when", "for", "while", "do", "try", "catch", "finally",
        "import", "package", "private", "public", "internal", "protected", "const", "true", "false", "null",
        "function", "let", "async", "await", "export", "default", "from", "new", "this", "typeof",
        "def", "lambda", "with", "as", "pass", "yield", "elif", "None", "True", "False",
        "fn", "mut", "pub", "struct", "impl", "trait", "match", "use", "mod", "crate",
        "func", "type", "go", "defer", "chan", "select", "range",
        "void", "int", "long", "double", "float", "boolean", "char", "static", "final", "extends", "implements",
        "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CREATE", "TABLE",
        "JOIN", "LEFT", "RIGHT", "INNER", "ON", "GROUP", "BY", "ORDER", "LIMIT", "AND", "OR", "NOT", "AS",
        "select", "from", "where", "insert", "into", "values", "update", "set", "delete", "create", "table",
        "join", "left", "right", "inner", "on", "group", "by", "order", "limit", "and", "or", "not", "as",
        "echo", "namespace", "require", "include"
    )

    private val TOKEN_REGEX = Regex(
        """(//[^\n]*|#[^\n]*|--[^\n]*|/\*[\s\S]*?\*/|<!--[\s\S]*?-->)|""" +
            """("([^"\\]|\\.)*"|'([^'\\]|\\.)*'|`([^`\\]|\\.)*`)|""" +
            """(</?[A-Za-z][A-Za-z0-9\-]*)|""" +
            """(\b\d+(\.\d+)?\b)|""" +
            """(\b[A-Z][A-Za-z0-9_]*\b)|""" +
            """(\b[a-zA-Z_][a-zA-Z0-9_]*(?=\s*\())|""" +
            """(\b[A-Za-z_][A-Za-z0-9_]*\b)"""
    )

    fun highlight(code: String, language: String, palette: SyntaxPalette = DarkPalette): AnnotatedString {
        if (code.length > 40_000) {
            return AnnotatedString(code, SpanStyle(color = palette.defaultText))
        }
        return buildAnnotatedString {
            append(code)
            addStyle(SpanStyle(color = palette.defaultText), 0, code.length)

            for (match in TOKEN_REGEX.findAll(code)) {
                val range = match.range
                val text = match.value
                val style = when {
                    match.groups[1] != null -> SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
                    match.groups[2] != null -> SpanStyle(color = palette.string)
                    match.groups[6] != null -> SpanStyle(color = palette.typeOrTag, fontWeight = FontWeight.SemiBold)
                    match.groups[7] != null -> SpanStyle(color = palette.number)
                    match.groups[9] != null -> SpanStyle(color = palette.typeOrTag)
                    match.groups[10] != null -> {
                        if (text in KEYWORDS) SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold)
                        else SpanStyle(color = palette.function)
                    }
                    match.groups[11] != null -> {
                        if (text in KEYWORDS) SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold)
                        else null
                    }
                    else -> null
                }
                if (style != null) {
                    addStyle(style, range.first, range.last + 1)
                }
            }
        }
    }
}
