// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.core

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class AppUpdate(val versionCode: Long, val versionName: String, val minSdk: Int,
                     val tag: String, val fileName: String, val size: Long, val sha256: String, val notes: String,
                     val downloadUrl: String) {
    fun newerThan(installed: Long, sdk: Int) = versionCode > installed && minSdk <= sdk
    companion object {
        const val PACKAGE = "com.x.hongguotv.review"
        const val REPOSITORY = "TazevuJek17/HongGuoTV"
        const val PROJECT = "https://github.com/$REPOSITORY"
        const val MAX_APK_BYTES = 80L * 1024 * 1024
        /**
         * Public GitHub is often slow or unreachable from mainland China home networks.
         * These mirror CDNs act as transparent proxies and are generally accessible there,
         * so we fall through them in order until one responds. Each entry is a function
         * that takes the original GitHub URL and returns the proxied form; the raw URL is
         * always tried first.
         */
        val MIRRORS: List<(String) -> String> = listOf(
            { it },                                        // raw GitHub first
            { "https://gh-proxy.com/$it" },                // fastgit style proxy
            { "https://ghfast.top/$it" },                  // fastgit alternate
            { "https://v6.gh-proxy.org/$it" },                // another mirror
        )
        /** Display names aligned with MIRRORS for the manual download selector. */
        val MIRROR_NAMES = listOf("GitHub 原始线路", "gh-proxy.com", "ghfast.top", "v6.gh-proxy.org")
        /** All hosts we ever send HTTPS traffic to — the interceptor whitelist. */
        val ALLOWED_HOSTS = setOf(
            "github.com",
            "api.github.com",
            "raw.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "objects.githubusercontent.com",
            "gh-proxy.com", "ghfast.top", "v6.gh-proxy.org",
        )

        // Release notes must identify the Android package and versionCode (as in phone-v2.2.2-42).
        fun parse(release: JSONObject): AppUpdate {
            require(!release.getBoolean("draft") && !release.getBoolean("prerelease"))
            val tag = release.getString("tag_name")
            val match = Regex("""phone-v([0-9]+[.][0-9]+[.][0-9]+)-([0-9]+)""").matchEntire(tag)
                ?: throw IOException("当前发布不属于红果Go手机版")
            val version = match.groupValues[1] + "-phone." + match.groupValues[2]
            val body = release.getString("body")
            require(body.contains("`$PACKAGE`")) { "发布包名不匹配" }
            val code = Regex("""versionCode\s*(?:为|=|:|：)?\s*`([0-9]+)`""").find(body)
                ?.groupValues?.get(1)?.toLongOrNull() ?: throw IOException("缺少手机版 versionCode")
            require(code in 1..Int.MAX_VALUE.toLong())
            val minSdk = Regex("""minSdk=`([0-9]+)`""").find(body)?.groupValues?.get(1)?.toInt() ?: 23
            require(minSdk in 23..100)
            val assets = release.getJSONArray("assets")
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .singleOrNull { it.optString("name") == "Go.apk" }
                ?: throw IOException("未找到唯一的红果Go安装包")
            val url = "$PROJECT/releases/download/$tag/Go.apk"
            require(apk.getString("browser_download_url") == url && apk.getString("state") == "uploaded")
            val size = apk.getLong("size")
            val digest = apk.getString("digest")
            require(size in 1..MAX_APK_BYTES && digest.matches(Regex("sha256:[0-9a-f]{64}")))
            val notes = body.substringBefore("## 安装").trim().take(1500)
            return AppUpdate(code, version, minSdk, tag, "Go.apk", size, digest.substringAfter(':'), notes, url)
        }
    }
}

/** Streaming validation also protects a cached APK from partial downloads and stale metadata. */
object UpdateFiles {
    fun verify(file: File, update: AppUpdate): Boolean {
        if (!file.isFile || file.length() != update.size) return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input -> val buf = ByteArray(32768); while (true) { val n = input.read(buf); if (n < 0) break; digest.update(buf, 0, n) } }
        return digest.digest().joinToString("") { "%02x".format(it) } == update.sha256
    }
    fun receive(
        input: InputStream,
        destination: File,
        update: AppUpdate,
        progress: (Int) -> Unit = {},
        speed: (Long) -> Unit = {}
    ) {
        val partial = File(destination.parentFile, destination.name + ".part")
        destination.parentFile?.mkdirs()
        try {
            partial.outputStream().use { output ->
                val buffer = ByteArray(32768); var total = 0L; var last = -1
                var speedBytes = 0L; var speedStarted = System.nanoTime()
                while (true) {
                    if (Thread.currentThread().isInterrupted) throw IOException("下载已取消")
                    val n = input.read(buffer); if (n < 0) break
                    total += n
                    if (total > update.size) throw IOException("安装包长度异常")
                    output.write(buffer, 0, n)
                    speedBytes += n
                    val now = System.nanoTime()
                    val elapsed = now - speedStarted
                    if (elapsed >= 500_000_000L) {
                        speed(speedBytes * 1_000_000_000L / elapsed)
                        speedBytes = 0L; speedStarted = now
                    }
                    val percent = (total * 100 / update.size).toInt()
                    if (percent != last) { last = percent; progress(percent) }
                }
                val elapsed = System.nanoTime() - speedStarted
                if (speedBytes > 0 && elapsed > 0) speed(speedBytes * 1_000_000_000L / elapsed)
                speed(0L)
                output.fd.sync()
            }
            if (!verify(partial, update)) throw IOException("安装包校验未通过，请重新下载")
            if (!partial.renameTo(destination)) {
                // Android 6 (API 23) 没有 java.nio.file；Windows 上 renameTo 又拒绝覆盖已存在文件。
                // 两段逻辑合一：先删旧目标再重命名，纯 java.io 实现，API 23+ 全平台可用。
                if (destination.exists() && !destination.delete()) throw IOException("无法删除旧安装包")
                if (!partial.renameTo(destination)) throw IOException("无法保存安装包")
            }
        } finally { partial.delete() }
    }
}

