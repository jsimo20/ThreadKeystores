# ThreadKeystores — Session Context

> Single source of truth for cross-session state. Durable project knowledge lives in [CLAUDE.md](CLAUDE.md).

---

## Current state

- Branch: `main`, clean, in sync with `origin/main`.
- "From Attributes" credential creation mode landed with PSKc / Mesh Local Prefix / Active Timestamp as optional advanced fields (April 2026 fix in `AddCredentialViewModel.kt` + `AddCredentialScreen.kt`).
- Menu tab with two sub-pages (Clear Preferred Credentials ADB instructions, App Logs viewer) is in.
- Spectrum-blue theme + adaptive Thread Group logomark icon shipped.
- Discovery screen's "Use for Credential" button removed (mDNS doesn't carry Network Key/PSKc, so the button was misleading).
- "Get ALL Active" button removed from Home.

## Open threads

1. **Verify the "From Attributes" fix on device** — enter the real Amazon Echo values (PSKc `0E2A03536E04D6C6B59ACC85423A0805`, MLP `FD2DC0D7B8DD0CAD`, Active Timestamp `0x0000000069C5C7BC`) and confirm Home Assistant recognizes the credential as belonging to AMZN-Thread-3918.
2. **Preferred-credential probe timing** — confirm the auto-probe in `DetailViewModel` resolves fast enough that the greyed-delete-button state isn't visually noticeable.
3. **Adaptive icon shape coverage** — sideload and confirm rendering across circle / squircle / rounded-square launcher masks.

---

## Session log (most recent first)

### 2026-04 — "From Attributes" PSKc/MLP/Timestamp fix
Made PSKc, Mesh Local Prefix, and Active Timestamp user-configurable in the "From Attributes" mode (under "Advanced (optional)"). Root cause: `buildOperationalDatasetTlv()` was generating random values for these three TLVs, so 3rd-party apps couldn't match the credential to the real border router even when BAID/XPAN/Network Name lined up. Files changed: `AddCredentialViewModel.kt` (state, setters, validation, TLV builder), `AddCredentialScreen.kt` (3 new inputs). Not yet verified on device.

### 2026-04 — Menu tab, theme, icon, UX polish
- Added bottom-nav Menu tab with sub-routes `menu/clear-preferred` and `menu/logs`.
  - **Clear Preferred Credentials**: documents the three ADB commands (`am force-stop` / `pm clear` / `reboot`) with a red warning that `pm clear` wipes all GPS state.
  - **App Logs**: in-process logcat viewer (`logcat -d -v time -t 1000 --pid=<myPid>`, no READ_LOGS needed). Text filter + V/D/I/W/E level chips, horizontal-scroll `LazyColumn`, per-line color coding, auto-scroll, Refresh + Share. Coroutine cancelled on disposal.
- Removed "Get ALL Active" button from Home (`HomeScreen.kt`, `HomeViewModel.getAllActiveCredentials()`).
- Removed "Use for Credential" button from Discovery — mDNS `_meshcop._udp` doesn't expose Network Key or PSKc, so the button was misleading.
- Detail screen: auto-probes preferred status on load; delete button greyed until probe resolves; ⭐ PREFERRED banner + "Remove anyway" speed-bump dialog when preferred.
- Spectrum-inspired theme: `dynamicColor` disabled; `primary=#0057B8`, white `primaryContainer` for white top bars, `#F2F4F7` background, green `#00A651` tertiary for the PREFERRED badge. Dark theme uses navy `#0F1923` base.
- Adaptive icon (`mipmap-anydpi-v26/`): Spectrum-blue background + Thread Group logomark vector (converted from licensed SVG at `C:\Users\James\OneDrive\Pictures\Thread-logomark-dkgrey_aud.svg`). Compiled into APK as vector XML.
