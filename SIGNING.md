# TZ Clock: upgradeable Android APKs

Android can install a new APK over the existing app without clearing data only if
both APKs use the **same applicationId and signing certificate**, with a
compatible higher `versionCode`. This app keeps the applicationId
`dev.axels.tzclock`.

## Persistent signing key (v1.3.0 onward)

Store the long-lived `TZClock-permanent-signing-key.jks` file **outside this repository**.
The key is private and must not be committed to Git, added to an issue,
or included in release artifacts. Keep a secure backup of the key and password.

- Key format: PKCS12 (file extension `.jks`)
- Alias: `tzclock`
- Certificate validity: 2026–2076
- GitHub build task: `:app:assembleRelease`

### One-time GitHub Actions secret setup

Add two **repository Actions secrets** in GitHub Settings → Secrets and
variables → Actions:

1. `TZCLOCK_KEYSTORE_B64`: Base64 encoding of the complete keystore file
2. `TZCLOCK_KEYSTORE_PASSWORD`: Keystore password

On Windows PowerShell, create the first value and copy to clipboard:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("TZClock-permanent-signing-key.jks")) | Set-Clipboard
```

On Linux:

```bash
base64 -w0 TZClock-permanent-signing-key.jks
```

After secrets are set, the GitHub Actions workflow automatically uploads a
**signed APK** using the same update key for subsequent builds.

Only download/install `tzclock-v*-signed-apk` workflow artifacts.
The unsigned APK output is not installable until signed.

## Upgrades

For every new version, increase `versionCode` in `app/build.gradle.kts`. v1.3.1 uses versionCode 5 and the same permanent certificate as v1.3.0.
The `versionName` is just the human-readable display version.

**Migration warning:** v1.0.0 and v1.1.0 were signed with temporary debug
keys. The v1.3.0 persistent-key APK cannot update those versions in place.
**Uninstall once** when switching to the new key. From then on, keep using
the same key for v1.3.0, v1.4.0, and later so Android can install updates
without removing the app, widgets, or saved settings.

If the keystore is lost, no future replacement APK can update the signed
application in place.
