# Archive

Private Android cloud archive backed by Cloudflare Workers and R2.

## Features
- Android file browser with folder navigation and paginated listings.
- Upload, download and delete files.
- Image gallery displays real image objects from R2.
- Notes persist in R2.
- Password login exchanges the password for a signed, expiring bearer token.
- GitHub Actions builds the APK, tests the Worker, deploys it, and smoke-tests the live API.

## Cloudflare setup
1. The R2 bucket is named `archive-files`.
2. The deployed Worker URL is `https://archive-r2-api.unpainllama.workers.dev`.
3. The Archive sign-in password is the value of the Cloudflare Worker secret `WORKER_SECRET`. It is not embedded in the APK; login exchanges it over HTTPS for a 12-hour signed token.
4. To rotate the password, update the GitHub repository secret `WORKER_SECRET` and redeploy, or use `npx wrangler secret put WORKER_SECRET` from `worker/`.

GitHub Actions deployment requires repository secrets `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID`, and `WORKER_SECRET`. The Cloudflare token requires Workers Scripts:Edit and R2 Storage:Edit.

## Android build
The Worker URL is preconfigured in the app. Override it with the `ARCHIVE_WORKER_URL` environment variable or Gradle property if using another deployment.

## API
- `GET /health`
- `POST /auth/login` with JSON `{"password":"..."}`
- `GET /list?prefix=folder/` (paginated; returns `folders`, `objects`, `truncated`, and `cursor`)
- `GET /object/<key>`
- `PUT /object/<key>`
- `DELETE /object/<key>`
- `GET /notes`
- `PUT /notes` with JSON `{"notes":["..."]}`

System notes are stored under `.archive/` and hidden from normal listings. Run Worker tests with `cd worker && npm test`.

## Security and limitations
Use a unique high-entropy Worker secret. Tokens expire after 12 hours and are stored in Android private app preferences; Android backup is disabled. This is a single-user password-gated archive, not a multi-user identity system. Upload and download currently buffer file contents in memory; very large files should use streaming transfers.
