# ThreadKeystores — Project Context

## What is this app?

Android app (Jetpack Compose, Kotlin) for inspecting and managing Thread Network credentials stored in the Google Play Services (GPS) Thread keystore. Package: `com.example.threadkeystores`.

Thread is an IEEE 802.15.4 mesh networking protocol for IoT devices. The GPS Thread API (`ThreadNetworkClient`) stores credentials keyed by Border Agent ID, and other apps (Home Assistant, Google Home, etc.) can query this keystore to discover and join Thread networks.

---

## The core problem (and fix)

### Symptom
Credentials written to the GPS keystore via the "From Attributes" mode were retrievable by 3rd-party apps, but **no app recognized them as belonging to a valid/active border router**. Home Assistant showed "No border routers found" despite the Amazon Echo Thread border router (AMZN-Thread-3918) being active with connected devices.

### Root cause
The `buildOperationalDatasetTlv()` function in `AddCredentialViewModel.kt` was generating **random values** for three fields that need to match the real border router's dataset:

| Field | TLV Type | What was wrong |
|-------|----------|----------------|
| **PSKc** (Pre-Shared Key for Commissioner) | `0x04` | Random 16 bytes instead of real value |
| **Mesh Local Prefix** | `0x07` | Random fd::/8 instead of real value |
| **Active Timestamp** | `0x0E` | Hardcoded to seconds=1 instead of real value |

Apps match credentials to border routers by comparing the full Active Operational Dataset (or a hash of it). Even though Extended PAN ID and Border Agent ID matched, the mismatched PSKc/MLP/Timestamp caused validation failure.

### Fix applied (April 2026)
Made PSKc, Mesh Local Prefix, and Active Timestamp **optional user-configurable fields** in the "From Attributes" mode. They appear under an "Advanced (optional)" section. If left blank, they still auto-generate (backward compatible). Files changed:
- `AddCredentialViewModel.kt` — new state fields, setters, validation, updated TLV builder
- `AddCredentialScreen.kt` — 3 new input fields in the UI

### Not yet verified on device
The fix needs to be tested by entering the real Amazon border router values and confirming Home Assistant recognizes the credential.

---

## Real Amazon Echo border router (live network, confirmed April 2026)

### mDNS advertisement (`_meshcop._udp`)
Discovered from the Discovery tab on the user's local network:

| TXT key | Value | Notes |
|---------|-------|-------|
| `id` (Border Agent ID) | `DF9AD494BAAEA942D5E8EB0C85B9DF97` | 16 bytes; used as key in GPS keystore |
| `nn` (Network Name) | `AMZN-Thread-3918` | |
| `xp` (Extended PAN ID) | `689913E9D96E7021` | |
| `vn` (Vendor) | `amazon` | |
| `mn` (Model) | `echo` | |
| `tv` (Thread version) | `1.1.1` | **NOT 1.4** — see note below |
| Host/port | `192.168.4.152:49154` | mDNS service: `none.local:49154` |

**Thread 1.1.1 note:** The Echo runs Thread 1.1.1. The credential-sharing API (which lets a 1.4 border router hand off PSKc and the full ODS to GPS) requires Thread 1.4+. This Echo cannot participate in that flow — PSKc must be obtained out-of-band.

### Full credential values (from credential detail screen + border router)

| Field | Value |
|-------|-------|
| Network Name | `AMZN-Thread-3918` |
| Channel | `11` |
| PAN ID | `3918` (hex) |
| Extended PAN ID | `689913E9D96E7021` |
| Network Key | `69C22BD76F332BA193EAC3A2A95E9760` |
| Border Agent ID | `DF9AD494BAAEA942D5E8EB0C85B9DF97` |
| PSKc | `0E2A03536E04D6C6B59ACC85423A0805` |
| Mesh Local Prefix | `FD2DC0D7B8DD0CAD` |
| Active Timestamp | `0x0000000069C5C7BC` (decimal: 1773209532) |

### BAID matching — how GPS associates credentials to a BR
The app passes user-entered BAID **directly** to `ThreadBorderAgent.newBuilder(bytes).build()` — no generation, no derivation. Relevant code path:

```kotlin
// AddCredentialViewModel.addCredential()
val cleanBaId = state.borderAgentId.replace(" ", "").replace(":", "")
val borderAgentIdBytes = cleanBaId.hexToByteArray()

// ThreadRepository.addCredentials()
val borderAgent = ThreadBorderAgent.newBuilder(borderAgentIdBytes).build()
client.addCredentials(borderAgent, credentials).await()
```

