package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.update.AllowedHostValidator
import com.thepoo7an.unimate.data.update.AppUpdateRepository
import com.thepoo7an.unimate.data.update.GitHubReleaseAssetDto
import com.thepoo7an.unimate.data.update.Sha256ChecksumParser
import com.thepoo7an.unimate.data.update.UpdateVersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    @Test
    fun versionComparatorHandlesTagsAndSemverProperly() {
        assertTrue(UpdateVersionComparator.isNewer("v1.3.0", "1.2.0"))
        assertTrue(UpdateVersionComparator.isNewer("1.2.1", "1.2.0"))
        assertTrue(UpdateVersionComparator.isNewer("2.0.0", "1.9.9"))
        assertFalse(UpdateVersionComparator.isNewer("v1.2.0", "1.2.0"))
        assertFalse(UpdateVersionComparator.isNewer("1.1.9", "1.2.0"))
        assertFalse(UpdateVersionComparator.isNewer("1.2.0-beta.1", "1.2.0"))
    }

    @Test
    fun checksumParserMatchesExactAssetFilename() {
        val hashA = "a".repeat(64)
        val hashB = "0123456789abcdef".repeat(4)
        val sums = """
            $hashA  UniMate-v1.3.0-universal.apk
            $hashB *UniMate-v1.3.0-arm64-v8a.apk
        """.trimIndent()

        assertEquals(hashA, Sha256ChecksumParser.findExpectedHash(sums, "UniMate-v1.3.0-universal.apk"))
        assertEquals(hashB, Sha256ChecksumParser.findExpectedHash(sums, "UniMate-v1.3.0-arm64-v8a.apk"))
        assertNull(Sha256ChecksumParser.findExpectedHash(sums, "missing.apk"))
    }

    @Test
    fun hostValidatorBlocksHttpAndUntrustedHosts() {
        assertTrue(AllowedHostValidator.isAllowedHttpsUrl("https://api.github.com/repos/thepoo7an/Unimate/releases/latest"))
        assertTrue(AllowedHostValidator.isAllowedHttpsUrl("https://raw.githubusercontent.com/thepoo7an/Unimate/main/remote_config.json"))
        assertTrue(AllowedHostValidator.isAllowedHttpsUrl("https://objects.githubusercontent.com/github-production-release-asset/test.apk"))
        assertFalse(AllowedHostValidator.isAllowedHttpsUrl("http://api.github.com/repos/thepoo7an/Unimate/releases/latest"))
        assertFalse(AllowedHostValidator.isAllowedHttpsUrl("https://evil.example.com/unimate.apk"))
        assertFalse(AllowedHostValidator.isAllowedHttpsUrl("https://github.com.evil.example/unimate.apk"))
    }

    @Test
    fun selectBestApkAssetMatchesDeviceAbiAndFallsBackSafely() {
        val debugApk = GitHubReleaseAssetDto(name = "UniMate-v1.3.0-arm64-v8a-debug.apk")
        val arm64 = GitHubReleaseAssetDto(name = "UniMate-v1.3.0-arm64-v8a.apk")
        val armv7 = GitHubReleaseAssetDto(name = "UniMate-v1.3.0-armeabi-v7a.apk")
        val x8664 = GitHubReleaseAssetDto(name = "UniMate-v1.3.0-x86_64.apk")
        val x86 = GitHubReleaseAssetDto(name = "UniMate-v1.3.0-x86.apk")
        val universal = GitHubReleaseAssetDto(name = "UniMate-v1.3.0-universal.apk")
        val allAssets = listOf(debugApk, x8664, armv7, universal, arm64, x86)

        assertEquals(arm64, AppUpdateRepository.selectBestApkAsset(allAssets, listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals(armv7, AppUpdateRepository.selectBestApkAsset(allAssets, listOf("armeabi-v7a")))
        assertEquals(x8664, AppUpdateRepository.selectBestApkAsset(allAssets, listOf("x86_64", "x86")))
        assertEquals(x86, AppUpdateRepository.selectBestApkAsset(allAssets, listOf("x86")))
        // Verify x86 never falsely matches x86_64 when only x86_64 + universal exist.
        assertEquals(universal, AppUpdateRepository.selectBestApkAsset(listOf(x8664, universal), listOf("x86")))
        // Unknown ABI falls back to universal.
        assertEquals(universal, AppUpdateRepository.selectBestApkAsset(allAssets, listOf("riscv64")))
        // Mismatched ABI with no universal or untagged APK returns null rather than wrong binary.
        assertNull(AppUpdateRepository.selectBestApkAsset(listOf(arm64), listOf("armeabi-v7a")))
        // Legacy single untagged release APK remains supported.
        val legacy = GitHubReleaseAssetDto(name = "UniMate-v1.3.0.apk")
        assertEquals(legacy, AppUpdateRepository.selectBestApkAsset(listOf(legacy), listOf("arm64-v8a")))
    }
}
