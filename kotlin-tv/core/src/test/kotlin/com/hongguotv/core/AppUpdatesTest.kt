package com.hongguotv.core

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest

class AppUpdatesTest {
    private val bytes = "signed-apk-test-bytes".toByteArray()
    private fun asset() = JSONObject().put("name", "Go.apk").put("size", bytes.size).put("state", "uploaded")
        .put("browser_download_url", "https://github.com/TazevuJek17/HongGuoTV/releases/download/phone-v2.2.2-42/Go.apk")
        .put("digest", "sha256:" + MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) })
    private fun release(apk: JSONObject = asset()) = JSONObject().put("tag_name", "phone-v2.2.2-42")
        .put("draft", false).put("prerelease", false)
        .put("body", "包名为 `com.x.hongguotv.review`，versionCode 为 `2026121242`")
        .put("assets", org.json.JSONArray().put(apk))
    private fun update() = AppUpdate.parse(release())
    private fun withFile(block: (File) -> Unit) {
        val dir = Files.createTempDirectory("update-test").toFile()
        try { block(File(dir, "update.apk")) } finally { dir.deleteRecursively() }
    }

    @Test fun onlyHigherCompatibleVersionsAreUpdates() {
        val info = update()
        assertEquals("2.2.2-phone.42", info.versionName)
        assertTrue(info.newerThan(2026121237, 23))
        assertFalse(info.newerThan(2026121242, 36))
        assertFalse(info.newerThan(2026121343, 36))
        assertFalse(info.newerThan(1, 22))
    }

    @Test fun rejectOtherChannelsAndIncompleteMetadata() {
        for (r in listOf(release().put("draft", true), release().put("prerelease", true),
            release().put("tag_name", "hongguotv-v9.9.9"), release().put("tag_name", "hongguotv-bate-v9"),
            release().put("body", "`com.x.hongguotv` versionCode=`2099123199`"),
            release().put("body", "`com.x.hongguotv.review`"), release().put("assets", org.json.JSONArray()),
            release().put("assets", org.json.JSONArray().put(asset()).put(asset())))) {
            assertThrows(Exception::class.java) { AppUpdate.parse(r) }
        }
    }

    @Test fun rejectForeignApksAndInvalidChecksums() {
        for (apk in listOf(asset().put("browser_download_url", "https://github.com/xycvip/AppDownload/releases/download/phone-v2.2.2-42/Go.apk"),
            asset().put("name", "../Go.apk"), asset().put("digest", "invalid"), asset().put("state", "starter"),
            asset().put("size", 0), asset().put("size", AppUpdate.MAX_APK_BYTES + 1))) {
            assertThrows(Exception::class.java) { AppUpdate.parse(release(apk)) }
        }
    }

    @Test fun verifiedDownloadAtomicallyReplacesOldFile() = withFile { file ->
        file.writeText("previous"); val progress = mutableListOf<Int>()
        UpdateFiles.receive(ByteArrayInputStream(bytes), file, update(), progress::add)
        assertTrue(UpdateFiles.verify(file, update())); assertEquals(100, progress.last()); assertFalse(File(file.path+".part").exists())
    }
    @Test fun truncatedDownloadPreservesPreviousFile() = withFile { file ->
        file.writeText("previous")
        assertThrows(IOException::class.java) { UpdateFiles.receive(ByteArrayInputStream(bytes.copyOf(4)), file, update()) }
        assertEquals("previous", file.readText()); assertFalse(File(file.path+".part").exists())
    }
    @Test fun oversizedDownloadIsRejectedAndRemoved() = withFile { file ->
        assertThrows(IOException::class.java) { UpdateFiles.receive(ByteArrayInputStream(bytes+byteArrayOf(1)), file, update()) }
        assertFalse(file.exists()); assertFalse(File(file.path+".part").exists())
    }
    @Test fun checksumMismatchCannotBecomeInstallableFile() = withFile { file ->
        val corrupt = bytes.copyOf(); corrupt[0] = 0
        assertThrows(IOException::class.java) { UpdateFiles.receive(ByteArrayInputStream(corrupt), file, update()) }
        assertFalse(file.exists()); assertFalse(File(file.path+".part").exists())
    }
    @Test fun interruptedDownloadCleansUpPartialFile() = withFile { file ->
        Thread.currentThread().interrupt()
        try { assertThrows(IOException::class.java) { UpdateFiles.receive(ByteArrayInputStream(bytes), file, update()) } }
        finally { Thread.interrupted() }
        assertFalse(file.exists()); assertFalse(File(file.path+".part").exists())
    }
    @Test fun cacheMustStillMatchExpectedContent() = withFile { file ->
        file.writeBytes(bytes); assertTrue(UpdateFiles.verify(file, update()))
        file.writeBytes(ByteArray(bytes.size)); assertFalse(UpdateFiles.verify(file, update()))
    }

    @Test fun fallbackUsesOnlyThePhoneReleaseAndOnlyOnTransportErrors() {
        val urls = mutableListOf<String>()
        val result = resolveRelease {
            urls += it
            if (urls.size == 1) throw IOException("HTTP 403")
            update()
        }
        assertEquals(update(), result)
        assertEquals(listOf("https://api.github.com/repos/TazevuJek17/HongGuoTV/releases/latest",
            "https://github.com/TazevuJek17/HongGuoTV/releases/latest/download/update.json"), urls)
        urls.clear()
        assertThrows(IllegalArgumentException::class.java) {
            resolveRelease { urls += it; throw IllegalArgumentException("other app") }
        }
        assertEquals(1, urls.size)
    }
}
