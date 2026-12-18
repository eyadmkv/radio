package com.eyadmkv.mawja.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {

    @Test
    fun `a tag with a v is the same version as without one`() {
        assertFalse(Update.isNewer("v0.4.0", "0.4.0"))
        assertTrue(Update.isNewer("v0.4.1", "0.4.0"))
    }

    @Test
    fun `a lower latest is never offered, which is the 0_1_0 regression`() {
        // releases/latest currently resolves to 0.1.0 while the app is 0.4.0.
        assertFalse(Update.isNewer("0.1.0", "0.4.0"))
        assertFalse(Update.shouldPrompt("0.4.0", "0.1.0", lastPromptedOn = null, today = "2026-12-18"))
    }

    @Test
    fun `a newer latest is offered once a day and no more`() {
        assertTrue(Update.shouldPrompt("0.4.0", "0.5.0", lastPromptedOn = null, today = "2026-12-18"))
        assertFalse(Update.shouldPrompt("0.4.0", "0.5.0", lastPromptedOn = "2026-12-18", today = "2026-12-18"))
        assertTrue(Update.shouldPrompt("0.4.0", "0.5.0", lastPromptedOn = "2026-12-17", today = "2026-12-18"))
    }

    @Test
    fun `nonsense versions fail open rather than prompting`() {
        assertFalse(Update.isNewer(null, "0.4.0"))
        assertFalse(Update.isNewer("", "0.4.0"))
        assertFalse(Update.isNewer("nightly", "0.4.0"))
        assertFalse(Update.isNewer("0.5.0", "not a version"))
    }

    @Test
    fun `only an apk asset counts`() {
        assertTrue(Update.isInstallableAsset("mawja-0.4.0-signed.apk"))
        assertTrue(Update.isInstallableAsset("MAWJA.APK"))
        assertFalse(Update.isInstallableAsset("mapping.txt"))
        assertFalse(Update.isInstallableAsset(null))
    }

    @Test
    fun `a shorter version is compared as if padded with zeros`() {
        assertTrue(Update.isNewer("0.5", "0.4.9"))
        assertFalse(Update.isNewer("0.4", "0.4.0"))
    }

    @Test
    fun `the apk this app publishes wins over any other apk in the release`() {
        val picked = Update.apkToInstall(
            listOf(
                Update.Asset("some-other-tool.apk", 9_000_000, "https://example/other"),
                Update.Asset("mawja-1.0.7.apk", 7_228_185, "https://example/mawja"),
            ),
        )

        assertEquals("mawja-1.0.7.apk", picked?.name)
    }

    @Test
    fun `without one of ours the largest apk is the fallback, not the first`() {
        val picked = Update.apkToInstall(
            listOf(
                Update.Asset("small.apk", 10, "https://example/small"),
                Update.Asset("big.apk", 20, "https://example/big"),
                Update.Asset("mapping.txt", 99, "https://example/mapping"),
            ),
        )

        assertEquals("big.apk", picked?.name)
    }

    @Test
    fun `a release with nothing installable offers nothing`() {
        assertNull(Update.apkToInstall(emptyList()))
        assertNull(Update.apkToInstall(listOf(Update.Asset("mapping.txt", 1, "https://example/mapping"))))
        // Named like ours but not an APK at all: the suffix rule still has to hold.
        assertNull(Update.apkToInstall(listOf(Update.Asset("mawja-1.0.7.apk.sha256", 1, "https://example/sum"))))
    }

    @Test
    fun `a file of the wrong size is not the release's file`() {
        val asset = Update.Asset("mawja-1.0.8.apk", 7_211_801, "https://example/mawja", DIGEST)

        // The 1_0_8 failure: the installer opened on a file whose bytes were not the published ones.
        assertFalse(Update.isIntact(asset, actualSize = 7_211_801 - 1, actualSha256 = HEX))
        assertFalse(Update.isIntact(asset, actualSize = 0, actualSha256 = HEX))
        assertTrue(Update.isIntact(asset, actualSize = 7_211_801, actualSha256 = HEX))
    }

    @Test
    fun `the right size with the wrong bytes is refused, which size alone cannot catch`() {
        val asset = Update.Asset("mawja-1.0.8.apk", 7_211_801, "https://example/mawja", DIGEST)

        assertFalse(Update.isIntact(asset, actualSize = 7_211_801, actualSha256 = "0".repeat(64)))
        assertFalse(Update.isIntact(asset, actualSize = 7_211_801, actualSha256 = null))
    }

    @Test
    fun `a digest is compared whatever case it arrives in`() {
        val asset = Update.Asset("mawja-1.0.8.apk", 10, "https://example/mawja", DIGEST)

        assertTrue(Update.isIntact(asset, actualSize = 10, actualSha256 = HEX.uppercase()))
    }

    @Test
    fun `without a digest from the api the size still has to match`() {
        val asset = Update.Asset("mawja-1.0.7.apk", 10, "https://example/mawja")

        assertTrue(Update.isIntact(asset, actualSize = 10, actualSha256 = null))
        assertFalse(Update.isIntact(asset, actualSize = 9, actualSha256 = null))
    }

    @Test
    fun `nothing to compare against is never intact`() {
        assertFalse(Update.isIntact(null, actualSize = 10, actualSha256 = HEX))
        assertFalse(Update.isIntact(Update.Asset("mawja.apk", 0, "https://example/mawja"), 0, null))
    }

    @Test
    fun `only a sha256 digest is a check this app can make`() {
        assertEquals(HEX, Update.sha256Of(DIGEST))
        assertNull(Update.sha256Of(null))
        assertNull(Update.sha256Of(""))
        assertNull(Update.sha256Of(HEX))
        assertNull(Update.sha256Of("sha512:$HEX"))
        assertNull(Update.sha256Of("sha256:not-hex-at-all"))
        assertNull(Update.sha256Of("sha256:" + "a".repeat(63)))
    }

    private companion object {
        const val HEX = "e52d52cce6cdf431ce35e8e2706b14480374091e2a32dae45a5503f2801977c0"
        const val DIGEST = "sha256:$HEX"
    }
}
