# Cloudflare Worker + R2

Minimal JSON/binary API using the native Workers R2 binding. No AWS SDK.

## API
All routes require `Authorization: Bearer <WORKER_SECRET>`.

| Method | Path | Behavior |
| --- | --- | --- |
| GET | `/list?prefix=photos/&cursor=...` | Lists up to 1,000 objects and returns a continuation cursor when truncated. |
| GET | `/object/<key>` | Streams an object from R2. |
| PUT | `/object/<key>` | Streams request body into R2; pass MIME type in `Content-Type`. |
| DELETE | `/object/<key>` | Deletes an object. |

List responses contain `objects` with `name`, `size`, and `lastModified`, plus `truncated` and `cursor`. Percent-encode reserved characters in keys.

## Local development
1. Install Node.js 22+.
2. Create the R2 bucket `archive-files` in Cloudflare, or run `npx wrangler login` and `npx wrangler r2 bucket create archive-files`.
3. Run `npm install`.
4. Copy `.dev.vars.example` to `.dev.vars` and set a long random `WORKER_SECRET`.
5. Run `npm run dev`.

Wrangler uses local R2 simulation by default. Do not use `--remote` unless you intend to access the live bucket.

## Deploy
Run `npx wrangler secret put WORKER_SECRET`, then `npm run deploy`. The Cloudflare token needs Workers Scripts:Edit and R2 Storage:Edit. The Worker uses its `workers.dev` URL unless you configure a custom domain.

## GitHub Actions
Add repository secrets `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID`, and `WORKER_SECRET`. The workflow builds the Android debug APK on pushes and deploys the Worker from `main` after a successful build. It creates `archive-files` if it is not listed.

## Security
- Never commit `.dev.vars` or real secrets.
- A shared Bearer secret embedded in an APK can be extracted. Never put `WORKER_SECRET` in the app. Public/multi-user distribution needs per-user authentication and short-lived tokens.
- CORS is not authentication. Default `*` is for development; set `CORS_ORIGIN` to a browser origin where applicable. Native Android clients do not enforce browser CORS.
- This is a single-tenant API: the secret grants full list/read/write/delete access to the bucket.
