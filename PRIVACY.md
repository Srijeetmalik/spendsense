# SpendSense Privacy Policy

**Last updated: 23 December 2026**

SpendSense is a private, on-device expense tracker for Android. This policy explains what the
app does with your information — in short: **nothing leaves your phone**.

## What SpendSense collects

**Nothing.** SpendSense has no user accounts, no analytics, no crash reporting, no advertising
SDKs and no third-party services.

## What SpendSense accesses, and why

| Permission | Why it is used | Where the data goes |
| --- | --- | --- |
| `READ_SMS` | To read existing bank and UPI transaction alert messages on your device so they can be turned into transactions. | Processed on-device; never transmitted. |
| `RECEIVE_SMS` | To detect new bank and UPI transaction alerts while the app is installed. | Processed on-device; never transmitted. |

SpendSense **does not request the `INTERNET` permission**. The app is technically incapable of
uploading your messages, transactions or settings anywhere.

## How your data is stored

- Parsed transactions are stored in a private SQLite database on your device.
- Your budget, onboarding state and appearance settings are stored in private app preferences.
- Cloud backup and device-to-device transfer are disabled (`allowBackup="false"`).
- Messages from personal 10-digit phone numbers are ignored; only transactional alerts from
  alphanumeric sender IDs are parsed.
- You can delete all transactions and sample data at any time from **Settings → Your data**.
  Uninstalling the app removes everything.

## Data sharing

SpendSense does not sell, share, rent or transmit any personal data or SMS content to anyone.

## Children's privacy

SpendSense does not knowingly collect any information from anyone, including children.

## Open source

SpendSense's source code is publicly available under the MIT License. You can inspect it to
verify the claims in this policy.

## Changes to this policy

If this policy changes, the updated version will be published in this repository with a new
"Last updated" date. Because the app has no internet permission, it cannot change how it handles
your data without you installing a new version.

## Contact

Questions about this policy? Open an issue on the project's GitHub repository.
