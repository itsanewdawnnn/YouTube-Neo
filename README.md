# YouTube Neo

YouTube Neo is an independent, mobile-first fork of [SmartTube](https://github.com/yuliskov/SmartTube/), reworked for smartphones, tablets, and foldable devices. It brings a native touch interface, modern playback controls, offline access, and built-in extras to a focused YouTube client.

## Features

- Mobile-first interface with bottom navigation for Home, Shorts, Subscriptions, and You
- Touch-friendly browsing, search, channel pages, and settings
- Modern player controls, Shorts navigation, mini-player, and gesture controls
- Background audio, picture-in-picture, and casting
- Captions, playback quality, speed, and audio track selection
- SponsorBlock, Return YouTube Dislike, DeArrow, and read-only live chat
- Google account sign-in through Google Play Services `AuthorizationClient`, with Google's own account picker and consent screen
- Offline video saving in Saved videos
- Local backups and Google Drive backups (Google Drive access is limited to files the app creates)
- Upload notifications and in-app updates

YouTube Neo focuses on phones, tablets, and foldables. Android TV and set-top boxes are not supported.

Read the [Privacy Policy](PRIVACY.md) for details on data handling.

## Requirements

- Android 7.0 (API 24) or newer
- Google Play Services for Google account sign-in.

## How it works

YouTube Neo is a native Android application developed using Java and Kotlin. Google account sign-in is handled through Google Play Services authorization.

Playback, browsing, and account-related features integrate with YouTube APIs, including internal web and mobile interfaces used by YouTube clients. These internal interfaces are not publicly documented by YouTube and may change without notice. As a result, some features may become temporarily unavailable or stop working until a compatibility update is released.

## Downloads

Download the latest APK from [GitHub Releases](https://github.com/itsanewdawnnn/youtube-neo/releases).

| Variant | Description |
| --- | --- |
| `universal` | Contains `armeabi-v7a`, `arm64-v8a`, and `x86`. Use this if you are unsure which variant fits your device. |
| `arm64-v8a` | For 64-bit ARM devices. |
| `armeabi-v7a` | For older 32-bit ARM devices. |
| `x86` | For Intel and compatible emulators or tablets. |

## Credits

YouTube Neo is built on the work of the [SmartTube project](https://github.com/yuliskov/SmartTube/) by yuliskov. See the `LICENSE` file for licensing and attribution details.

YouTube Neo is an independent project. It is not affiliated with, endorsed by, or sponsored by Google, YouTube, or the SmartTube project.

## License

This project is licensed under the MIT License. See the `LICENSE` file for the full license text.
