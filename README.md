# ahm sms

An advanced native Android SMS application built with Kotlin and Jetpack Compose.

## Product direction

ahm sms aims to be a polished, privacy-first Android messaging client. The goal is broad SMS/MMS feature coverage while respecting Android platform rules, carrier capabilities, and user consent.

## Message history and migration

The project includes a streaming parser for XML backups produced by the popular **SMS Backup & Restore** app and a system-provider importer.

- Import is designed to preserve sender, body, timestamp, message type, read/seen state, and service-center metadata.
- Duplicate detection uses sender + timestamp + body + type.
- The parser reports skipped records and does not upload message content.
- Writing to Android's system SMS database is restricted by Android. The app must hold the default-SMS role before importing records into the system provider.
- The system SMS provider is shared by SMS apps, so messages already present on the device may be visible after the app obtains the required role and read permission.

The parser/importer are foundational components. A polished import wizard, archive preview, progress UI, rollback strategy, and device-level validation are still required before this is a complete migration experience.

## Planned capability areas

- SMS and MMS conversations, delivery state, resend, drafts, attachments, and group messaging where supported by the device/carrier.
- Dual-SIM selection and subscription-aware sending.
- Conversation history, search, archive, pin, mute, favorites, spam/block controls, and trash/recovery where platform APIs permit.
- Contacts, caller identity, notification channels, quick replies, and conversation shortcuts.
- Backup, restore, export, and migration from compatible XML archives.
- OTP detection and message categorization performed locally.
- Accessibility, large text, dynamic color, Persian RTL, localization, and light/dark/system themes.
- Privacy controls, app lock, optional encrypted backups, and transparent permission explanations.

## Technology

- Kotlin, Android SDK, Jetpack Compose, Material 3
- Gradle Kotlin DSL
- Planned persistence: Room; settings: DataStore; background work: WorkManager

## Build

1. Open this repository in Android Studio.
2. Install the Android SDK platform required by the Gradle configuration.
3. Allow Gradle sync to finish.
4. Run the `app` configuration on an Android device or emulator.

A successful build and device test have not yet been verified. Treat this repository as active early development, not as a production-ready SMS client.

## Platform and privacy

Android requires an app to qualify for and obtain the user's default-SMS role for core SMS database and messaging operations. Permissions and role prompts must be requested transparently and only when the related feature is used. Carrier and device support varies, especially for MMS and multi-SIM behavior.

Message bodies, phone numbers, attachments, and verification codes should remain on-device by default. No message content is sent to a server by the import components.

## License

GNU Affero General Public License v3.0 only. See [LICENSE](LICENSE).
