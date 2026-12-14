# Archive

Native Android app built with Kotlin and Jetpack Compose, with a Cloudflare Worker API backed by R2.

## Project layout

- `app/` — Android application.
- `worker/` — authenticated Cloudflare Worker API for object listing, upload, download, and deletion.
- `.github/workflows/ci-deploy.yml` — Android build validation and Worker deployment.

## Android

Requires JDK 17 and Android SDK 35. Run:

```sh
gradle :app:assembleDebug
```

Set `ARCHIVE_PASSPHRASE` in your environment to configure the local UI unlock phrase. The UI phrase is not a substitute for device security or server-side authorization.

## Current integration status

The Android screens in this imported ZIP are still a UI prototype with placeholder storage/gallery data. The Worker API is committed and ready to deploy, but the Android app does not yet call it; no R2 credentials or Worker secret are compiled into the APK.

## Cloudflare R2 Worker

See [worker/README.md](worker/README.md) for local development, R2 bucket setup, secrets, and deployment.

## GitHub Actions setup

Add repository secrets:

- `CLOUDFLARE_API_TOKEN` — Cloudflare API token with Workers Scripts:Edit and R2 Storage:Edit permissions for the account.
- `CLOUDFLARE_ACCOUNT_ID` — Cloudflare account ID.
- `WORKER_SECRET` — long random Bearer secret used by the Worker.

The workflow builds the Android debug APK on pushes and deploys the Worker from the default branch after a successful build. The R2 bucket is provisioned by the workflow if it does not already exist.

**Security:** a shared Bearer secret embedded in an Android APK can be extracted. Do not ship a shared Worker secret in a publicly distributed APK. For multi-user/public distribution, replace the shared-secret model with per-user authentication and short-lived tokens.