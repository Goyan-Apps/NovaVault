# NovaVault Wallet

**A premium, testnet-only Android cryptocurrency wallet demo.** Original brand, original artwork, honest data labels. NovaVault never enables mainnet, never transmits secrets off device, and never shows a number without telling you where it came from.

> **Status:** v1.0.0 — complete, buildable, testable. 110 unit tests passing.
>
> **This is not a real-money wallet.** Verified data comes only from TRON testnets (Nile / Shasta). Testnet coins have no value. Everything labelled `DEMO` is simulated locally in Balance Studio.

---

## Highlights

- Premium dark/light Material 3 design system (deep navy, azure-violet accents, custom typography, gradients, skeletons, animated charts and bottom bar)
- Multi-module Clean Architecture + MVVM: 6 core modules + 8 feature modules
- Wallet profiles with BIP39 mnemonics (12/24 words), BIP44 TRON derivation, Android Keystore encryption
- TRON testnet adapter with live balances, token metadata, transaction history and network-status probe
- Balance Studio: staged simulated portfolios with preview, apply, reset, multiple profiles
- App Icon Studio: 8 original launcher styles switched via activity aliases
- Markets (Discover) with CoinGecko reference data and a clearly-labelled non-executable swap demo
- Full unit test suite (110 tests) incl. canonical BIP39/BIP32 vectors and MockWebServer-backed parsing tests
- GitHub Actions CI producing a debug APK on every push/PR

## Requirements

| Tool | Version |
| --- | --- |
| JDK | 17 (Temurin recommended) |
| Android Gradle Plugin | 8.5.2 |
| Gradle | 8.7 (wrapper included) |
| Android SDK | Platform 34, Build-Tools 34.0.0 |
| Kotlin | 2.0.20 (Compose compiler plugin) |

`minSdk 26` (Android 8.0), `targetSdk 34`, `compileSdk 34`.

## Building

### Android Studio

1. Open the project root (contains `settings.gradle.kts`).
2. Let Gradle sync (SDK path is read from `ANDROID_HOME` or `local.properties`).
3. Run configuration `app` on a device or emulator.

### Command line (no Android Studio required)

```bash
# point the build at your SDK (one time)
echo "sdk.dir=/absolute/path/to/android-sdk" > local.properties

# build the debug APK
./gradlew assembleDebug

# output
# app/build/outputs/apk/debug/app-debug.apk
```

### Running tests

```bash
./gradlew testDebugUnitTest          # all modules
./gradlew :core:security:testDebugUnitTest   # single module
```

Notes:
- Unit tests run on the JVM; Robolectric is used for Room DAO tests and downloads its `android-all` runtime jar from Maven on first use. To keep runs hermetic, set the environment variable `ROBOLECTRIC_CACHE_DIR` to a writable folder (see root `build.gradle.kts`).
- Instrumented tests (`connectedDebugAndroidTest`) are not shipped in v1.0; the roadmap includes on-device UI tests.

### Lint

```bash
./gradlew :app:lintDebug
```

## Continuous Integration

`.github/workflows/android.yml` runs on every push/PR to `main`:

1. Validates the Gradle wrapper
2. Sets up Temurin JDK 17
3. Caches Gradle (`gradle/actions/setup-gradle`)
4. `./gradlew assembleDebug testDebugUnitTest --continue --stacktrace`
5. Uploads `app-debug.apk` on success and all build/test reports on failure

The build is fully reproducible from a clean machine without Android Studio.

## Architecture

```
app                    → navigation shell, bottom bar, launcher aliases, DI bootstrap
core/common            → models, DataResult/AppError, formatting, routes, settings (DataStore)
core/ui                → design system: theme, typography, components, original icon set
core/database          → Room: wallets, accounts, encrypted seed vault, demo profiles, tx cache
core/security          → BIP39 (BouncyCastle), BIP32→TRON derivation, Base58Check, Keystore cipher
core/network           → Retrofit/OkHttp APIs (TronGrid-compatible, CoinGecko), DTOs, error mapping
core/blockchain        → ChainAdapter abstraction + TRON adapter + unavailable-chain placeholders
feature/wallet         → onboarding, create/import (word quiz), wallet management, backup education
feature/home           → dashboard: verified balances, demo portfolio, chart, quick actions
feature/assets         → asset list/search, detail, receive (QR), send (safely disabled)
feature/markets        → Discover (CoinGecko) + Swap (UI demonstration only)
feature/activity       → verified on-chain activity with filters
feature/settings       → appearance, language, network endpoint config, security info, about
feature/balance-studio → simulated portfolio editor with preview/apply/reset
feature/icon-studio    → launcher icon variants via activity-alias switching
```

