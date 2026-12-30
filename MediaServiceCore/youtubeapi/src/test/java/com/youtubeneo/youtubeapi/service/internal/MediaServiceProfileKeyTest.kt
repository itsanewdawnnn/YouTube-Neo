package com.youtubeneo.youtubeapi.service.internal

import com.youtubeneo.googlecommon.service.oauth.YouTubeAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MediaServiceProfileKeyTest {
    @Test
    fun anonymousAccountKeepsItsKey() {
        assertEquals("anonymous", ProfileKeys.key(null))
        assertEquals("anonymous", ProfileKeys.legacyKey(null))
    }

    @Test
    fun similarDisplayNamesDoNotShareProfileData() {
        val first = YouTubeAccount.from("0%OB%Kanal Satu%OB%%OB%false%OB%tokenA%OB%a@example.com%OB%true%OB%pageA%OB%chanA")
        val second = YouTubeAccount.from("0%OB%Kanal_Satu%OB%%OB%false%OB%tokenB%OB%b@example.com%OB%true%OB%pageB%OB%chanB")

        assertNotEquals(ProfileKeys.key(first), ProfileKeys.key(second))
        assertEquals("Kanal_Satu", ProfileKeys.legacyKey(second))
    }

    @Test
    fun displayNameChangeKeepsStableProfileKey() {
        val before = YouTubeAccount.from("0%OB%Nama Lama%OB%%OB%false%OB%tokenA%OB%a@example.com%OB%true%OB%pageA%OB%chanA")
        val after = YouTubeAccount.from("0%OB%Nama Baru%OB%%OB%false%OB%tokenA%OB%a@example.com%OB%true%OB%pageA%OB%chanA")

        assertEquals(ProfileKeys.key(before), ProfileKeys.key(after))
    }

    @Test
    fun fallbackWithoutStableIdentityStillSeparatesNames() {
        val first = YouTubeAccount.from("0%OB%Nama Satu%OB%%OB%false%OB%tokenA%OB%%OB%false")
        val second = YouTubeAccount.from("0%OB%Nama_Satu%OB%%OB%false%OB%tokenB%OB%%OB%false")

        assertNotEquals(ProfileKeys.key(first), ProfileKeys.key(second))
    }
}
