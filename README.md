# ahm sms

An advanced native Android SMS application built with Kotlin and Jetpack Compose.

## Current status

**Early development.** This repository contains the initial Android project structure and a UI prototype with sample conversations. It is not yet a functional SMS client.

Not implemented yet:
- Real SMS/MMS sending and receiving
- Android default SMS app role and required components
- Dual-SIM selection and delivery handling
- Persistent message database
- Contacts integration, notifications, and conversation details
- Backup and restore

## Planned capabilities

- Modern Material 3 interface
- Inbox search and conversation organization
- Persian-first interface with RTL support
- Light, dark, and system themes
- Local message storage using Room
- Settings storage using DataStore
- Background work using WorkManager
- Spam controls, archive, favorites, and user-controlled backup

## Technology

- Kotlin
- Android SDK
- Jetpack Compose
- Material 3
- Gradle Kotlin DSL

## Build

1. Open this repository in Android Studio.
2. Install the Android SDK platform required by the Gradle configuration.
3. Allow Gradle sync to finish.
4. Run the `app` configuration on an Android device or emulator.

A successful build has not yet been verified in this repository.

## Privacy and permissions

The initial prototype requests no SMS or contacts permissions and does not send message data to a server. Real messaging support will be added only with Android's required user-granted role and permissions. Message content and verification codes should remain on-device by default.

## License

This project is licensed under the GNU Affero General Public License v3.0 (AGPL-3.0-only). See [LICENSE](LICENSE).