// 两个地址都属于本项目。只在网络或 HTTP 错误时回退，格式校验失败直接拒绝。
internal fun resolveRelease(fetch: (String) -> AppUpdate): AppUpdate {
    return try {
        fetch("https://api.github.com/repos/${AppUpdate.REPOSITORY}/releases/latest")
    } catch (_: IOException) {
        fetch("${AppUpdate.PROJECT}/releases/latest/download/update.json")
    }
}

class AppUpdateRepository : java.io.Closeable {
    private val cancelled = AtomicBoolean(false)
    private fun checkCancelled() {
        if (cancelled.get() || Thread.currentThread().isInterrupted) throw IOException("下载已取消")
    }
    private val http = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.MINUTES).addNetworkInterceptor { chain ->
            val url = chain.request().url
            // Follow GitHub CDN redirects + CN-friendly mirror proxies; never cleartext or arbitrary hosts.
            val host = url.host
            if (url.scheme != "https" || host !in AppUpdate.ALLOWED_HOSTS)
                throw IOException("更新下载地址不受支持")
            chain.proceed(chain.request())
        }.build()
    private fun request(url: String) = Request.Builder().url(url).header("User-Agent", "HongGuoGo-Updater")
        .header("Cache-Control", "no-cache, no-store, max-age=0").header("Pragma", "no-cache").build()

    private fun hostOf(url: String) = url.removePrefix("https://").substringBefore("/")

    // Only GitHub supplies release metadata. Mirrors may transport verified APK bytes.
    fun latest(): AppUpdate = resolveRelease(::fetchRelease)

    private fun fetchRelease(url: String): AppUpdate {
        checkCancelled()
        val call = http.newCall(request(url))
        call.timeout().timeout(15, TimeUnit.SECONDS)
        return call.execute().use { response ->
            if (!response.isSuccessful) throw IOException("GitHub HTTP ${response.code}")
            val data = response.peekBody(524288L).string()
            try { AppUpdate.parse(JSONObject(data)) }
            catch (e: Exception) { throw IllegalArgumentException("无法识别红果Go发布信息", e) }
        }
    }

    fun download(
        update: AppUpdate,
        file: File,
        progress: (Int) -> Unit,
        mirrorIndex: Int? = null,
        speed: (Long) -> Unit = {}
    ) {
        if (UpdateFiles.verify(file, update)) { speed(0L); return }
        val base = update.downloadUrl
        require(base == "${AppUpdate.PROJECT}/releases/download/${update.tag}/Go.apk")
        val errors = ArrayList<String>()
        val mirrors = if (mirrorIndex == null) AppUpdate.MIRRORS
            else listOf(AppUpdate.MIRRORS.getOrNull(mirrorIndex) ?: throw IOException("代理线路编号无效"))
        for (wrap in mirrors) {
            checkCancelled()
            val url = wrap(base)
            var response: okhttp3.Response? = null
            try {
                response = http.newCall(request(url)).execute()
                if (!response.isSuccessful) { errors += "HTTP${response.code}@${hostOf(url)}"; continue }
                val body = response.body
                if (body == null) { errors += "空响应@${hostOf(url)}"; continue }
                if (body.contentLength() >= 0 && body.contentLength() != update.size) { errors += "长度不匹配@${hostOf(url)}"; continue }
                body.byteStream().use { UpdateFiles.receive(it, file, update, progress, speed) }
                return
            } catch (e: IOException) {
                checkCancelled()
                errors += "${e.message?.take(50) ?: "?"}@${hostOf(url)}"
                file.delete()
            } finally {
                response?.close()
            }
        }
        throw IOException("下载失败：${errors.joinToString("; ")}")
    }

    fun cancel() {
        cancelled.set(true)
        http.dispatcher.cancelAll()
    }
    override fun close() { cancel(); http.connectionPool.evictAll(); http.dispatcher.executorService.shutdown() }
}
