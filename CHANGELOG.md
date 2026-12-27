# Changelog

Notes for versions before 1.4.0 are on the [Releases](https://github.com/Danyell-bot/MyWallet/releases) page.

## 1.4.0

A lighter, more private MyWallet where every part knows about the others.

### Highlights

- **Smaller download:** 14.9 MB on most phones, down from 23.0 MB.
- **Paper**, the first light theme, and three new palettes: Lavender, Matcha and Rose gold.
- **Linked records:** bills, debts, goals and balances now stay in step by themselves.

### Added

- Bills and debts due before your next payday come off **Safe to spend**, so this number may be lower than before.
- A bill you missed last month stays on the list until you pay it or mark it as paid.
- Recovery options if the data file is ever damaged, and a warning when a change could not be saved.
- "Forgot passcode?" on the lock screen, which erases the app so you can restore a backup.
- Labels for screen readers on icon buttons.

### Changed

- Deleting a payment reopens the bill or debt it paid.
- **Hide amounts** covers every screen and stays on until you turn it off.
- Existing palettes were adjusted so text stays readable.
- The background only moves while you swipe, which saves battery.
- Releases now have one APK per phone type.

### Privacy

- Removed the camera, internet and network permissions, along with the scanner library's usage reporting.
- Receipt photos taken in the app are no longer saved to the gallery.
- Backups no longer contain the passcode.
- Setting a passcode also blocks screenshots, blanks the widget and keeps names out of reminders.
- App lock offers to delete the unencrypted copy that the first web-based version could leave behind.

### Fixed

- The receipt scanner could pick the cash you handed over instead of the total.
- Tapping Save twice could add a record twice.
- Rotating the phone could lose a half-typed record.
- Setting a passcode or a backup password crashed on Android 7.
- Amounts such as `1.250,00` and `12,5` are read correctly.
