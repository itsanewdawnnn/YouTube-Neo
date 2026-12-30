package com.youtubeneo.googlecommon.service.oauth;

import androidx.annotation.NonNull;
import com.youtubeneo.mediaserviceinterfaces.oauth.Account;
import com.youtubeneo.sharedutils.helpers.Helpers;
import com.youtubeneo.googlecommon.common.models.auth.info.AccountInt;
import com.youtubeneo.googlecommon.common.helpers.YouTubeHelper;

public class YouTubeAccount implements Account {
    private int mId;
    private String mName;
    private String mEmail;
    private String mImageUrl;
    private boolean mIsSelected;
    private String mRefreshToken;
    private boolean mHasChannel;
    private String mPageIdToken;
    private String mChannelName;
    /** Access token from Google Play Services AuthorizationClient (new plug-and-play sign-in). */
    private String mAccessToken;
    /** Absolute expiry time of mAccessToken, in milliseconds since epoch. */
    private long mAccessTokenExpiresAtMs;

    public static YouTubeAccount from(AccountInt accountInt) {
        YouTubeAccount account = new YouTubeAccount();
        
        account.mName = accountInt.getName();
        account.mEmail = accountInt.getEmail();
        // Thumbnail.getUrl() already applies avatarBlockFix; do not wrap it twice.
        account.mImageUrl = YouTubeHelper.findOptimalResThumbnailUrl(accountInt.getThumbnails());
        account.mIsSelected = accountInt.isSelected();
        account.mHasChannel = accountInt.hasChannel();
        account.mPageIdToken = accountInt.getPageIdToken();
        account.mChannelName = accountInt.getChannelName();

        return account;
    }

    public static YouTubeAccount from(String spec) {
        if (spec == null) {
            return null;
        }

        String[] split = Helpers.splitData(spec);

        YouTubeAccount account = new YouTubeAccount();

        account.mId = Helpers.parseInt(split, 0);
        account.mName = Helpers.parseStr(split, 1);
        account.mImageUrl = Helpers.parseStr(split, 2);
        account.mIsSelected = Helpers.parseBoolean(split, 3);
        account.mRefreshToken = Helpers.parseStr(split, 4);
        account.mEmail = Helpers.parseStr(split, 5);
        account.mHasChannel = Helpers.parseBoolean(split, 6, true);
        account.mPageIdToken = Helpers.parseStr(split, 7);
        account.mChannelName = Helpers.parseStr(split, 8);
        account.mAccessToken = Helpers.parseStr(split, 9);
        account.mAccessTokenExpiresAtMs = Helpers.parseLong(split, 10, 0);

        account.mImageUrl = YouTubeHelper.avatarBlockFix(account.mImageUrl);

        if (account.mRefreshToken == null && account.mAccessToken == null) { // the account is broken
            return null;
        }

        return account;
    }

    public static YouTubeAccount fromToken(String token) {
        YouTubeAccount account = new YouTubeAccount();

        account.mRefreshToken = token;
        account.mIsSelected = true;

        return account;
    }

    @NonNull
    @Override
    public String toString() {
        return Helpers.mergeData(mId, mName, mImageUrl, mIsSelected, mRefreshToken, mEmail, mHasChannel, mPageIdToken, mChannelName, mAccessToken, mAccessTokenExpiresAtMs);
    }

    @Override
    public int getId() {
        return mId;
    }

    @Override
    public String getName() {
        return mName;
    }

    @Override
    public String getEmail() {
        return mEmail;
    }

    @Override
    public String getAvatarImageUrl() {
        return mImageUrl;
    }

    @Override
    public boolean isSelected() {
        return mIsSelected;
    }

    @Override
    public boolean isEmpty() {
        return getName() == null && getEmail() == null;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof YouTubeAccount) {
            YouTubeAccount account = (YouTubeAccount) obj;
            String token = account.getRefreshToken();
            String pageId = account.getPageIdToken();
            String name = account.getName();
            String email = account.getEmail();
            String channel = account.getChannelName();
            // Google-authorization sessions have no refresh token; compare their access tokens
            // (and the page id below) so different Google accounts never collapse into one.
            boolean tokenEquals;
            if (getRefreshToken() != null || token != null) {
                tokenEquals = Helpers.equals(token, getRefreshToken());
            } else if (getAccessToken() != null && account.getAccessToken() != null) {
                // Two Google-authorization sessions: tokens identify the Google account (the page
                // id below separates brand channels of the same Google account).
                return Helpers.equals(account.getAccessToken(), getAccessToken())
                        && Helpers.equals(pageId, getPageIdToken());
            } else {
                tokenEquals = true;
            }
            boolean pageIdEquals = Helpers.equals(pageId, getPageIdToken());
            boolean nameEquals = Helpers.equals(name, getName());
            boolean emailEquals = email == null || getEmail() == null || Helpers.equals(email, getEmail());
            boolean channelEquals = channel == null || getChannelName() == null || Helpers.equals(channel, getChannelName());
            return (tokenEquals && pageIdEquals) || (nameEquals && emailEquals && channelEquals);
        }

        return super.equals(obj);
    }

    public String getChannelName() {
        return mChannelName;
    }

    public String getRefreshToken() {
        return mRefreshToken;
    }

    public void setRefreshToken(String token) {
        mRefreshToken = token;
    }

    /** True when this account signs in with a Google Play Services access token. */
    public boolean isGoogleAuthorizationAccount() {
        return mAccessToken != null;
    }

    public String getAccessToken() {
        return mAccessToken;
    }

    public long getAccessTokenExpiresAtMs() {
        return mAccessTokenExpiresAtMs;
    }

    public void setAccessToken(String accessToken, long expiresAtMs) {
        mAccessToken = accessToken;
        mAccessTokenExpiresAtMs = expiresAtMs;
    }

    /** True when the stored access token still has more than the refresh margin left. */
    public boolean hasFreshAccessToken(long nowMs) {
        return mAccessToken != null && mAccessTokenExpiresAtMs - nowMs > ACCESS_TOKEN_REFRESH_MARGIN_MS;
    }

    private static final long ACCESS_TOKEN_REFRESH_MARGIN_MS = 5L * 60L * 1_000L;

    public void setSelected(boolean selected) {
        mIsSelected = selected;
    }

    /**
     * Every YouTube account has a channel<br/>
     * This method could be served as a simple testing<br/>
     * whether the account is belongs to YouTube
     */
    public boolean hasChannel() {
        return mHasChannel;
    }

    /**
     * This token token used along with the access token to support restricted videos
     */
    public String getPageIdToken() {
        return mPageIdToken;
    }

    public void merge(Account account) {
        if (!equals(account)) {
            return;
        }

        YouTubeAccount originAccount = (YouTubeAccount) account;

        if (mRefreshToken == null) {
            mRefreshToken = originAccount.getRefreshToken();
        }
        if (mAccessToken == null) {
            mAccessToken = originAccount.getAccessToken();
            mAccessTokenExpiresAtMs = originAccount.getAccessTokenExpiresAtMs();
        }
        if (mPageIdToken == null) {
            mPageIdToken = originAccount.getPageIdToken();
        }
        if (mEmail == null) {
            mEmail = originAccount.getEmail();
        }
        if (mName == null) {
            mName = originAccount.getName();
        }
        if (mImageUrl == null || mImageUrl.isEmpty()) {
            mImageUrl = originAccount.getAvatarImageUrl();
        }
        if (mChannelName == null) {
            mChannelName = originAccount.getChannelName();
        }
    }
}
