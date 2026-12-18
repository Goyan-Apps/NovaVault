# NovaVault Wallet

**A premium Android cryptocurrency wallet demo — now with read-only TRON Mainnet support.** Original brand, original artwork, honest data labels. NovaVault can VIEW live mainnet data but can never move real assets, never transmits secrets off device, and never shows a number without telling you where it came from.

> **Status:** v2.3.0 — complete, buildable, testable. Unit tests passing (0 failures) across 13 modules including Robolectric-backed Compose UI tests, plus LIVE connectivity tests for every connected network (run with `LIVE_NET=1`; skipped offline).
>
> **This is not a real-money wallet.** Balances and history from TRON Mainnet are shown strictly READ-ONLY. Testnet coins have no value. Everything labelled `DEMO` is simulated locally in Balance Studio.

---

## What's new in 2.3 (Multi-chain read-only connectivity - Phase 1)

NovaVault now talks to five real mainnet networks through a modular adapter layer, strictly read-only. The dashboard, Balance Studio, themes and navigation from 2.2 are unchanged.

1. **Connected networks (each verified live before shipping).** TRON Mainnet (TronGrid REST), Ethereum (publicnode primary, cloudflare-eth fallback), BNB Smart Chain (publicnode primary, binance dataseed fallback), Bitcoin (Blockstream Esplora) and Solana (public JSON-RPC). Every adapter reports its chain identity: EVM endpoints must answer `eth_chainId` with the expected `0x1` / `0x38`, Solana must answer `getVersion`, or the network is marked unreachable.
2. **Modular architecture.** One `ChainAdapter` interface + `ChainRegistry`; each chain has its own adapter (EVM JSON-RPC shared client, Esplora, Solana RPC) and one DI entry in `ChainModule`. Adding a network touches no feature module. Remaining roadmap chains are listed honestly as "Planned · Phase 2/3" in network settings - never as supported.
3. **Watch-only model.** TRON keeps the wallet's own derived address. Every other connected chain watches a PUBLIC address the user enters in Settings > Networks (validated per chain: EIP-55 checksum, base58check P2PKH/P2SH, BIP-173 bech32/bech32m, 32-byte base58 for Solana). No seed phrases or private keys are ever requested, generated or stored for these chains; nothing can sign or broadcast.
4. **Dashboard integration.** The Home headline, token rows and activity feed render the ACTIVE chain's live data; verified values carry the green dot, Balance Studio values keep the orange dot, and the two stay separate. The network pill and status probe follow the active chain. Missing data is shown honestly: price-less rows show "Price N/A", EVM transaction history (needs an indexer) and Solana token names (not carried by RPC) are reported as unavailable, not invented.
5. **Curated real token contracts.** EVM adapters probe a small list of REAL mainnet contracts (USDT/USDC/WETH on Ethereum; Binance-Peg USDT/USDC, WBNB, CAKE on BSC) and fetch symbol/decimals/name live from the chain. This is not a full holdings inventory - a public node cannot enumerate ERC-20 holdings - and it is documented as such.
6. **Reliability.** Timeouts, HTTP errors, 429 rate limits and JSON-RPC error objects map to typed errors; the EVM client falls back to a secondary endpoint once per call. Prices come from the same CoinGecko provider as before (native coins via the top-markets feed, token contracts via the contract endpoint with a 5-minute cache).

### Network roadmap status

| Phase | Networks | Status |
| --- | --- | --- |
| 1 | TRON, Ethereum, BNB Smart Chain, Bitcoin, Solana | Connected (live-verified, read-only) |
| 2 | Polygon, Arbitrum One, Optimism, Base, Avalanche C-Chain, TON | Planned - no adapter, shown as planned in UI |
| 3 | XRP Ledger, Cardano, Sui, Aptos, Dogecoin, Litecoin, Bitcoin Cash | Planned - no adapter, shown as planned in UI |

## What's new in 2.2 (Home dashboard + Balance Studio integration)