Dependency direction is strictly downward: features → core modules; the `app` module wires navigation. Navigation routes live in `core:common` so modules never import each other's internals.

### Data honesty model

Every displayed number carries a `DataSource`:

| Source | Meaning | UI treatment |
| --- | --- | --- |
| `VERIFIED` | Live from the configured testnet endpoint | mint badge "Verified" |
| `SIMULATED` | Created in Balance Studio, local only | amber badge "Demo" |
| `UNAVAILABLE` | Network/provider failed; nothing is fabricated | grey badge + retry |

Simulated data lives in separate Room tables and separate state fields — it can never be merged into verified balances, transactions or charts.

## Security posture

- **Testnet only.** Known mainnet hosts (`api.trongrid.io`) are rejected by `EndpointPolicy`; custom endpoints must be https and non-mainnet.
- **Keys never leave the device.** Recovery phrases are encrypted with AES-256-GCM; the key is generated inside the Android Keystore and never exported. Cloud backup is disabled (`allowBackup=false`).
- **No secrets in logs.** Debug HTTP logging is method+URL only (BASIC level) and only in debug builds. Seed material is never logged anywhere.
- **Cryptography is standard, not hand-rolled.** BIP39/BIP32 use BouncyCastle primitives (HMAC-SHA512, PBKDF2, secp256k1) and platform `SecureRandom`; correctness is enforced by canonical test vectors in the test suite.
- **Send is disabled in v1.0** on purpose: no mainnet, and testnet signing/broadcast ships only after a dedicated security review (see roadmap).
- **Clipboard confirmation** before copying a recovery phrase.

## Feature matrix

### Implemented

- Create wallet (12 or 24 words) with backup education and verification quiz
- Import testnet recovery phrase with checksum validation and explicit "this is not a real wallet" acknowledgement
- Multiple wallet profiles, rename, delete, account derivation (`m/44'/195'/account'/0/index`)
- Backup education screen with press-and-hold reveal and backed-up flag
- TRON Nile/Shasta: live TRX balance, TRC-20 balances, token metadata, confirmed transaction history (native + TRC-20), network probe with latency and block height
- Configurable endpoint (presets + custom https testnet host), live status probe in Settings
- Home dashboard: verified balance card, USD reference value (clearly labelled), hide/show balances, reference price chart, asset list, recent activity, network pill
- Assets: searchable list across verified + demo, asset detail with per-asset history
- Receive: QR (ZXing), copy with confirmation, testnet warning
- Discover: CoinGecko markets with sparklines, search, cached-at labelling, honest 429 handling
- Swap: demonstration UI with reference-rate quotes, explicitly non-executable
- Activity: filterable verified transaction list, empty/error states
- Balance Studio: multiple demo profiles, fictional asset catalog, staged editing, preview total, apply/reset/discard
- App Icon Studio: 8 original icon styles (incl. a clearly-labelled inspired-style shield), preview, apply, restore default
- Settings: theme (system/light/dark), language (system/English), hide balances, network config, security info, about with licenses
- Design system: dark/light themes, skeletons, shimmer, animated balance transitions, animated bottom bar with haptics, custom Canvas charts, empty/error states

### Not implemented (with reasons)

- **Mainnet support / transactions** — intentionally out of scope for v1.0.
- **Sending funds (signing + broadcast)** — planned for v1.1 behind a security review; the Send screen documents the plan instead of faking it.
- **Token swaps execution** — UI demonstration only.
- **Ethereum / BNB Chain / Polygon / Solana adapters** — the `ChainAdapter` abstraction and `UnavailableChainAdapter` placeholders are in place; each chain needs an address codec, RPC layer and its own review.
- **Custom user-image launcher icons** — Android switches icons via pre-declared activity aliases; arbitrary runtime bitmaps are not supported by the platform. Color/style variants are the supported customisation.
- **Biometric unlock** — planned; Keystore cipher already leaves room for auth-bound keys.
- **More languages** — strings are centralized per module; System/English shipped in v1.0.
- **Fiat on-ramp, price alerts, address book, Watch-only wallets, hardware wallets** — future work.

## Project layout notes

- UI strings live in each feature module's `res/values/strings.xml`; shared design-system strings live in `core:ui`.
- The official BIP39 English wordlist (`src/main/res/raw/bip39_english.txt` in `core:security`) is checksum-verified by tests against canonical vectors.
- Ground-truth crypto vectors were produced by an independent Python implementation (`pycryptodome` + `ecdsa`) and cross-checked against the canonical BIP32 test vector 1.

## License

MIT — see [LICENSE](LICENSE).

## Disclaimer

NovaVault is an educational testnet application. Testnet coins have no value. Nothing here is financial advice. All artwork is original; NovaVault is not affiliated with any other wallet application.
