# Firstfruits

Give God the first of your day. Firstfruits rests your scrolling apps each morning until you've
read your Bible and prayed. See [SPEC.md](SPEC.md) for the full design.

## Install

Download `firstfruits-0.1.N.apk` from the **latest** release and open it on your phone.
Every new build installs over the last one.

## Setup on the phone

1. Pick the apps to lock (scrolling apps you have are pre-ticked).
2. Android 13 and up: **Settings > Apps > Firstfruits > ⋮ > Allow restricted settings**.
3. **Settings > Accessibility > Installed apps > Firstfruits guard > On**.
4. Allow notifications for the morning reminder.

## Build

Every push to `main` runs unit tests, builds the APK, publishes it to the `latest`
pre-release, then runs an Android 14 emulator check and attaches `screenshots.zip`.

Locally (needs the Android SDK): `./gradlew assembleRelease`.

## Credits

Scripture text: King James Version (public domain), from the `kjv` npm package (MIT).

## Signing key

The repo is public, so the starter key in `keystore/` can be used by anyone. Builds use it
until these four repository secrets are set (Settings > Secrets and variables > Actions):
`FF_KEYSTORE_B64` (the .jks file in base64), `FF_STORE_PASSWORD`, `FF_KEY_ALIAS`, `FF_KEY_PASSWORD`.
Make a key with:

    keytool -genkeypair -v -keystore release.jks -alias firstfruits -keyalg RSA -keysize 4096 -validity 10000
    base64 -w0 release.jks

Switching keys means uninstalling the old Firstfruits once (its streak and journal are lost).
