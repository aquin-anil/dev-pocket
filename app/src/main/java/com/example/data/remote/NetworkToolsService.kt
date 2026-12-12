package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.InetAddress
import java.net.URI
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class HttpExecutionResult(
    val statusCode: Int,
    val statusMessage: String,
    val latencyMs: Long,
    val responseSizeBytes: Int,
    val headers: Map<String, String>,
    val body: String
)

class NetworkToolsService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun executeHttpRequest(
        method: String,
        rawUrl: String,
        headers: Map<String, String>,
        body: String
    ): Result<HttpExecutionResult> = withContext(Dispatchers.IO) {
        try {
            val normalizedUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl.trim()
            } else {
                "https://${rawUrl.trim()}"
            }
            val builder = Request.Builder().url(normalizedUrl)
            var contentType = "application/json; charset=utf-8"
            headers.forEach { (k, v) ->
                if (k.isNotBlank()) {
                    builder.header(k.trim(), v.trim())
                    if (k.equals("Content-Type", ignoreCase = true)) {
                        contentType = v.trim()
                    }
                }
            }
            val upperMethod = method.uppercase()
            val reqBody = when (upperMethod) {
                "GET", "HEAD" -> null
                else -> body.toRequestBody(contentType.toMediaTypeOrNull())
            }
            builder.method(upperMethod, reqBody)

            val startNs = System.nanoTime()
            client.newCall(builder.build()).execute().use { resp ->
                val respBytes = resp.body?.bytes() ?: ByteArray(0)
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                val respHeaders = linkedMapOf<String, String>()
                resp.headers.forEach { (name, value) ->
                    respHeaders[name] = if (respHeaders.containsKey(name)) "${respHeaders[name]}, $value" else value
                }
                Result.success(
                    HttpExecutionResult(
                        statusCode = resp.code,
                        statusMessage = resp.message,
                        latencyMs = elapsedMs,
                        responseSizeBytes = respBytes.size,
                        headers = respHeaders,
                        body = String(respBytes, Charsets.UTF_8)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun dnsLookup(domain: String, recordType: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanDomain = domain.trim().removePrefix("https://").removePrefix("http://").substringBefore("/").substringBefore(":")
            if (cleanDomain.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a valid domain name."))
            val url = "https://dns.google/resolve?name=${URLEncoder.encode(cleanDomain, "UTF-8")}&type=${URLEncoder.encode(recordType, "UTF-8")}"
            val req = Request.Builder().url(url).header("Accept", "application/dns-json").build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("DNS lookup failed (${resp.code})"))
                val json = JSONObject(raw)
                val sb = StringBuilder()
                sb.appendLine("Domain: $cleanDomain | Type: $recordType | Status: ${json.optInt("Status")}")
                val answers = json.optJSONArray("Answer")
                if (answers == null || answers.length() == 0) {
                    sb.appendLine("No $recordType records returned.")
                    val authority = json.optJSONArray("Authority")
                    if (authority != null && authority.length() > 0) {
                        sb.appendLine("\nAuthority Records:")
                        for (i in 0 until authority.length()) {
                            val a = authority.getJSONObject(i)
                            sb.appendLine("• ${a.optString("name")} (TTL ${a.optInt("TTL")}s) -> ${a.optString("data")}")
                        }
                    }
                } else {
                    sb.appendLine("\nAnswers (${answers.length()}):")
                    for (i in 0 until answers.length()) {
                        val a = answers.getJSONObject(i)
                        sb.appendLine("• ${a.optString("name")}  TTL=${a.optInt("TTL")}s  ->  ${a.optString("data")}")
                    }
                }
                Result.success(sb.toString().trim())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ipLookup(ipOrEmptyForSelf: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val target = ipOrEmptyForSelf.trim()
            val url = if (target.isBlank()) "https://ipwho.is/" else "https://ipwho.is/${URLEncoder.encode(target, "UTF-8")}"
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("IP lookup failed (${resp.code})"))
                val j = JSONObject(raw)
                if (!j.optBoolean("success", true)) {
                    return@withContext Result.failure(IllegalStateException(j.optString("message", "Invalid IP address")))
                }
                val conn = j.optJSONObject("connection")
                val tz = j.optJSONObject("timezone")
                val out = buildString {
                    appendLine("IP Address: ${j.optString("ip")}")
                    appendLine("Type: ${j.optString("type")}")
                    appendLine("Country: ${j.optString("country")} (${j.optString("country_code")})")
                    appendLine("Region / City: ${j.optString("region")} / ${j.optString("city")}")
                    appendLine("Coordinates: ${j.optDouble("latitude")}, ${j.optDouble("longitude")}")
                    if (conn != null) {
                        appendLine("ISP / Org: ${conn.optString("isp")} / ${conn.optString("org")}")
                        appendLine("ASN: AS${conn.optInt("asn")} (${conn.optString("domain")})")
                    }
                    if (tz != null) {
                        appendLine("Timezone: ${tz.optString("id")} (UTC ${tz.optString("utc")})")
                    }
                }.trim()
                Result.success(out)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun domainWhoisRdap(domain: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanDomain = domain.trim().removePrefix("https://").removePrefix("http://").substringBefore("/").substringBefore(":")
            if (cleanDomain.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a domain name like example.com"))
            val addresses = try {
                InetAddress.getAllByName(cleanDomain).mapNotNull { it.hostAddress }
            } catch (_: Exception) {
                emptyList()
            }
            val req = Request.Builder().url("https://rdap.org/domain/${URLEncoder.encode(cleanDomain, "UTF-8")}").build()
            val rdapInfo = try {
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        "RDAP lookup returned HTTP ${resp.code}"
                    } else {
                        val j = JSONObject(raw)
                        val events = j.optJSONArray("events")
                        val nameservers = j.optJSONArray("nameservers")
                        val status = j.optJSONArray("status")
                        buildString {
                            appendLine("Domain Handle: ${j.optString("ldhName", cleanDomain)}")
                            if (status != null) {
                                val statuses = (0 until status.length()).map { status.getString(it) }
                                appendLine("Status: ${statuses.joinToString(", ")}")
                            }
                            if (events != null) {
                                appendLine("\nRegistration Events:")
                                for (i in 0 until events.length()) {
                                    val ev = events.getJSONObject(i)
                                    appendLine("• ${ev.optString("eventAction")}: ${ev.optString("eventDate")}")
                                }
                            }
                            if (nameservers != null) {
                                appendLine("\nNameservers:")
                                for (i in 0 until nameservers.length()) {
                                    appendLine("• ${nameservers.getJSONObject(i).optString("ldhName")}")
                                }
                            }
                        }.trim()
                    }
                }
            } catch (e: Exception) {
                "RDAP Error: ${e.localizedMessage}"
            }

            val full = buildString {
                appendLine("Domain: $cleanDomain")
                appendLine("Resolved IPs: ${if (addresses.isEmpty()) "None" else addresses.joinToString(", ")}")
                appendLine()
                appendLine(rdapInfo)
            }.trim()
            Result.success(full)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun inspectUrlInfo(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl.trim() else "https://${rawUrl.trim()}"
            val uri = URI(normalized)
            val sb = StringBuilder()
            sb.appendLine("Scheme: ${uri.scheme}")
            sb.appendLine("Host: ${uri.host}")
            sb.appendLine("Port: ${if (uri.port == -1) "default (${if (uri.scheme == "https") 443 else 80})" else uri.port}")
            sb.appendLine("Path: ${uri.path.ifBlank { "/" }}")
            sb.appendLine("Query: ${uri.rawQuery ?: "(none)"}")
            sb.appendLine("Fragment: ${uri.fragment ?: "(none)"}")
            if (!uri.rawQuery.isNullOrBlank()) {
                sb.appendLine("\nQuery Parameters:")
                uri.rawQuery.split("&").forEach { pair ->
                    val kv = pair.split("=", limit = 2)
                    sb.appendLine("• ${kv[0]} = ${kv.getOrElse(1) { "" }}")
                }
            }
            val headResult = executeHttpRequest("HEAD", normalized, emptyMap(), "")
            headResult.onSuccess { res ->
                sb.appendLine("\nReachability Check:")
                sb.appendLine("• HTTP Status: ${res.statusCode} ${res.statusMessage}")
                sb.appendLine("• Latency: ${res.latencyMs} ms")
                sb.appendLine("• Server: ${res.headers["Server"] ?: res.headers["server"] ?: "Unknown"}")
            }.onFailure { err ->
                sb.appendLine("\nReachability Check Failed: ${err.localizedMessage}")
            }
            Result.success(sb.toString().trim())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkHttpHeaders(rawUrl: String): Result<String> {
        val res = executeHttpRequest("HEAD", rawUrl, emptyMap(), "")
        return res.map { r ->
            buildString {
                appendLine("HTTP ${r.statusCode} ${r.statusMessage} (${r.latencyMs} ms)")
                appendLine("Total Headers: ${r.headers.size}")
                appendLine("\nResponse Headers:")
                r.headers.forEach { (k, v) -> appendLine("$k: $v") }
                appendLine("\nSecurity Header Audit:")
                val securityKeys = listOf(
                    "Strict-Transport-Security",
                    "Content-Security-Policy",
                    "X-Content-Type-Options",
                    "X-Frame-Options",
                    "Referrer-Policy"
                )
                securityKeys.forEach { secKey ->
                    val present = r.headers.keys.any { it.equals(secKey, ignoreCase = true) }
                    appendLine("• $secKey: ${if (present) "Present" else "Missing"}")
                }
            }.trim()
        }
    }

    suspend fun inspectSslCertificate(hostOrUrl: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val host = hostOrUrl.trim()
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore("/")
                .substringBefore(":")
            if (host.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a hostname like github.com"))
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val socket = factory.createSocket(host, 443) as SSLSocket
            socket.soTimeout = 10000
            socket.use { s ->
                s.startHandshake()
                val session = s.session
                val certs = session.peerCertificates
                val sb = StringBuilder()
                sb.appendLine("Host: $host:443")
                sb.appendLine("TLS Protocol: ${session.protocol}")
                sb.appendLine("Cipher Suite: ${session.cipherSuite}")
                sb.appendLine("Certificate Chain Length: ${certs.size}")
                certs.forEachIndexed { idx, cert ->
                    if (cert is X509Certificate) {
                        val sha256 = MessageDigest.getInstance("SHA-256")
                            .digest(cert.encoded)
                            .joinToString(":") { "%02X".format(it) }
                        sb.appendLine("\n--- Certificate #${idx + 1} ---")
                        sb.appendLine("Subject: ${cert.subjectX500Principal.name}")
                        sb.appendLine("Issuer: ${cert.issuerX500Principal.name}")
                        sb.appendLine("Valid From: ${cert.notBefore}")
                        sb.appendLine("Valid Until: ${cert.notAfter}")
                        sb.appendLine("Serial: ${cert.serialNumber.toString(16).uppercase()}")
                        sb.appendLine("SHA-256: $sha256")
                    }
                }
                Result.success(sb.toString().trim())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
