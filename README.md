# PassVault

A password vault for Android that files every login into a category by itself.

Type a site and a password. PassVault reads the name, the address and the notes,
decides what kind of login it is, and drops it into that folder. There is nothing
to organise by hand.

## What it does

- **Files itself.** A live guess sits under the title field as you type, and the
  login lands in that folder when you save. A site (linkedin.com, chase.com,
  github.com) counts for far more than a word in the title, so a bank account
  called "Social Club" still lands in Finance.
- **Sealed on the phone.** The whole vault is one AES/GCM blob in the app's private
  folder, encrypted with a key held by the Android keystore. No plaintext fields,
  no index, no cloud, and Android backup is turned off for the app.
- **Locked behind your screen lock.** Fingerprint or face, falling back to the PIN
  or pattern. How long it stays open after you leave is a setting, and anything
  copied to the clipboard is taken back after a time you choose.
- **Screenshots are blocked**, in the app and in the recent-apps picture.
- **Starred logins**, with a Starred filter beside the folders.
- **Three ways to order the vault**: by folder (the default, busiest folder first),
  by the last change, or A to Z.
- **Copy in one tap** from the list, the detail sheet, or the suggestion panel.
- **Suggested passwords** with SecureRandom, a length slider, character switches
  and a strength estimate on whatever you type.
- **Search across everything**: titles, usernames, sites, notes and folders.
- **A theme of your own**: follow the phone, or hold it light or dark.

## Backups

Settings → Save a backup asks where the file goes first, then asks for a
passphrase. The file is sealed with that passphrase, so it opens on this phone, on
a new phone, or after a factory reset: the passphrase, not the phone's keystore, is
what opens it. Keep it somewhere you trust, and keep the passphrase somewhere
else.

Settings → Restore a backup picks the file first and asks for the passphrase
after. It replaces everything on the phone with what is in the file, which is the
way back if a phone is lost or a vault cannot be read.

## If something goes wrong

A crash is written to the phone. Settings → **What went wrong** shows the last one
word for word, ready to be selected and sent on, with a button to clear it.

## Updating without losing the vault

Every build is signed with one key, kept in this repository's `signing` release, so
version 1.1 installs over 1.0 and the logins stay. Install the new APK over the
old one; **do not uninstall the app first**, because uninstalling removes the
vault.

The vault file says which format it is (`version`, currently 2), so this release
reads a vault written by 1.0 and a later release can migrate this one.

The `signing` release holds that key, not an app version. If this repository is
made public, that key is public with it, which is the trade for building in the
open; a Play Store upload would use a key of its own.

## Download

Version 1.2 is on the [releases page](https://github.com/11catfish11/PassVault/releases/latest):
download `app-release.apk`, open it on an Android phone, and allow the install.
Version 1.1 stays there too, for a phone that still has it.

A private repository keeps its releases to itself, so the repository has to be
public for anyone else to reach that link: Settings → General → Danger Zone →
Change visibility → Make public.

## Build

```sh
./gradlew assembleRelease
```

The APK appears at `app/build/outputs/apk/release/app-release.apk`. Without the
`keystore/passvault.jks` file the release build falls back to the debug key,
which is fine on one phone but not for updates. Open the project folder in Android
Studio if you prefer; nothing outside the standard Android toolchain is needed.

`.github/workflows/android.yml` fetches the signing key, builds both APKs, attaches
the debug one to the run as `PassVault-apk`, and publishes the release one as
`app-release.apk` on the v1.1 release.

## Layout

| Path | What it holds |
| --- | --- |
| `data/Categorizer.kt` | The keyword, site and suffix rules that pick a folder |
| `data/Category.kt` | The folders |
| `data/VaultStore.kt` | The AES/GCM file, its keystore key, and the versioned envelope |
| `data/Backup.kt` | The passphrase-sealed backup file |
| `data/Preferences.kt` | The settings and their values |
| `data/CrashLog.kt` | The last crash, written down for Settings to show |
| `ui/VaultViewModel.kt` | The list, the search, the stars, the backups, the writes |
| `ui/VaultScreen.kt` | The header, the search field, the chips and the rows |
| `ui/ItemSheet.kt` | The detail sheet, the editor and the password suggestion |
| `ui/SettingsScreen.kt` | The settings, the backup dialogs and the danger zone |
| `ui/VaultRoot.kt` | The theme, the lock, the two screens and the sheets |

## Limits

The key that opens the vault day to day lives in the phone's keystore, so it does
not survive a factory reset and cannot be moved to a new phone: a restore onto a
new phone cannot read the old vault. That is what the backup file is for, and the
app says so plainly if it ever opens a vault file it cannot decrypt.
