# YouTube Neo

YouTube Neo is an independent, mobile-first fork of [SmartTube](https://github.com/yuliskov/SmartTube/), reworked for smartphones, tablets, and foldable devices. It brings a native touch interface, modern playback controls, offline access, and built-in extras to a client that does not require Google Play Services.

## Features

- Mobile-first interface with bottom navigation for Home, Shorts, Subscriptions, and You
- Touch-friendly browsing, search, channel pages, and settings
- Modern player controls, Shorts navigation, mini-player, and gesture controls
- Background audio, picture-in-picture, and casting
- Captions, playback quality, speed, and audio track selection
- SponsorBlock, Return YouTube Dislike, DeArrow, and read-only live chat
- OAuth device-code sign-in
- Offline video saving in Saved videos
- Local and Google Drive backups
- Upload notifications and in-app updates

YouTube Neo focuses on phones, tablets, and foldables. Android TV and set-top boxes are not supported.

Read the [Privacy Policy](PRIVACY.md) for details on data handling.

## Requirements

- Android 7.0 (API 24) or newer

## Build

YouTube Neo builds with JDK 17, Gradle 9.9.4, Android Gradle Plugin 9.5.3, Kotlin 2.5.0, compile SDK 37, and target SDK 36. From the repository root, run `./gradlew :youtubeneo:assembleNeomobileDebug`. Dependency versions and SDK levels are listed in `SharedModules/constants.gradle`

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