For GPS to recognize a stored credential as belonging to the Echo, **all four** of these must match exactly:
1. BAID = `DF9AD494BAAEA942D5E8EB0C85B9DF97`
2. Network Name = `AMZN-Thread-3918`
3. Extended PAN ID = `689913E9D96E7021`
4. Network Key = correct value (not derivable from mDNS)

A mismatch in any of these causes 3rd-party apps (Home Assistant, etc.) to not recognize the credential as belonging to the active border router.

### ODS TLV comparison: this app vs minimal approach (PontoByte article)
The PontoByte SmartThings→HA article uses only 5 TLVs: Channel, PAN ID, Extended PAN ID, Network Key, Active Timestamp. This app builds 10. The 5 extras (Network Name, PSKc, Mesh Local Prefix, Security Policy, Channel Mask) are auto-filled with defaults if not provided.

- Channel encoding is identical in both: 3 bytes big-endian (ChannelPage 0 + uint16 channel)
- GPS's `ThreadNetworkCredentials.fromActiveOperationalDataset()` may be stricter than HA's parser and require the full spec-compliant 10-TLV dataset

### PSKc notes
- PSKc is derived from commissioning passphrase + network name + extended PAN ID via PBKDF2/AES-CMAC-PRF-128 (Thread 1.1+ spec)
- This Echo (Thread 1.1.1) cannot share PSKc via the Thread 1.4 credential API
- App auto-fills **random** PSKc when not provided — produces a valid-looking ODS that cannot be used for commissioning but is otherwise accepted by GPS
- If real PSKc is known, enter it in the "Advanced (optional)" section of the "From Attributes" mode

---

## Thread Active Operational Dataset (ODS) — TLV format

The ODS is encoded as a sequence of TLV entries: `type(1 byte) || length(1 byte) || value(N bytes)`.

All 10 mandatory MeshCoP TLV types used by this app:

| Type | ID | Length | Notes |
|------|----|--------|-------|
| Channel | `0x00` | 3 | ChannelPage(1) + Channel(uint16 BE) |
| PAN ID | `0x01` | 2 | uint16 BE |
| Extended PAN ID | `0x02` | 8 | |
| Network Name | `0x03` | 1-16 | UTF-8 |
| PSKc | `0x04` | 16 | Commissioner auth key |
| Network Key | `0x05` | 16 | The key devices use to join |
| Mesh Local Prefix | `0x07` | 8 | fd::/8 ULA IPv6 prefix |
| Security Policy | `0x0C` | 4 | Thread 1.2+: rotation(uint16 BE) + flags(2) |
| Active Timestamp | `0x0E` | 8 | Seconds(48-bit BE) + Ticks(15-bit) + U(1-bit) |
| Channel Mask | `0x35` | 6 | Page(1) + MaskLen(1) + Mask(4); always `0x07FFF800` |

---

## App architecture

### Key files

| File | Purpose |
|------|---------|
| `ui/add/AddCredentialViewModel.kt` | Core ODS/TLV generation logic, form validation |
| `ui/add/AddCredentialScreen.kt` | Compose UI for credential creation (3 modes: Random, From Attributes, From TLV Hex) |
| `ui/home/HomeScreen.kt` | Main credential list |
| `ui/home/HomeViewModel.kt` | Loads all credentials from GPS |
| `ui/detail/CredentialDetailScreen.kt` | Single credential view with preferred probe + delete |
| `ui/detail/DetailViewModel.kt` | Preferred status check, credential removal |
| `ui/discovery/DiscoveryScreen.kt` | mDNS `_meshcop._udp` border router discovery |
| `ui/menu/MenuScreen.kt` | Menu with sub-pages |
| `ui/menu/ClearPreferredCredentialsScreen.kt` | ADB commands for clearing GPS Thread state |
| `ui/menu/AppLogsScreen.kt` | In-app logcat viewer |
| `ui/theme/Color.kt` / `Theme.kt` | Spectrum-blue branded theme |
| `data/ThreadRepository.kt` | Wraps GPS `ThreadNetworkClient` with suspend functions |
| `data/BorderAgentIdStore.kt` | SharedPreferences map: Extended PAN ID -> Border Agent ID |
| `util/HexUtils.kt` | `ByteArray.toHex()` and `String.hexToByteArray()` |
| `ThreadApp.kt` | Nav graph: Home, Discovery, Add, Detail, Menu + sub-routes |

### Navigation
Bottom nav: **Home** (credential list) | **Discovery** (mDNS scan) | **Menu** (settings/tools)

