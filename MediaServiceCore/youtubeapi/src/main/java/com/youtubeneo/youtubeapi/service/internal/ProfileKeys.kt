package com.youtubeneo.youtubeapi.service.internal

import com.youtubeneo.googleapi.oauth2.impl.GoogleAccount
import com.youtubeneo.googlecommon.service.oauth.YouTubeAccount
import com.youtubeneo.mediaserviceinterfaces.oauth.Account
import java.security.MessageDigest

object ProfileKeys {
    private const val ANONYMOUS = "anonymous"

    @JvmStatic
    fun legacyKey(account: Account?): String =
        account?.name?.replace(" ", "_") ?: ANONYMOUS

    @JvmStatic
    fun key(account: Account?): String {
        if (account == null) {
            return ANONYMOUS
        }
        val email = account.email?.takeIf { it.isNotBlank() }
        val channel = when (account) {
            is GoogleAccount -> account.channelName
            is YouTubeAccount -> account.channelName
            else -> null
        }?.takeIf { it.isNotBlank() }
        val pageToken = when (account) {
            is GoogleAccount -> account.pageIdToken
            is YouTubeAccount -> account.pageIdToken
            else -> null
        }?.takeIf { it.isNotBlank() }
        val refreshToken = when (account) {
            is GoogleAccount -> account.refreshToken
            is YouTubeAccount -> account.refreshToken
            else -> null
        }?.takeIf { it.isNotBlank() }
        val identity = when {
            pageToken != null -> listOf(email, channel, pageToken)
            refreshToken != null -> listOf(email, channel, refreshToken)
            email != null || channel != null -> listOf(email, channel)
            else -> listOf(account.name, account.id.toString())
        }.joinToString("|") { it.orEmpty() }
        return "p_" + sha256(identity).substring(0, 32)
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
}
