<div align="center">

<img src="screenshots/banner.webp" width="100%" alt="MyWallet: know what is safe to spend. Private, offline, no account.">

# MyWallet

**A private, offline money tracker for Android that tells you what is safe to spend.**

[![Release](https://img.shields.io/github/v/release/Danyell-bot/MyWallet?color=0E6B5A)](../../releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Danyell-bot/MyWallet/total?color=0E6B5A)](../../releases)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

[**Download**](../../releases/latest) · [Features](#features) · [Privacy](#privacy) · [Build](#build-from-source) · [Changelog](CHANGELOG.md)

</div>

---

## Why MyWallet

Most money apps want an account, a bank login and an internet connection. MyWallet asks for none of them. **It does not have Android's internet permission, so it cannot send your data anywhere.**

It also answers a question a plain expense list can't: *how much can I spend today without missing a bill or falling below my bank's minimum balance?*

<div align="center">

| Today | Money | Plan | Bank tracker |
|:---:|:---:|:---:|:---:|
| <img src="screenshots/today.webp" width="200" alt="Today page with balance, safe to spend and upcoming bills"> | <img src="screenshots/money.webp" width="200" alt="Money page with accounts"> | <img src="screenshots/plan.webp" width="200" alt="Plan page with budget, goals and bills"> | <img src="screenshots/bank.webp" width="200" alt="Bank minimum balance tracker"> |

</div>

## Features

**Know where you stand**
- **Safe to spend**, worked out from your cash, budgets, payday, and the bills and debts due before it
- **Bank minimum-balance tracker** for average, daily and end-of-period rules, with a "what if" tool
- Bills, debts with part payments, savings goals and monthly budgets

**Log in seconds**
- Quick add, recurring records, bill splitting, tags, and sums like `120+45×2` in the amount box
- **Receipt scanner** that reads the total on the phone itself
- Home screen widget and app shortcuts

**Understand your habits**
- Breakdown and trend charts, a monthly Rewind story, and PDF statements
- Streaks, levels and 14 badges to keep you going

**It all connects**
- Pay a bill and the record is created for you. Delete that record and the bill opens again. Every balance, goal and budget follows.

<div align="center">

| Analysis | Badges | Receipts | Rewind |
|:---:|:---:|:---:|:---:|
| <img src="screenshots/analysis.webp" width="200" alt="Spending breakdown chart"> | <img src="screenshots/badges.webp" width="200" alt="Badges and level"> | <img src="screenshots/receipts.webp" width="200" alt="Receipt photo gallery"> | <img src="screenshots/rewind.webp" width="200" alt="Monthly Rewind story"> |

</div>

### Make it yours

8 themes, 13 color palettes, or a palette of your own.

<img src="screenshots/themes.webp" width="100%" alt="The eight themes: Classic, Paper, Phantom, Cozy cat, Retro pixel, Minimal, Terminal and Neon night">

## Privacy

| | |
|---|---|
| **Network** | No internet permission. No analytics, no ads, no account. |
| **On your phone** | Records and receipt photos are encrypted with AES-GCM, using a key held in the Android Keystore. |
| **Backups** | Saved only where you choose. Add a password to encrypt the file. Your passcode is never included. |
| **App lock** | Passcode or fingerprint, with screenshots and the recent-apps preview blocked. |
| **Permissions** | Notifications, biometrics, vibration and start on boot (for reminders). No camera or storage access. |

You can check the permissions yourself in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml), or in your phone's app info.

## Install

1. Open the [latest release](../../releases/latest).
2. Download the `arm64-v8a` APK. Only older 32-bit phones need `armeabi-v7a`.
3. Open the file and allow the install. Play Protect may offer to scan it.

Updates install over the old version and keep your data. Save a backup first anyway: **Menu > Backup**.

## Build from source

You need a recent Android Studio with the Android 37 SDK.

```bash
git clone https://github.com/Danyell-bot/MyWallet.git
cd MyWallet
./gradlew assembleDebug        # build the app
./gradlew testDebugUnitTest    # run the money-logic tests
```

### Project layout

Everything is under `app/src/main/java/com/example/mywallet/ui/theme/`:

| Path | What it holds |
|---|---|
| `data/Models.kt` | The saved data types |
| `data/Calc.kt` | Balances, safe to spend, bank rules, bills, streaks |
| `data/Store.kt` | The single place that changes and saves data |
| `data/Vault.kt` | Encryption for the data file and backups |
| `ui/` | Compose screens, themes, icons and the receipt scanner |
| `NativeActivity.kt`, `MwWidget.kt`, `GentleReminders.kt` | App entry point, widget, reminders |

The rules that decide which numbers you see are covered by [`LogicTest.kt`](app/src/test/java/com/example/mywallet/LogicTest.kt).

**Built with** Kotlin, Jetpack Compose, kotlinx.serialization, AndroidX Biometric and ML Kit's on-device text recognition.

## Contributing

Bug reports and ideas are welcome in [Issues](../../issues). For a pull request, please keep it to one change and run the tests first. New features must work offline: the app will not gain the internet permission.

If MyWallet is useful to you, a star helps other people find it.

## License

[MIT](LICENSE). Bundled fonts, Fredoka and Pixelify Sans, are under the SIL Open Font License 1.1.