Home -> FAB -> Add Credential screen
Home -> tap credential -> Detail screen
Menu -> Clear Preferred Credentials (ADB instructions)
Menu -> App Logs (logcat viewer)

### GPS Thread API usage
- `ThreadNetworkClient.addCredentials(borderAgentId, credentials)` — store
- `ThreadNetworkClient.getAllCredentials()` — list all
- `ThreadNetworkClient.getCredentialsByBorderAgent(borderAgentId)` — lookup
- `ThreadNetworkClient.removeCredentials(borderAgentId)` — remove (only works for creds the calling app added)
- `ThreadNetworkClient.getPreferredCredentials(activity)` — requires user consent dialog
- `ThreadNetworkCredentials.fromActiveOperationalDataset(byteArray)` — parse TLV bytes
- `ThreadNetworkCredentials.newRandomizedBuilder()` — generate random credential

### Detail screen behavior
- Auto-probes preferred status on load
- Delete button greyed out until probe completes
- If credential is preferred: shows yellow "PREFERRED" banner + warning dialog explaining GPS removal limitations
- Points user to ADB clear instructions if needed

### Theme
Spectrum-inspired blue (`#0057B8`), dynamic color disabled, light grey background, white cards/app bars.

### App icon
Adaptive icon with Spectrum Blue background + white Thread Group logomark (vector drawable from licensed SVG).

---

## Build setup
- No `gradlew` wrapper in the project root — build from Android Studio (Run button)
- Standard Android Gradle project with `build.gradle.kts` and `settings.gradle.kts`
- GPS Thread dependency: `com.google.android.gms:play-services-threadnetwork`

---

## Things to know for future sessions

1. **The TLV builder is hand-rolled** — `buildOperationalDatasetTlv()` in `AddCredentialViewModel.kt` manually encodes each TLV entry. There's no library for this; it writes raw bytes to a `ByteArrayOutputStream`.

2. **PSKc and Mesh Local Prefix are NOT broadcast over mDNS** — the `_meshcop._udp` TXT records expose Border Agent ID, Network Name, Extended PAN ID, Channel, PAN ID, and Active Timestamp, but never the Network Key, PSKc, or Mesh Local Prefix. The user must obtain these out-of-band (e.g., from the border router's admin interface or companion app).

3. **GPS credential removal is limited** — an app can only remove credentials it added. If another app (Google Home, Alexa) added the credential, `removeCredentials()` silently no-ops. The only nuclear option is `adb shell pm clear com.google.android.gms` (which wipes ALL GPS state).

4. **The "From TLV Hex" mode** is the escape hatch — if someone has a raw ODS hex blob (e.g., from `ot-ctl dataset active -x`), they can paste it directly and skip all field-by-field entry.

5. **Channel Mask vs Channel** — Channel (type `0x00`) is which channel the network is on right now. Channel Mask (type `0x35`) is the set of *permitted* channels, always `0x07FFF800` for Thread 2.4GHz (channels 11-26). This distinction caused an earlier bug where the mask was missing entirely.

6. **Active Timestamp encoding** — 8 bytes total: 48-bit seconds (big-endian) + 15-bit ticks + 1-bit U (authoritative) flag. The ticks and U bit are always 0 in this app's implementation.

7. **Thread 1.4 credential sharing requires a 1.4 border router** — the GPS API's automatic credential-sharing flow (where a BR pushes its ODS to GPS without user intervention) only works with Thread 1.4+ routers. The Amazon Echo runs Thread 1.1.1 and cannot participate. Any credential stored for the Echo's network must be entered manually via "From Attributes" or "From TLV Hex".

8. **BAID must exactly match the `id` TXT record** — the GPS keystore is keyed by Border Agent ID. If you store a credential under the wrong BAID (even one byte off), `getCredentialsByBorderAgent()` with the real BR's ID returns nothing. The Discovery tab shows the real BAID from mDNS so you can copy it directly.

9. **PSKc derivation** — if you know the Thread commissioning passphrase (sometimes printed on the border router or available in a companion app), PSKc can be derived: `PBKDF2(passphrase, extended_pan_id + network_name, iterations=16384, keylen=16)` using AES-CMAC-PRF-128 as the PRF. The app does not implement this derivation — it must be computed externally and pasted into the PSKc field.

10. **Minimal vs full ODS** — some parsers (Home Assistant's Python OpenThread library) accept a 5-TLV dataset. GPS's `fromActiveOperationalDataset()` appears to require all mandatory TLVs per the Thread MeshCoP spec. Always use the full 10-TLV form when writing to GPS.
