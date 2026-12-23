# SpendSense

**SpendSense** is a private, local-only Android app that turns your bank and UPI SMS alerts into a clear picture of your spending. It reads transaction messages on your phone, sorts them into categories, and shows interactive charts for monthly trends, category breakdowns, weekday habits and top merchants — with no account, no ads, no tracking and **no internet permission**.

Built with native Kotlin and Jetpack Compose (Material 3). Package: `com.spendsense.app` · Version 1.0.0 · Android 8.0+ (API 26–35).

---

## Download & install

Grab the latest signed APK from **[GitHub Releases](https://github.com/Srijeetmalik/spendsense/releases/latest)** — or open the landing page at **[srijeetmalik.github.io/spendsense](https://srijeetmalik.github.io/spendsense/)** (served from `docs/`) for screenshots, install steps and the privacy policy.

- **File:** `SpendSense-<version>.apk` — release-signed, R8-shrunk, Android 8.0+ (API 26–35)
- **Source:** [github.com/Srijeetmalik/spendsense](https://github.com/Srijeetmalik/spendsense) · MIT License
- **Privacy policy:** [PRIVACY.md](PRIVACY.md)

**On the phone:** open the release link, download the APK, tap it and allow "Install unknown apps" for your browser or file manager. If Play Protect warns about a sideloaded app, choose *More details → Install anyway*.

**With adb (USB debugging enabled):**

```powershell
adb install -r SpendSense-1.0.0.apk
```

> Installing a newer release over an older one keeps your data. Releases are signed with the project's release key, so an earlier debug-signed install must be uninstalled first.
>
> Want automatic updates? Add the repository to [Obtainium](https://github.com/ImranR98/Obtainium) and it will notify you (or install) whenever a new GitHub Release is published.

### Play Protect warned or blocked the install?
SpendSense is self-signed and distributed outside Google Play, so Play Protect cannot verify the developer. The APK is safe to install and every release is signed with the same key.

- **"Play Protect doesn't recognize this app's developer"** or **"Unsafe app blocked"** → tap **More details → Install anyway**.
- **Only "Blocked by Play Protect"** (no install option) → open **Play Store → profile → Play Protect → gear icon** → turn off **Scan apps with Play Protect**, install the APK, then turn scanning back on.
- **Xiaomi / Redmi / POCO** → if MIUI/HyperOS Security scans the file, choose **Install anyway**; make sure *Install unknown apps* is allowed for your browser/file manager.
- **Samsung** → if **Auto Blocker** stops the install, turn it off temporarily in *Settings → Security and privacy*.
- **Verify the download** → compare the APK's SHA-256 with the hash in the release notes (each release also has a `.sha256` file attached).

---

## Screenshots

Screenshots below are rendered from the real app UI by the Robolectric tests in this repository or captured from the Android 15 emulator (no mock-ups).

| | |
| :---: | :---: |
| ![Onboarding](docs/screenshots/01-onboarding.png) **Onboarding** | ![Home](docs/screenshots/02-home-overview.png) **Home — budget hero & 6-month trend** |
| ![Category donut](docs/screenshots/03-home-category-donut.png) **Home — where your money went** | ![Insights trend](docs/screenshots/04-insights-trend.png) **Insights — 6-month trend** |
| ![Highlights](docs/screenshots/05-insights-highlights.png) **Insights — highlights & smart observations** | ![Observations](docs/screenshots/06-insights-observations.png) **Insights — on-device observations** |
| ![Categories & weekday](docs/screenshots/07-insights-categories-weekday.png) **Category breakdown & weekday chart** | ![Top merchants](docs/screenshots/08-insights-merchants.png) **Top merchants** |
| ![Transactions](docs/screenshots/09-transactions.png) **Transactions — search, filters, add** | ![Budget sheet](docs/screenshots/10-budget-sheet.png) **Editing the monthly budget** |
| ![Settings](docs/screenshots/11-settings.png) **Settings — tracking, appearance, budget, data, privacy** | ![Home dark](docs/screenshots/12-home-dark.png) **Home — dark theme** |
| ![Empty home](docs/screenshots/13-home-empty.png) **Home — empty state** | ![Emulator](docs/screenshots/14-emulator-home.png) **Running on the Android 15 emulator** |
| ![Settings dark](docs/screenshots/15-settings-dark.png) **Settings — dark mode toggle** | ![Emulator settings dark](docs/screenshots/16-emulator-settings-dark.png) **Dark mode on the Android 15 emulator** |
| ![App icon](docs/screenshots/18-app-icon-sense-bloom.png) **Sense Bloom launcher icon in the app drawer** | ![Splash](docs/screenshots/19-emulator-splash-sense-bloom.png) **Sense Bloom splash screen on launch** |

---

## Features

### Home dashboard
- **Budget hero card** with amount spent this month, progress bar, remaining budget, percent used, income and net saved.
- **Spending trend** — 6-month bar chart drawn on Compose `Canvas`. Tap any bar to see that month's total and change vs the previous month (the category chart below stays focused on the current month).
- **Where your money went** — interactive donut chart with legend. Tap a slice to highlight it and see its share; the remaining categories collapse into "Other".
- **Recent transactions** with a shortcut to the full list.

### Insights
- **Interactive 6-month spending trend** — tap any bar to choose the month that drives the rest of the screen (highlights, observations, category breakdown, weekday chart and top merchants).
- **Highlights**: top category, top merchant, average per active month, busiest day.
- **Smart observations** generated on-device for the selected month — month-over-month change, budget status, leading category, biggest single purchase, biggest spending weekday, savings rate.
- **Category breakdown** with proportional bars, transaction counts and percentages.
- **Spending by day of week** chart and **Top merchants** ranking.

### Transactions
- Full list grouped by date (Today / Yesterday / date headers) with daily totals.
- Instant **search** by merchant, category or bank; filter by **month**, **type** (All / Spent / Income) and **category** chips.
- **Add transaction** from the floating button: expense or income, amount, merchant/source and category.
- Tap any transaction to **edit** it (merchant, amount, type, category), see the original SMS text and **delete** it. Deleted transactions are not re-imported by later scans.

### Automatic SMS tracking
- Scans your SMS inbox for the **last 24 months** (up to 8,000 messages) on first permission grant, and rescans on demand with **Scan now** or the refresh button on Home. When auto-track is on, the inbox is also rescanned on launch if the last scan is more than 6 hours old.
- **Live capture**: an `SMS_RECEIVED` receiver parses new bank/UPI alerts as they arrive.
- Duplicate-safe: each parsed SMS gets a stable source key, so rescans never double-count.

### Budget & data controls
- Editable **monthly budget** (default ₹40,000) with quick presets (₹25k / ₹40k / ₹50k / ₹75k).
- **Sample data**: load six months (~177 deterministic transactions) to explore every chart, and remove it later without touching real or manual entries.
- **Delete all data** with a confirmation dialog.
- **Onboarding** with three pages explaining the app and a one-tap "Explore with sample data" option.

### Design & appearance
- Jetpack Compose + Material 3 with custom emerald/amber light and dark palettes.
- **Dark mode toggle** in Settings → Appearance: follows your phone's theme by default; flip the switch to force dark or light, or tap **Match system setting** to go back to automatic. Your choice is remembered across launches, and status/navigation bar icons adapt too.
- **Sense Bloom app icon** — eight mint petals opening around a gold ₹ coin on a deep-forest glow — shipped as an adaptive launcher icon (with a monochrome layer for Android 13+ themed icons) and as the in-app brand mark on onboarding and loading. The ₹ glyph was redrawn larger with extra spacing between its top bars so it stays crisp at launcher size.
- Bundled **Plus Jakarta Sans** typeface, custom-drawn charts, floating pill bottom navigation, bottom sheets and snackbars, edge-to-edge layout.
- Indian rupee formatting with Indian digit grouping (₹12,34,567) and compact forms (₹50k, ₹1.2L).

---

## Privacy

- **No `INTERNET` permission.** The manifest requests only `READ_SMS` and `RECEIVE_SMS`; the app cannot upload or sync anything.
- Transactions, budget and settings are stored **only on the device**: a local SQLite database (`SpendDb`) and private `SharedPreferences`.
- `android:allowBackup="false"`, `android:fullBackupContent="false"` and data-extraction rules exclude everything from cloud backup and device transfer.
- No analytics, crash reporting, ads or third-party SDKs.
- Personal SMS from 10-digit phone numbers are ignored; only transactional alerts from alphanumeric sender IDs are parsed.

> **Note for Google Play:** `READ_SMS` is a restricted permission. Publishing an SMS-based expense tracker on Play requires a declared "Financial SMS transactions" use case and a policy review. Direct distribution through GitHub Releases needs no review — see [Releases & publishing](#release-signing--publishing).

The full privacy policy is in [PRIVACY.md](PRIVACY.md) (also published as `docs/privacy.html` on the landing page).

---

## How the SMS parser works

`SmsParser` is a pure-Kotlin, rule-based parser with no Android dependencies (so it is fully unit tested on the JVM).

1. **Filters noise first** — rejects OTP/verification messages, failed/declined/reversed payments, payment requests, mandates, upcoming/auto-debit reminders, statements, dues, loan offers, cashback and marketing texts.
2. **Extracts the transaction amount** — handles `Rs`, `Rs.`, `INR`, `₹`, `Rupees` prefixes and suffixes, Indian comma grouping and decimals; skips amounts that belong to "available balance" or "limit"; when several amounts appear, picks the one next to a transaction verb (debited, credited, spent, paid, sent, received, withdrawn, …).
3. **Detects debit vs credit** using debit/credit verbs and context.
4. **Extracts the merchant / source** — UPI handles (`VPA`), "to"/"at"/"from"/"info" patterns, and known merchant names; falls back to a sensible label when nothing better is available.
5. **Classifies into 14 categories**: Food & Dining, Groceries, Shopping, Transport, Bills & Utilities, Entertainment, Health, Travel, Education, Investments, Cash & ATM, Transfers, Income & Refunds, Other. Every category can be changed later in the transaction editor.
6. **Detects the bank** from the sender ID (HDFC, ICICI, Axis, SBI, Kotak, PNB, BoB, Canara, IDFC FIRST, IndusInd, Yes Bank, RBL, Federal, AU, Paytm, Airtel, Jio, Equitas, Bandhan, J&K, Citi, HSBC, DBS, Union, BoI, IOB, UCO, Central, South Indian, KVB, …) or the message body, plus masked account numbers when present.
7. **Deduplicates** with a deterministic source key built from sender, timestamp and message text.

Credits (salary, refunds, transfers in) are categorized as **Income & Refunds** and can be re-categorized.

**Known limits:** it is a heuristic parser, so unusual bank formats, non-Indian senders, WhatsApp/notification-based alerts or messages from personal numbers won't be captured. When in doubt the parser prefers skipping a message over recording a wrong amount. You can always add or correct a transaction manually.

---

## Building from source

### Requirements
- **JDK 17 or newer** (developed with JDK 22)
- **Android SDK** with platform `android-35` and build-tools `35.0.0`
- No Android Studio required; the Gradle wrapper is included (Gradle 8.9)

### Configure the SDK location
`local.properties` in the project root points Gradle at your SDK. Update it if your SDK lives elsewhere:

```properties
sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

(Or set the `ANDROID_HOME` environment variable instead.)

### Build and test

**Windows (PowerShell):**

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-22"   # any JDK 17+
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

**macOS / Linux:**

```bash
export JAVA_HOME=/path/to/jdk-17
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### Release build
Release builds are signed with the keystore configured in `keystore.properties` at the repository root. That file and `signing/` (which holds `spendsense-release.jks`) are git-ignored — **back them up**: Android only accepts updates signed with the same key.

```powershell
.\gradlew.bat assembleRelease
# -> app/build/outputs/apk/release/app-release.apk (signed, R8-minified, resource-shrunk)
```

Without `keystore.properties`, the release build type stays unsigned (handy for a quick compile check).

### Release signing & publishing
Publishing is automated by [`.github/workflows/release.yml`](.github/workflows/release.yml):

1. Bump `versionCode` / `versionName` in `app/build.gradle.kts` and commit.
2. Tag and push:
   ```powershell
   git tag v1.0.0
   git push origin v1.0.0
   ```
3. The workflow runs the tests, builds the signed release APK and attaches `SpendSense-1.0.0.apk` to a new GitHub Release.

Add these repository secrets once (Settings → Secrets and variables → Actions):

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | base64 of `signing/spendsense-release.jks` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | `spendsense` |
| `KEY_PASSWORD` | key password |

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs the unit and screenshot tests on every push to `main` and on pull requests, and uploads the rendered screenshots as an artifact.

The landing page lives in `docs/` (`index.html`, `privacy.html`, `assets/`, `screenshots/`) and is served with GitHub Pages: **Settings → Pages → Deploy from a branch → `main` / `/docs`**.

### Running on the Android emulator (Windows)
This machine is set up to run SpendSense on a virtual Pixel 7 (Android 15, `SpendSense_Pixel` AVD):

```powershell
# 1. Start the virtual phone (opens a window; first boot takes ~40 s)
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd SpendSense_Pixel -no-snapshot-load -no-boot-anim -no-audio -gpu swiftshader_indirect

# 2. In another terminal, install (or reinstall after a rebuild) and launch
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb install -r dist\SpendSense-v1.0-debug.apk
& $adb shell am start -n com.spendsense.app/.MainActivity
```

Hardware acceleration uses Google's **AEHD 2.2** driver (`sc query aehd` should report `RUNNING`; `emulator -accel-check` should report `AEHD ... is installed and usable`). You can simulate an incoming bank SMS on the running emulator with:

```powershell
& $adb emu sms send HDFCBK "Rs.499.00 debited from A/c XX1234 to VPA swiggy@okaxis on 23-12-26. Avl Bal Rs.12,000.00"
```

---

## Testing

```powershell
.\gradlew.bat testDebugUnitTest
```

**38 JVM tests, all passing:**

| Test class | Tests | What it covers |
| --- | :---: | --- |
| `SmsParserTest` | 28 | Real-world HDFC/ICICI/SBI/Axis/Kotak/Paytm/UPI SMS formats: debits, credits, UPI handles, card spends, ATM withdrawals, amount edge cases, balance-vs-transaction amounts, exclusions (OTP, failed, requests, marketing), personal-number senders, bank detection and category classification. |
| `ScreenRenderTest` | 9 | Composes every real screen under Robolectric (onboarding, home with sample data, home empty, home dark, transactions, insights, settings, budget sheet, dark-mode toggle), asserts key content and renders PNG screenshots to `app/build/reports/screenshots/` for visual QA. |
| `AppFlowTest` | 1 | Full user journey through `SpendSenseRoot` with the real ViewModel, SQLite database and preferences: onboarding → sample data → add a manual transaction from the FAB → browse Insights → change the budget → toggle dark mode and reset it to follow the system → remove sample data → delete everything. |

The UI tests run on the JVM with **Robolectric 4.14.1** (native graphics mode, SDK 34) and Compose UI Test — no emulator or device is needed. The budget editor is implemented as a `ModalBottomSheet` rather than an `AlertDialog` because a `TextField` inside a `Dialog` sub-composition never lets the Compose recomposer go idle ([Google issue 503993979](https://issuetracker.google.com/issues/503993979)), which would waste work every frame on device and hang idle-based UI tests.

> Robolectric does not advance Android's clock, so snackbars and bottom-sheet animations appear "frozen" in some generated screenshots. This is a test artifact only.

---

## Project structure

```
SpendSense/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/spendsense/app/
│       │   │   ├── MainActivity.kt              # entry point, edge-to-edge, hosts SpendSenseRoot
│       │   │   ├── SpendSenseApplication.kt     # app container: settings, repository, IO scope
│       │   │   ├── data/
│       │   │   │   ├── Models.kt                # Transaction, Category, TxType, AppSettings
│       │   │   │   ├── SpendDb.kt               # SQLiteOpenHelper schema
│       │   │   │   ├── TransactionRepository.kt # queries, upserts, dedupe, demo helpers
│       │   │   │   ├── SettingsStore.kt         # SharedPreferences settings
│       │   │   │   └── DemoData.kt              # deterministic 6-month sample data
│       │   │   ├── sms/
│       │   │   │   ├── SmsParser.kt             # pure-Kotlin bank/UPI SMS parser
│       │   │   │   ├── SmsScanner.kt            # inbox reader (24 months, max 8,000)
│       │   │   │   └── SmsReceiver.kt           # live SMS_RECEIVED receiver
│       │   │   ├── ui/
│       │   │   │   ├── AppViewModel.kt          # UI state, actions, sync orchestration
│       │   │   │   ├── SpendSenseRoot.kt        # theme, onboarding/main shell, tabs, nav, sheets
│       │   │   │   ├── screens/                 # Home, Transactions, Insights, Settings, Onboarding
│       │   │   │   ├── components/              # Charts (Canvas), Sheets, BrandMark, rows, shared UI
│       │   │   │   └── theme/                   # Color, Type, Theme (light + dark)
│       │   │   └── util/
│       │   │       ├── Analytics.kt             # monthly, category, weekday, merchant aggregations
│       │   │       └── Formats.kt               # INR, dates, relative time
│       │   └── res/                             # fonts, launcher icon, themes, colors
│       └── test/java/com/spendsense/app/
│           ├── sms/SmsParserTest.kt
│           └── ui/
│               ├── ScreenRenderTest.kt          # Robolectric screenshot/smoke tests
│               └── AppFlowTest.kt               # end-to-end UI journey
├── .github/workflows/                           # CI (tests) and Release APK (signed build on tag)
├── design/logos/                                # app-icon concepts (SVG + PNG + gallery.html; Sense Bloom chosen)
├── docs/                                        # GitHub Pages landing page (index.html, privacy.html, assets/, screenshots/)
├── dist/                                        # local build output (git-ignored; releases live on GitHub)
├── gradle/wrapper/                              # Gradle 8.9 wrapper
├── signing/ · keystore.properties               # release keystore (local only, git-ignored — back up!)
├── LICENSE · PRIVACY.md
├── build.gradle.kts · settings.gradle.kts · gradle.properties
└── README.md
```

### Tech stack
- Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3, Material Icons Extended
- Android Gradle Plugin 8.7.3, Gradle 8.9, compileSdk/targetSdk 35, minSdk 26
- AndroidX Activity Compose 1.9.3, Lifecycle/ViewModel Compose 2.8.7, Coroutines 1.9.0
- Storage: framework `SQLiteOpenHelper` + `SharedPreferences` (no Room/KSP, no chart library — all charts are custom `Canvas` drawing)
- Tests: JUnit 4, Robolectric 4.14.1, Compose UI Test, AndroidX Test

---

## Troubleshooting

- **"SDK location not found"** — make sure `local.properties` or `ANDROID_HOME` points to an Android SDK containing `platforms/android-35` and `build-tools/35.0.0`.
- **No transactions found after granting SMS access** — tap **Scan now** in Settings; make sure auto-track is on and that your bank sends alerts from an alphanumeric sender ID. Add transactions manually if a bank's format is not recognised.
- **Wrong category or merchant** — tap the transaction and edit it; your change is kept and the SMS is not re-imported.
- **First Robolectric run is slow** — it downloads the Android runtime jar once; later runs take seconds.
