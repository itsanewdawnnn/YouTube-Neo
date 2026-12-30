package com.youtubeneo.youtubeapi.service.internal

import android.annotation.SuppressLint
import com.youtubeneo.mediaserviceinterfaces.SignInService.OnAccountChange
import com.youtubeneo.mediaserviceinterfaces.oauth.Account
import com.youtubeneo.sharedutils.misc.WeakHashSet
import com.youtubeneo.sharedutils.prefs.SharedPreferencesBase
import com.youtubeneo.youtubeapi.app.AppService
import com.youtubeneo.youtubeapi.service.YouTubeSignInService

private const val PREF_NAME = "yt_service_prefs"

@SuppressLint("StaticFieldLeak")
internal object MediaServicePrefs: SharedPreferencesBase(AppService.instance().context, PREF_NAME), OnAccountChange {
    private val mListeners = WeakHashSet<ProfileChangeListener>()
    private lateinit var mProfileKey: String
    private var mLegacyProfileKey: String? = null

    interface ProfileChangeListener {
        fun onProfileChanged()
    }

    init {
        val signInService = YouTubeSignInService.instance()
        setProfileName(signInService.selectedAccount)
        signInService.addOnAccountChange(this)
    }

    override fun onAccountChanged(account: Account?) {
        setProfileName(account)
        notifyListeners()
    }

    private fun notifyListeners() {
        mListeners.forEach { it.onProfileChanged() }
    }

    private fun setProfileName(account: Account?) {
        mLegacyProfileKey = ProfileKeys.legacyKey(account)
        mProfileKey = ProfileKeys.key(account)
    }

    fun addListener(listener: ProfileChangeListener) {
        mListeners.add(listener)
    }

    //fun getData(key: String): String? {
    //    return getString(getProfileDataKey(key), null)
    //}
    //
    //fun setData(key: String, data: String?) {
    //    putString(getProfileDataKey(key), data)
    //}

    fun getProfileData(key: String): String? {
        val profileKey = getProfileDataKey(key)
        val data = getData(profileKey)
        if (data != null) {
            return data
        }
        val legacyKey = mLegacyProfileKey ?: return null
        val legacyDataKey = "${legacyKey}_$key"
        if (legacyDataKey == profileKey) {
            return null
        }
        val legacyData = getData(legacyDataKey)
        if (legacyData == null) {
            return null
        }
        setData(profileKey, legacyData)
        removeData(legacyDataKey)
        return legacyData
    }

    fun setProfileData(key: String, data: String?) {
        setData(getProfileDataKey(key), data)
    }

    private fun getProfileDataKey(dataKey: String) = "${mProfileKey}_$dataKey"

    override fun getPrefsDir(): String = PREF_NAME
}