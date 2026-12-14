const DEFAULT_CORS_ORIGIN = "*";
function corsHeaders(request, env) {
  const requestedOrigin = request.headers.get("Origin");
  const allowedOrigin = env.CORS_ORIGIN || DEFAULT_CORS_ORIGIN;
  const origin = allowedOrigin === "*" || allowedOrigin === requestedOrigin ? allowedOrigin : "null";
  return {
    "Access-Control-Allow-Origin": origin,
    "Access-Control-Allow-Methods": "GET, PUT, DELETE, OPTIONS",
    "Access-Control-Allow-Headers": "Authorization, Content-Type",
    "Access-Control-Max-Age": "86400",
    Vary: "Origin",
  };
}
function json(data, status, headers) {
  return new Response(JSON.stringify(data), {status, headers:{...headers,"Content-Type":"application/json; charset=utf-8","Cache-Control":"no-store"}});
}
function objectKeyFromPath(pathname) {
  const encoded = pathname.slice("/object/".length);
  if (!encoded) return null;
  try {
    const key = decodeURIComponent(encoded);
    return key && !key.includes("\0") && !key.startsWith("/") ? key : null;
  } catch { return null; }
}
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const headers = corsHeaders(request, env);
    if (request.method === "OPTIONS") return new Response(null,{status:204,headers});
    if (!env.WORKER_SECRET) return json({error:"Worker secret is not configured"},500,headers);
    if (request.headers.get("Authorization") !== `Bearer ${env.WORKER_SECRET}`) return json({error:"Unauthorized"},401,headers);
    try {
      if (url.pathname === "/list" && request.method === "GET") {
        const prefix=url.searchParams.get("prefix")??"";
        const cursor=url.searchParams.get("cursor")||undefined;
        const result=await env.BUCKET.list({prefix,cursor,limit:1000});
        return json({objects:result.objects.map(o=>({name:o.key,size:o.size,lastModified:o.uploaded.toISOString()})),truncated:result.truncated,cursor:result.truncated?result.cursor:null},200,headers);
      }
      if (url.pathname.startsWith("/object/")) {
        const key=objectKeyFromPath(url.pathname);
        if (!key) return json({error:"A valid object key is required"},400,headers);
        if (request.method==="GET") {
          const object=await env.BUCKET.get(key);
          if (!object) return json({error:"Object not found"},404,headers);
          const responseHeaders=new Headers(headers);
          object.writeHttpMetadata(responseHeaders);
          responseHeaders.set("ETag",object.httpEtag);
          responseHeaders.set("Content-Length",String(object.size));
          responseHeaders.set("Cache-Control","private, no-store");
          return new Response(object.body,{status:200,headers:responseHeaders});
        }
        if (request.method==="PUT") {
          if (!request.body) return json({error:"Request body is required"},400,headers);
          const contentType=request.headers.get("Content-Type")||"application/octet-stream";
          await env.BUCKET.put(key,request.body,{httpMetadata:{contentType}});
          return json({key,uploaded:true},201,headers);
        }
        if (request.method==="DELETE") {
          await env.BUCKET.delete(key);
          return json({key,deleted:true},200,headers);
        }
        return json({error:"Method not allowed"},405,{...headers,Allow:"GET, PUT, DELETE, OPTIONS"});
      }
      return json({error:"Not found"},404,headers);
    } catch(error) {
      console.error("R2 request failed",error);
      return json({error:"Internal server error"},500,headers);
    }
  },
};
