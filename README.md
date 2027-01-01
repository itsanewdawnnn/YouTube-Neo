
# YouTube Neo

YouTube Neo is an independent fork of [SmartTube](https://github.com/yuliskov/SmartTube/), substantially reworked and modernized into a native, mobile-first Android application. It introduces a redesigned touch interface, modern navigation, an enhanced playback experience, and additional integrations, transforming the original project into a distinct YouTube client.

## Features

- Mobile-first interface with bottom navigation for Home, Shorts, Subscriptions, and You.
- Touch-friendly browsing, search, channel pages, and settings.
- Modern video player with playback controls, gesture support, mini-player, and Shorts navigation.
- Background audio playback, picture-in-picture, and casting.
- Support for captions, playback quality, playback speed, and audio track selection.
- Integrations with SponsorBlock, Return YouTube Dislike, and DeArrow, alongside read-only live chat.
- Google account sign-in through Google's OAuth 2.0 device-code flow: the app opens Google's verification page in a browser with the code already filled in, so you only choose a Google Account and approve the request.
- Offline video saving in Saved videos.
- Local and Google Drive backups, with Drive access limited to files created by the app.
- New channel upload notifications and in-app update support.

YouTube Neo is designed for Android mobile devices. Android TV and set-top boxes are not supported.

See the [Privacy Policy](PRIVACY.md) for details about data collection, usage, and storage.

## Requirements

- Android 7.0 (API 24) or later.
- A web browser and an active Google Account for Google account sign-in.
- Google Play services for Google Drive backup.

## Technical Overview

YouTube Neo is a native Android application developed using Java and Kotlin. Google account sign-in uses Google's OAuth 2.0 device-code flow with the credentials that YouTube serves to its TV web client.

Browsing, playback, and account-related features rely on YouTube APIs, including internal web and mobile interfaces used by YouTube clients. These interfaces are not publicly documented by YouTube and may change without notice. Consequently, features that depend on them may become unavailable or stop working until a compatibility update is released.

## Google account sign-in

YouTube Neo signs in with Google's OAuth 2.0 device-code flow and the client credentials that YouTube serves to its TV web client. The app requests access for the `https://www.googleapis.com/auth/youtube` scope, opens Google's verification page in a browser with the code already filled in, and waits for your approval. You only choose a Google Account and approve the request; the page confirms when sign-in is complete. The refresh token is stored on the device and renewed through YouTube's OAuth endpoint.

Sign-in does not need a Google Cloud project, an Android OAuth client, or an OAuth consent screen.

Google Drive backup uses the `https://www.googleapis.com/auth/drive.file` scope through Google Play services `AuthorizationClient`, which limits the app to files it creates in Drive. Drive backup needs an Android OAuth client in a Google Cloud project for the package name (`com.youtubeneo.app`) and the signing certificate SHA-1 of the installed build. When the OAuth consent screen is in testing mode, add the Google Account used for testing as a test user.

## Downloads

Download the latest APK from [GitHub Releases](https://github.com/itsanewdawnnn/youtube-neo/releases).

| Variant | Description |
| --- | --- |
| `universal` | Includes `armeabi-v7a`, `arm64-v8a`, and `x86`. Recommended if you are unsure which variant to download. |
| `arm64-v8a` | For 64-bit ARM devices. |
| `armeabi-v7a` | For 32-bit ARM devices. |
| `x86` | For x86-based Android devices and compatible emulators. |

## Credits

YouTube Neo builds on the work of the [SmartTube project](https://github.com/yuliskov/SmartTube/) by [yuliskov](https://github.com/yuliskov/). The original project provides the foundation for this fork. See [LICENSE](LICENSE) for licensing and attribution details.

YouTube Neo is an independent project and is not affiliated with, endorsed by, or sponsored by Google, YouTube, or the SmartTube project.

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for the full license text.
