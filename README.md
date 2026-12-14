# Archive

Private Android cloud archive backed by Cloudflare Workers and R2.

## Features
- Android file browser with folder navigation.
- Upload, download and delete files.
- Image gallery displays real image objects from R2.
- Notes persist in R2.
- Password login exchanges the password for a signed, expiring bearer token.
- GitHub Actions builds the APK and deploys the Worker.

## Cloudflare setup
1. Create the R2 bucket named `archive-files`.
2. Deploy from `worker/` with `npm install && npm run deploy`.
3. Set a long, unique Worker secret: `npx wrangler secret put WORKER_SECRET`.
4. The secret is the Archive sign-in password. It is never embedded in the APK; login exchanges it over HTTPS for a 12-hour signed token.
5. Record the HTTPS URL printed by Wrangler, usually `https://archive-r2-api.<account-subdomain>.workers.dev`.

GitHub Actions needs repository secrets `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID`, and `WORKER_SECRET`. The Cloudflare token requires Workers Scripts:Edit and R2 Storage:Edit.

## Android build
Set `ARCHIVE_WORKER_URL` as an environment variable or Gradle property, or pass `-PARCHIVE_WORKER_URL=https://...` to Gradle. If omitted, enter the HTTPS Worker URL on the sign-in screen, then enter the Worker secret.

## API
- `GET /health`
- `POST /auth/login` with `{"password":"..."}`
- `GET /list?prefix=folder/`
- `GET /object/<key>`
- `PUT /object/<key>`
- `DELETE /object/<key>`
- `GET /notes`
- `PUT /notes` with `{"notes":["..."]}`

System notes are stored under `.archive/` and hidden from normal listings. Run Worker tests with `cd worker && npm test`.

## Security and limitations
Use a unique high-entropy Worker secret. Tokens expire after 12 hours and are stored in Android private app preferences; Android backup is disabled. This is a single-user password-gated archive, not a multi-user identity system. Upload and download currently buffer file contents in memory; very large files should use streaming transfers.
