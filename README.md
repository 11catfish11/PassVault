# PassVault

A password vault for Android that files every login into a category by itself.

Type a site and a password. PassVault reads the name, the address and the notes,
decides what kind of login it is, and drops it into that folder. There is nothing
to organise by hand.

- **Files itself.** A live guess appears under the title field as you type, and the
  login lands in that folder when you save. A site (linkedin.com, chase.com,
  github.com) counts for far more than a word in the title, so a bank account
  called "Social Club" still lands in Finance.
- **Sealed on the phone.** The whole vault is one AES/GCM blob in the app's private
  folder, encrypted with a key held by the Android keystore. No plaintext fields,
  no index, no cloud, and Android backup is turned off for the app.
- **Locked behind your screen lock.** Fingerprint or face, falling back to the PIN
  or pattern. The vault re-locks as soon as the app leaves the foreground, and
  anything copied to the clipboard is taken back after 30 seconds.
- **Copy in one tap** from the list, the detail sheet, or the suggestion panel.
- **Suggested passwords** with SecureRandom, a length slider, and letter, number
  and symbol switches, plus a strength estimate on whatever you type.
- **Search across everything** — titles, usernames, sites, notes and category names.

## Download

Version 1.0 is on the [releases page](https://github.com/11catfish11/PassVault/releases/latest):
download `app-release.apk`, open it on an Android phone, and allow the install.
Those builds are signed with the debug key, which is enough to install the app by
hand and not what a Play Store upload would use.

A private repository keeps its releases to itself, so the repository has to be public
for anyone else to reach that link: Settings → General → Danger Zone → Change
visibility → Make public.

## Build

```sh
./gradlew assembleDebug
```

The APK appears at `app/build/outputs/apk/debug/app-debug.apk`. Open the project
folder in Android Studio if you prefer; nothing outside the standard Android
toolchain is needed.

`.github/workflows/android.yml` builds the debug and the release APK on GitHub
Actions, attaches the debug one to the run as `PassVault-apk`, and publishes the
release one as `app-release.apk` on the v1.0 release.

## Layout

| Path | What it holds |
| --- | --- |
| `data/Categorizer.kt` | The keyword, domain and suffix rules that pick a category |
| `data/Category.kt` | The folders |
| `data/VaultStore.kt` | The AES/GCM file and its keystore key |
| `ui/VaultViewModel.kt` | The list, the search, the filter and the writes |
| `ui/VaultScreen.kt` | The header, the search field, the folder chips, the rows |
| `ui/ItemSheet.kt` | The detail sheet, the editor and the password suggestion |
| `ui/VaultRoot.kt` | The lock gate and the sheets over the list |

## Limits

The key that opens the vault lives in the phone's keystore, so it does not
survive a factory reset and cannot be moved to a new device: a restore onto a new
phone cannot read the old vault. The app says so plainly if it ever opens a vault
file it cannot decrypt.
