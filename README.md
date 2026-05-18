# ThreadKeystores

Android app for inspecting and managing [Thread Network](https://www.threadgroup.org/) credentials stored in the Google Play Services (GPS) Thread keystore.

Thread is an IEEE 802.15.4 mesh networking protocol for IoT devices. The GPS Thread API (`ThreadNetworkClient`) stores credentials keyed by Border Agent ID; other apps — Home Assistant, Google Home, Alexa — query this keystore to discover and join Thread networks. This app gives you a direct view into that keystore: what's in it, where it came from, and whether other apps will accept it as belonging to a real, active border router.

**Package:** `com.example.threadkeystores`
**Stack:** Kotlin · Jetpack Compose · Material 3 · GPS `play-services-threadnetwork`

## Features

- **Home** — list every credential currently in the GPS keystore (name, Extended PAN ID, Border Agent ID, channel, preferred status).
- **Discovery** — passive mDNS scan of `_meshcop._udp` on the local network; surfaces every advertising Thread Border Router with its Border Agent ID, Network Name, Extended PAN ID, and Thread version. One-tap copy of any field into the Add Credential flow.
- **Add Credential** — three input modes:
  - *Random* — `ThreadNetworkCredentials.newRandomizedBuilder()` for testing.
  - *From Attributes* — fill the standard fields by hand. The 10-TLV Active Operational Dataset is built locally. PSKc, Mesh Local Prefix, and Active Timestamp are exposed as optional "Advanced" inputs so a real border router's values can be entered when known.
  - *From TLV Hex* — paste a raw ODS hex blob (e.g. from `ot-ctl dataset active -x`); the app parses and stores it as-is.
- **Detail** — single-credential view: full ODS breakdown, preferred-status probe (with consent dialog), and removal (subject to GPS's "only-the-writing-app-can-remove" rule).
- **Menu** — ADB instructions for clearing GPS Thread state when a stuck credential needs the nuclear option, plus an in-app logcat viewer for field debugging without a USB cable.

## Why this exists

Out of the box, GPS gives you no way to see what credentials are stored, who put them there, or whether the dataset you wrote matches the active border router closely enough for other apps to use. That gap matters when you're integrating an Amazon Echo (Thread 1.1.1, cannot share credentials via the Thread 1.4 API), a Google Nest Hub (writes credentials Google Home will recognize but Home Assistant may not), and a custom OpenThread border router into one Thread network. This app exposes the keystore directly so credential mismatches are visible instead of invisible.

The Thread credential-matching rule in plain terms: GPS keys credentials by Border Agent ID, but third-party apps validate the full Active Operational Dataset (or a hash of it). A credential under the right BAID with random PSKc / Mesh Local Prefix / Active Timestamp will store fine, return from `getAllCredentials()` fine, and silently fail to be recognized by any commissioning app on the network. The "From Attributes" mode lets you enter the real values from the border router so the dataset matches.

See [`CLAUDE.md`](CLAUDE.md) for the full design notes — TLV encoding details, the Amazon Echo network values used during development, GPS API quirks, and known limitations.

## Build

No `gradlew` wrapper in the repo root — open in Android Studio and Run. Standard Android Gradle Project (`build.gradle.kts` / `settings.gradle.kts`). Min SDK targets a modern Android version with GPS support.

```bash
# Or from the command line if you've added your own gradlew:
./gradlew :app:installDebug
```

Requires a device or emulator with Google Play Services (the Thread Network API is GPS-only).

## Status

Active personal project. The "Advanced (optional)" PSKc / Mesh Local Prefix / Active Timestamp fix landed April 2026 but has not yet been verified on-device against a real border router. See `CLAUDE.md` for the open verification step.

## Conventions

- PRs auto-reviewed by [Claude PR Review](.github/workflows/claude-review.yml). See [`SECURITY.md`](SECURITY.md).
- Conventional Commits. Short-lived `feat/*` / `fix/*` branches, squash-merge into `main`.
- Secrets stay out: `local.properties`, signing keystores, and any per-device credential dumps belong nowhere near git history.

---

*Bootstrapped from [`repo-template`](https://github.com/jsimo20/repo-template).*
