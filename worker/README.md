# R2 Worker

A minimal authenticated HTTP API in front of Cloudflare R2. The Android client only needs the Worker URL and the shared Bearer secret; it never receives R2 credentials.

## Configure

1. Install Node.js, then run `npm install` from this directory.
2. Create an R2 bucket in Cloudflare and replace `YOUR_R2_BUCKET_NAME` in `wrangler.toml` with its name.
3. Copy `.dev.vars.example` to `.dev.vars` and set a long random `WORKER_SECRET`. The real `.dev.vars` file is ignored by Git.

## Run locally

```sh
npm run dev
```

Wrangler loads `WORKER_SECRET` from `.dev.vars` and exposes the R2 binding defined in `wrangler.toml`.

## Deploy

Authenticate Wrangler if needed, then deploy the Worker secret and code:

```sh
npx wrangler login
npx wrangler secret put WORKER_SECRET
npm run deploy
```

Enter the same secret value used by the Android client when prompted. Keep it out of source control and client logs. Restrict CORS to the app's actual origin before production if the client uses an origin that sends browser CORS requests.

## API

All endpoints require `Authorization: Bearer <WORKER_SECRET>`.

- `GET /list?prefix=folder/` — returns `objects` with `name`, `size`, and `lastModified`, plus `truncated` and a `cursor` for pagination. Pass the returned cursor as `?cursor=...` to fetch the next page.
- `GET /object/<key>` — streams the object body.
- `PUT /object/<key>` — uploads the raw request body. Set `Content-Type` to the object's MIME type.
- `DELETE /object/<key>` — deletes the object.

Object keys containing reserved URL characters must be percent-encoded. CORS currently allows all origins for development; it does not enable credentialed cross-origin requests.