The Home dashboard is now the single view over your money: verified network data and your manually configured Balance Studio portfolio are combined into one headline figure and one token list.

1. **Combined portfolio balance.** The big figure at the top equals the verified reference value plus the value of the assets you configured in Balance Studio. Nothing is added automatically: an empty Balance Studio contributes nothing, quantities come only from your own entries, and no example values exist anywhere in the code.
2. **Orange simulated-values marker.** Whenever the combined total includes Balance Studio value, a small (9dp) orange dot sits beside the amount - in light and dark themes. Screen readers announce it, the breakdown line under the figure spells out the simulated portion ("Includes $X.XX simulated (Balance Studio)"), and the Assets screen explains all indicators in plain words. No large DEMO badges hang beside the balance any more.
3. **One unified token list.** Balance Studio assets now appear inside the main Tokens section (the separate large simulated-portfolio card is gone). Every row shows logo, name, quantity on the left and the estimated value plus a small status dot on the right: green = verified on-chain data, orange = simulated Balance Studio value, red = value unavailable right now (a missing price is never invented). A legend under the list repeats this in text, and the compact "Manage simulated portfolio" row is the way into Balance Studio.
4. **Per-asset visibility and ordering.** Each Balance Studio asset has an independent visibility toggle (eye icon) and up/down ordering controls in Balance Studio. Toggling or reordering one asset never touches another; hidden assets leave both the Home list and the total, and everything persists across restarts through the Room v3 migration (existing demo data survives).
5. **Home sync fixes.** Home observes the same Balance Studio repository the studio edits - no second portfolio database. Saving in Balance Studio updates the Home figure immediately; removed assets disappear from the list and the total; unavailable prices render as "Price N/A" instead of a made-up number.
6. **Five-item bottom navigation.** Home, Discover, Swap, Activity and Settings are now top-level tabs inside one rounded container, each with icon and label, an animated selected indicator and correct gesture/three-button navigation insets.
7. **Action tiles.** Send / Receive / Swap / Buy like the reference design - Swap keeps its bright blue style, and Buy opens an honest "not available" dialog instead of pretending to work.
8. **App name option.** Settings > App name lets you rename the in-app branding to anything; saving an empty value restores NovaVault. (The Android launcher label stays NovaVault - Android cannot rename an installed app at runtime.)
9. **Trust Shield icon option.** App Icon Studio gained a new launcher variant built from the emblem supplied by the app owner: solid indigo left half, green-to-blue gradient right half, white background, full adaptive + monochrome support.
10. **Tests.** New pure-logic tests cover the combined portfolio arithmetic (verified + simulated, hidden-asset exclusion, unpriced entries, manual ordering) and Room persistence of visibility/order; the bottom navigation tests cover all five destinations.

## What's new in 2.1 (Trust-style UI)

The complete user interface was redesigned around the classic multi-chain wallet look:

1. **Light-first palette.** White background, soft gray surfaces, vivid blue accent (`#3B49FF`), green/red for positive/negative changes. The dark theme keeps its navy surfaces with the same blue accent.
2. **Floating pill bottom navigation.** A rounded pill holds three icon destinations (Home, Markets, Swap) with a circular search button on the right, exactly like the reference design; the bar is shown only on the three top screens and handles the navigation-bar inset once.
3. **Home screen.** Wallet-selector pill (opens the wallet manager), history and QR circle buttons, large balance hero with the USD reference value and a persistent network status pill, Send / Receive / Swap / Assets action tiles, and Trust-style token rows. VERIFIED / SIMULATED badges are kept on every number.
4. **Markets.** Centered title, quick-access cards (Swap, Balance Studio), "Top traded (24h)" horizontal cards, All/Gainers/Losers filters and sparkline rows.
5. **Settings.** Flat icon rows with grouped dividers and a Balance Studio promo card. A new **Preferences** screen holds Theme / Language / Hide balances as title+subtitle rows with dialogs (all persisted through the same settings repository); Node Settings opens the network screen.
6. **Wallet manager.** Gray wallet cards with a shield avatar, a blue dot for wallets that are not backed up, an Active chip, and a three-dot menu (add account / rename / delete). Bottom pills: Add wallet and backup guide.
7. **Everything else.** Pill-shaped primary/secondary buttons, borderless gray cards, centered screen headers with back arrows for Activity, Assets, Asset detail, Receive and Send. Existing features (Balance Studio, Icon Studio, network settings, security info) are unchanged and still reachable from Settings.

