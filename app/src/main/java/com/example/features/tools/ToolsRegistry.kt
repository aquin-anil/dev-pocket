package com.example.features.tools

enum class ToolCategory(val label: String) {
    CODE("Code Tools"),
    API("API Tools"),
    UTILITY("Utility Tools"),
    NETWORK("Network Tools")
}

data class DevToolItem(
    val id: String,
    val name: String,
    val description: String,
    val category: ToolCategory,
    val offlineReady: Boolean = true
)

object ToolsRegistry {
    val allTools: List<DevToolItem> = listOf(
        // CODE TOOLS (22)
        DevToolItem("json_formatter", "JSON Formatter", "Prettify and indent JSON payloads", ToolCategory.CODE),
        DevToolItem("json_validator", "JSON Validator", "Check JSON syntax and inspect structure", ToolCategory.CODE),
        DevToolItem("json_minifier", "JSON Minifier", "Strip whitespace from JSON payloads", ToolCategory.CODE),
        DevToolItem("html_formatter", "HTML Formatter", "Format and indent HTML markup", ToolCategory.CODE),
        DevToolItem("css_formatter", "CSS Formatter", "Cleanly format CSS rules and properties", ToolCategory.CODE),
        DevToolItem("js_formatter", "JavaScript Formatter", "Indent JavaScript and TypeScript code", ToolCategory.CODE),
        DevToolItem("xml_formatter", "XML Formatter", "Parse and indent XML documents", ToolCategory.CODE),
        DevToolItem("sql_formatter", "SQL Formatter", "Format SQL queries by clause keywords", ToolCategory.CODE),
        DevToolItem("markdown_preview", "Markdown Preview", "Render live Markdown headings and code", ToolCategory.CODE),
        DevToolItem("regex_tester", "Regex Tester", "Test patterns, flags, and capture groups", ToolCategory.CODE),
        DevToolItem("base64_encoder", "Base64 Encoder", "Encode UTF-8 text to Base64 or Base64URL", ToolCategory.CODE),
        DevToolItem("base64_decoder", "Base64 Decoder", "Decode Base64 strings back to text", ToolCategory.CODE),
        DevToolItem("url_encoder", "URL Encoder", "Percent-encode text for query strings", ToolCategory.CODE),
        DevToolItem("url_decoder", "URL Decoder", "Decode percent-encoded URL components", ToolCategory.CODE),
        DevToolItem("uuid_generator", "UUID Generator", "Generate bulk v4 UUIDs with options", ToolCategory.CODE),
        DevToolItem("hash_generator", "Hash Generator", "Compute MD5, SHA-1, SHA-256, SHA-512", ToolCategory.CODE),
        DevToolItem("text_diff", "Text Diff Checker", "Compare two texts line by line", ToolCategory.CODE),
        DevToolItem("case_converter", "Case Converter", "camelCase, snake_case, kebab-case & more", ToolCategory.CODE),
        DevToolItem("word_counter", "Word Counter", "Count words, sentences, and read time", ToolCategory.CODE),
        DevToolItem("timestamp_converter", "Timestamp Converter", "Unix epoch <-> ISO-8601 and local time", ToolCategory.CODE),
        DevToolItem("color_converter", "Color Converter", "HEX <-> RGB <-> HSL <-> HSV <-> CMYK", ToolCategory.CODE),
        DevToolItem("qr_generator", "QR Code Generator", "Generate scannable QR codes offline", ToolCategory.CODE),

        // API TOOLS (8)
        DevToolItem("api_tester", "API Tester", "Send HTTP requests with headers & body", ToolCategory.API, offlineReady = false),
        DevToolItem("http_request_builder", "HTTP Request Builder", "Build query params, auth, and payloads", ToolCategory.API, offlineReady = false),
        DevToolItem("json_response_viewer", "JSON Response Viewer", "Inspect formatted API JSON responses", ToolCategory.API),
        DevToolItem("header_viewer", "Header Viewer", "Inspect request and response headers", ToolCategory.API),
        DevToolItem("request_history", "Request History", "Replay past HTTP requests from history", ToolCategory.API),
        DevToolItem("api_collections", "API Collections", "Organize and run saved endpoints", ToolCategory.API),
        DevToolItem("env_variables", "Environment Variables", "Manage {{var}} substitutions for APIs", ToolCategory.API),
        DevToolItem("api_response_formatter", "API Response Formatter", "Auto-detect & format JSON/XML/HTML", ToolCategory.API),

        // UTILITY TOOLS (10)
        DevToolItem("git_helper", "Git Command Helper", "Search and copy everyday Git commands", ToolCategory.UTILITY),
        DevToolItem("linux_helper", "Linux Command Helper", "Terminal commands & chmod calculator", ToolCategory.UTILITY),
        DevToolItem("cron_generator", "Cron Generator", "Build and explain 5-field cron schedules", ToolCategory.UTILITY),
        DevToolItem("jwt_decoder", "JWT Decoder", "Decode header, payload, and expiry", ToolCategory.UTILITY),
        DevToolItem("version_comparator", "Version Comparator", "Compare SemVer versions accurately", ToolCategory.UTILITY),
        DevToolItem("lorem_generator", "Lorem Ipsum Generator", "Generate placeholder & tech copy", ToolCategory.UTILITY),
        DevToolItem("random_data", "Random Data Generator", "Generate users JSON, IPs, MACs, emails", ToolCategory.UTILITY),
        DevToolItem("html_entity", "HTML Entity Converter", "Encode & decode HTML character entities", ToolCategory.UTILITY),
        DevToolItem("text_converter", "Text Converter", "Binary, Hex, Reverse, Sort & Deduplicate", ToolCategory.UTILITY),
        DevToolItem("character_counter", "Character Counter", "Analyze bytes, letters, digits, lines", ToolCategory.UTILITY),

        // NETWORK TOOLS (6)
        DevToolItem("dns_lookup", "DNS Lookup", "Query A, AAAA, MX, TXT, NS, CNAME records", ToolCategory.NETWORK, offlineReady = false),
        DevToolItem("ip_info", "IP Information", "Inspect IP geolocation, ISP, and ASN", ToolCategory.NETWORK, offlineReady = false),
        DevToolItem("domain_info", "Domain Information", "RDAP registration and nameserver lookup", ToolCategory.NETWORK, offlineReady = false),
        DevToolItem("url_info", "URL Information", "Parse URL parts and check reachability", ToolCategory.NETWORK, offlineReady = false),
        DevToolItem("http_header_checker", "HTTP Header Checker", "Fetch live headers and security audit", ToolCategory.NETWORK, offlineReady = false),
        DevToolItem("ssl_info", "SSL Certificate Info", "Inspect TLS protocol, issuer, and expiry", ToolCategory.NETWORK, offlineReady = false)
    )

    fun findById(id: String): DevToolItem? = allTools.firstOrNull { it.id == id }
}
