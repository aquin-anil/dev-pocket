package com.example.data.remote

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GitHubUser(
    val login: String,
    val name: String,
    val avatarUrl: String,
    val bio: String,
    val publicRepos: Int,
    val followers: Int,
    val following: Int,
    val htmlUrl: String
)

data class GitHubRepo(
    val id: Long,
    val name: String,
    val fullName: String,
    val ownerLogin: String,
    val description: String,
    val language: String,
    val stars: Int,
    val forks: Int,
    val openIssues: Int,
    val defaultBranch: String,
    val isPrivate: Boolean,
    val htmlUrl: String,
    val updatedAt: String
)

data class GitHubContentItem(
    val name: String,
    val path: String,
    val type: String, // "file" or "dir"
    val size: Long,
    val downloadUrl: String?
)

data class GitHubBranch(val name: String, val sha: String)
data class GitHubCommit(val sha: String, val message: String, val author: String, val date: String)
data class GitHubIssueOrPr(val number: Int, val title: String, val state: String, val author: String, val isPr: Boolean)
data class DeviceCodeResponse(val deviceCode: String, val userCode: String, val verificationUri: String, val intervalSeconds: Int)

class GitHubApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private fun apiRequest(url: String, token: String?): Request {
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "DevPocket-Android")
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer ${token.trim()}")
        }
        return builder.build()
    }

    private fun parseRateLimitOrError(code: Int, body: String, remaining: String?): String {
        if (code == 403 && remaining == "0") {
            return "GitHub API rate limit exceeded. Connect a GitHub token to raise your limit."
        }
        if (code == 401) {
            return "GitHub token is invalid or expired. Please reconnect your account."
        }
        val msg = try {
            JSONObject(body).optString("message")
        } catch (_: Exception) {
            ""
        }
        return msg.ifBlank { "GitHub API error (HTTP $code)" }
    }

    suspend fun startDeviceFlow(clientId: String): Result<DeviceCodeResponse> = withContext(Dispatchers.IO) {
        try {
            val body = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("scope", "read:user repo")
                .build()
            val req = Request.Builder()
                .url("https://github.com/login/device/code")
                .header("Accept", "application/json")
                .post(body)
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Device flow failed (${resp.code}): $raw"))
                }
                val json = JSONObject(raw)
                if (json.has("error")) {
                    return@withContext Result.failure(IllegalStateException(json.optString("error_description", json.getString("error"))))
                }
                Result.success(
                    DeviceCodeResponse(
                        deviceCode = json.getString("device_code"),
                        userCode = json.getString("user_code"),
                        verificationUri = json.getString("verification_uri"),
                        intervalSeconds = json.optInt("interval", 5)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pollDeviceAccessToken(clientId: String, deviceCode: String): Result<String?> = withContext(Dispatchers.IO) {
        try {
            val body = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("device_code", deviceCode)
                .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                .build()
            val req = Request.Builder()
                .url("https://github.com/login/oauth/access_token")
                .header("Accept", "application/json")
                .post(body)
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val token = json.optString("access_token")
                if (token.isNotBlank()) return@withContext Result.success(token)
                val err = json.optString("error")
                if (err == "authorization_pending" || err == "slow_down") {
                    return@withContext Result.success(null)
                }
                Result.failure(IllegalStateException(json.optString("error_description", err.ifBlank { "OAuth failed" })))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAuthenticatedUser(token: String): Result<GitHubUser> = withContext(Dispatchers.IO) {
        try {
            client.newCall(apiRequest("https://api.github.com/user", token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, resp.header("X-RateLimit-Remaining"))))
                }
                val j = JSONObject(raw)
                Result.success(parseUserJson(j))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchPublicUser(username: String): Result<GitHubUser> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(username.trim(), "UTF-8")
            client.newCall(apiRequest("https://api.github.com/users/$encoded", null)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, resp.header("X-RateLimit-Remaining"))))
                }
                Result.success(parseUserJson(JSONObject(raw)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseUserJson(j: JSONObject): GitHubUser = GitHubUser(
        login = j.optString("login"),
        name = j.optString("name").ifBlank { j.optString("login") },
        avatarUrl = j.optString("avatar_url"),
        bio = j.optString("bio"),
        publicRepos = j.optInt("public_repos"),
        followers = j.optInt("followers"),
        following = j.optInt("following"),
        htmlUrl = j.optString("html_url")
    )

    suspend fun fetchUserRepos(token: String?, username: String? = null): Result<List<GitHubRepo>> = withContext(Dispatchers.IO) {
        try {
            val url = if (!token.isNullOrBlank()) {
                "https://api.github.com/user/repos?sort=updated&per_page=40"
            } else {
                val u = URLEncoder.encode(username.orEmpty().trim().ifBlank { "kotlin" }, "UTF-8")
                "https://api.github.com/users/$u/repos?sort=updated&per_page=30"
            }
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, resp.header("X-RateLimit-Remaining"))))
                }
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map { parseRepoJson(arr.getJSONObject(it)) }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchRepositories(query: String, token: String?): Result<List<GitHubRepo>> = withContext(Dispatchers.IO) {
        try {
            val q = URLEncoder.encode(query.trim().ifBlank { "language:kotlin stars:>500" }, "UTF-8")
            val url = "https://api.github.com/search/repositories?q=$q&sort=stars&per_page=25"
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, resp.header("X-RateLimit-Remaining"))))
                }
                val items = JSONObject(raw).getJSONArray("items")
                val list = (0 until items.length()).map { parseRepoJson(items.getJSONObject(it)) }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseRepoJson(j: JSONObject): GitHubRepo {
        val owner = j.optJSONObject("owner")?.optString("login").orEmpty()
        return GitHubRepo(
            id = j.optLong("id"),
            name = j.optString("name"),
            fullName = j.optString("full_name"),
            ownerLogin = owner,
            description = j.optString("description").takeIf { it != "null" }.orEmpty(),
            language = j.optString("language").takeIf { it != "null" }.orEmpty(),
            stars = j.optInt("stargazers_count"),
            forks = j.optInt("forks_count"),
            openIssues = j.optInt("open_issues_count"),
            defaultBranch = j.optString("default_branch", "main"),
            isPrivate = j.optBoolean("private", false),
            htmlUrl = j.optString("html_url"),
            updatedAt = j.optString("updated_at")
        )
    }

    suspend fun fetchRepoContents(fullName: String, path: String, token: String?): Result<List<GitHubContentItem>> = withContext(Dispatchers.IO) {
        try {
            val cleanPath = path.trimStart('/')
            val url = if (cleanPath.isEmpty()) {
                "https://api.github.com/repos/$fullName/contents"
            } else {
                "https://api.github.com/repos/$fullName/contents/$cleanPath"
            }
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, resp.header("X-RateLimit-Remaining"))))
                }
                val arr = JSONArray(raw)
                val items = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    GitHubContentItem(
                        name = o.optString("name"),
                        path = o.optString("path"),
                        type = o.optString("type"),
                        size = o.optLong("size"),
                        downloadUrl = o.optString("download_url").takeIf { it.isNotBlank() && it != "null" }
                    )
                }.sortedWith(compareBy<GitHubContentItem> { it.type != "dir" }.thenBy { it.name.lowercase() })
                Result.success(items)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchFileText(fullName: String, path: String, token: String?): Result<String> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.github.com/repos/$fullName/contents/${path.trimStart('/')}"
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, resp.header("X-RateLimit-Remaining"))))
                }
                val json = JSONObject(raw)
                val encoded = json.optString("content").replace("\n", "")
                if (encoded.isNotBlank()) {
                    val decoded = String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
                    return@withContext Result.success(decoded)
                }
                Result.failure(IllegalStateException("File content unavailable or binary file."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchReadme(fullName: String, token: String?): Result<String> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.github.com/repos/$fullName/readme"
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("No README found (${resp.code})."))
                }
                val json = JSONObject(raw)
                val encoded = json.optString("content").replace("\n", "")
                val decoded = String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
                Result.success(decoded)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchBranches(fullName: String, token: String?): Result<List<GitHubBranch>> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.github.com/repos/$fullName/branches?per_page=30"
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, null)))
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map {
                    val o = arr.getJSONObject(it)
                    GitHubBranch(
                        name = o.optString("name"),
                        sha = o.optJSONObject("commit")?.optString("sha")?.take(7).orEmpty()
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchCommits(fullName: String, token: String?): Result<List<GitHubCommit>> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.github.com/repos/$fullName/commits?per_page=20"
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, null)))
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map {
                    val o = arr.getJSONObject(it)
                    val commit = o.optJSONObject("commit")
                    val author = commit?.optJSONObject("author")
                    GitHubCommit(
                        sha = o.optString("sha").take(7),
                        message = commit?.optString("message")?.lines()?.firstOrNull().orEmpty(),
                        author = author?.optString("name").orEmpty(),
                        date = author?.optString("date").orEmpty().take(10)
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchIssues(fullName: String, token: String?): Result<List<GitHubIssueOrPr>> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.github.com/repos/$fullName/issues?state=all&per_page=25"
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, null)))
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map {
                    val o = arr.getJSONObject(it)
                    GitHubIssueOrPr(
                        number = o.optInt("number"),
                        title = o.optString("title"),
                        state = o.optString("state"),
                        author = o.optJSONObject("user")?.optString("login").orEmpty(),
                        isPr = o.has("pull_request")
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLanguages(fullName: String, token: String?): Result<Map<String, Long>> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.github.com/repos/$fullName/languages"
            client.newCall(apiRequest(url, token)).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException(parseRateLimitOrError(resp.code, raw, null)))
                val json = JSONObject(raw)
                val map = linkedMapOf<String, Long>()
                val keys = json.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = json.optLong(k)
                }
                Result.success(map)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