---

## What's new in 2.0

1. **TRON Mainnet — READ ONLY.** A third network preset alongside Nile and Shasta. Real TRX balances, verified TRC-20 balances, token metadata and transaction history from `api.trongrid.io`. Transfers, signing and broadcasting are impossible: the UI never offers them on mainnet, and a network-layer guard (`MainnetGuardInterceptor`) blocks every write-capable endpoint before a request leaves the device.
2. **Real token catalog in Balance Studio.** The fictional NUSD/TST/GLD/DVPN/NOVA picker is gone. The picker now lists real TRON Mainnet tokens (TRX, USDT, USDD, JST, SUN, BTT, WIN, USDC, TUSD, USD1, USDJ and 37 more verified entries) with logos, contract addresses, decimals, holder counts and Verified/Unverified identity pills — plus a dedicated Stablecoins category, search and pagination.
3. **Dynamic catalog discovery.** Seed rows are compiled in and were verified against live provider data; at runtime the catalog refreshes from the public Tronscan TRC-20 directory with strict spam filtering and honest Unverified labelling. The catalog never claims full coverage of every TRON token.
4. **Strict network isolation.** Every network has its own endpoint, data source and caches. Cached transactions are keyed by `(network, address)`; a network switch invalidates all in-memory caches. Balances, tokens and history are never mixed between networks.
5. **UI repairs everywhere.** Settings Appearance rebuilt as three separate cards with correct selected states; bottom navigation rebuilt with equal-width destinations (no more overlap at any screen size); edge-to-edge insets handled once via Scaffold (status bar, navigation bar, no double padding, no hidden content); Balance Studio gained portfolio rename/delete-with-confirmation.
6. **Asset details redesigned.** Identity card (logo, name, symbol, network, contract, decimals, verified status), verified balance card with reference price, strictly separated simulated card, and per-asset history.
7. **51 new tests**, including network-isolation tests, mainnet-guard tests, catalog validation/spam-filter tests, seed-catalog contract verification, and Compose UI tests for Settings, Balance Studio's catalog picker and the bottom navigation.

---

## Highlights

- Premium dark/light Material 3 design system (deep navy, azure-violet accents, custom typography, gradients, skeletons, animated charts and bottom bar)
- Multi-module Clean Architecture + MVVM: 6 core modules + 8 feature modules
- Wallet profiles with BIP39 mnemonics (12/24 words), BIP44 TRON derivation, Android Keystore encryption
- TRON adapter for three networks with live balances, token metadata, transaction history and network-status probe
- Balance Studio: staged simulated portfolios over REAL token identities with preview, apply, reset, discard, multiple profiles
- App Icon Studio: 8 original launcher styles switched via activity aliases
- Markets (Discover) with CoinGecko reference data and a clearly-labelled non-executable swap demo
- 163 unit tests incl. canonical BIP39/BIP32 vectors, MockWebServer parsing tests, mainnet read-only guard tests and Compose UI tests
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
- Unit tests run on the JVM; Robolectric is used for Room DAO tests, catalog repository tests and Compose UI tests. The root `build.gradle.kts` routes Robolectric's runtime downloads through the official Maven Central mirror to survive rate limits.
- Compose UI tests use Robolectric (`testDebugUnitTest`); the app module registers a debug-only `ComponentActivity` for them (never shipped in release builds).

### Lint

```bash
./gradlew :app:lintDebug
```

## Continuous Integration

`.github/workflows/android.yml` runs on every push/PR to `main`:

