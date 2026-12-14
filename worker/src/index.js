const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, PUT, DELETE, OPTIONS",
  "Access-Control-Allow-Headers": "Authorization, Content-Type",
  "Access-Control-Max-Age": "86400",
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...CORS_HEADERS,
      "Content-Type": "application/json; charset=utf-8",
    },
  });
}

function withCors(response) {
  const headers = new Headers(response.headers);
  for (const [name, value] of Object.entries(CORS_HEADERS)) {
    headers.set(name, value);
  }
  return new Response(response.body, {
    status: response.status,
    statusText: response.statusText,
    headers,
  });
}

function getObjectKey(pathname) {
  const encodedKey = pathname.slice("/object/".length);
  if (!encodedKey) return null;

  try {
    const key = decodeURIComponent(encodedKey);
    return key && !key.includes("\0") ? key : null;
  } catch {
    return null;
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    if (!env.WORKER_SECRET) {
      return json({ error: "Worker secret is not configured" }, 500);
    }

    if (request.headers.get("Authorization") !== `Bearer ${env.WORKER_SECRET}`) {
      return json({ error: "Unauthorized" }, 401);
    }

    try {
      if (url.pathname === "/list" && request.method === "GET") {
        const prefix = url.searchParams.get("prefix") ?? "";
        const cursor = url.searchParams.get("cursor") ?? undefined;

        const result = await env.BUCKET.list({
          prefix,
          cursor,
          limit: 1000,
        });

        return json({
          objects: result.objects.map((object) => ({
            name: object.key,
            size: object.size,
            lastModified: object.uploaded.toISOString(),
          })),
          truncated: result.truncated,
          cursor: result.truncated ? result.cursor : null,
        });
      }

      if (url.pathname.startsWith("/object/")) {
        const key = getObjectKey(url.pathname);
        if (!key) return json({ error: "A valid object key is required" }, 400);

        if (request.method === "GET") {
          const object = await env.BUCKET.get(key);
          if (!object) return json({ error: "Object not found" }, 404);

          const headers = new Headers(CORS_HEADERS);
          object.writeHttpMetadata(headers);
          headers.set("ETag", object.httpEtag);
          headers.set("Content-Length", String(object.size));

          return new Response(object.body, { headers });
        }

        if (request.method === "PUT") {
          const contentType =
            request.headers.get("Content-Type") || "application/octet-stream";

          await env.BUCKET.put(key, request.body, {
            httpMetadata: { contentType },
          });

          return json({ key, uploaded: true }, 201);
        }

        if (request.method === "DELETE") {
          await env.BUCKET.delete(key);
          return json({ key, deleted: true });
        }

        return json({ error: "Method not allowed" }, 405);
      }

      return json({ error: "Not found" }, 404);
    } catch (error) {
      console.error("Worker request failed:", error);
      return json({ error: "Internal server error" }, 500);
    }
  },
};
