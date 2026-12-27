# ahm sms: Product and Engineering Guide

**Status:** active early-stage development. Planned features are not production-ready until implemented and verified on supported devices.

## Product principles
- Local-first: message bodies, phone numbers, and verification codes stay on-device by default.
- Explicit consent: request Android's default-SMS role and runtime permissions only when a user invokes the feature.
- Honest security: local heuristics are not a malware verdict or reputation lookup. Never label an unverified URL as guaranteed safe.
- Premium accessibility: TalkBack labels, readable touch targets, RTL/LTR support, reduced-motion support.

## Smart equation assistance
`SmartMathEngine` is an isolated arithmetic parser. It supports decimal arithmetic, parentheses, unary signs, exponentiation, multiplication, division, addition and subtraction. It uses no eval, scripting, network calls, or arbitrary code execution. Suggestions must be optional and must never silently alter or send a user's message.

## SMS link inspection
`SmsLinkSafetyAnalyzer` extracts HTTP(S) and www links and applies local heuristics: scheme, IP-literal hosts, internationalized/Punycode hostnames, user-info in URLs, unusual length, and deep subdomain nesting.
- SUSPICIOUS: a concrete local red flag was found.
- UNKNOWN: local evidence is insufficient. A clean-looking URL is not certified safe.
- A future reputation integration must disclose URL sharing, minimize data, and return UNKNOWN on provider outages.
- Never automatically open links. Show the host and reasons, then let the user decide.

## Notifications
Android 8+ requires a notification channel. Android 13+ requires notification permission. Respect notification settings and lock-screen privacy. Add a privacy mode that hides message previews before release.

## Android SMS constraints
SMS/MMS access is controlled by Android roles, permissions, carrier services, device OEM behavior, and Google Play policy. Default-SMS role qualification includes required intents and provider maintenance. MMS requires a separate WAP push/carrier-aware implementation and real-device testing.

## Verification
Run `./gradlew test` and `./gradlew assembleDebug` in CI. Add parser and URL tests, notification permission tests, and device tests for multi-SIM, incoming/outgoing SMS, reboot, and backup import before claiming release readiness.
