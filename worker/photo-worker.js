// Mandi Online photo worker (Cloudflare Workers + R2), v1.001
//
// Setup (Cloudflare dashboard):
//   • R2 bucket binding named  PHOTOS
//   • Variables:  SUPABASE_URL       (e.g. https://xxxx.supabase.co)
//                 SUPABASE_ANON_KEY  (the public "anon"/publishable key)
//
// Endpoints
//   PUT    /upload          body = JPEG (max 600 KB), header Authorization: Bearer <Supabase login token>
//                           → {"key": "listings/<userId>/<random>.jpg"}
//   GET    /p/<key>         public photo, cached at Cloudflare's edge
//   DELETE /photo?key=<key> deletes one of the caller's own photos
//   DELETE /mine            deletes all of the caller's photos (used by "Delete my account")

const MAX_BYTES = 600 * 1024;
const MAX_PHOTOS_PER_USER = 40;

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    try {
      if (request.method === "GET" && url.pathname.startsWith("/p/")) {
        return await servePhoto(request, env, ctx, decodeURIComponent(url.pathname.slice(3)));
      }
      if (request.method === "PUT" && url.pathname === "/upload") {
        return await upload(request, env);
      }
      if (request.method === "DELETE" && url.pathname === "/photo") {
        return await deleteOne(request, env, url.searchParams.get("key") || "");
      }
      if (request.method === "DELETE" && url.pathname === "/mine") {
        return await deleteAll(request, env);
      }
      return json({ error: "not found" }, 404);
    } catch (e) {
      return json({ error: "server error" }, 500);
    }
  },
};

function json(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json" },
  });
}

/** Returns the signed-in Supabase user id, or null. */
async function userId(request, env) {
  const auth = request.headers.get("authorization") || "";
  if (!auth.startsWith("Bearer ")) return null;
  const res = await fetch(env.SUPABASE_URL.replace(/\/$/, "") + "/auth/v1/user", {
    headers: { apikey: env.SUPABASE_ANON_KEY, authorization: auth },
  });
  if (!res.ok) return null;
  const user = await res.json();
  return typeof user.id === "string" && /^[0-9a-f-]{36}$/.test(user.id) ? user.id : null;
}

async function upload(request, env) {
  const uid = await userId(request, env);
  if (!uid) return json({ error: "sign in" }, 401);

  const body = await request.arrayBuffer();
  if (body.byteLength === 0 || body.byteLength > MAX_BYTES) return json({ error: "size" }, 413);
  const b = new Uint8Array(body, 0, 3);
  if (b[0] !== 0xff || b[1] !== 0xd8 || b[2] !== 0xff) return json({ error: "jpeg only" }, 415);

  const prefix = `listings/${uid}/`;
  const existing = await env.PHOTOS.list({ prefix, limit: MAX_PHOTOS_PER_USER + 1 });
  if (existing.objects.length >= MAX_PHOTOS_PER_USER) return json({ error: "too many photos" }, 429);

  const key = prefix + crypto.randomUUID() + ".jpg";
  await env.PHOTOS.put(key, body, {
    httpMetadata: { contentType: "image/jpeg", cacheControl: "public, max-age=2592000, immutable" },
  });
  return json({ key });
}

async function servePhoto(request, env, ctx, key) {
  if (!/^listings\/[0-9a-f-]{36}\/[0-9a-f-]{36}\.jpg$/.test(key)) return new Response("not found", { status: 404 });
  const cache = caches.default;
  const cached = await cache.match(request);
  if (cached) return cached;

  const obj = await env.PHOTOS.get(key);
  if (!obj) return new Response("not found", { status: 404 });
  const res = new Response(obj.body, {
    headers: {
      "content-type": "image/jpeg",
      "cache-control": "public, max-age=2592000, immutable",
      etag: obj.httpEtag,
    },
  });
  ctx.waitUntil(cache.put(request, res.clone()));
  return res;
}

async function deleteOne(request, env, key) {
  const uid = await userId(request, env);
  if (!uid) return json({ error: "sign in" }, 401);
  if (!key.startsWith(`listings/${uid}/`)) return json({ error: "not yours" }, 403);
  await env.PHOTOS.delete(key);
  return json({ ok: true });
}

async function deleteAll(request, env) {
  const uid = await userId(request, env);
  if (!uid) return json({ error: "sign in" }, 401);
  const prefix = `listings/${uid}/`;
  let cursor;
  do {
    const page = await env.PHOTOS.list({ prefix, cursor, limit: 1000 });
    if (page.objects.length) await env.PHOTOS.delete(page.objects.map((o) => o.key));
    cursor = page.truncated ? page.cursor : undefined;
  } while (cursor);
  return json({ ok: true });
}