1. Object-format-tolerant checkout (SHA-1 first, SHA-256 fallback — this repository's git backend serves SHA-256)
2. Validates the Gradle wrapper
3. Sets up Temurin JDK 17
4. Caches Gradle (`gradle/actions/setup-gradle`)
5. `./gradlew --no-daemon --stacktrace assembleDebug`
6. `./gradlew --no-daemon --stacktrace testDebugUnitTest`
7. Uploads `app-debug.apk` on success and all build/test reports on failure

The build is fully reproducible from a clean machine without Android Studio.

## Architecture

```
app                    → navigation shell, Scaffold + bottom bar, launcher aliases, DI bootstrap
core/common            → models, DataResult/AppError, formatting, routes, network selection (DataStore)
core/ui                → design system: theme, typography, components (chips, badges, cards), original icon set
core/database          → Room: wallets, accounts, encrypted seed vault, demo profiles, tx cache, token catalog
core/security          → BIP39 (BouncyCastle), BIP32→TRON derivation, Base58Check, Keystore cipher
core/network           → Retrofit/OkHttp APIs (TronGrid, Tronscan catalog, CoinGecko), DTOs, mainnet guard
core/blockchain        → ChainAdapter abstraction + TRON adapter + metadata provider + balance cache
feature/wallet         → onboarding, create/import (word quiz), wallet management, backup education
feature/home           → dashboard: network indicator, verified balances, demo portfolio, chart, quick actions
feature/assets         → asset list/search, redesigned detail, receive (QR), send (safely disabled)
feature/markets        → Discover (CoinGecko) + Swap (UI demonstration only)
feature/activity       → verified on-chain activity with filters
feature/settings       → appearance (3 separate cards), network selection incl. mainnet read-only, security info, about
feature/balance-studio → simulated portfolio editor over the real token catalog
feature/icon-studio    → launcher icon variants via activity-alias switching
```

Dependency direction is strictly downward: features → core modules; the `app` module wires navigation and binds the token catalog to the chain adapter. Navigation routes live in `core:common` so modules never import each other's internals.

### Data honesty model

Every displayed number carries a `DataSource`:

| Source | Meaning | UI treatment |
| --- | --- | --- |
| `VERIFIED` | Live from the active network endpoint | mint badge "Verified" |
| `SIMULATED` | Created in Balance Studio, local only | amber badge "Demo" |
| `UNAVAILABLE` | Network/provider failed; nothing is fabricated | grey badge + retry |

Token identity is labelled separately (`Verified token` / `Unverified token` pills in the catalog) — a real token identity never upgrades the simulated quantity attached to it. Simulated data lives in separate Room tables and separate state fields and can never be merged into verified balances, transactions or charts.

### Network model

| Network | Endpoint | Kind | Writes |
| --- | --- | --- | --- |
| TRON Mainnet | `https://api.trongrid.io` | MAINNET | Impossible (UI + `MainnetGuardInterceptor`) |
| Nile Testnet | `https://nile.trongrid.io` | TESTNET | Not implemented (Send is disabled app-wide) |
| Shasta Testnet | `https://api.shasta.trongrid.io` | TESTNET | Not implemented (Send is disabled app-wide) |
| Custom | user-provided https host | TESTNET only | Mainnet hosts rejected |

Each network has its own balances, token metadata, transaction cache and history. A persistent MAINNET / TESTNET indicator is shown on Home, in network settings and in the asset detail screen.

### The token catalog

- `TronSeedCatalog` (compiled in): 48 real TRC-20 token entries (USDT, USDD, JST, SUN, BTT, WIN, USDC, TUSD, USD1, USDJ, WETH, WBTC, Wrapped TRX, Staked TRX, ...). Every contract address, symbol, name and decimal count was verified against live provider data during development; contracts are checksum-validated at insert time and by tests.
- Dynamic layer: the app pages through the public Tronscan TRC-20 directory on refresh. Rows that fail validation (invalid contract, impossible decimals, blank/garbage names, fewer than 1,000 holders) are dropped. Dynamic rows are always flagged `Unverified` unless they match a seed entry.
- Stablecoins: an explicit, conservative set (USDT, USDC, USDD, TUSD, USD1, USDJ, United Stables) - no prefix guessing. Stablecoin prices are never assumed to be $1; the picker shows a live reference price or lets you enter a demo price.
- The catalog does NOT claim to contain every TRON token, only the tokens the providers return and validate.

## Fixed bugs (v1.x → 2.0)

1. HomeViewModel had two `init` blocks → `refresh()` ran twice at startup, doubling network calls and racing state. (Fixed: single init.)
2. Settings Appearance: theme/language chips had no background, so the selected chip's text (`onPrimary`) rendered white-on-white in light theme. (Fixed: `NovaChip` with filled selected state.)
3. Settings Appearance: Theme, Language and Hide-balances controls were crammed into one card with 14dp gaps. (Fixed: three separate cards with labels, hints and proper spacing.)
4. Bottom bar: fixed 68dp item width × 5 overflowed on 360dp screens and the animated indicator drifted because `Arrangement.SpaceBetween` does not guarantee 68dp pitch. (Fixed: equal `weight(1f)` items with per-item selection pill - correct at every width.)
5. Bottom bar: items could hide behind system navigation (bar padding was applied, content padding wasn't) and pushed screens showed inconsistent insets. (Fixed: `Scaffold` owns the insets once; screens no longer double-pad.)
6. Screen content scrolled under the floating bottom bar (32dp bottom padding vs. ~104dp bar footprint). (Fixed via Scaffold content padding.)
7. Transaction cache was keyed by address only → cached history leaked between Nile/Shasta/mainnet. (Fixed: `(networkId, address)` key + migration; in-memory balance cache is network-scoped and cleared on switch.)
8. TRC-20 balances showed as "TRC-20" with raw amounts when the token had no recent transfer history, because metadata was only learned from transfer payloads. (Fixed: `TokenMetadataProvider` backed by the verified catalog.)
9. AssetDetailViewModel fetched balances twice in `init`. (Fixed: single fetch.)
10. Balance Studio edits were keyed by symbol → duplicate-symbol tokens collided. (Fixed: keyed by contract.)
11. Balance Studio's staged total was computed from the pre-patch list → the preview total lagged one edit behind. (Fixed: total computed from the patched list; regression-tested.)
12. Portfolio rename/delete existed in the DAO but had no UI. (Fixed: rename + delete with confirmation in Balance Studio.)
13. Adding a catalog token staged it with an empty price, so totals showed $0 and the "adding an asset doesn't show a balance" report. (Fixed: reference price prefill, clearly labelled; quantity starts at 0 and totals update immediately.)
14. Custom endpoints could smuggle mainnet hosts. (Fixed: `resolveNetwork` refuses mainnet hosts for custom configs and falls back to Nile.)
15. App start blocked on DataStore via `runBlocking` to resolve the endpoint. (Fixed: non-blocking default + async update via `ActiveNetworkRef`.)
16. Duplicate/malformed TRC-20 entries from providers could render garbage rows. (Fixed: structural contract validation drops malformed entries.)
17. Missing `localeConfig`/`dataExtractionRules` in the manifest. (Fixed: per-app language integration + explicit no-backup rules for Android 12+.)

## Implemented features

- Create wallet (12 or 24 words) with backup education and verification quiz
- Import recovery phrase with checksum validation and explicit acknowledgement
- Multiple wallet profiles, rename, delete, account derivation (`m/44'/195'/account'/0/index`)
- TRON Mainnet (read-only), Nile and Shasta: live TRX balance, TRC-20 balances, token metadata, confirmed transaction history (native + TRC-20), network probe with latency and block height
- Balance Studio: real-token catalog (seed + dynamic refresh, search, categories, pagination), multiple demo profiles, staged editing, reference-price prefill, preview/apply/reset/discard, rename/delete with confirmation
- Asset detail: identity card (network, contract, decimals, verified status), verified balance with reference value, separated simulated card, per-asset history
- Receive: QR (ZXing), copy with confirmation, network awareness
- Discover: CoinGecko markets with sparklines, search, cached-at labelling
- Swap: demonstration UI with reference-rate quotes, explicitly non-executable
- Activity: filterable verified transaction list, empty/error states
- App Icon Studio: 8 original icon styles
- Settings: theme (system/light/dark), language (system/English), hide balances, network selection with MAINNET/TESTNET indicators, security info, about with licenses

## Known limitations

- **Transfers are not executable on any network.** Send is an inactive preview that documents the plan. There is no signing, no broadcasting and no key export anywhere in the codebase.
- **Mainnet is read-only by design.** Balances, tokens and history are viewable; nothing can ever be moved.
- **The catalog is not exhaustive.** It covers the verified seed set plus whatever the Tronscan directory returns after spam filtering.
- **Reference prices are market data, not quotes.** Balance Studio values are simulated regardless.
- **Robolectric Compose tests** cover structure and interaction logic, not pixel-perfect rendering; visual verification should be done on devices.
- **Instrumented tests** (`connectedDebugAndroidTest`) are not shipped; on-device UI automation is future work.
- **No biometric unlock yet** (planned; the Keystore layer already leaves room for auth-bound keys).
- **Other chains** (Ethereum, BNB Chain, Polygon, Solana) are declared with honest "unavailable" adapters.
- **No fiat on-ramp, price alerts, address book, watch-only wallets or hardware wallet support.**
- **Not independently security-audited.** The security model is documented honestly in-app and here; treat it accordingly.

## Test results

`./gradlew testDebugUnitTest` — **161 tests, 0 failures, 0 skipped**:

| Module | Tests | Coverage focus |
| --- | --- | --- |
| core:network | 24 | DTO parsing (live fixtures), error mapping, mainnet guard, markets repository |
| core:database | 21 | Wallet/demo DAOs, tx-cache network isolation, token catalog repository (seed, dedup, spam filter, stablecoins, offline) |
| core:common | 20 | Formatting, portfolio math, routes, endpoint policy, network presets |
| balance-studio | 20 | ViewModel lifecycle, catalog picker UI, seed catalog integrity, portfolio math |
| core:security | 15 | BIP39/BIP32 canonical vectors, address validation |
| core:blockchain | 16 | TRON adapter mapping, metadata resolution, malformed data handling |
| feature:settings | 10 | Network policies, Preferences screen UI (rows, persistence, dialogs) |
| feature:wallet | 9 | Create/import flows, mnemonic input validation |
| app | 8 | Bottom bar consistency + floating pill bottom bar UI (pill destinations, search routing) |
| feature:assets | 7 | Send input validation |
| feature:icon-studio | 6 | Icon alias registry |
| feature:markets | 5 | Discover state, swap quotes |
| feature:home | 2 | Verified/demo separation invariants |

## Project layout notes

- UI strings live in each feature module's `res/values/strings.xml`; shared design-system strings live in `core:ui`.
- The official BIP39 English wordlist (`core:security/src/main/res/raw/bip39_english.txt`) is checksum-verified by tests against canonical vectors.
- Ground-truth crypto vectors were produced by an independent Python implementation (`pycryptodome` + `ecdsa`) and cross-checked against the canonical BIP32 test vector 1.
- The seed token catalog is generated (scripted) from live provider data; regeneration scripts are NOT part of the app to keep the codebase lean — provenance is documented in `TronSeedCatalog.kt`.

## License

MIT — see [LICENSE](LICENSE).

## Disclaimer

NovaVault is an educational demo application. Testnet coins have no value, mainnet data is informational only, and Balance Studio values are simulated. Nothing here is financial advice. This application has not been independently security-audited. All artwork is original; NovaVault is not affiliated with any other wallet application.
