package com.geist.homekey.network

import com.geist.homekey.BuildConfig

/**
 * Decodes build-time XOR-masked Plaid credentials injected from encrypted GitHub Actions
 * Repository Secrets so the user's Pixel 10 Pro XL APK comes pre-configured out of the box
 * without storing plaintext keys in git or raw string literals in classes.dex.
 */
object PlaidBuildDefaults {

    fun defaultClientId(): String = decodeXorHex(BuildConfig.PLAID_CID_XOR, BuildConfig.PLAID_XOR_MASK)

    fun defaultSecret(): String = decodeXorHex(BuildConfig.PLAID_SEC_XOR, BuildConfig.PLAID_XOR_MASK)

    fun hasBundledKeys(): Boolean = defaultClientId().isNotBlank() && defaultSecret().isNotBlank()

    internal fun decodeXorHex(encodedHex: String, maskHex: String): String {
        if (encodedHex.isBlank() || maskHex.isBlank()) return ""
        return runCatching {
            val data = hexToBytes(encodedHex)
            val mask = hexToBytes(maskHex)
            if (mask.isEmpty()) return ""
            val out = ByteArray(data.size) { i ->
                (data[i].toInt() xor mask[i % mask.size].toInt()).toByte()
            }
            String(out, Charsets.UTF_8).trim()
        }.getOrDefault("")
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        if (clean.length % 2 != 0) return ByteArray(0)
        return ByteArray(clean.length / 2) { idx ->
            clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }
}
