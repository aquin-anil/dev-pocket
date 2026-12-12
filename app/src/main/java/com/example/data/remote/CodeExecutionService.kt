package com.example.data.remote

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ExecutionResult(
    val stdout: String,
    val stderr: String,
    val isPreviewHtml: Boolean = false,
    val previewHtmlContent: String = "",
    val exitCode: Int = 0,
    val engineLabel: String = ""
)

class CodeExecutionService(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    fun isRunnableLanguage(language: String): Boolean {
        return language in setOf(
            "HTML", "CSS", "JavaScript", "TypeScript", "Python",
            "Java", "Kotlin", "C", "C++", "Rust", "Go", "PHP",
            "SQL", "JSON", "Markdown"
        )
    }

    suspend fun runCode(
        language: String,
        code: String,
        sandboxEndpoint: String
    ): Result<ExecutionResult> {
        return when (language) {
            "HTML" -> Result.success(
                ExecutionResult(
                    stdout = "Rendered HTML in sandboxed WebView preview.",
                    stderr = "",
                    isPreviewHtml = true,
                    previewHtmlContent = code,
                    engineLabel = "Local WebView Sandbox"
                )
            )
            "CSS" -> {
                val html = """
                    <!DOCTYPE html><html><head><style>$code</style></head>
                    <body><div class="card"><h2>CSS Preview</h2><p>Styled element preview inside DevPocket.</p><button>Action</button></div></body></html>
                """.trimIndent()
                Result.success(
                    ExecutionResult(
                        stdout = "Rendered CSS preview in sandboxed WebView.",
                        stderr = "",
                        isPreviewHtml = true,
                        previewHtmlContent = html,
                        engineLabel = "Local WebView Sandbox"
                    )
                )
            }
            "JavaScript" -> {
                val wrappedHtml = """
                    <!DOCTYPE html><html><body style="background:#0B1220;color:#E2E8F0;font-family:monospace;padding:12px;">
                    <div id="out"></div>
                    <script>
                    const out = document.getElementById('out');
                    const log = (...args) => {
                      const line = document.createElement('div');
                      line.textContent = args.map(a => typeof a === 'object' ? JSON.stringify(a) : String(a)).join(' ');
                      out.appendChild(line);
                    };
                    console.log = log;
                    console.error = (...args) => log('ERROR:', ...args);
                    try {
                      $code
                    } catch (e) {
                      log('Runtime Error:', e.message);
                    }
                    </script></body></html>
                """.trimIndent()
                Result.success(
                    ExecutionResult(
                        stdout = "Executed JavaScript in isolated WebView sandbox.",
                        stderr = "",
                        isPreviewHtml = true,
                        previewHtmlContent = wrappedHtml,
                        engineLabel = "Local WebView JS Engine"
                    )
                )
            }
            "SQL" -> runInMemorySql(code)
            "JSON" -> validateJson(code)
            "Markdown" -> Result.success(
                ExecutionResult(
                    stdout = code,
                    stderr = "",
                    engineLabel = "Markdown Local Renderer"
                )
            )
            else -> runRemoteSandbox(language, code, sandboxEndpoint)
        }
    }

    private suspend fun runInMemorySql(sqlScript: String): Result<ExecutionResult> = withContext(Dispatchers.IO) {
        val db = SQLiteDatabase.create(null)
        try {
            val output = StringBuilder()
            val statements = sqlScript.split(";").map { it.trim() }.filter { it.isNotBlank() }
            for (stmt in statements) {
                val upper = stmt.uppercase()
                if (upper.startsWith("SELECT") || upper.startsWith("PRAGMA") || upper.startsWith("WITH")) {
                    db.rawQuery(stmt, null).use { cursor ->
                        val cols = cursor.columnNames
                        output.appendLine(cols.joinToString(" | "))
                        output.appendLine("-".repeat((cols.joinToString(" | ").length).coerceAtLeast(12)))
                        var rowCount = 0
                        while (cursor.moveToNext() && rowCount < 100) {
                            val row = cols.indices.map { idx -> cursor.getString(idx) ?: "NULL" }
                            output.appendLine(row.joinToString(" | "))
                            rowCount++
                        }
                        output.appendLine("($rowCount row(s))")
                        output.appendLine()
                    }
                } else {
                    db.execSQL(stmt)
                    output.appendLine("OK: ${stmt.lines().firstOrNull().orEmpty()}")
                }
            }
            Result.success(
                ExecutionResult(
                    stdout = output.toString().trim().ifBlank { "SQL script executed with 0 rows returned." },
                    stderr = "",
                    engineLabel = "Local SQLite Sandbox"
                )
            )
        } catch (e: Exception) {
            Result.success(
                ExecutionResult(
                    stdout = "",
                    stderr = e.localizedMessage ?: "SQL execution error",
                    exitCode = 1,
                    engineLabel = "Local SQLite Sandbox"
                )
            )
        } finally {
            db.close()
        }
    }

    private fun validateJson(code: String): Result<ExecutionResult> {
        return try {
            val trimmed = code.trim()
            val formatted = if (trimmed.startsWith("[")) {
                JSONArray(trimmed).toString(2)
            } else {
                JSONObject(trimmed).toString(2)
            }
            Result.success(
                ExecutionResult(
                    stdout = "Valid JSON!\n\n$formatted",
                    stderr = "",
                    engineLabel = "Local JSON Validator"
                )
            )
        } catch (e: Exception) {
            Result.success(
                ExecutionResult(
                    stdout = "",
                    stderr = "Invalid JSON: ${e.localizedMessage}",
                    exitCode = 1,
                    engineLabel = "Local JSON Validator"
                )
            )
        }
    }

    private suspend fun runRemoteSandbox(
        language: String,
        code: String,
        endpoint: String
    ): Result<ExecutionResult> = withContext(Dispatchers.IO) {
        val pistonLang = when (language) {
            "Python" -> "python" to "3.10.0"
            "JavaScript" -> "javascript" to "18.15.0"
            "TypeScript" -> "typescript" to "5.0.3"
            "Java" -> "java" to "15.0.2"
            "Kotlin" -> "kotlin" to "1.8.20"
            "C" -> "c" to "10.2.0"
            "C++" -> "c++" to "10.2.0"
            "Rust" -> "rust" to "1.68.2"
            "Go" -> "go" to "1.16.2"
            "PHP" -> "php" to "8.2.3"
            else -> return@withContext Result.failure(IllegalStateException("Language $language does not have a configured execution runtime."))
        }

        try {
            val payload = JSONObject().apply {
                put("language", pistonLang.first)
                put("version", pistonLang.second)
                put("files", JSONArray().apply {
                    put(JSONObject().apply {
                        put("content", code)
                    })
                })
                put("run_timeout", 5000)
                put("compile_timeout", 10000)
            }.toString()

            val targetUrl = endpoint.trim().ifBlank { "https://emkc.org/api/v2/piston/execute" }
            val req = Request.Builder()
                .url(targetUrl)
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Sandbox service returned HTTP ${resp.code}. Configure a custom Piston-compatible sandbox URL in Settings if the public endpoint is rate-limited."
                        )
                    )
                }
                val json = JSONObject(raw)
                val compile = json.optJSONObject("compile")
                val run = json.optJSONObject("run")
                val compileErr = compile?.optString("stderr").orEmpty()
                val stdout = run?.optString("stdout").orEmpty()
                val stderr = listOf(compileErr, run?.optString("stderr").orEmpty()).filter { it.isNotBlank() }.joinToString("\n")
                val exitCode = run?.optInt("code", 0) ?: 0
                Result.success(
                    ExecutionResult(
                        stdout = stdout,
                        stderr = stderr,
                        exitCode = exitCode,
                        engineLabel = "Remote Sandbox (${pistonLang.first})"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Unable to reach remote code sandbox: ${e.localizedMessage}. Local HTML, CSS, JavaScript, SQL, and JSON run offline.")
            )
        }
    }
}
