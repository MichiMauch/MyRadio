---
name: upload-android-apk
description: Upload Android APK files to the app server via SCP. Use when the user asks to publish, deploy, upload, push, or copy a new Android app build (`.apk`) to the server at `78.46.189.129` into `/data/app-store-apps/`.
---

# Upload Android Apk

Use this fixed deploy command:

```bash
scp MyRadio.apk root@78.46.189.129:/data/app-store-apps/
```

## Workflow

1. Confirm that an APK file exists in the current workspace (typical location: `app/build/outputs/apk/release/`).
2. Copy the APK to the project root as `MyRadio.apk`.
3. Run exactly this command:

```bash
scp MyRadio.apk root@78.46.189.129:/data/app-store-apps/
```

4. Report success only when `scp` exits without error.
5. Clean up the temporary `MyRadio.apk` copy from the project root.

## Notes

- Use `scp` directly, not `rsync` or other upload commands.
- Keep the remote destination fixed at `/data/app-store-apps/`.
- If authentication or network fails, return the exact error and suggest retrying with valid SSH access.
