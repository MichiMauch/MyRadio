---
name: upload-android-apk
description: Publish a new MyRadio release to the app store at apps.mauch.rocks. Use when the user asks to publish, deploy, upload, or ship a new Android build (`.apk`) so that it becomes downloadable.
---

# Upload Android APK

Publishes a signed release build to `https://apps.mauch.rocks`, the private app
store the family downloads from. The store serves files from
`/data/app-store-apps/` on `78.46.189.129`.

## Naming

Files are versioned — never overwrite a released APK:

```
/data/app-store-apps/myradio-<version without dots>.apk    e.g. myradio-150.apk
/data/app-store-apps/icons/myradio-<same>.png
/data/app-store-apps/apps.json
```

## Workflow

1. Bump `versionCode` / `versionName` in `app/build.gradle.kts`. The scheme is
   `major * 10000 + minor * 100 + patch`, so `1.5.0` is `10500`. The version is
   shown on the app's settings screen, so it must be bumped before building.
2. Build the signed release:

   ```bash
   ./gradlew :app:assembleRelease
   ```

   Signing credentials come from `local.properties` (gitignored) or the env vars
   `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`. Without them the APK is
   built unsigned and cannot be installed as an update.
3. Verify it really is signed with the release key before uploading:

   ```bash
   $(ls ~/Library/Android/sdk/build-tools/*/apksigner | tail -1) \
     verify --print-certs app/build/outputs/apk/release/app-release.apk
   ```

   Expected: `CN=MyRadio, OU=Development` — a different certificate means the
   store would hand out an APK that cannot update existing installs.
4. Upload the APK and an icon:

   ```bash
   cp app/build/outputs/apk/release/app-release.apk /tmp/myradio-150.apk
   scp /tmp/myradio-150.apk root@78.46.189.129:/data/app-store-apps/
   ssh root@78.46.189.129 "cp /data/app-store-apps/icons/myradio-141.png \
     /data/app-store-apps/icons/myradio-150.png"
   ```

   The icon may also be uploaded fresh from
   `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png`.
5. Update `/data/app-store-apps/apps.json` — back it up first. Replace the old
   MyRadio entry rather than adding a second one:

   ```json
   {
     "myradio-150.apk": {
       "displayName": "MyRadio",
       "version": "1.5.0",
       "iconUrl": "/api/icons/myradio-150.png"
     }
   }
   ```

   Keep the entries of the other apps (e.g. Turf Wars) untouched.
6. Move the previous APK out of the listing. The API lists every `.apk` in the
   directory, not just the ones in `apps.json`, so a leftover file shows up as a
   nameless, icon-less second entry. `readdirSync` is not recursive, so moving it
   into a subfolder is enough — and is reversible:

   ```bash
   ssh root@78.46.189.129 "mkdir -p /data/app-store-apps/archive && \
     mv /data/app-store-apps/myradio-141.apk /data/app-store-apps/archive/"
   ```

7. Verify from the outside — report success only when all three pass:

   ```bash
   curl -s https://apps.mauch.rocks/api/apps | python3 -m json.tool
   curl -s -o /dev/null -w "%{http_code} %{size_download}\n" \
     https://apps.mauch.rocks/api/download/myradio-150.apk
   curl -s -o /dev/null -w "%{http_code}\n" https://apps.mauch.rocks/api/icons/myradio-150.png
   ```

   The downloaded byte count must match the local APK size exactly.

## Alternative

The app-store project (`~/Documents/Development/app-store`) ships a script that
does the upload, the icon and the `apps.json` entry in one go. Its default
remote directory is `/data/apps`, which is *not* the one in use — pass
`--remote-dir` explicitly:

```bash
npm run upload:apk -- \
  --apk ../MyRadio/app/build/outputs/apk/release/app-release.apk \
  --icon ../MyRadio/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png \
  --name "MyRadio" --version "1.5.0" \
  --remote-dir /data/app-store-apps
```

It does not remove the previous version, so step 6 still applies.

## Notes

- Never commit `keystore.jks` — the repository is public.
- If SSH fails, report the exact error; do not retry with a different host or path.
